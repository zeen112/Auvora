package com.auvora.android.playback

import com.auvora.innertubex.extraction.AudioQuality
import com.auvora.shared.settings.Settings

internal fun playbackAudioQuality(): AudioQuality =
    try {
        // Data saver forces the lowest tier; Settings maps it to LOW.
        AudioQuality.valueOf(Settings.shared.effectiveAudioQuality)
    } catch (_: IllegalArgumentException) {
        AudioQuality.AUTO
    }
