package com.auvora.shared.youtube.di

import com.auvora.innertubex.InnerTube
import com.auvora.innertubex.cipher.RemotePlayerConfigStore
import com.auvora.innertubex.cipher.YouTubeCipherService
import com.auvora.innertubex.extraction.InnerTubeExtractor
import com.auvora.innertubex.extraction.StreamExtractor
import com.auvora.innertubex.extraction.TokenProvider
import com.auvora.innertubex.extraction.YtConfigParser
import com.auvora.innertubex.extraction.YtConfigParserImpl
import com.auvora.innertubex.extraction.strategy.ClientFallbackStrategy
import com.auvora.innertubex.extraction.strategy.ClientHealthMonitor
import com.auvora.innertubex.extraction.strategy.ContentAwareFallbackStrategy
import com.auvora.shared.BuildConfig
import com.auvora.shared.api.lyrics.AiModelCatalog
import com.auvora.shared.api.lyrics.LyprioLyricsProvider
import com.auvora.shared.api.lyrics.LyricsClient
import com.auvora.shared.api.lyrics.LyricsFetcher
import com.auvora.shared.api.lyrics.LyricsTranslationClient
import com.auvora.shared.api.lyrics.YouTubeLyricsApi
import com.auvora.shared.api.musicvideo.MusicVideoResolver
import com.auvora.shared.repository.LyricsRepository
import com.auvora.shared.state.GlobalYouTube
import com.auvora.shared.youtube.logging.AuvoraInnerTubeLogger
import com.auvora.shared.youtube.lyrics.InnerTubeLyricsApi
import com.auvora.shared.youtube.playback.AuvoraPlayerConfigRepository
import com.auvora.shared.youtube.playback.DefaultStreamResolver
import com.auvora.shared.youtube.playback.LocalAudioSource
import com.auvora.shared.youtube.playback.PlatformTokenProvider
import com.auvora.shared.youtube.playback.StreamResolver
import com.auvora.shared.youtube.strategy.ClientHealthTracker
import kotlinx.serialization.json.Json
import org.koin.dsl.module

val sharedModule =
    module {
        single {
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }
        }
        single { RemotePlayerConfigStore(get(), AuvoraPlayerConfigRepository, AuvoraInnerTubeLogger) }
        single<YtConfigParser> {
            YtConfigParserImpl(
                get(),
                get(),
                get(),
                AuvoraInnerTubeLogger,
                cipherService = get<YouTubeCipherService>(),
            )
        }

        single { ClientHealthTracker() }
        single<ClientHealthMonitor> { get<ClientHealthTracker>() }
        single<ClientFallbackStrategy> { ContentAwareFallbackStrategy(get()) }

        single { YouTubeCipherService(get(), get(), AuvoraInnerTubeLogger) }

        single<TokenProvider> { PlatformTokenProvider() }

        single<StreamExtractor> {
            InnerTubeExtractor(
                configParser = get(),
                cipherService = get<YouTubeCipherService>(),
                innerTube = get<InnerTube>(),
                fallbackStrategy = get(),
                tokenProvider = get<TokenProvider>(),
                clientHealthMonitor = get(),
                logger = AuvoraInnerTubeLogger,
            )
        }

        single<StreamResolver> {
            DefaultStreamResolver(
                extractor = get(),
                innerTube = get(),
                tokenProvider = getOrNull(),
                clientHealthTracker = get(),
                playerConfigRefresh = { get<YouTubeCipherService>().refreshAfterStreamRejection() },
                musicVideoResolver = get(),
                localAudioSource = getOrNull<LocalAudioSource>(),
            )
        }

        single<MusicVideoResolver> { MusicVideoResolver() }

        single { GlobalYouTube.repository }
        single<YouTubeLyricsApi> { InnerTubeLyricsApi(get()) }
        single {
            LyricsClient(
                httpClient = get(),
                youtubeLyricsApi = get(),
                lyprioLyricsProvider =
                    LyprioLyricsProvider.createOrNull(
                        httpClient = get(),
                        baseUrl = BuildConfig.LYPRIO_BASE_URL,
                        signingKeyBase64 = BuildConfig.LYPRIO_HMAC_KEY,
                        allowInsecureHttp = BuildConfig.DEBUG,
                    ),
            )
        }
        single<LyricsFetcher> { get<LyricsClient>() }
        single { LyricsTranslationClient(get(), get()) }
        single { AiModelCatalog(get()) }
        single {
            LyricsRepository(
                lyricsClient = get(),
                lyricsTranslationClient = get(),
                aiModelCatalog = get(),
                databaseDao = getOrNull(),
                youtubeLyricsApi = get(),
            )
        }
    }
