/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auvora.shared.constants.QueuePeekHeight
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.cast
import com.auvora.shared.generated.resources.collapse
import com.auvora.shared.generated.resources.hours
import com.auvora.shared.generated.resources.hours_and_minutes
import com.auvora.shared.generated.resources.less_than_one_minute
import com.auvora.shared.generated.resources.lyrics
import com.auvora.shared.generated.resources.minutes
import com.auvora.shared.generated.resources.more_options
import com.auvora.shared.generated.resources.mute
import com.auvora.shared.generated.resources.queue
import com.auvora.shared.generated.resources.share
import com.auvora.shared.generated.resources.sleep_timer
import com.auvora.shared.generated.resources.sleep_timer_end_current_song_description
import com.auvora.shared.generated.resources.sleep_timer_remaining
import com.auvora.shared.generated.resources.unmute
import com.auvora.shared.generated.resources.volume
import com.auvora.shared.model.RepeatMode
import com.auvora.shared.playback.LocalPlayerSession
import com.auvora.shared.playback.SleepTimerState
import com.auvora.shared.ui.LocalIsTv
import com.auvora.shared.ui.components.PlayerConnectedButtonGroup
import com.auvora.shared.ui.components.focusOutline
import com.auvora.shared.ui.components.formatSleepTimerRemaining
import com.auvora.shared.ui.components.playerControlBlend
import com.auvora.shared.ui.components.playerInactiveControlContainerColor
import com.auvora.shared.ui.haptics.HapticEvent
import com.auvora.shared.ui.haptics.rememberAuvoraHaptics
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.navigation.navigationPopupSource
import com.auvora.shared.ui.theme.AuvoraGlassVariant
import com.auvora.shared.ui.theme.AuvoraShapes
import com.auvora.shared.ui.theme.GlassPanel
import com.auvora.shared.utils.Logger
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun Modifier.focusedPlayerBorder(
    shape: Shape,
    color: Color = MaterialTheme.colorScheme.primary,
    borderWidth: Dp = 3.dp,
): Modifier = focusOutline(shape, color, borderWidth)

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun PlayerBottomControls(
    sleepTimerState: SleepTimerState,
    onShowSleepTimer: () -> Unit,
    isShuffleOn: Boolean,
    onToggleShuffle: (() -> Unit)?,
    repeatMode: Int,
    onToggleRepeat: () -> Unit,
    navigationBarBottomPadding: Dp,
    onOpenQueue: () -> Unit,
    onShowPlayerMenu: () -> Unit,
    isLyricsVisible: Boolean,
    onIsLyricsVisibleChange: (Boolean) -> Unit,
    isVideoAvailable: Boolean = false,
    onFullscreenClick: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    onDeviceConnectClick: (() -> Unit)? = null,
    isDeviceConnectActive: Boolean = false,
    onCastClick: (() -> Unit)? = null,
    isCasting: Boolean = false,
    onVideoClick: (() -> Unit)? = null,
    isVideoActive: Boolean = false,
    isVideoEnabled: Boolean = true,
    onCollapse: (() -> Unit)? = null,
    showSleepTimerButton: Boolean = true,
    // Drops the space kept for a drag handle that only TV draws.
    compactHandleSpace: Boolean = false,
    modifier: Modifier = Modifier,
    isListenTogetherGuest: Boolean = false,
    controlHeight: Dp = QueuePeekHeight,
    touchTarget: Dp = 40.dp,
    showQueueHandle: Boolean = true,
    // Spek pemutar penuh: baris bawah berisi empat ikon outline — Lirik,
    // Antrean, Bagikan, Timer tidur — dan tombol menu pindah ke baris judul.
    // Bila null, baris bawah lama (grup aksi + menu) dipertahankan.
    onShareClick: (() -> Unit)? = null,
) {
    val hapticManager = rememberAuvoraHaptics()
    val playerConnection = LocalPlayerSession.current
    val volume by playerConnection?.volume?.collectAsState() ?: remember { mutableFloatStateOf(1f) }
    var lastAudibleVolume by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(volume) {
        if (volume > 0.01f) lastAudibleVolume = volume
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
                .clickable(
                    enabled = showQueueHandle,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        hapticManager.perform(HapticEvent.PRESS)
                        onOpenQueue()
                    },
                ).padding(bottom = navigationBarBottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showQueueHandle) {
            Spacer(modifier = Modifier.height(8.dp))
            if (LocalIsTv.current) {
                Box(
                    modifier =
                        Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                )
                Spacer(modifier = Modifier.height(12.dp))
            } else {
                Spacer(modifier = Modifier.height(if (compactHandleSpace) 8.dp else 16.dp))
            }
        }
        // Panel kontrol kaca: seluruh baris bawah player duduk di satu panel
        // FROSTED yang tenang — collapse, grup aksi, dan menu — supaya
        // kontrol terasa seperti satu lempeng kaca, bukan tombol lepas.
        GlassPanel(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
            shape = AuvoraShapes.card,
            variant = AuvoraGlassVariant.FROSTED,
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (onCollapse != null) Arrangement.spacedBy(8.dp) else Arrangement.SpaceBetween,
            ) {
                if (onCollapse != null) {
                    FilledTonalIconButton(
                        onClick = {
                            hapticManager.perform(HapticEvent.PRESS)
                            onCollapse()
                        },
                        shapes = IconButtonDefaults.shapes(shape = CircleShape),
                        modifier =
                            Modifier
                                .size(touchTarget)
                                .focusedPlayerBorder(CircleShape)
                                .playerControlBlend(),
                        colors =
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = playerInactiveControlContainerColor(),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                    ) {
                        Icon(
                            AuvoraIcons.Outlined.KeyboardArrowDown,
                            contentDescription = stringResource(Res.string.collapse),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                // With a leading collapse button the group sits centered between the two side buttons.
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = if (onCollapse != null) Alignment.Center else Alignment.CenterStart,
                ) {
                    if (onShareClick != null) {
                        // Spek pemutar penuh: Lirik, Antrean, Bagikan, Timer
                        // tidur — empat ikon outline; menu pindah ke baris
                        // judul. Timer selalu tampil di sini (menu juga
                        // membukanya, tapi ikon ini bagian dari empat ikon).
                        SpecPlayerBottomRow(
                            isLyricsVisible = isLyricsVisible,
                            onLyricsClick = {
                                Logger.d("Haptics", "Trigger PlayerScreen lyrics button click")
                                hapticManager.toggle(!isLyricsVisible)
                                onIsLyricsVisibleChange(!isLyricsVisible)
                            },
                            onQueueClick = onOpenQueue,
                            onShareClick = onShareClick,
                            isSleepTimerActive = sleepTimerState.isActive,
                            sleepTimerDisplay =
                                sleepTimerState.remainingMs
                                    ?.takeIf { sleepTimerState.isActive }
                                    ?.let(::formatSleepTimerRemaining),
                            sleepTimerContentDescription = sleepTimerContentDescription(sleepTimerState),
                            onSleepTimerClick =
                                if (!isListenTogetherGuest) {
                                    {
                                        hapticManager.perform(HapticEvent.PRESS)
                                        onShowSleepTimer()
                                    }
                                } else {
                                    null
                                },
                            touchTarget = touchTarget,
                        )
                    } else {
                        PlayerConnectedButtonGroup(
                            onQueueClick = onOpenQueue,
                            onLyricsClick = {
                                Logger.d("Haptics", "Trigger PlayerScreen lyrics button click")
                                hapticManager.toggle(!isLyricsVisible)
                                onIsLyricsVisibleChange(!isLyricsVisible)
                            },
                            isLyricsActive = isLyricsVisible,
                            isQueueActive = false,
                            compact = false,
                            volume = volume,
                            onVolumeChange = { newVolume -> playerConnection?.setVolume(newVolume) },
                            onShuffleClick =
                                onToggleShuffle?.takeUnless { isListenTogetherGuest }?.let { toggleShuffle ->
                                    {
                                        Logger.d("Haptics", "Trigger PlayerScreen shuffle button click")
                                        hapticManager.toggle(!isShuffleOn)
                                        toggleShuffle()
                                    }
                                },
                            isShuffled = isShuffleOn,
                            onRepeatClick =
                                if (!isListenTogetherGuest) {
                                    {
                                        Logger.d("Haptics", "Trigger PlayerScreen repeat button click")
                                        hapticManager.perform(HapticEvent.PRESS)
                                        onToggleRepeat()
                                    }
                                } else {
                                    null
                                },
                            repeatMode =
                                when (repeatMode) {
                                    1 -> RepeatMode.ONE
                                    2 -> RepeatMode.ALL
                                    else -> RepeatMode.OFF
                                },
                            onSleepTimerClick =
                                if (showSleepTimerButton && !isListenTogetherGuest) {
                                    {
                                        hapticManager.perform(HapticEvent.PRESS)
                                        onShowSleepTimer()
                                    }
                                } else {
                                    null
                                },
                            isSleepTimerActive = sleepTimerState.isActive,
                            sleepTimerDisplay =
                                sleepTimerState.remainingMs
                                    ?.takeIf { sleepTimerState.isActive }
                                    ?.let(::formatSleepTimerRemaining),
                            sleepTimerContentDescription = sleepTimerContentDescription(sleepTimerState),
                            onDeviceConnectClick = onDeviceConnectClick,
                            isDeviceConnectActive = isDeviceConnectActive,
                            onCastClick = onCastClick,
                            isCasting = isCasting,
                            onVideoClick = onVideoClick,
                            isVideoActive = isVideoActive,
                            isVideoEnabled = isVideoEnabled,
                            touchTarget = touchTarget,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isListenTogetherGuest && onShareClick == null) {
                        IconButton(
                            onClick = {
                                hapticManager.perform(HapticEvent.PRESS)
                                if (volume > 0.01f) {
                                    playerConnection?.setVolume(0f)
                                } else {
                                    playerConnection?.setVolume(lastAudibleVolume.coerceAtLeast(0.25f))
                                }
                            },
                            modifier = Modifier.size(touchTarget),
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                imageVector =
                                    if (volume > 0.01f) {
                                        AuvoraIcons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        AuvoraIcons.AutoMirrored.Filled.VolumeOff
                                    },
                                contentDescription = stringResource(if (volume > 0.01f) Res.string.mute else Res.string.unmute),
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (onShareClick == null) {
                        FilledTonalIconButton(
                            onClick = {
                                hapticManager.perform(HapticEvent.PRESS)
                                onShowPlayerMenu()
                            },
                            shapes = IconButtonDefaults.shapes(shape = CircleShape),
                            modifier =
                                Modifier
                                    .size(touchTarget)
                                    .focusedPlayerBorder(CircleShape)
                                    .navigationPopupSource()
                                    .playerControlBlend(),
                            colors =
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = playerInactiveControlContainerColor(),
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                        ) {
                            Icon(
                                AuvoraIcons.Default.MoreVert,
                                contentDescription = stringResource(Res.string.more_options),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Baris bawah pemutar penuh spek Auvora: empat ikon outline — Lirik,
 * Antrean, Bagikan, Timer tidur — tersebar merata. Ikon aktif (lirik
 * terbuka, timer berjalan) memakai aksen supaya statusnya terbaca.
 */
@Composable
private fun SpecPlayerBottomRow(
    isLyricsVisible: Boolean,
    onLyricsClick: () -> Unit,
    onQueueClick: () -> Unit,
    onShareClick: () -> Unit,
    isSleepTimerActive: Boolean,
    sleepTimerDisplay: String?,
    sleepTimerContentDescription: String?,
    onSleepTimerClick: (() -> Unit)?,
    touchTarget: Dp,
) {
    val hapticManager = rememberAuvoraHaptics()
    val activeTint = MaterialTheme.colorScheme.primary
    val idleTint = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                hapticManager.toggle(!isLyricsVisible)
                onLyricsClick()
            },
            modifier = Modifier.size(touchTarget + 8.dp),
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(
                AuvoraIcons.Default.Lyrics,
                contentDescription = stringResource(Res.string.lyrics),
                tint = if (isLyricsVisible) activeTint else idleTint,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(
            onClick = {
                hapticManager.perform(HapticEvent.PRESS)
                onQueueClick()
            },
            modifier = Modifier.size(touchTarget + 8.dp),
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(
                AuvoraIcons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = stringResource(Res.string.queue),
                tint = idleTint,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(
            onClick = {
                hapticManager.perform(HapticEvent.PRESS)
                onShareClick()
            },
            modifier = Modifier.size(touchTarget + 8.dp),
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(
                AuvoraIcons.Outlined.Share,
                contentDescription = stringResource(Res.string.share),
                tint = idleTint,
                modifier = Modifier.size(24.dp),
            )
        }
        if (onSleepTimerClick != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .clickable {
                            hapticManager.perform(HapticEvent.PRESS)
                            onSleepTimerClick()
                        }.padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Icon(
                    AuvoraIcons.Default.Bedtime,
                    contentDescription = sleepTimerContentDescription ?: stringResource(Res.string.sleep_timer),
                    tint = if (isSleepTimerActive) activeTint else idleTint,
                    modifier = Modifier.size(24.dp),
                )
                sleepTimerDisplay?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        color = activeTint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Baris volume pemutar penuh: speaker kecil (bisukan), slider volume,
 * speaker besar, dan pengalih perangkat keluaran (dialog cast/perangkat
 * yang sudah ada). Volume dikoleksi di sini saja supaya perubahan volume
 * tidak me-recompose seluruh layar player.
 */
@Composable
internal fun PlayerVolumeRow(
    onOpenCast: (() -> Unit)?,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val playerConnection = LocalPlayerSession.current
    val volume by playerConnection?.volume?.collectAsState() ?: remember { mutableFloatStateOf(1f) }
    var lastAudibleVolume by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(volume) {
        if (volume > 0.01f) lastAudibleVolume = volume
    }
    val hapticManager = rememberAuvoraHaptics()
    val toggleMute: () -> Unit = {
        hapticManager.perform(HapticEvent.PRESS)
        if (volume > 0.01f) {
            playerConnection?.setVolume(0f)
        } else {
            playerConnection?.setVolume(lastAudibleVolume.coerceAtLeast(0.25f))
        }
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = toggleMute,
            modifier = Modifier.size(40.dp),
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(
                imageVector =
                    if (volume > 0.01f) {
                        AuvoraIcons.AutoMirrored.Outlined.VolumeDown
                    } else {
                        AuvoraIcons.AutoMirrored.Outlined.VolumeOff
                    },
                contentDescription = stringResource(if (volume > 0.01f) Res.string.mute else Res.string.unmute),
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
        }
        Slider(
            value = volume,
            onValueChange = { playerConnection?.setVolume(it) },
            modifier = Modifier.weight(1f),
            colors =
                SliderDefaults.colors(
                    thumbColor = contentColor,
                    activeTrackColor = contentColor,
                    inactiveTrackColor = contentColor.copy(alpha = 0.3f),
                ),
        )
        Icon(
            imageVector = AuvoraIcons.AutoMirrored.Filled.VolumeUp,
            contentDescription = stringResource(Res.string.volume),
            tint = contentColor,
            modifier = Modifier.size(26.dp),
        )
        if (onOpenCast != null) {
            IconButton(
                onClick = {
                    hapticManager.perform(HapticEvent.PRESS)
                    onOpenCast()
                },
                modifier = Modifier.size(40.dp),
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    AuvoraIcons.Outlined.Cast,
                    contentDescription = stringResource(Res.string.cast),
                    tint = contentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

internal fun shouldShowVideoButton(
    isListenTogetherGuest: Boolean,
    hideVideoSongs: Boolean,
    videoPlaybackEnabled: Boolean,
    songId: String?,
    musicVideoType: String?,
    isLocalSong: Boolean,
    isUploadedSong: Boolean,
): Boolean {
    if (isListenTogetherGuest) return false
    if (hideVideoSongs || !videoPlaybackEnabled) return false
    if (songId == null) return false
    if (isLocalSong || isUploadedSong || songId.startsWith("local_")) return false
    return true
}

@Composable
internal fun sleepTimerContentDescription(state: SleepTimerState): String {
    if (state.isActive && state.stopAfterCurrentSong) return stringResource(Res.string.sleep_timer_end_current_song_description)
    val remainingMs = state.remainingMs?.takeIf { state.isActive } ?: return stringResource(Res.string.sleep_timer)
    val totalMinutes = (remainingMs / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    val duration =
        when {
            hours > 0L && minutes > 0L -> {
                stringResource(
                    Res.string.hours_and_minutes,
                    pluralStringResource(Res.plurals.hours, hours.toInt(), hours),
                    pluralStringResource(Res.plurals.minutes, minutes.toInt(), minutes),
                )
            }

            hours > 0L -> {
                pluralStringResource(Res.plurals.hours, hours.toInt(), hours)
            }

            totalMinutes > 0L -> {
                pluralStringResource(Res.plurals.minutes, totalMinutes.toInt(), totalMinutes)
            }

            else -> {
                stringResource(Res.string.less_than_one_minute)
            }
        }
    return stringResource(Res.string.sleep_timer_remaining, duration)
}

// Collects the sleep timer state in the smallest scope that displays it.
// The timer ticks every 500ms while active; collecting it at a screen's top
// level would recompose the whole screen twice a second for a countdown label.
@Composable
internal fun SleepTimerStateContent(
    stateFlow: StateFlow<SleepTimerState>?,
    content: @Composable (SleepTimerState) -> Unit,
) {
    val state by stateFlow?.collectWhilePlayerActive()
        ?: remember { mutableStateOf(SleepTimerState()) }
    content(state)
}
