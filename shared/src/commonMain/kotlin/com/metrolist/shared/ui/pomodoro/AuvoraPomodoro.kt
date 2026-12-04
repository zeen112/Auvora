/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.pomodoro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.pomodoro_break
import com.metrolist.shared.generated.resources.pomodoro_break_length
import com.metrolist.shared.generated.resources.pomodoro_break_volume_note
import com.metrolist.shared.generated.resources.pomodoro_description
import com.metrolist.shared.generated.resources.pomodoro_focus
import com.metrolist.shared.generated.resources.pomodoro_focus_length
import com.metrolist.shared.generated.resources.pomodoro_focus_today
import com.metrolist.shared.generated.resources.pomodoro_minutes_value
import com.metrolist.shared.generated.resources.pomodoro_pause
import com.metrolist.shared.generated.resources.pomodoro_reset
import com.metrolist.shared.generated.resources.pomodoro_start
import com.metrolist.shared.generated.resources.pomodoro_title
import com.metrolist.shared.generated.resources.pomodoro_total_focus
import com.metrolist.shared.playback.PlayerSession
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.ModalBottomSheet
import com.metrolist.shared.utils.formatDuration
import com.metrolist.shared.utils.getCurrentTimeMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

enum class PomodoroPhase {
    FOCUS,
    BREAK,
}

data class PomodoroState(
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val running: Boolean = false,
    val remainingMs: Long = 0L,
    val totalMs: Long = 1L,
    val focusMinutesToday: Long = 0L,
    val focusMinutesTotal: Long = 0L,
) {
    val progress: Float get() = if (totalMs <= 0L) 0f else (1f - remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)
}

private const val MS_PER_MINUTE = 60_000L
private const val MS_PER_DAY = 86_400_000L
private const val MIN_FOCUS_MINUTES = 5
private const val MAX_FOCUS_MINUTES = 90
private const val MIN_BREAK_MINUTES = 1
private const val MAX_BREAK_MINUTES = 30

/** Volume multiplier applied while the timer is in a break. */
private const val BREAK_VOLUME_FACTOR = 0.3f

private fun todayEpochDay(): Long = getCurrentTimeMillis() / MS_PER_DAY

/**
 * Auvora Phase 4: Music Pomodoro.
 *
 * 25-minute focus / 5-minute break timer (both adjustable) that ducks the
 * music during breaks and restores it for focus. Ducking goes through the
 * existing [PlayerSession.setVolume] — the same knob the sleep timer fades —
 * because the session has no separate gain channel: the pre-break volume is
 * remembered and restored only if the user did not change the volume
 * themselves during the break.
 *
 * Focus minutes are tracked separately from normal listening history: only
 * whole minutes spent in a focus phase are credited, to the persisted
 * [Settings.pomodoroFocusTotalMs] total and today's counter.
 */
