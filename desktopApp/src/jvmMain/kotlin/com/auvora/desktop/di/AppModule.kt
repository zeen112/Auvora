/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.auvora.desktop.di

import com.auvora.desktop.state.playback.PlayerState
import com.auvora.desktop.storage.DownloadManager
import com.auvora.desktop.storage.SongCacheManager
import com.auvora.desktop.storage.desktopSongOfflineAvailability
import com.auvora.desktop.youtube.DesktopPageBoundTokenRuntime
import com.metrolist.innertubex.extraction.TokenProvider
import com.auvora.shared.db.MusicDatabase
import com.auvora.shared.db.OfflineSongAvailability
import com.auvora.shared.db.daos.DatabaseDao
import com.auvora.shared.db.getDatabaseBuilder
import com.auvora.shared.youtube.playback.DesktopTokenProvider
import com.auvora.shared.youtube.playback.LocalAudioSource
import org.koin.dsl.module

val composeStateModule =
    module {
        single<MusicDatabase> { getDatabaseBuilder().build() }
        single<LocalAudioSource> {
            LocalAudioSource { id, song ->
                DownloadManager.getLocalPlaybackResource(id, song) ?: SongCacheManager.getCachedPlaybackResource(id, song)
            }
        }
        single<DatabaseDao> { get<MusicDatabase>().dao() }
        single<OfflineSongAvailability> { desktopSongOfflineAvailability(get()) }
        single { DesktopPageBoundTokenRuntime() }
        single<TokenProvider> {
            DesktopTokenProvider(get<DesktopPageBoundTokenRuntime>()) {
                val queue = PlayerState.queue.snapshots.value
                queue.displayedItems
                    .asSequence()
                    .drop(queue.currentIndex + 1)
                    .take(2)
                    .map { it.id }
                    .toList()
            }
        }
    }
