package com.auvora.android.playback

import com.auvora.shared.model.SongItem
import com.auvora.shared.playback.PlaybackErrorContext
import com.auvora.shared.youtube.playback.PlaybackResource

internal object PlaybackErrorReporter {
    fun setActivePlayback(
        song: SongItem,
        resource: PlaybackResource?,
    ) = Unit

    fun clearActivePlayback() = Unit

    fun report(
        error: Throwable,
        context: PlaybackErrorContext,
    ) = Unit
}