class AuvoraPomodoroController(
    private val scope: CoroutineScope,
) {
    private val settings: Settings get() = Settings.shared

    private fun focusDurationMs(): Long = settings.pomodoroFocusMinutes.coerceIn(MIN_FOCUS_MINUTES, MAX_FOCUS_MINUTES) * MS_PER_MINUTE

    private fun breakDurationMs(): Long = settings.pomodoroBreakMinutes.coerceIn(MIN_BREAK_MINUTES, MAX_BREAK_MINUTES) * MS_PER_MINUTE

    private fun readTotals(): Pair<Long, Long> {
        val today = todayEpochDay()
        return if (settings.pomodoroFocusTodayDay != today) {
            settings.pomodoroFocusTodayMs = 0L
            settings.pomodoroFocusTodayDay = today
            0L to settings.pomodoroFocusTotalMs
        } else {
            settings.pomodoroFocusTodayMs to settings.pomodoroFocusTotalMs
        }
    }

    private fun initialState(): PomodoroState {
        val (todayMs, totalMs) = readTotals()
        val focusMs = focusDurationMs()
        return PomodoroState(
            phase = PomodoroPhase.FOCUS,
            running = false,
            remainingMs = focusMs,
            totalMs = focusMs,
            focusMinutesToday = todayMs / MS_PER_MINUTE,
            focusMinutesTotal = totalMs / MS_PER_MINUTE,
        )
    }

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<PomodoroState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var session: PlayerSession? = null
    private var volumeBeforeBreak: Float? = null

    /** Whole focus minutes elapsed in the current focus phase, not yet credited. */
    private var focusElapsedMs = 0L

    fun attach(session: PlayerSession?) {
        this.session = session
    }

    fun start() {
        if (_state.value.running) return
        val state = _state.value
        val total = if (state.phase == PomodoroPhase.FOCUS) focusDurationMs() else breakDurationMs()
        val remaining = if (state.remainingMs <= 0L) total else state.remainingMs
        _state.value = state.copy(running = true, totalMs = total, remainingMs = remaining)
        val deadline = getCurrentTimeMillis() + remaining
        timerJob?.cancel()
        timerJob =
            scope.launch {
                while (true) {
                    delay(500L)
                    val left = (deadline - getCurrentTimeMillis()).coerceAtLeast(0L)
                    if (_state.value.phase == PomodoroPhase.FOCUS) {
                        focusElapsedMs += 500L
                    }
                    _state.value = _state.value.copy(remainingMs = left)
                    if (left == 0L) {
                        completePhase()
                        return@launch
                    }
                }
            }
    }

    fun pause() {
        timerJob?.cancel()
        timerJob = null
        if (_state.value.phase == PomodoroPhase.FOCUS) creditElapsedFocus()
        _state.value = _state.value.copy(running = false)
    }

    fun reset() {
        timerJob?.cancel()
        timerJob = null
        if (_state.value.phase == PomodoroPhase.FOCUS) creditElapsedFocus()
        restoreVolume()
        focusElapsedMs = 0L
        val focusMs = focusDurationMs()
        val (todayMs, totalMs) = readTotals()
        _state.value =
            PomodoroState(
                phase = PomodoroPhase.FOCUS,
                running = false,
                remainingMs = focusMs,
                totalMs = focusMs,
                focusMinutesToday = todayMs / MS_PER_MINUTE,
                focusMinutesTotal = totalMs / MS_PER_MINUTE,
            )
    }

    fun setFocusMinutes(minutes: Int) {
        val coerced = minutes.coerceIn(MIN_FOCUS_MINUTES, MAX_FOCUS_MINUTES)
        settings.pomodoroFocusMinutes = coerced
        val state = _state.value
        if (state.phase == PomodoroPhase.FOCUS && !state.running) {
            val total = coerced * MS_PER_MINUTE
            _state.value = state.copy(totalMs = total, remainingMs = total)
        }
    }

    fun setBreakMinutes(minutes: Int) {
        val coerced = minutes.coerceIn(MIN_BREAK_MINUTES, MAX_BREAK_MINUTES)
        settings.pomodoroBreakMinutes = coerced
        val state = _state.value
        if (state.phase == PomodoroPhase.BREAK && !state.running) {
            val total = coerced * MS_PER_MINUTE
            _state.value = state.copy(totalMs = total, remainingMs = total)
        }
    }

    private fun completePhase() {
        timerJob?.cancel()
        timerJob = null
        val state = _state.value
        if (state.phase == PomodoroPhase.FOCUS) {
            creditElapsedFocus()
            focusElapsedMs = 0L
            duckVolume()
            val breakMs = breakDurationMs()
            _state.value =
                state.copy(
                    phase = PomodoroPhase.BREAK,
                    running = false,
                    remainingMs = breakMs,
                    totalMs = breakMs,
                )
        } else {
            restoreVolume()
            val focusMs = focusDurationMs()
            _state.value =
                state.copy(
                    phase = PomodoroPhase.FOCUS,
                    running = false,
                    remainingMs = focusMs,
                    totalMs = focusMs,
                )
        }
        // Keep going into the next phase, like a standard Pomodoro timer.
        // running was cleared above so start() does not early-return.
        start()
    }

    private fun creditElapsedFocus() {
        val wholeMinutes = focusElapsedMs / MS_PER_MINUTE
        if (wholeMinutes <= 0L) return
        focusElapsedMs %= MS_PER_MINUTE
        val (todayMs, totalMs) = readTotals()
        val creditedMs = wholeMinutes * MS_PER_MINUTE
        settings.pomodoroFocusTotalMs = totalMs + creditedMs
        settings.pomodoroFocusTodayMs = todayMs + creditedMs
        _state.value =
            _state.value.copy(
                focusMinutesToday = (todayMs + creditedMs) / MS_PER_MINUTE,
                focusMinutesTotal = (totalMs + creditedMs) / MS_PER_MINUTE,
            )
    }

    private fun duckVolume() {
        val player = session ?: return
        volumeBeforeBreak = player.volume.value
        player.setVolume((volumeBeforeBreak ?: 1f) * BREAK_VOLUME_FACTOR)
    }

    private fun restoreVolume() {
        val saved = volumeBeforeBreak ?: return
        volumeBeforeBreak = null
        val player = session ?: return
        // Only restore when the user did not touch the volume during the break.
        if (abs(player.volume.value - saved * BREAK_VOLUME_FACTOR) < 0.01f) {
            player.setVolume(saved)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PomodoroSheet(
    controller: AuvoraPomodoroController,
    onDismiss: () -> Unit,
) {
    val state by controller.state.collectAsState()
    val settings = Settings.shared
    val focusMinutes = settings.pomodoroFocusMinutes
    val breakMinutes = settings.pomodoroBreakMinutes

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(Res.string.pomodoro_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(Res.string.pomodoro_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                stringResource(
                    if (state.phase == PomodoroPhase.FOCUS) Res.string.pomodoro_focus else Res.string.pomodoro_break,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Text(
                formatDuration(state.remainingMs),
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { if (state.running) controller.pause() else controller.start() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        stringResource(if (state.running) Res.string.pomodoro_pause else Res.string.pomodoro_start),
                    )
                }
                OutlinedButton(onClick = controller::reset, modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.pomodoro_reset))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.pomodoro_focus_length), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(Res.string.pomodoro_minutes_value, focusMinutes),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Slider(
                    value = focusMinutes.toFloat(),
                    onValueChange = { controller.setFocusMinutes(it.toInt()) },
                    valueRange = MIN_FOCUS_MINUTES.toFloat()..MAX_FOCUS_MINUTES.toFloat(),
                    steps = (MAX_FOCUS_MINUTES - MIN_FOCUS_MINUTES) / 5 - 1,
                    enabled = !state.running,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.pomodoro_break_length), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(Res.string.pomodoro_minutes_value, breakMinutes),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Slider(
                    value = breakMinutes.toFloat(),
                    onValueChange = { controller.setBreakMinutes(it.toInt()) },
                    valueRange = MIN_BREAK_MINUTES.toFloat()..MAX_BREAK_MINUTES.toFloat(),
                    steps = MAX_BREAK_MINUTES - MIN_BREAK_MINUTES - 1,
                    enabled = !state.running,
                )
            }

            Text(
                stringResource(Res.string.pomodoro_break_volume_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(Res.string.pomodoro_focus_today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(Res.string.pomodoro_minutes_value, state.focusMinutesToday.toInt()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(Res.string.pomodoro_total_focus),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(Res.string.pomodoro_minutes_value, state.focusMinutesTotal.toInt()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
