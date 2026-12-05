/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.auvora.shared.model.SongItem
import com.auvora.shared.model.isLive
import com.auvora.shared.settings.Settings
import com.auvora.shared.ui.design.expressive.components.ExpressiveMiniPlayer
import com.auvora.shared.ui.haptics.rememberAuvoraHaptics

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MiniPlayer(
    song: SongItem,
    isPlaying: Boolean,
    isLoading: Boolean,
    positionMs: () -> Long,
    durationMs: Long,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    onLike: (() -> Unit)? = null,
    artistId: String? = null,
    isArtistSubscribed: Boolean = false,
    onSubscribeToggle: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    canSkipNext: Boolean = true,
    canSkipPrevious: Boolean = true,
    error: String? = null,
    isActive: Boolean = true,
    playbackEnabled: Boolean = true,
    /**
     * Varian mengecil untuk dipakai saat nav bawah menciut: cover lebih
     * kecil dan hanya tombol play/pause lingkaran putih + next. Tinggi
     * tetap 64dp seperti varian penuh — tidak menciut. Aksi
     * suka/langganan disembunyikan.
     */
    compact: Boolean = false,
) {
    val haptics = rememberAuvoraHaptics()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val active = isActive && lifecycleState == Lifecycle.State.RESUMED
    // Mini player hanya punya satu mode: kapsul (Expressive). Tidak ada
    // lagi varian Modern/Vintage.
    val pixelSensitivity = (173f - Settings.shared.swipeSensitivity.coerceIn(0f, 100f)) / 100f
    ExpressiveMiniPlayer(
        song = song,
        isPlaying = isPlaying,
        isLoading = isLoading,
        active = active,
        onTogglePlay = {
            haptics.toggle(!isPlaying)
            onTogglePlay()
        },
        onSkipNext = onSkipNext,
        onSkipPrevious = onSkipPrevious,
        onExpand = onExpand,
        canSkipNext = canSkipNext,
        canSkipPrevious = canSkipPrevious,
        playbackEnabled = playbackEnabled,
        swipeThresholdPx = with(LocalDensity.current) { 80.dp.toPx() } * pixelSensitivity,
        isVisible = true,
        modifier = modifier.padding(horizontal = 12.dp),
        progress = { if (durationMs > 0L) (positionMs().toFloat() / durationMs).coerceIn(0f, 1f) else 0f },
        progressAvailable = !song.isLive && durationMs > 0L,
        isLiked = isLiked,
        isArtistSubscribed = isArtistSubscribed,
        onLike = onLike,
        onSubscribeToggle = onSubscribeToggle.takeIf { !artistId.isNullOrBlank() },
        onAddToPlaylist = onAddToPlaylist,
        compact = compact,
    )
}
