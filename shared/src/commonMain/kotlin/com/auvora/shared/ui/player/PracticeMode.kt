/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.auvora.shared.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.playback_speed_value
import com.auvora.shared.generated.resources.practice_bpm_down
import com.auvora.shared.generated.resources.practice_bpm_up
import com.auvora.shared.generated.resources.practice_bpm_value
import com.auvora.shared.generated.resources.practice_clear_loop
import com.auvora.shared.generated.resources.practice_loop_range
import com.auvora.shared.generated.resources.practice_metronome
import com.auvora.shared.generated.resources.practice_metronome_no_audio
import com.auvora.shared.generated.resources.practice_mode
import com.auvora.shared.generated.resources.practice_mode_description
import com.auvora.shared.generated.resources.practice_pitch_corrected
import com.auvora.shared.generated.resources.practice_set_a
import com.auvora.shared.generated.resources.practice_set_a_value
import com.auvora.shared.generated.resources.practice_set_b
import com.auvora.shared.generated.resources.practice_set_b_value
import com.auvora.shared.generated.resources.practice_tempo
import com.auvora.shared.playback.PlayerSession
import com.auvora.shared.settings.Settings
import com.auvora.shared.ui.components.ModalBottomSheet
import com.auvora.shared.utils.formatDuration
import com.auvora.shared.utils.formatPlaybackSpeed
import com.auvora.shared.utils.getCurrentTimeMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Plays the metronome click. Provided by the platform: Android plays a short
 * AudioTrack click, other platforms leave this null and the sheet only shows
 * the visual pulse.
 */
interface MetronomePlayer {
    fun playClick(accent: Boolean)
}

val LocalMetronomePlayer = staticCompositionLocalOf<MetronomePlayer?> { null }

data class PracticeModeState(
    val enabled: Boolean = false,
    val loopAStartMs: Long? = null,
    val loopBEndMs: Long? = null,
    val tempo: Float = 1f,
    val metronomeEnabled: Boolean = false,
    val bpm: Int = DEFAULT_BPM,
) {
    val loopActive: Boolean get() = loopAStartMs != null && loopBEndMs != null
}

private const val NO_LOOP_POINT = -1L
private const val MIN_TEMPO = 0.5f
private const val MAX_TEMPO = 1f
private const val MIN_BPM = 40
private const val MAX_BPM = 208
private const val DEFAULT_BPM = 100
private const val BEATS_PER_BAR = 4L

/**
 * Auvora Phase 4: Musician Practice Mode.
 *
 * Slows playback without changing pitch by driving the player's
 * PlaybackParameters (speed = tempo, pitch = 1 / tempo), loops a section by
 * watching the playback position from the player screen, and ticks a
 * metronome. No new player is created: everything goes through the existing
 * [PlayerSession].
 *
 * Pitch compensation relies on Media3's Sonic-based time stretching, so the
 * corrected pitch is not bit-exact on every device; slowing down is exact,
 * the pitch correction is best-effort.
 */
