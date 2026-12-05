package com.auvora.android.di

import android.app.Application
import com.auvora.android.R
import com.auvora.android.data.PlayHistoryRepository
import com.auvora.android.playback.AndroidPlayerPlatformServices
import com.auvora.android.playback.PlayerConnection
import com.auvora.android.viewmodels.AboutArtistViewModel
import com.auvora.android.viewmodels.AlbumViewModel
import com.auvora.android.viewmodels.ArtistViewModel
import com.auvora.android.viewmodels.BrowseViewModel
import com.auvora.android.viewmodels.HistoryViewModel
import com.auvora.android.viewmodels.HomeViewModel
import com.auvora.android.viewmodels.LibraryViewModel
import com.auvora.android.viewmodels.PlaybackViewModel
import com.auvora.android.viewmodels.PlaylistViewModel
import com.auvora.android.viewmodels.SearchViewModel
import com.auvora.android.viewmodels.StatsViewModel
import com.auvora.shared.api.artwork.AnimatedArtworkService
import com.auvora.shared.api.artwork.DirectCanvasProvider
import com.auvora.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelsModule =
    module {
        singleOf(::PlayHistoryRepository)

        viewModel { StatsViewModel(get<PlayHistoryRepository>()) }

        viewModel { params ->
            AlbumViewModel(
                params.getOrNull(),
                get(),
                get(),
                get<CoroutineScope>(),
            )
        }

        singleOf(::AnimatedArtworkService)

        viewModel { params ->
            BrowseViewModel(params[0], params[1], params[2], params[3])
        }

        viewModel { params ->
            ArtistViewModel(params.getOrNull(), get(), get(), get<CoroutineScope>())
        }

        viewModel { (id: String, name: String) -> AboutArtistViewModel(id, name) }

        viewModel {
            PlaybackViewModel(
                androidContext().applicationContext as Application,
                get(),
                get(),
            )
        }

        viewModel { HistoryViewModel(get<PlayHistoryRepository>(), get<CoroutineScope>()) }
        viewModelOf(::LibraryViewModel)
        viewModel {
            HomeViewModel(
                database = get(),
                likedSongsName = androidContext().getString(R.string.liked_songs),
            )
        }
        viewModelOf(::SearchViewModel)
        single { DirectCanvasProvider(get()) }

        viewModel { params ->
            PlaylistViewModel(
                params.getOrNull(),
                get(),
                get<CoroutineScope>(),
                thumbnailHint = params[1],
            )
        }

        single {
            PlayerViewModel(
                playerConnection = get<PlayerConnection>(),
                imageLoader = get(),
                platformContext = androidContext().applicationContext,
                platform = AndroidPlayerPlatformServices(androidContext().applicationContext, get(), get()),
                lyricsRepository = get(),
                animatedArtworkService = get(),
                musicVideoResolver = get(),
                viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            )
        }
    }
