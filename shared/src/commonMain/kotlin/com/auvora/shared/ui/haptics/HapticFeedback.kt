package com.auvora.shared.ui.haptics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.auvora.shared.settings.Settings

enum class HapticEvent {
    PRESS,
    TOGGLE_ON,
    TOGGLE_OFF,
    CONFIRM,
    REJECT,
    DRAG_START,
    DRAG_SNAP,
    LONG_PRESS,
    SEGMENT_TICK,
    DICE_ROLL,
}

class AuvoraHaptics(
    private val enabled: () -> Boolean,
    private val platformFeedback: (HapticEvent) -> Unit,
) {
    fun perform(event: HapticEvent) {
        if (enabled()) platformFeedback(event)
    }

    fun toggle(checked: Boolean) = perform(if (checked) HapticEvent.TOGGLE_ON else HapticEvent.TOGGLE_OFF)
}

/**
 * Helper haptic ringan untuk aksi yang paling sering disentuh, supaya
 * semua agen memanggil getaran yang sama:
 * - [AuvoraHaptics.like]: suka/batal suka (TOGGLE_ON saat disukai, TOGGLE_OFF saat dibatalkan).
 * - [AuvoraHaptics.playPause]: putar/jeda (TOGGLE_ON saat mulai diputar).
 * - [AuvoraHaptics.press]: ketukan biasa (tombol, tab, kartu).
 * - [AuvoraHaptics.confirm]: aksi yang berhasil (simpan, tambah ke playlist).
 * - [AuvoraHaptics.reject]: aksi yang gagal/ditolak.
 * Semuanya diam bila [Settings.shared.enableHapticFeedback] mati.
 */
fun AuvoraHaptics.like(liked: Boolean) = toggle(liked)

fun AuvoraHaptics.playPause(isPlaying: Boolean) = toggle(!isPlaying)

fun AuvoraHaptics.press() = perform(HapticEvent.PRESS)

fun AuvoraHaptics.confirm() = perform(HapticEvent.CONFIRM)

fun AuvoraHaptics.reject() = perform(HapticEvent.REJECT)

@Composable
fun rememberAuvoraHaptics(): AuvoraHaptics {
    val platformFeedback = rememberPlatformHaptics()
    return remember(platformFeedback) { AuvoraHaptics({ Settings.shared.enableHapticFeedback }, platformFeedback) }
}

@Composable
internal expect fun rememberPlatformHaptics(): (HapticEvent) -> Unit

@Composable
fun AuvoraHapticsProvider(content: @Composable () -> Unit) {
    val haptics = rememberAuvoraHaptics()
    val feedback =
        remember(haptics) {
            object : HapticFeedback {
                override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                    haptics.perform(hapticFeedbackType.toHapticEvent())
                }
            }
        }
    CompositionLocalProvider(LocalHapticFeedback provides feedback, content = content)
}

internal fun HapticFeedbackType.toHapticEvent(): HapticEvent =
    when (this) {
        HapticFeedbackType.LongPress -> HapticEvent.LONG_PRESS

        HapticFeedbackType.ToggleOn -> HapticEvent.TOGGLE_ON

        HapticFeedbackType.ToggleOff -> HapticEvent.TOGGLE_OFF

        HapticFeedbackType.Confirm -> HapticEvent.CONFIRM

        HapticFeedbackType.Reject -> HapticEvent.REJECT

        HapticFeedbackType.GestureThresholdActivate -> HapticEvent.DRAG_SNAP

        HapticFeedbackType.TextHandleMove,
        HapticFeedbackType.SegmentTick,
        HapticFeedbackType.SegmentFrequentTick,
        -> HapticEvent.SEGMENT_TICK

        else -> HapticEvent.PRESS
    }