class PracticeModeController(
    private val scope: CoroutineScope,
) {
    private val settings: Settings get() = Settings.shared

    private fun readState(): PracticeModeState {
        val tempo = settings.practiceTempo.coerceIn(MIN_TEMPO, MAX_TEMPO)
        return PracticeModeState(
            // A persisted tempo below 1x means the user left practice mode on.
            enabled = tempo < 1f,
            loopAStartMs = settings.practiceLoopAStartMs.takeIf { it >= 0L },
            loopBEndMs = settings.practiceLoopBEndMs.takeIf { it >= 0L },
            tempo = tempo,
            metronomeEnabled = settings.practiceMetronomeEnabled,
            bpm = settings.practiceMetronomeBpm.coerceIn(MIN_BPM, MAX_BPM),
        )
    }

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<PracticeModeState> = _state.asStateFlow()

    private val _beatTick = MutableStateFlow(0L)

    /** Increments once per metronome beat while the metronome runs. */
    val beatTick: StateFlow<Long> = _beatTick.asStateFlow()

    private var session: PlayerSession? = null
    private var metronomeJob: Job? = null
    private var savedSpeed = 1f
    private var savedPitch = 1f
    private var lastLoopSeekMs = 0L

    /** Downbeats (every 4th beat) get the accented click. */
    fun isAccentBeat(tick: Long): Boolean = tick % BEATS_PER_BAR == 0L

    fun attach(session: PlayerSession?) {
        this.session = session
        if (_state.value.enabled) applyTempo()
        restartMetronome()
    }

    fun setLoopA(positionMs: Long) {
        val a = positionMs.coerceAtLeast(0L)
        val b = _state.value.loopBEndMs?.takeIf { it > a }
        settings.practiceLoopAStartMs = a
        settings.practiceLoopBEndMs = b ?: NO_LOOP_POINT
        _state.value = _state.value.copy(loopAStartMs = a, loopBEndMs = b)
    }

    /** Returns false when there is no A point yet or B is not after A. */
    fun setLoopB(positionMs: Long): Boolean {
        val a = _state.value.loopAStartMs ?: return false
        if (positionMs <= a) return false
        settings.practiceLoopBEndMs = positionMs
        _state.value = _state.value.copy(loopBEndMs = positionMs)
        return true
    }

    fun clearLoop() {
        settings.practiceLoopAStartMs = NO_LOOP_POINT
        settings.practiceLoopBEndMs = NO_LOOP_POINT
        _state.value = _state.value.copy(loopAStartMs = null, loopBEndMs = null)
    }

    /**
     * Point to seek to when playback reaches the loop end, or null when no
     * loop applies at [positionMs]. Called from the player screen's position
     * watcher. Guarded so a position update arriving before the seek lands
     * does not re-trigger the same seek.
     */
    fun loopTarget(positionMs: Long): Long? {
        val state = _state.value
        val a = state.loopAStartMs
        val b = state.loopBEndMs
        if (!state.enabled || a == null || b == null || positionMs < b) return null
        val now = getCurrentTimeMillis()
        if (now - lastLoopSeekMs < 1_000L) return null
        lastLoopSeekMs = now
        return a
    }

    fun setTempo(tempo: Float) {
        val coerced = tempo.coerceIn(MIN_TEMPO, MAX_TEMPO)
        settings.practiceTempo = coerced
        _state.value = _state.value.copy(tempo = coerced)
        if (_state.value.enabled) applyTempo()
    }

    fun setEnabled(enabled: Boolean) {
        if (enabled == _state.value.enabled) return
        if (enabled) {
            savedSpeed = settings.playbackSpeed
            savedPitch = settings.playbackPitch
            _state.value = _state.value.copy(enabled = true)
            applyTempo()
            restartMetronome()
        } else {
            _state.value = _state.value.copy(enabled = false)
            session?.setPlaybackSpeed(savedSpeed)
            session?.setPlaybackPitch(savedPitch)
            restartMetronome()
        }
    }

    fun setMetronomeEnabled(enabled: Boolean) {
        settings.practiceMetronomeEnabled = enabled
        _state.value = _state.value.copy(metronomeEnabled = enabled)
        restartMetronome()
    }

    fun setBpm(bpm: Int) {
        val coerced = bpm.coerceIn(MIN_BPM, MAX_BPM)
        settings.practiceMetronomeBpm = coerced
        _state.value = _state.value.copy(bpm = coerced)
        restartMetronome()
    }

    private fun applyTempo() {
        val tempo = _state.value.tempo
        session?.setPlaybackSpeed(tempo)
        // Pitch compensation: slowing to 0.5x drops the pitch an octave, so
        // the pitch multiplier is the inverse of the tempo.
        session?.setPlaybackPitch(1f / tempo)
    }

    private fun restartMetronome() {
        metronomeJob?.cancel()
        metronomeJob = null
        val state = _state.value
        if (!state.metronomeEnabled || !state.enabled) return
        val intervalMs = 60_000L / state.bpm
        metronomeJob =
            scope.launch {
                while (true) {
                    _beatTick.value += 1
                    delay(intervalMs)
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PracticeModeSheet(
    controller: PracticeModeController,
    // Read on tap, not collected: the position ticks 10x/s while playing and
    // must not recompose the whole player for a sheet that is usually closed.
    currentPositionMs: () -> Long,
    onDismiss: () -> Unit,
) {
    val state by controller.state.collectAsState()
    val beatTick by controller.beatTick.collectAsState()
    val metronomePlayer = LocalMetronomePlayer.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(Res.string.practice_mode), style = MaterialTheme.typography.titleLarge)
                Switch(checked = state.enabled, onCheckedChange = controller::setEnabled)
            }
            Text(
                stringResource(Res.string.practice_mode_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.practice_tempo), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(Res.string.playback_speed_value, formatPlaybackSpeed(state.tempo)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Slider(
                    value = state.tempo,
                    onValueChange = controller::setTempo,
                    valueRange = MIN_TEMPO..MAX_TEMPO,
                    steps = 9,
                    enabled = state.enabled,
                )
                Text(
                    stringResource(Res.string.practice_pitch_corrected),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { controller.setLoopA(currentPositionMs()) },
                        enabled = state.enabled,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            state.loopAStartMs?.let {
                                stringResource(Res.string.practice_set_a_value, formatDuration(it))
                            } ?: stringResource(Res.string.practice_set_a),
                        )
                    }
                    OutlinedButton(
                        onClick = { controller.setLoopB(currentPositionMs()) },
                        enabled = state.enabled && state.loopAStartMs != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            state.loopBEndMs?.let {
                                stringResource(Res.string.practice_set_b_value, formatDuration(it))
                            } ?: stringResource(Res.string.practice_set_b),
                        )
                    }
                }
                if (state.loopActive) {
                    val loopA = state.loopAStartMs
                    val loopB = state.loopBEndMs
                    if (loopA != null && loopB != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(
                                    Res.string.practice_loop_range,
                                    formatDuration(loopA),
                                    formatDuration(loopB),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            TextButton(onClick = controller::clearLoop) {
                                Text(stringResource(Res.string.practice_clear_loop))
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.practice_metronome), style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MetronomePulse(beatTick = beatTick, active = state.enabled && state.metronomeEnabled)
                        Switch(checked = state.metronomeEnabled, onCheckedChange = controller::setMetronomeEnabled)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(Res.string.practice_bpm_value, state.bpm),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = { controller.setBpm(state.bpm - 5) }, enabled = state.metronomeEnabled) {
                        Text(stringResource(Res.string.practice_bpm_down))
                    }
                    TextButton(onClick = { controller.setBpm(state.bpm + 5) }, enabled = state.metronomeEnabled) {
                        Text(stringResource(Res.string.practice_bpm_up))
                    }
                }
                Slider(
                    value = state.bpm.toFloat(),
                    onValueChange = { controller.setBpm(it.toInt()) },
                    valueRange = MIN_BPM.toFloat()..MAX_BPM.toFloat(),
                    enabled = state.metronomeEnabled,
                )
                if (state.metronomeEnabled && metronomePlayer == null) {
                    Text(
                        stringResource(Res.string.practice_metronome_no_audio),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetronomePulse(
    beatTick: Long,
    active: Boolean,
) {
    val alpha = remember { Animatable(0.25f) }
    LaunchedEffect(beatTick) {
        if (active) {
            alpha.snapTo(1f)
            alpha.animateTo(0.25f, animationSpec = tween(durationMillis = 400, easing = LinearOutSlowInEasing))
        }
    }
    Box(
        modifier =
            Modifier
                .padding(end = 12.dp)
                .size(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .alpha(if (active) alpha.value else 0.25f),
    )
}
