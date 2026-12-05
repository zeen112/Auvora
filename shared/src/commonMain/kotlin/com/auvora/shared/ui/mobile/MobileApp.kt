@file:Suppress("FunctionName")

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.mobile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LifecycleStartEffect
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import com.auvora.innertubex.utils.YouTubeUrlParser
import com.auvora.shared.api.artwork.AnimatedArtworkService
import com.auvora.shared.auth.YouTubeSessionState
import com.auvora.shared.db.AuvoraStreakState
import com.auvora.shared.db.MusicDatabase
import com.auvora.shared.db.auvoraStreak
import com.auvora.shared.db.historyChanges
import com.auvora.shared.db.isHistoryPlaylistId
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.action_login
import com.auvora.shared.generated.resources.action_not_now
import com.auvora.shared.generated.resources.added_songs_to_playlist
import com.auvora.shared.generated.resources.app_font_import_custom
import com.auvora.shared.generated.resources.app_font_picker_desc
import com.auvora.shared.generated.resources.app_font_reset
import com.auvora.shared.generated.resources.app_font_reset_description
import com.auvora.shared.generated.resources.app_language_system
import com.auvora.shared.generated.resources.app_name
import com.auvora.shared.generated.resources.back
import com.auvora.shared.generated.resources.calculating
import com.auvora.shared.generated.resources.cancel
import com.auvora.shared.generated.resources.clear
import com.auvora.shared.generated.resources.continue_playback_message
import com.auvora.shared.generated.resources.continue_playback_title
import com.auvora.shared.generated.resources.device_language
import com.auvora.shared.generated.resources.devtools_title
import com.auvora.shared.generated.resources.downloaded
import com.auvora.shared.generated.resources.error
import com.auvora.shared.generated.resources.error_occurred
import com.auvora.shared.generated.resources.error_unknown
import com.auvora.shared.generated.resources.export_logs
import com.auvora.shared.generated.resources.filter_library
import com.auvora.shared.generated.resources.home
import com.auvora.shared.generated.resources.home_load_failed
import com.auvora.shared.generated.resources.lastfm_session_expired_description
import com.auvora.shared.generated.resources.lastfm_session_expired_title
import com.auvora.shared.generated.resources.library_tab
import com.auvora.shared.generated.resources.liked_songs
import com.auvora.shared.generated.resources.listen_together
import com.auvora.shared.generated.resources.loading
import com.auvora.shared.generated.resources.logo
import com.auvora.shared.generated.resources.mysterious_fourth_tab
import com.auvora.shared.generated.resources.mysterious_fourth_tab_description
import com.auvora.shared.generated.resources.offline_mode
import com.auvora.shared.generated.resources.play
import com.auvora.shared.generated.resources.playback_error_no_playable_stream
import com.auvora.shared.generated.resources.playback_error_unable_to_play_link
import com.auvora.shared.generated.resources.playlist_cover_updated
import com.auvora.shared.generated.resources.queue
import com.auvora.shared.generated.resources.queued_downloads
import com.auvora.shared.generated.resources.removed_downloads
import com.auvora.shared.generated.resources.retry
import com.auvora.shared.generated.resources.search
import com.auvora.shared.generated.resources.search_history_removal_failed
import com.auvora.shared.generated.resources.settings_diagnostic_logging_description
import com.auvora.shared.generated.resources.settings_storage_summary
import com.auvora.shared.generated.resources.share
import com.auvora.shared.generated.resources.shuffle
import com.auvora.shared.generated.resources.subscribed_to_artist
import com.auvora.shared.generated.resources.you_tab
import com.auvora.shared.generated.resources.youtube_session_expired_message
import com.auvora.shared.generated.resources.youtube_session_expired_title
import com.auvora.shared.listentogether.ListenTogetherManager
import com.auvora.shared.listentogether.ListenTogetherRoomRole
import com.auvora.shared.model.AlbumItem
import com.auvora.shared.model.EpisodeItem
import com.auvora.shared.model.PlaylistItem
import com.auvora.shared.model.SongItem
import com.auvora.shared.model.YTItem
import com.auvora.shared.model.isAvailableOffline
import com.auvora.shared.model.toSongItem
import com.auvora.shared.playback.LocalPlayerSession
import com.auvora.shared.playlist.PlaylistPartiallyUpdatedException
import com.auvora.shared.playlist.deleteStoredPlaylist
import com.auvora.shared.playlist.renameStoredPlaylist
import com.auvora.shared.playlist.updateStoredPlaylist
import com.auvora.shared.playlistimport.PlaylistImportProgressCard
import com.auvora.shared.repository.LyricsRepository
import com.auvora.shared.scrobble.ScrobbleSessions
import com.auvora.shared.settings.ResumeOnOpenMode
import com.auvora.shared.settings.Settings
import com.auvora.shared.settings.defaultOpenTabRoot
import com.auvora.shared.settings.displayName
import com.auvora.shared.spotify.SpotifyLibraryRepository
import com.auvora.shared.state.GlobalYouTube
import com.auvora.shared.state.GlobalYouTubeRepository
import com.auvora.shared.state.SongLikeState
import com.auvora.shared.state.UploadNotificationState
import com.auvora.shared.state.rememberArtistSubscription
import com.auvora.shared.state.toggleArtistSubscription
import com.auvora.shared.storage.isAvailableCachedAudio
import com.auvora.shared.storage.isAvailableDownload
import com.auvora.shared.ui.TokenLoginScreen
import com.auvora.shared.ui.YouTubeSyncSnackbar
import com.auvora.shared.ui.components.AlertDialog
import com.auvora.shared.ui.components.BottomSheet
import com.auvora.shared.ui.components.COLLAPSED_ANCHOR
import com.auvora.shared.ui.components.ChipShelf
import com.auvora.shared.ui.components.DynamicNotificationPill
import com.auvora.shared.ui.components.EXPANDED_ANCHOR
import com.auvora.shared.ui.components.HomeLoadingPlaceholder
import com.auvora.shared.ui.components.MiniPlayer
import com.auvora.shared.ui.components.PopupContent
import com.auvora.shared.ui.components.PopupVisibility
import com.auvora.shared.ui.components.RefreshIndicator
import com.auvora.shared.ui.components.SongSwipeActions
import com.auvora.shared.ui.components.SwipeBackLayout
import com.auvora.shared.ui.components.UnavailableSongSnackbar
import com.auvora.shared.ui.components.isLikedAsState
import com.auvora.shared.ui.components.lyrics.LyricsTranslationSnackbar
import com.auvora.shared.ui.components.rememberBottomSheetState
import com.auvora.shared.ui.design.expressive.components.ExpressiveMiniPlayerHeight
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.journal.SongJournalEditorSheet
import com.auvora.shared.ui.journal.SongJournalScreen
import com.auvora.shared.ui.listentogether.ListenTogetherGlobalEvents
import com.auvora.shared.ui.localizedYouTubeRequestError
import com.auvora.shared.ui.menu.ContentUndoHintsSnackbar
import com.auvora.shared.ui.menu.HiddenHomeItemsSnackbar
import com.auvora.shared.ui.menu.settingsPage
import com.auvora.shared.ui.navigation.AdaptiveFormFactor
import com.auvora.shared.ui.navigation.AdaptiveNavigationItem
import com.auvora.shared.ui.navigation.AdaptiveNavigationScaffold
import com.auvora.shared.ui.navigation.LocalContentObscured
import com.auvora.shared.ui.navigation.LocalNavigationContainerState
import com.auvora.shared.ui.navigation.NavSharedTransitionLayout
import com.auvora.shared.ui.navigation.NavigationBackHandler
import com.auvora.shared.ui.navigation.NavigationContainerState
import com.auvora.shared.ui.navigation.NavigationContentProvider
import com.auvora.shared.ui.navigation.NavigationDestination
import com.auvora.shared.ui.navigation.currentAdaptiveLayout
import com.auvora.shared.ui.navigation.isNavigationBar
import com.auvora.shared.ui.navigation.rememberNavigationMotion
import com.auvora.shared.ui.playback.LocalPlaybackController
import com.auvora.shared.ui.playback.PlaybackController
import com.auvora.shared.ui.playback.PlaybackControllerPlayerSession
import com.auvora.shared.ui.playback.PlaybackUiState
import com.auvora.shared.ui.player.LocalPlayerPlatform
import com.auvora.shared.ui.player.PlayerScreen
import com.auvora.shared.ui.player.collectWhilePlayerActive
import com.auvora.shared.ui.screens.AboutScreen
import com.auvora.shared.ui.screens.AuvoraHomeGreeting
import com.auvora.shared.ui.screens.AuvoraHomeMix
import com.auvora.shared.ui.screens.AuvoraHomeStreak
import com.auvora.shared.ui.screens.HomeContent
import com.auvora.shared.ui.screens.KamuScreen
import com.auvora.shared.ui.screens.ListenTogetherSessionInfo
import com.auvora.shared.ui.screens.SearchScreen
import com.auvora.shared.ui.screens.SpotifyCollectionScreen
import com.auvora.shared.ui.screens.SpotifyPlaylistDetailScreen
import com.auvora.shared.ui.screens.homeContentText
import com.auvora.shared.ui.screens.pageKey
import com.auvora.shared.ui.screens.searchScreenText
import com.auvora.shared.ui.screens.toHomeSection
import com.auvora.shared.ui.settings.DevtoolsEnabledSwitch
import com.auvora.shared.ui.settings.IntegrationPlaybackState
import com.auvora.shared.ui.settings.IosPlayerVisibilityEffect
import com.auvora.shared.ui.settings.LocalSettingsPageBottomPadding
import com.auvora.shared.ui.settings.PlaybackEventLogSection
import com.auvora.shared.ui.settings.PlayerLyricsSettingsPreview
import com.auvora.shared.ui.settings.SettingsChangeEffect
import com.auvora.shared.ui.settings.SettingsChoice
import com.auvora.shared.ui.settings.SettingsHostChoice
import com.auvora.shared.ui.settings.SettingsPageId
import com.auvora.shared.ui.settings.SettingsPlatform
import com.auvora.shared.ui.settings.SharedIntegrationsHost
import com.auvora.shared.ui.settings.SharedIntegrationsScreen
import com.auvora.shared.ui.settings.SharedSettingsHost
import com.auvora.shared.ui.settings.SharedSettingsScreen
import com.auvora.shared.ui.settings.applyIosAppLanguage
import com.auvora.shared.ui.settings.rememberIosAppIconActions
import com.auvora.shared.ui.settings.rememberIosFontActions
import com.auvora.shared.ui.settings.rememberIosLogExportAction
import com.auvora.shared.ui.theme.AuvoraDimensions
import com.auvora.shared.ui.theme.AuvoraTheme
import com.auvora.shared.ui.theme.MdSpacing
import com.auvora.shared.ui.theme.isLiquidGlass
import com.auvora.shared.ui.theme.liquidGlassBorder
import com.auvora.shared.ui.theme.rememberArtworkSeedColor
import com.auvora.shared.ui.theme.rememberLiquidGlassColors
import com.auvora.shared.ui.theme.resolveThemeSeedColor
import com.auvora.shared.ui.timecapsule.TimeCapsuleScreen
import com.auvora.shared.ui.utils.rememberFileSizeFormatter
import com.auvora.shared.ui.utils.setText
import com.auvora.shared.ui.wrapped.WrappedHomeCard
import com.auvora.shared.ui.wrapped.WrappedScreen
import com.auvora.shared.utils.BlockScreenshots
import com.auvora.shared.utils.openUrl
import com.auvora.shared.utils.parseYouTubeUrl
import com.auvora.shared.utils.tryOpenUrl
import com.auvora.shared.viewmodels.HomeViewModel
import com.auvora.shared.viewmodels.LibraryViewModel
import com.auvora.shared.viewmodels.PlayerPlatformServices
import com.auvora.shared.viewmodels.PlayerViewModel
import com.auvora.shared.viewmodels.SearchViewModel
import com.auvora.shared.youtube.playback.PlaybackEventLog
import com.auvora.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

// Diameter lingkaran kaca tombol shuffle Beranda, sama seperti lingkaran
// kaca di referensi Auvalys.
private val HomeFloatingActionSize = 56.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalComposeUiApi::class)
@Composable
fun MobileApp(
    database: MusicDatabase,
    playbackController: PlaybackController,
    listenTogetherManager: ListenTogetherManager,
    playerServices: PlayerPlatformServices,
    lyricsShareAction: @Composable (PlayerViewModel) -> ((String) -> Unit)?,
    onExportStatistics: suspend (ImageBitmap) -> Boolean,
    onPickPlaylistCover: suspend () -> ByteArray?,
    onSavePlaylistCover: suspend (PlaylistItem, ByteArray?, Boolean) -> Result<Unit>,
    touchExplorationEnabled: Boolean,
    resolveAndPlayVideo: suspend (String) -> Boolean,
    systemCountry: String,
    systemLanguage: String,
    contentLanguageChoices: List<SettingsChoice>,
    contentCountryChoices: List<SettingsChoice>,
    appLanguageChoices: List<SettingsChoice>,
    storageTotalBytes: Long?,
    storageFreeBytes: Long?,
    onRemoveDownloads: suspend (List<String>) -> Int,
    onDownloadSongs: suspend (List<SongItem>) -> Int,
    onDownloadPlaylist: suspend (String) -> Int,
    onRemovePlaylistDownloads: suspend (String, List<String>) -> Int,
    iosSettingsPageContent: @Composable (SettingsPageId, onDownloads: () -> Unit) -> Unit,
    formatHistoryMonth: (Long) -> String,
    oauthCallbackUrls: Flow<String> = emptyFlow(),
    initialSettingsPage: SettingsPageId? = null,
    loginContent: @Composable (
        isSwitchingChannel: Boolean,
        onBack: () -> Unit,
        onComplete: () -> Unit,
        onTokenLogin: () -> Unit,
    ) -> Unit,
    // Null on platforms without a recognition screen; the microphone entry
    // points stay hidden then.
    onNavigateToRecognition: (() -> Unit)? = null,
    onExportRecapVideo: (suspend (List<ImageBitmap>) -> Boolean)? = null,
) {
    var detailsSong by remember { mutableStateOf<SongItem?>(null) }
    val formatFileSize = rememberFileSizeFormatter()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    // The expanded player sheet covers the scaffold, so its own host takes over snackbars while it is open.
    var playerSheetCoversSnackbars by remember { mutableStateOf(false) }
    HiddenHomeItemsSnackbar(snackbarHostState)
    UnavailableSongSnackbar(snackbarHostState)
    ListenTogetherGlobalEvents(listenTogetherManager) { snackbarHostState.showSnackbar(it) }
    val onSwipeFeedback: (String) -> Unit = { message ->
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch { snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short) }
    }
    val reportDownloads: (PluralStringResource, suspend () -> Int) -> Unit = { message, action ->
        scope.launch {
            val count = action()
            onSwipeFeedback(getPluralString(message, count, count))
        }
    }
    val downloadSongs: (List<SongItem>) -> Unit = { songs -> reportDownloads(Res.plurals.queued_downloads) { onDownloadSongs(songs) } }
    val removeDownloads: (List<String>) -> Unit = { ids -> reportDownloads(Res.plurals.removed_downloads) { onRemoveDownloads(ids) } }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboard.current
    val likedSongsName = stringResource(Res.string.liked_songs)
    val account = remember { MobileAccountWorkflow() }
    remember(systemCountry, systemLanguage) {
        GlobalYouTube.applyContentRegion(
            contentCountry = Settings.shared.contentCountry,
            contentLanguage = Settings.shared.contentLanguage,
            systemCountry = systemCountry,
            systemLanguage = systemLanguage,
        )
    }
    val homeViewModel = remember(database, scope) { HomeViewModel(database, scope, likedSongsName = likedSongsName) }
    val searchViewModel = remember(scope) { SearchViewModel(scope) }
    val libraryViewModel = remember(database, scope) { LibraryViewModel(scope, database) }
    val lyricsRepository = remember { KoinPlatform.getKoin().get<LyricsRepository>() }
    val platformContext = LocalPlatformContext.current
    val playerSession = remember(playbackController, scope) { PlaybackControllerPlayerSession(playbackController, scope) }
    val playerViewModel =
        remember(playerSession, lyricsRepository, scope) {
            PlayerViewModel(
                playerConnection = playerSession,
                imageLoader = SingletonImageLoader.get(platformContext),
                platformContext = platformContext,
                platform = playerServices,
                lyricsRepository = lyricsRepository,
                animatedArtworkService =
                    KoinPlatform.getKoinOrNull()?.getOrNull<AnimatedArtworkService>() ?: AnimatedArtworkService(GlobalYouTube.client),
                musicVideoResolver = KoinPlatform.getKoin().get(),
                viewModelScope = scope,
            )
        }
    val homeState by homeViewModel.uiState.collectAsState()
    LyricsTranslationSnackbar(snackbarHostState, playerViewModel.lyricsTranslationFailures)
    val searchState by searchViewModel.uiState.collectAsState()
    val historyRemovalFailed = stringResource(Res.string.search_history_removal_failed)
    LaunchedEffect(searchState.historyMutationFailures) {
        if (searchState.historyMutationFailures > 0) snackbarHostState.showSnackbar(historyRemovalFailed)
    }
    val playerState by remember(playbackController) {
        playbackController.state.map { it.copy(positionMs = 0L, bufferedPositionMs = 0L) }.distinctUntilChanged()
    }.collectAsState(initial = playbackController.state.value.copy(positionMs = 0L, bufferedPositionMs = 0L))
    val listenTogetherRole by listenTogetherManager.role.collectAsState()
    val inListenTogetherRoom by listenTogetherManager.isInRoom.collectAsState()
    val isListenTogetherGuest = inListenTogetherRoom && listenTogetherRole == ListenTogetherRoomRole.GUEST
    val homeListState = rememberLazyListState()
    // Nav menciut (spek definitif): scroll ke bawah di Beranda menciutkan
    // pil nav jadi satu tombol bulat dan mengecilkan mini player; scroll
    // ke atas, ganti tab, atau ketuk tombol bulat mengembalikannya.
    // Mekanismenya memakai NestedScrollConnection yang sudah ada untuk FAB
    // Beranda (fabNestedScrollConnection) — tidak ada pelacak scroll baru.
    var navigationCollapsed by remember { mutableStateOf(false) }
    val visibleTabRoutes =
        buildList {
            if (Settings.shared.showBottomNavHome) add(MobileRoute.Home)
            if (Settings.shared.showBottomNavSearch) add(MobileRoute.Search)
            if (Settings.shared.showBottomNavLibrary) add(MobileRoute.Library)
            // Tab Kamu selalu ada — jalan masuk akun/login/logout dan ke
            // Riwayat, Statistik, Dengar Bersama, Kenali musik, Ekualiser.
            add(MobileRoute.Kamu)
            if (isEmpty()) add(MobileRoute.EasterEgg)
        }
    val defaultTab =
        when (defaultOpenTabRoot(Settings.shared.defaultOpenTab)) {
            "SEARCH" -> MobileRoute.Search
            "LIBRARY" -> MobileRoute.Library
            else -> MobileRoute.Home
        }.takeIf { it in visibleTabRoutes } ?: visibleTabRoutes.first()
    var selectedTab by remember { mutableStateOf(defaultTab) }
    val downloadsTitle = stringResource(Res.string.downloaded)
    val routeStack =
        remember {
            mutableStateListOf<MobileRouteEntry>().apply {
                if (initialSettingsPage != null) {
                    add(MobileRouteEntry(MobileRoute.Settings(initialPage = initialSettingsPage)))
                } else if (Settings.shared.defaultOpenTab == "DOWNLOADS" && MobileRoute.Library in visibleTabRoutes) {
                    add(MobileRouteEntry(MobileRoute.SongCollection("downloaded", downloadsTitle)))
                }
            }
        }
    val containers = remember { NavigationContainerState() }
    val currentRoute = routeStack.lastOrNull()?.route ?: selectedTab
    // Ganti tab atau pindah rute mengembalikan nav yang menciut.
    LaunchedEffect(selectedTab, currentRoute) {
        navigationCollapsed = false
    }
    val detailSession by GlobalYouTube.innerTube.sessionFlow.collectAsState()
    val detailStates = remember(scope, detailSession) { MobileDetailStateStore(scope) }
    DisposableEffect(detailStates) { onDispose { detailStates.close() } }
    // Memutar lagu Spotify (SpotifyLibraryRepository.playTrack) hanya bisa
    // jalan lewat handler ini; tidak ada player global di shared code, jadi
    // layar Pustaka yang memasangnya sekali dari playback controller.
    DisposableEffect(playbackController) {
        SpotifyLibraryRepository.setPlaybackHandler { song -> playbackController.play(song) }
        onDispose { SpotifyLibraryRepository.setPlaybackHandler(null) }
    }
    LaunchedEffect(detailStates, routeStack.toList()) { detailStates.retain(routeStack.toList()) }
    var showPlayer by remember { mutableStateOf(false) }
    val libraryNeeded =
        currentRoute == MobileRoute.Library ||
            (currentRoute is MobileRoute.SongCollection && currentRoute.localPlaylistId?.let(::isHistoryPlaylistId) == true)
    val libraryActive = libraryNeeded && !(showPlayer && playerState.currentSong != null)
    LifecycleStartEffect(libraryViewModel, libraryActive) {
        libraryViewModel.setActive(libraryActive)
        onStopOrDispose { libraryViewModel.setActive(false) }
    }
    val latestVideoResolver = rememberUpdatedState(resolveAndPlayVideo)
    val videoLookup =
        remember(scope) {
            MobileVideoLookup(scope, { latestVideoResolver.value(it) }) {
                if (routeStack.lastOrNull()?.route == MobileRoute.Wrapped) routeStack.removeAt(routeStack.lastIndex)
                showPlayer = true
            }
        }

    fun cancelVideoLookup() = videoLookup.cancel()

    fun setPlayerVisible(visible: Boolean) {
        cancelVideoLookup()
        showPlayer = visible
    }

    fun playVideo(videoId: String) = videoLookup.play(videoId)

    fun playAlbum(album: AlbumItem) {
        scope.launch {
            val songs = runCatching { GlobalYouTubeRepository.instance.getAlbum(album.id)?.songs }.getOrNull().orEmpty()
            if (songs.isNotEmpty()) playbackController.play(songs.first(), songs)
        }
    }

    var menuItem by remember { mutableStateOf<Pair<YTItem, (() -> Unit)?>?>(null) }
    var menuRemoveLabel by remember { mutableStateOf<String?>(null) }
    var journalSong by remember { mutableStateOf<SongItem?>(null) }
    val playlistWorkflow = rememberMobilePlaylistWorkflow(database, scope)
    val pickPlaylistCover = rememberUpdatedState(onPickPlaylistCover)
    val savePlaylistCover = rememberUpdatedState(onSavePlaylistCover)
    val coverUpdatedMessage = rememberUpdatedState(stringResource(Res.string.playlist_cover_updated))
    val playlistEditor =
        remember(database, scope) {
            MobilePlaylistEditor(
                scope = scope,
                canEditRemote = { GlobalYouTubeRepository.instance.canManagePlaylists() },
                pickCover = { pickPlaylistCover.value() },
                saveCover = { playlist, bytes, uploadToYouTube ->
                    savePlaylistCover.value(playlist, bytes, uploadToYouTube).onSuccess {
                        libraryViewModel.refresh(force = true)
                        onSwipeFeedback(coverUpdatedMessage.value)
                    }
                },
                update = { playlist, name, description ->
                    val id = playlist.id
                    val result =
                        if (playlist.isLocal) {
                            renameStoredPlaylist(database, GlobalYouTubeRepository.instance, id, name)
                        } else {
                            updateStoredPlaylist(
                                database,
                                GlobalYouTubeRepository.instance,
                                id,
                                playlist.title,
                                playlist.description,
                                name,
                                description,
                            )
                        }
                    result.also {
                        val updatedName =
                            if (result.isSuccess) name else (result.exceptionOrNull() as? PlaylistPartiallyUpdatedException)?.updatedName
                        if (updatedName != null) {
                            routeStack.indices.forEach { index ->
                                val route = routeStack[index].route
                                if (route is MobileRoute.SongCollection && route.localPlaylistId == id) {
                                    routeStack[index].route = route.copy(title = updatedName)
                                } else if (route is MobileRoute.Playlist && route.id.removePrefix("VL") == id.removePrefix("VL")) {
                                    routeStack[index].route = route.copy(title = updatedName)
                                }
                            }
                            libraryViewModel.refresh(force = true)
                        }
                    }
                },
                delete = { id ->
                    deleteStoredPlaylist(database, GlobalYouTubeRepository.instance, id).onSuccess {
                        routeStack.removeAll { entry ->
                            val it = entry.route
                            (it is MobileRoute.SongCollection && it.localPlaylistId == id) ||
                                (it is MobileRoute.Playlist && it.id.removePrefix("VL") == id.removePrefix("VL"))
                        }
                        libraryViewModel.refresh(force = true)
                    }
                },
            )
        }
    val playlistCompletion = playlistWorkflow.completion
    LaunchedEffect(playlistCompletion, playlistWorkflow.completionIndex) {
        playlistCompletion?.let { completion ->
            onSwipeFeedback(
                getPluralString(
                    Res.plurals.added_songs_to_playlist,
                    completion.count,
                    completion.count,
                    completion.playlistName,
                ),
            )
            playlistWorkflow.consumeCompletion()
        }
    }
    var appRevision by remember { mutableIntStateOf(0) }
    val systemDark = isSystemInDarkTheme()

    val playbackNetworkState by PlaybackNetworkStateStore.state.collectAsState()
    val cachedAudio by remember(database) { database.dao().cachedAudio() }.collectAsState(initial = emptyList())
    val cachedSongIds = remember(cachedAudio) { cachedAudio.filter(::isAvailableCachedAudio).mapTo(mutableSetOf()) { it.songId } }
    val downloadedSongIds = remember(cachedAudio) { cachedAudio.filter(::isAvailableDownload).mapTo(mutableSetOf()) { it.songId } }
    val isOffline = !playbackNetworkState.connected
    val isHomeItemEnabled: (YTItem) -> Boolean = { item ->
        (!isOffline || item.isAvailableOffline(cachedSongIds)) &&
            (item is SongItem || item is EpisodeItem || routeForMobileItem(item) != null)
    }

    val shouldOfferContinuePlayback =
        Settings.shared.resumeOnOpenMode == ResumeOnOpenMode.ASK && Settings.shared.pendingContinuePlayback
    var continuePlaybackPromptHandled by rememberSaveable { mutableStateOf(false) }
    var showContinuePlaybackPrompt by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(playerState.currentSong, playerState.isPlaying, shouldOfferContinuePlayback) {
        if (
            shouldOfferContinuePlayback &&
            !continuePlaybackPromptHandled &&
            playerState.currentSong != null &&
            !playerState.isPlaying
        ) {
            continuePlaybackPromptHandled = true
            showContinuePlaybackPrompt = true
        }
    }

    if (Settings.shared.blockScreenshots) {
        BlockScreenshots()
    }

    fun open(route: MobileRoute) {
        if (route is MobileRoute.ListenTogether && !Settings.shared.listenTogetherEnabled) return
        setPlayerVisible(false)
        cancelVideoLookup()
        containers.pendingPopup = null
        if (routeStack.lastOrNull()?.route != route) routeStack += MobileRouteEntry(route)
    }

    ContentUndoHintsSnackbar(snackbarHostState) { page ->
        open(
            page.settingsPage?.let { MobileRoute.Settings(initialPage = it) }
                ?: MobileRoute.ListenTogether(initialBlockedUsers = true),
        )
    }

    fun dismissKeyboard() {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    fun back() {
        cancelVideoLookup()
        dismissKeyboard()
        containers.pendingPopup = null
        if (routeStack.isNotEmpty()) routeStack.removeAt(routeStack.lastIndex)
    }

    fun selectTab(route: MobileRoute) {
        setPlayerVisible(false)
        cancelVideoLookup()
        dismissKeyboard()
        if (selectedTab == route && routeStack.isEmpty()) {
            when (route) {
                MobileRoute.Home -> {
                    scope.launch { homeListState.animateScrollToItem(0) }
                }

                MobileRoute.Search -> {
                    searchViewModel.resetSearch()
                }

                MobileRoute.Library -> {
                    libraryViewModel.refresh()
                }

                else -> {}
            }
        } else {
            containers.pendingPopup = null
            routeStack.clear()
            selectedTab = route
        }
    }

    LaunchedEffect(oauthCallbackUrls) {
        oauthCallbackUrls.collect { callback ->
            val link = resolveMobileDeepLink(callback)
            if (account.handleDiscordCallback(callback)) return@collect
            if (link != null) {
                when (link) {
                    is MobileDeepLink.Tab -> {
                        selectTab(link.route)
                        link.query?.let { query ->
                            searchViewModel.onQueryChange(query)
                            searchViewModel.searchQuery(query)
                        }
                    }

                    is MobileDeepLink.Destination -> {
                        open(link.route)
                    }

                    is MobileDeepLink.Video -> {
                        playVideo(link.id)
                    }

                    MobileDeepLink.Player -> {
                        if (routeStack.lastOrNull()?.route == MobileRoute.Wrapped) back()
                        setPlayerVisible(true)
                    }
                }
            } else {
                when (val parsed = parseYouTubeUrl(callback)) {
                    is YouTubeUrlParser.ParsedUrl.Video -> {
                        playVideo(parsed.id)
                    }

                    is YouTubeUrlParser.ParsedUrl.Playlist -> {
                        if (parsed.id.startsWith("MPSP")) {
                            open(MobileRoute.Podcast(id = parsed.id, title = ""))
                        } else {
                            open(MobileRoute.Playlist(id = parsed.id, title = ""))
                        }
                    }

                    is YouTubeUrlParser.ParsedUrl.Album -> {
                        open(MobileRoute.Album(id = parsed.id, title = ""))
                    }

                    is YouTubeUrlParser.ParsedUrl.Artist -> {
                        open(MobileRoute.Artist(id = parsed.id, name = ""))
                    }

                    null -> {
                        if (callback.contains("music.youtube.com/browse/MPSP") || callback.contains("/podcast/")) {
                            val podcastId = callback.substringAfter("browse/").substringBefore('?').substringBefore('&')
                            if (podcastId.startsWith("MPSP")) {
                                open(MobileRoute.Podcast(id = podcastId, title = ""))
                            }
                        }
                    }
                }
            }
        }
    }

    val discordSession = account.pendingSession
    LaunchedEffect(discordSession) {
        if (discordSession != null) {
            delay(120_000L.milliseconds)
            account.expire(discordSession)
        }
    }

    @Suppress("UNUSED_EXPRESSION")
    appRevision
    Settings.shared.systemInDarkTheme = systemDark
    val darkTheme = Settings.shared.getCurrentThemeIsDark()
    val pureBlack = Settings.shared.isPureBlackTheme()

    fun openItem(item: YTItem) {
        when (item) {
            is SongItem -> playbackController.play(item)
            is EpisodeItem -> playbackController.play(item.toSongItem())
            else -> routeForMobileItem(item)?.let(::open)
        }
    }

    LaunchedEffect(Unit) {
        account.restoreSession()
        GlobalYouTube.applyContentRegion(
            contentCountry = Settings.shared.contentCountry,
            contentLanguage = Settings.shared.contentLanguage,
            systemCountry = systemCountry,
            systemLanguage = systemLanguage,
        )
        playbackController.setPlaybackSpeed(Settings.shared.playbackSpeed)
        playbackController.setPlaybackPitch(Settings.shared.playbackPitch)
        GlobalYouTubeRepository.streamResolver?.prewarm()
        runCatching { UploadNotificationState.refreshOnAppOpen(GlobalYouTubeRepository.instance) }
    }

    LaunchedEffect(homeState.isLoading, homeState.sections.isEmpty()) {
        if (!homeState.isLoading && homeState.sections.isNotEmpty()) {
            libraryViewModel.refreshAfterHomeLoaded()
        }
    }

    LaunchedEffect(visibleTabRoutes) {
        if (selectedTab !in visibleTabRoutes) {
            cancelVideoLookup()
            selectedTab = visibleTabRoutes.first()
        }
    }

    val adaptiveLayout =
        currentAdaptiveLayout(
            AdaptiveFormFactor.TOUCH,
            forceBottomNavBar = Settings.shared.forceBottomNavBar,
            slimNavBar = Settings.shared.slimNavBar,
        )
    val navigationItems: List<AdaptiveNavigationItem<MobileRoute>> =
        listOf(
            AdaptiveNavigationItem<MobileRoute>(
                MobileRoute.Home,
                stringResource(Res.string.home),
                AuvoraIcons.Outlined.Home,
                AuvoraIcons.Filled.Home,
            ),
            AdaptiveNavigationItem<MobileRoute>(
                MobileRoute.Search,
                stringResource(Res.string.search),
                AuvoraIcons.Outlined.Search,
                AuvoraIcons.Filled.Search,
            ),
            AdaptiveNavigationItem<MobileRoute>(
                MobileRoute.Library,
                stringResource(Res.string.library_tab),
                AuvoraIcons.Outlined.LibraryMusic,
                AuvoraIcons.Filled.LibraryMusic,
            ),
            AdaptiveNavigationItem<MobileRoute>(
                MobileRoute.Kamu,
                stringResource(Res.string.you_tab),
                AuvoraIcons.Outlined.Person,
                AuvoraIcons.Filled.Person,
            ),
            AdaptiveNavigationItem<MobileRoute>(
                MobileRoute.EasterEgg,
                stringResource(Res.string.mysterious_fourth_tab),
                AuvoraIcons.Filled.QuestionMark,
                AuvoraIcons.Filled.QuestionMark,
            ),
        ).filter { it.key in visibleTabRoutes }

    var miniPlayerBounds by remember { mutableStateOf<Rect?>(null) }
    var floatingNavBarHeight by remember { mutableStateOf(0.dp) }
    val useFloatingNavBar = Settings.shared.floatingNavBar && adaptiveLayout.navigationSuiteType.isNavigationBar
    val floatingContentInset = if (useFloatingNavBar && routeStack.isEmpty()) floatingNavBarHeight else 0.dp
    // Nav hanya menciut bila pil mengambang dipakai; dengan nav slim/rail,
    // mini player tetap penuh.
    val navigationCollapsedEffective = navigationCollapsed && useFloatingNavBar
    // Saat menciut, mini player turun ke strip bawah (sejajar tombol bulat
    // nav) — cukup sisakan inset aman bawah, bukan setinggi pil nav.
    val collapsedBottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
    // Lebar yang dipakai tombol home di kiri baris collapse: padding tepi
    // 16dp + lingkaran 56dp + jarak 12dp ke mini player.
    val collapsedRowStartWidth =
        16.dp + AuvoraDimensions.NavigationCollapsedSize + AuvoraDimensions.NavigationCollapsedGap
    val miniPlayerHeight =
        // Tinggi mini player tetap 64dp (kapsul) apa pun state-nya,
        // termasuk saat nav menciut: tidak menciut ke 48dp lagi.
        ExpressiveMiniPlayerHeight
    var playerSheetSettled by remember { mutableStateOf(false) }
    val playbackState = playerState
    val artworkSeedColor =
        rememberArtworkSeedColor(
            playbackState.currentSong
                ?.thumbnail
                ?.takeIf { Settings.shared.materialYouEnabled && Settings.shared.dynamicTheme },
        )
    AuvoraTheme(
        seedColor =
            resolveThemeSeedColor(
                materialYouEnabled = Settings.shared.materialYouEnabled,
                songArtworkColorsEnabled = Settings.shared.dynamicTheme,
                selectedThemeColor = Settings.shared.selectedThemeColor,
                artworkSeedColor = artworkSeedColor,
            ),
        darkTheme = darkTheme,
        pureBlack = pureBlack,
        seedFromArtwork = artworkSeedColor != null,
    ) {
        NavigationContentProvider(
            LocalNavigationContainerState provides containers,
            LocalPlaybackController provides playbackController,
            LocalContentObscured provides
                (playerState.currentSong != null && playerSheetSettled),
        ) {
            val isTopLevelRoute =
                routeStack.isEmpty() &&
                    (
                        selectedTab == MobileRoute.Home ||
                            selectedTab == MobileRoute.Library ||
                            selectedTab == MobileRoute.EasterEgg
                    )
            AdaptiveNavigationScaffold(
                layout = adaptiveLayout,
                items = navigationItems,
                selectedKey = selectedTab,
                onSelect = ::selectTab,
                navigationVisible = routeStack.isEmpty(),
                floatingNavigation = useFloatingNavBar,
                // Keempat tab duduk dalam satu pil mengambang — Cari tidak
                // lagi jadi tombol lingkaran terpisah.
                floatingSeparateKey = null,
                floatingNavigationCollapsed = navigationCollapsedEffective,
                onFloatingNavigationCollapsedClick = { navigationCollapsed = false },
                onFloatingNavigationHeightChanged = { floatingNavBarHeight = it },
                navigationSuiteType = adaptiveLayout.navigationSuiteType,
                navigationItemVerticalArrangement = Arrangement.Center,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Scaffold(
                    snackbarHost = {
                        Column(Modifier.fillMaxWidth()) {
                            PlaylistImportProgressCard()
                            if (!playerSheetCoversSnackbars) {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                ) { snackbarData ->
                                    DynamicNotificationPill(snackbarData)
                                }
                            }
                        }
                    },
                    // The floating bar already reserves the bottom system inset.
                    modifier = Modifier.consumeWindowInsets(PaddingValues(bottom = floatingContentInset)),
                    containerColor = MaterialTheme.colorScheme.surface,
                    topBar = {
                        // Beranda tidak memakai bar atas: sapaan besar adalah
                        // konten pertama, seperti referensi Auvalys.
                        if (isTopLevelRoute && selectedTab != MobileRoute.Home) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text =
                                            when (selectedTab) {
                                                MobileRoute.Home -> {
                                                    stringResource(Res.string.home)
                                                }

                                                MobileRoute.Library -> {
                                                    stringResource(Res.string.filter_library)
                                                }

                                                MobileRoute.EasterEgg -> {
                                                    stringResource(Res.string.mysterious_fourth_tab)
                                                }

                                                else -> {
                                                    ""
                                                }
                                            },
                                        style = MaterialTheme.typography.titleLargeEmphasized,
                                    )
                                },
                                subtitle = {
                                    if (selectedTab == MobileRoute.Home && !playbackNetworkState.connected) {
                                        Text(stringResource(Res.string.offline_mode))
                                    }
                                },
                                actions = {
                                    if (Settings.shared.devtoolsUnlocked) {
                                        IconButton(
                                            onClick = { open(MobileRoute.Settings(initialPage = SettingsPageId.DEVTOOLS)) },
                                            shapes = IconButtonDefaults.shapes(),
                                        ) {
                                            Icon(
                                                AuvoraIcons.Outlined.Settings,
                                                contentDescription = stringResource(Res.string.devtools_title),
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    if (Settings.shared.listenTogetherEnabled) {
                                        IconButton(onClick = { open(MobileRoute.ListenTogether()) }, shapes = IconButtonDefaults.shapes()) {
                                            Icon(
                                                AuvoraIcons.Outlined.Group,
                                                contentDescription = stringResource(Res.string.listen_together),
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    // Ronde 4: avatar akun kanan atas dihapus — jalan ke
                                    // profil/pengaturan kini tab Profil di nav bawah. Dipertahankan
                                    // karena situs Auvalys tidak menunjukkan jalan masuk akun lain;
                                    // tanpa tab ini, login/logout tidak punya jalan masuk.
                                },
                                colors =
                                    TopAppBarDefaults.topAppBarColors(
                                        containerColor =
                                            if (pureBlack) {
                                                Color.Black
                                            } else {
                                                // Bar atas harus opak: dalam mode Liquid Glass,
                                                // surfaceContainer tembus pandang (alpha 0.78)
                                                // sehingga kartu yang bergulir di bawahnya
                                                // tembus dan judul "Beranda" tampak melukis
                                                // di atas konten.
                                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 1f)
                                            },
                                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                            )
                        }
                    },
                    bottomBar = {
                        // The floating bar's height sits under the mini player slot; lists scroll behind both.
                        if (playbackState.currentSong == null || currentRoute == MobileRoute.Wrapped) {
                            Spacer(Modifier.fillMaxWidth().height(floatingContentInset))
                        } else {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        bottom =
                                            if (navigationCollapsedEffective) {
                                                // Alas mini player sejajar alas lingkaran home
                                                // (padding bawah 8dp), supaya keduanya duduk
                                                // satu baris horizontal.
                                                collapsedBottomInset + 8.dp
                                            } else {
                                                floatingContentInset
                                            },
                                    )
                                    // Baris collapse: tombol home di kiri (padding tepi
                                    // 16dp + lingkaran 56dp + jarak 12dp); slot mini
                                    // player mulai setelahnya dan mengisi sisa baris.
                                    .padding(start = if (navigationCollapsedEffective) collapsedRowStartWidth else 0.dp)
                                    .height(miniPlayerHeight),
                            ) {
                                // Ukur kotak dalam, bukan slot luar yang masih menyertakan
                                // padding start: onGloballyPositioned pada slot luar
                                // melaporkan lebar penuh, sehingga BottomSheet menaruh
                                // mini player di atas tombol home. Kotak dalam melaporkan
                                // sisa baris yang sebenarnya.
                                Box(Modifier.fillMaxSize().onGloballyPositioned { miniPlayerBounds = it.boundsInRoot() })
                            }
                        }
                    },
                ) { padding ->
                    val playerContentPadding =
                        if (navigationCollapsedEffective) {
                            // Baris collapse (tombol home + mini player) tingginya
                            // sudah dicadangkan penuh oleh bottomBar; jangan kurangi
                            // lagi supaya daftar berakhir di atas baris itu, bukan
                            // di bawahnya.
                            0.dp
                        } else if (playbackState.currentSong != null) {
                            minOf(miniPlayerHeight + floatingContentInset, padding.calculateBottomPadding())
                        } else {
                            minOf(floatingContentInset, padding.calculateBottomPadding())
                        }
                    val layoutDirection = LocalLayoutDirection.current
                    val routePadding =
                        PaddingValues(
                            start = padding.calculateStartPadding(layoutDirection),
                            top = padding.calculateTopPadding(),
                            end = padding.calculateEndPadding(layoutDirection),
                            bottom = padding.calculateBottomPadding() - playerContentPadding,
                        )
                    val previousRoute =
                        when {
                            routeStack.size > 1 -> routeStack[routeStack.size - 2].route
                            routeStack.size == 1 -> selectedTab
                            else -> null
                        }

                    NavigationBackHandler(enabled = showPlayer) {
                        setPlayerVisible(false)
                    }

                    NavigationBackHandler(enabled = !showPlayer && routeStack.isNotEmpty()) {
                        back()
                    }

                    @Composable
                    fun RenderRoute(
                        route: MobileRoute,
                        entry: MobileRouteEntry?,
                    ) {
                        DisposableEffect(detailStates, entry) {
                            entry?.let(detailStates::attach)
                            onDispose { entry?.let(detailStates::detach) }
                        }
                        when (route) {
                            MobileRoute.Home -> {
                                val text = homeContentText()
                                var isRefreshing by remember { mutableStateOf(false) }
                                var showFloatingActions by remember { mutableStateOf(true) }
                                // Tombol shuffle Beranda berupa lingkaran kaca gelap senada nav
                                // pil dan mini player — bukan FAB biru solid.
                                val liquidGlass = isLiquidGlass()
                                val glassColors = rememberLiquidGlassColors()
                                val fabNestedScrollConnection =
                                    remember {
                                        object : NestedScrollConnection {
                                            override fun onPreScroll(
                                                available: Offset,
                                                source: NestedScrollSource,
                                            ): Offset {
                                                if (source == NestedScrollSource.UserInput) {
                                                    when {
                                                        // Scroll ke bawah: sembunyikan FAB
                                                        // dan ciutkan pil nav + mini player.
                                                        available.y < -1f -> {
                                                            showFloatingActions = false
                                                            navigationCollapsed = true
                                                        }

                                                        // Scroll ke atas: kembalikan keduanya.
                                                        available.y > 1f -> {
                                                            showFloatingActions = true
                                                            navigationCollapsed = false
                                                        }
                                                    }
                                                }
                                                return Offset.Zero
                                            }
                                        }
                                    }

                                if (homeState.showLoadingPlaceholder) {
                                    HomeLoadingPlaceholder(Modifier.fillMaxSize().padding(routePadding))
                                } else {
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .padding(routePadding)
                                                .nestedScroll(fabNestedScrollConnection),
                                    ) {
                                        val pullToRefreshState = rememberPullToRefreshState()
                                        PullToRefreshBox(
                                            isRefreshing = isRefreshing,
                                            onRefresh = {
                                                isRefreshing = true
                                                homeViewModel.refresh { isRefreshing = false }
                                            },
                                            state = pullToRefreshState,
                                            indicator = {
                                                RefreshIndicator(
                                                    state = pullToRefreshState,
                                                    isRefreshing = isRefreshing,
                                                    modifier = Modifier.align(Alignment.TopCenter),
                                                )
                                            },
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            HomeContent(
                                                uiState = homeState,
                                                text = text,
                                                onItemClick = ::openItem,
                                                onLocalShelfClick = { shelf ->
                                                    open(MobileRoute.LocalShelf(shelf.pageKey, shelf.toHomeSection()))
                                                },
                                                onItemLongClick = { menuItem = it to null },
                                                onShuffleSongs = { songs ->
                                                    playbackController.shuffleQueue(songs)
                                                },
                                                onPlaySongs = { songs ->
                                                    songs.firstOrNull()?.let { playbackController.play(it, songs) }
                                                },
                                                onLibraryClick = { filter ->
                                                    filter?.let { Settings.shared.libraryFilter = it }
                                                    selectTab(MobileRoute.Library)
                                                },
                                                onArtistClick = { open(MobileRoute.Artist(it, "")) },
                                                onAlbumClick = { open(MobileRoute.Album(it, "")) },
                                                onPlayAlbum = ::playAlbum,
                                                currentSongId =
                                                    remember(
                                                        playbackController,
                                                    ) { derivedStateOf { playerState.currentSong?.id } },
                                                isPlaying = remember(playbackController) { derivedStateOf { playerState.isPlaying } },
                                                isItemEnabled = isHomeItemEnabled,
                                                contentPadding = PaddingValues(bottom = playerContentPadding),
                                                listState = homeListState,
                                                onLoadMore = homeViewModel::loadMoreSections,
                                                modifier = Modifier.fillMaxSize(),
                                                header = { _ ->
                                                    if (homeState.error != null) {
                                                        item(key = "home_error") {
                                                            Column(
                                                                Modifier.fillMaxWidth().padding(24.dp),
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                                            ) {
                                                                Text(
                                                                    homeState.error?.localizedYouTubeRequestError(
                                                                        Res.string.home_load_failed,
                                                                    )
                                                                        ?: text.homeUnavailable,
                                                                )
                                                                Button(
                                                                    onClick = { homeViewModel.refresh {} },
                                                                    shapes = ButtonDefaults.shapes(),
                                                                ) { Text(text.tryAgain) }
                                                            }
                                                        }
                                                    }
                                                    // Sapaan adalah konten pertama Beranda (tanpa
                                                    // bar atas); streak, chip, Wrapped, dan Mix
                                                    // menyusul setelah quick-pick lewat
                                                    // afterSpeedDial di bawah.
                                                    item(key = "auvora_home_greeting") {
                                                        AuvoraHomeGreeting()
                                                    }
                                                },
                                                afterSpeedDial = {
                                                    item(key = "auvora_home_streak") {
                                                        AuvoraHomeStreak(
                                                            database = database,
                                                            onRecognizeClick = onNavigateToRecognition,
                                                        )
                                                    }
                                                    if (homeState.chips.isNotEmpty()) {
                                                        item(key = "home_chips") {
                                                            ChipShelf(
                                                                options = homeState.chips,
                                                                selectedOption = homeState.selectedChip,
                                                                onSelectionChange = homeViewModel::toggleChip,
                                                                label = { it.title },
                                                                modifier = Modifier.padding(top = MdSpacing.xs + MdSpacing.xxs),
                                                            )
                                                        }
                                                    }
                                                    item(key = "wrapped_card") {
                                                        WrappedHomeCard(
                                                            onClick = { open(MobileRoute.Wrapped) },
                                                            onDismissed = { scope.launch { snackbarHostState.showSnackbar(it) } },
                                                        )
                                                    }
                                                    item(key = "auvora_home_mix") {
                                                        AuvoraHomeMix(
                                                            database = database,
                                                            onPlayMix = { songs ->
                                                                songs.firstOrNull()?.let { playbackController.play(it, songs) }
                                                            },
                                                        )
                                                    }
                                                },
                                            )
                                        }

                                        // Tombol shuffle di kiri: menu titik tiga baris lagu ada
                                        // di tepi kanan, jadi tombol tidak lagi menutupinya saat
                                        // daftar di-scroll. Fungsi dan ukuran tetap sama.
                                        AnimatedVisibility(
                                            visible = showFloatingActions,
                                            enter = fadeIn() + slideInVertically { it / 2 },
                                            exit = fadeOut() + slideOutVertically { it / 2 },
                                            modifier =
                                                Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(
                                                        start = 16.dp,
                                                        bottom =
                                                            padding.calculateBottomPadding() + playerContentPadding + 16.dp,
                                                    ),
                                        ) {
                                            Surface(
                                                onClick = {
                                                    val songs = homeState.loadedHomeSongs().filter(isHomeItemEnabled)
                                                    playbackController.shuffleQueue(songs)
                                                },
                                                modifier = Modifier.size(HomeFloatingActionSize),
                                                shape = CircleShape,
                                                color =
                                                    if (liquidGlass) {
                                                        glassColors.surface
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainer
                                                    },
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                shadowElevation = 2.dp,
                                                border = if (liquidGlass) liquidGlassBorder(glassColors) else null,
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                    Icon(
                                                        AuvoraIcons.Rounded.Shuffle,
                                                        contentDescription = stringResource(Res.string.shuffle),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            MobileRoute.Search -> {
                                val searchFocusRequester = remember { FocusRequester() }
                                LaunchedEffect(searchViewModel) { searchViewModel.refreshSearchHistory() }
                                SearchScreen(
                                    focusRequester = searchFocusRequester,
                                    itemContainer = { item, content ->
                                        if (item is SongItem) SongSwipeActions(item, onSwipeFeedback, content = content) else content()
                                    },
                                    uiState = searchState,
                                    text = searchScreenText(),
                                    onQueryChange = { query ->
                                        cancelVideoLookup()
                                        searchViewModel.onQueryChange(query)
                                    },
                                    onSearch = { query ->
                                        cancelVideoLookup()
                                        resolveMobilePodcastBrowseLink(query)?.let { route ->
                                            open(route)
                                            return@SearchScreen
                                        }
                                        when (val parsed = parseYouTubeUrl(query)) {
                                            is YouTubeUrlParser.ParsedUrl.Video -> {
                                                playVideo(parsed.id)
                                            }

                                            is YouTubeUrlParser.ParsedUrl.Playlist -> {
                                                if (parsed.id.startsWith("MPSP")) {
                                                    open(MobileRoute.Podcast(id = parsed.id, title = ""))
                                                } else {
                                                    open(MobileRoute.Playlist(id = parsed.id, title = ""))
                                                }
                                            }

                                            is YouTubeUrlParser.ParsedUrl.Album -> {
                                                open(MobileRoute.Album(id = parsed.id, title = ""))
                                            }

                                            is YouTubeUrlParser.ParsedUrl.Artist -> {
                                                open(MobileRoute.Artist(id = parsed.id, name = ""))
                                            }

                                            null -> {
                                                searchViewModel.searchQuery(query)
                                            }
                                        }
                                    },
                                    onBack = {
                                        cancelVideoLookup()
                                        searchViewModel.resetSearch()
                                    },
                                    onItemClick = { item ->
                                        if (item is SongItem) searchViewModel.addPlayedSearchSong(item)
                                        openItem(item)
                                    },
                                    onItemLongClick = { menuItem = it to null },
                                    onSongSave = { playlistWorkflow.select(it) },
                                    onHistoryItemClick = { query ->
                                        cancelVideoLookup()
                                        searchViewModel.searchFromHistory(query)
                                    },
                                    onHistoryItemInsert = { query ->
                                        cancelVideoLookup()
                                        searchViewModel.onQueryChange(query)
                                        searchFocusRequester.requestFocus()
                                        keyboardController?.show()
                                    },
                                    onClearHistory = searchViewModel::clearSearchHistory,
                                    onFilterSelected = { filter ->
                                        cancelVideoLookup()
                                        if (filter == null) {
                                            searchViewModel.clearFilter()
                                        } else {
                                            searchViewModel.searchFiltered(filter)
                                        }
                                    },
                                    onLoadMore = searchViewModel::loadMoreFilteredResults,
                                    onRetryLoadMore = searchViewModel::retryLoadMoreFilteredResults,
                                    onRemoveHistoryItem = searchViewModel::removeSearchHistoryItem,
                                    onRemoveRecentItem = searchViewModel::removeRecentPlayedSearchSong,
                                    onClearRecentItems = searchViewModel::clearRecentPlayedSearchSongs,
                                    onMicrophoneClick = onNavigateToRecognition,
                                    currentSongId = playerState.currentSong?.id,
                                    isPlaying = playerState.isPlaying,
                                    onAlbumPlay = ::playAlbum,
                                    contentPadding = PaddingValues(bottom = playerContentPadding),
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                    // Wiring mode Ponsel + seksi Rilis baru (Subagen B).
                                    database = database,
                                    newReleases = homeState.newReleases,
                                )
                            }

                            MobileRoute.Library -> {
                                MobileLibrary(
                                    bottomContentPadding = playerContentPadding,
                                    database = database,
                                    viewModel = libraryViewModel,
                                    playbackController = playbackController,
                                    guestPlaybackLocked = isListenTogetherGuest,
                                    onSwipeFeedback = onSwipeFeedback,
                                    onItemClick = ::openItem,
                                    onItemLongClick = { menuItem = it to null },
                                    onAutoPlaylistClick = { type, title ->
                                        if (type == "spotify") {
                                            open(MobileRoute.SpotifyCollection)
                                        } else {
                                            open(MobileRoute.SongCollection(type, title))
                                        }
                                    },
                                    onCreatePlaylist = playlistWorkflow::showCreate,
                                    onPlayAlbum = ::playAlbum,
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            MobileRoute.EasterEgg -> {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(padding),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.mysterious_fourth_tab_description),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(32.dp),
                                    )
                                }
                            }

                            MobileRoute.Kamu -> {
                                val roomState by listenTogetherManager.roomState.collectAsState()
                                var kamuStreak by remember { mutableStateOf<AuvoraStreakState?>(null) }
                                LaunchedEffect(database) {
                                    database.historyChanges().collectLatest {
                                        val today =
                                            Clock.System
                                                .now()
                                                .toLocalDateTime(TimeZone.currentSystemDefault())
                                                .date
                                        kamuStreak = database.auvoraStreak(today)
                                    }
                                }
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                ) {
                                    KamuScreen(
                                        onOpenHistory = { open(MobileRoute.History) },
                                        onOpenStatistics = { open(MobileRoute.Statistics) },
                                        onOpenListenTogether = { open(MobileRoute.ListenTogether()) },
                                        // Platform tanpa layar kenali musik
                                        // tidak mengisi callback ini; baris
                                        // Kenali musik jadi no-op di sana.
                                        onOpenRecognition = { onNavigateToRecognition?.invoke() },
                                        onOpenEqualizer = { open(MobileRoute.Settings(initialPage = SettingsPageId.EQUALIZER)) },
                                        // Pengelolaan akun YouTube tinggal di
                                        // Pengaturan (dulu tab Profil).
                                        onManageYouTube = { open(MobileRoute.Settings()) },
                                        // Pengelolaan layanan terhubung
                                        // (termasuk Spotify) di Integrasi.
                                        onManageSpotify = { open(MobileRoute.Integrations) },
                                        streak = kamuStreak,
                                        onSignInYouTube = { open(MobileRoute.Login(isSwitchingChannel = false)) },
                                        // Belum ada layar login Spotify di
                                        // shared UI (WebView-nya hanya ada
                                        // di Android); sementara ini masuk
                                        // ke Integrasi seperti Kelola.
                                        onSignInSpotify = { open(MobileRoute.Integrations) },
                                        onSignOutYouTube = {
                                            scope.launch {
                                                account.logout()
                                                appRevision++
                                                homeViewModel.refresh {}
                                                libraryViewModel.refresh()
                                            }
                                        },
                                        onOpenSettings = { open(MobileRoute.Settings()) },
                                        onOpenAbout = { open(MobileRoute.About) },
                                        listenTogetherSession =
                                            if (inListenTogetherRoom) {
                                                ListenTogetherSessionInfo(
                                                    roomCode = roomState?.roomCode,
                                                    isHost = listenTogetherRole == ListenTogetherRoomRole.HOST,
                                                    participantCount = roomState?.users?.count { it.isConnected } ?: 0,
                                                    trackTitle = roomState?.currentTrack?.title,
                                                )
                                            } else {
                                                null
                                            },
                                    )
                                }
                            }

                            MobileRoute.History -> {
                                MobileHistoryScreen(
                                    bottomContentPadding = playerContentPadding,
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    formatMonth = formatHistoryMonth,
                                    onSongMenu = { menuItem = it to null },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            MobileRoute.Wrapped -> {
                                WrappedScreen(
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onExport = onExportStatistics,
                                    exportLabel = stringResource(Res.string.share),
                                    bottomContentPadding = playerContentPadding,
                                    showBackButton = true,
                                    onHomeCardRetired = { scope.launch { snackbarHostState.showSnackbar(it) } },
                                    onOpenTimeCapsule = { open(MobileRoute.TimeCapsule) },
                                )
                            }

                            MobileRoute.SongJournal -> {
                                SongJournalScreen(
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            MobileRoute.TimeCapsule -> {
                                TimeCapsuleScreen(
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            MobileRoute.Statistics -> {
                                MobileStatisticsScreen(
                                    onError = onSwipeFeedback,
                                    bottomContentPadding = playerContentPadding,
                                    onExport = onExportStatistics,
                                    onExportVideo = onExportRecapVideo,
                                    onItemMenu = { menuItem = it to null },
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onBrowse = { open(MobileRoute.Browse(it)) },
                                    onAlbumClick = { id, title -> open(MobileRoute.Album(id, title)) },
                                    onArtistClick = { id, name -> open(MobileRoute.Artist(id, name)) },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                    onOpenWrapped = { open(MobileRoute.Wrapped) },
                                )
                            }

                            is MobileRoute.ListenTogether -> {
                                MobileListenTogetherScreen(
                                    manager = listenTogetherManager,
                                    initialRoomCode = route.initialRoomCode,
                                    initialBlockedUsers = route.initialBlockedUsers,
                                    onBack = ::back,
                                    onCopyText = { _, text -> scope.launch { clipboard.setText(text) } },
                                    onShareText = playerServices::shareText,
                                    onMessage = onSwipeFeedback,
                                    bottomInset = padding.calculateBottomPadding(),
                                )
                            }

                            MobileRoute.Integrations -> {
                                val integrationPlayback by playbackController.state.collectAsState()
                                SharedIntegrationsScreen(
                                    host =
                                        SharedIntegrationsHost(
                                            platform = SettingsPlatform.IOS,
                                            onClose = ::back,
                                            bottomContentPadding = padding.calculateBottomPadding(),
                                            discordLoginInProgress = account.loginInProgress,
                                            playback =
                                                integrationPlayback.currentSong?.let { song ->
                                                    IntegrationPlaybackState(
                                                        song = song,
                                                        positionMs = integrationPlayback.positionMs,
                                                        durationMs = integrationPlayback.durationMs,
                                                        isPlaying = integrationPlayback.isPlaying,
                                                    )
                                                },
                                            onMessage = onSwipeFeedback,
                                            listenTogetherManager = listenTogetherManager,
                                            onCopyText = { _, text -> scope.launch { clipboard.setText(text) } },
                                            onShareText = playerServices::shareText,
                                            onStartDiscordLogin = { session ->
                                                account.startDiscordLogin(session)
                                                tryOpenUrl(session.authorizeUrl) { opened ->
                                                    if (!opened) account.failDiscordLogin(session)
                                                }
                                            },
                                            onOpenUrl = ::openUrl,
                                        ),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            is MobileRoute.Settings -> {
                                val iconError = stringResource(Res.string.error_unknown)
                                val appIcons = rememberIosAppIconActions { onSwipeFeedback(iconError) }
                                val systemDefaultLabel = stringResource(Res.string.app_language_system)
                                val deviceLanguageLabel = stringResource(Res.string.device_language)
                                val languageChoices =
                                    remember(contentLanguageChoices, systemDefaultLabel) {
                                        listOf(SettingsChoice(GlobalYouTube.SYSTEM, systemDefaultLabel)) + contentLanguageChoices
                                    }
                                val countryChoices =
                                    remember(contentCountryChoices, systemDefaultLabel) {
                                        listOf(SettingsChoice(GlobalYouTube.SYSTEM, systemDefaultLabel)) + contentCountryChoices
                                    }
                                val lyricsLanguageChoices =
                                    remember(languageChoices, deviceLanguageLabel) {
                                        listOf(SettingsChoice("device", deviceLanguageLabel)) + languageChoices.drop(1)
                                    }
                                SharedSettingsScreen(
                                    SharedSettingsHost(
                                        platform = SettingsPlatform.IOS,
                                        lyricsPreview = { modifier -> PlayerLyricsSettingsPreview(playerViewModel, modifier) },
                                        initialPage = route.initialPage,
                                        isAudioProcessingAvailable = playerState.isAudioProcessingAvailable,
                                        onClose = ::back,
                                        onOpenArtist = { open(MobileRoute.Artist(it, "")) },
                                        onSeedColorSelected = { appRevision++ },
                                        onClearSearchHistory = searchViewModel::clearSearchHistory,
                                        availablePages =
                                            buildSet {
                                                addAll(
                                                    listOf(
                                                        SettingsPageId.APPEARANCE,
                                                        SettingsPageId.FONTS,
                                                        SettingsPageId.PLAYER,
                                                        SettingsPageId.CONTENT,
                                                        SettingsPageId.LYRICS,
                                                        SettingsPageId.PRIVACY,
                                                        SettingsPageId.PLAYER_STYLE,
                                                        SettingsPageId.PLAYER_ARTWORK,
                                                        SettingsPageId.MINI_PLAYER_STYLE,
                                                        SettingsPageId.LYRICS_SOURCES,
                                                        SettingsPageId.LYRICS_AI_TRANSLATION,
                                                        SettingsPageId.LYRICS_ROMANIZATION,
                                                        SettingsPageId.HIDDEN_HOME_ITEMS,
                                                        SettingsPageId.HIDDEN_LIBRARY_ITEMS,
                                                        SettingsPageId.BLOCKED_ARTISTS,
                                                        SettingsPageId.BLOCKED_SONGS,
                                                        SettingsPageId.STORAGE,
                                                        SettingsPageId.BACKUP_RESTORE,
                                                        SettingsPageId.ABOUT,
                                                        SettingsPageId.DISCORD,
                                                        SettingsPageId.LAST_FM,
                                                        SettingsPageId.LISTEN_BRAINZ,
                                                    ),
                                                )
                                                if (Settings.shared.devtoolsUnlocked) {
                                                    add(SettingsPageId.DEVTOOLS)
                                                }
                                            },
                                        externalPages = setOf(SettingsPageId.ABOUT),
                                        storageSummary =
                                            if (storageTotalBytes != null && storageFreeBytes != null) {
                                                stringResource(
                                                    Res.string.settings_storage_summary,
                                                    formatFileSize(storageTotalBytes),
                                                    formatFileSize(storageFreeBytes),
                                                )
                                            } else {
                                                stringResource(Res.string.calculating)
                                            },
                                        fontPrimaryActions =
                                            rememberIosFontActions(
                                                chooseTitle = stringResource(Res.string.app_font_import_custom),
                                                chooseDescription = stringResource(Res.string.app_font_picker_desc),
                                                resetTitle = stringResource(Res.string.app_font_reset),
                                                resetDescription = stringResource(Res.string.app_font_reset_description),
                                                onImportResult = { appRevision++ },
                                            ),
                                        privacyDiagnosticActions =
                                            listOf(
                                                rememberIosLogExportAction(
                                                    title = stringResource(Res.string.export_logs),
                                                    description = stringResource(Res.string.settings_diagnostic_logging_description),
                                                ),
                                            ),
                                        pageContent = { page, _, _ ->
                                            when (page) {
                                                SettingsPageId.DEVTOOLS -> {
                                                    var devtoolsEnabled by remember { mutableStateOf(true) }
                                                    Column(
                                                        Modifier
                                                            .fillMaxSize()
                                                            .verticalScroll(rememberScrollState())
                                                            .padding(bottom = LocalSettingsPageBottomPadding.current),
                                                    ) {
                                                        DevtoolsEnabledSwitch(
                                                            enabled = devtoolsEnabled,
                                                            onEnabledChange = {
                                                                devtoolsEnabled = it
                                                                Settings.shared.setDevtoolsEnabled(it)
                                                            },
                                                        )
                                                        if (devtoolsEnabled) {
                                                            PlaybackEventLogSection(
                                                                formatTimestamp = { Instant.fromEpochMilliseconds(it).toString() },
                                                                onCopy = {
                                                                    scope.launch {
                                                                        clipboard.setText(
                                                                            withContext(Dispatchers.IO) { PlaybackEventLog.exportText() },
                                                                        )
                                                                    }
                                                                },
                                                                onClear = PlaybackEventLog::clear,
                                                                modifier = Modifier.padding(bottom = 24.dp),
                                                            )
                                                        }
                                                    }
                                                }

                                                SettingsPageId.STORAGE, SettingsPageId.BACKUP_RESTORE -> {
                                                    val downloadsTitle = stringResource(Res.string.downloaded)
                                                    iosSettingsPageContent(page) {
                                                        open(MobileRoute.SongCollection("downloaded", downloadsTitle))
                                                    }
                                                }

                                                else -> {
                                                }
                                            }
                                        },
                                        onOpenPage = { page ->
                                            when (page) {
                                                SettingsPageId.ABOUT -> open(MobileRoute.About)
                                                SettingsPageId.INTEGRATIONS -> open(MobileRoute.Integrations)
                                                else -> Unit
                                            }
                                        },
                                        hostChoices =
                                            mapOf(
                                                SettingsHostChoice.APP_ICON to appIcons.choices,
                                                SettingsHostChoice.CONTENT_LANGUAGE to languageChoices,
                                                SettingsHostChoice.CONTENT_COUNTRY to countryChoices,
                                                SettingsHostChoice.APP_LANGUAGE to
                                                    listOf(
                                                        SettingsChoice(
                                                            GlobalYouTube.SYSTEM,
                                                            stringResource(Res.string.app_language_system),
                                                        ),
                                                    ) +
                                                    appLanguageChoices,
                                                SettingsHostChoice.LYRICS_TARGET_LANGUAGE to lyricsLanguageChoices,
                                            ),
                                        onHostChoiceSelected = { choice, selected ->
                                            when (choice) {
                                                SettingsHostChoice.APP_ICON -> {
                                                    appIcons.select(selected)
                                                }

                                                SettingsHostChoice.CONTENT_LANGUAGE -> {
                                                    Settings.shared.contentLanguage = selected
                                                }

                                                SettingsHostChoice.CONTENT_COUNTRY -> {
                                                    Settings.shared.contentCountry = selected
                                                }

                                                SettingsHostChoice.LYRICS_TARGET_LANGUAGE -> {
                                                    Settings.shared.lyricsAiTargetLanguage = selected
                                                }

                                                SettingsHostChoice.APP_LANGUAGE -> {
                                                    applyIosAppLanguage(selected)
                                                    appRevision++
                                                }

                                                else -> {}
                                            }
                                            if (
                                                choice == SettingsHostChoice.CONTENT_LANGUAGE ||
                                                choice == SettingsHostChoice.CONTENT_COUNTRY
                                            ) {
                                                GlobalYouTube.applyContentRegion(
                                                    Settings.shared.contentCountry,
                                                    Settings.shared.contentLanguage,
                                                    systemCountry,
                                                    systemLanguage,
                                                )
                                                homeViewModel.refresh {}
                                                libraryViewModel.refresh()
                                            }
                                        },
                                        onSettingChanged = { effect, value ->
                                            if (effect == SettingsChangeEffect.SENTRY) Settings.shared.sentryEnabled = value ?: false
                                            appRevision++
                                            if (effect == SettingsChangeEffect.CONTENT) {
                                                GlobalYouTube.applyContentRegion(
                                                    Settings.shared.contentCountry,
                                                    Settings.shared.contentLanguage,
                                                    systemCountry,
                                                    systemLanguage,
                                                )
                                                homeViewModel.refresh {}
                                                libraryViewModel.refresh()
                                            }
                                        },
                                        onFloatSettingChanged = { effect, value ->
                                            appRevision++
                                            when (effect) {
                                                SettingsChangeEffect.PLAYBACK_SPEED -> playbackController.setPlaybackSpeed(value)
                                                SettingsChangeEffect.PLAYBACK_PITCH -> playbackController.setPlaybackPitch(value)
                                                else -> Unit
                                            }
                                        },
                                    ),
                                    Modifier
                                        .fillMaxSize()
                                        .padding(bottom = padding.calculateBottomPadding())
                                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                                )
                            }

                            is MobileRoute.Login -> {
                                loginContent(
                                    route.isSwitchingChannel,
                                    ::back,
                                    {
                                        back()
                                        appRevision++
                                        homeViewModel.refresh {}
                                        libraryViewModel.refresh()
                                    },
                                    {
                                        back()
                                        open(MobileRoute.TokenLogin)
                                    },
                                )
                            }

                            MobileRoute.TokenLogin -> {
                                TokenLoginScreen(
                                    onNavigateBack = {
                                        back()
                                        homeViewModel.refresh {}
                                        libraryViewModel.refresh()
                                    },
                                    bottomContentPadding = padding.calculateBottomPadding(),
                                )
                            }

                            MobileRoute.About -> {
                                AboutScreen(
                                    logo = painterResource(Res.drawable.logo),
                                    appName = stringResource(Res.string.app_name),
                                    onNavigateBack = ::back,
                                    bottomInset = padding.calculateBottomPadding(),
                                    onDevtoolsUnlocked = {
                                        Settings.shared.devtoolsUnlocked = true
                                        appRevision++
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            is MobileRoute.Browse -> {
                                MobileBrowseScreen(
                                    bottomContentPadding = playerContentPadding,
                                    model =
                                        remember(
                                            detailStates,
                                            entry,
                                        ) { detailStates.entry(checkNotNull(entry)).browse(route.destination) },
                                    destination = route.destination,
                                    currentSongId = remember(playbackController) { derivedStateOf { playerState.currentSong?.id } },
                                    isPlaying = remember(playbackController) { derivedStateOf { playerState.isPlaying } },
                                    onBack = ::back,
                                    onItemClick = { item, queue ->
                                        when (item) {
                                            is SongItem -> playbackController.play(item, queue)
                                            is EpisodeItem -> playbackController.play(item.toSongItem(), queue)
                                            else -> openItem(item)
                                        }
                                    },
                                    onSongMenu = { menuItem = it to null },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            is MobileRoute.LocalShelf -> {
                                MobileLocalShelfScreen(
                                    bottomContentPadding = playerContentPadding,
                                    model = remember(detailStates, entry) { detailStates.entry(checkNotNull(entry)).shelf(route.section) },
                                    title = route.section.title,
                                    currentSongId = remember(playbackController) { derivedStateOf { playerState.currentSong?.id } },
                                    isPlaying = remember(playbackController) { derivedStateOf { playerState.isPlaying } },
                                    isItemEnabled = isHomeItemEnabled,
                                    onArtistClick = { open(MobileRoute.Artist(it, "")) },
                                    onAlbumClick = { open(MobileRoute.Album(it, "")) },
                                    onAlbumPlay = ::playAlbum,
                                    onBack = ::back,
                                    onItemClick = { item, queue ->
                                        when (item) {
                                            is SongItem -> playbackController.play(item, queue)
                                            is EpisodeItem -> playbackController.play(item.toSongItem(), queue)
                                            else -> openItem(item)
                                        }
                                    },
                                    onSongMenu = { menuItem = it to null },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            is MobileRoute.SongCollection -> {
                                MobileSongCollectionScreen(
                                    bottomContentPadding = playerContentPadding,
                                    onDownload = downloadSongs,
                                    onRemoveDownloads = removeDownloads,
                                    onAddToPlaylist = playlistWorkflow::select,
                                    onSwipeFeedback = onSwipeFeedback,
                                    type = route.type,
                                    title = route.title,
                                    localPlaylistId = route.localPlaylistId,
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onMoreOptions = { menuItem = it to null },
                                    onSongMenu = { song, remove, removeLabel ->
                                        menuItem = song to remove
                                        menuRemoveLabel = removeLabel
                                    },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            MobileRoute.SpotifyCollection -> {
                                SpotifyCollectionScreen(
                                    onBack = ::back,
                                    onOpenPlaylist = { playlist ->
                                        open(
                                            MobileRoute.SpotifyPlaylist(
                                                id = playlist.id,
                                                title = playlist.name,
                                                coverUrl = playlist.coverUrl,
                                                trackCount = playlist.trackCount,
                                            ),
                                        )
                                    },
                                    onOpenAccountSettings = { open(MobileRoute.Integrations) },
                                    onMessage = onSwipeFeedback,
                                    bottomContentPadding = playerContentPadding,
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            is MobileRoute.SpotifyPlaylist -> {
                                SpotifyPlaylistDetailScreen(
                                    playlistId = route.id,
                                    title = route.title,
                                    coverUrl = route.coverUrl,
                                    trackCount = route.trackCount,
                                    onBack = ::back,
                                    onOpenAccountSettings = { open(MobileRoute.Integrations) },
                                    onMessage = onSwipeFeedback,
                                    bottomContentPadding = playerContentPadding,
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            is MobileRoute.Album -> {
                                MobileAlbumScreen(
                                    bottomContentPadding = playerContentPadding,
                                    loader = remember(detailStates, entry) { detailStates.entry(checkNotNull(entry)).album(route.id) },
                                    onSwipeFeedback = onSwipeFeedback,
                                    onDownload = downloadSongs,
                                    onAddToPlaylist = playlistWorkflow::select,
                                    albumId = route.id,
                                    fallbackTitle = route.title,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onArtistClick = { open(MobileRoute.Artist(it, "")) },
                                    onAlbumClick = { open(MobileRoute.Album(it, "")) },
                                    onMoreOptions = { menuItem = it to null },
                                    onSongMenu = { menuItem = it to null },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                    downloadedSongIds = downloadedSongIds,
                                )
                            }

                            is MobileRoute.Artist -> {
                                val detail = remember(detailStates, entry) { detailStates.entry(checkNotNull(entry)) }
                                MobileArtistScreen(
                                    loader = remember(detail) { detail.artist(route.id, database) },
                                    database = database,
                                    subscription = detail.subscription,
                                    onError = onSwipeFeedback,
                                    onAbout = { artist, titles -> open(MobileRoute.AboutArtist(artist, titles)) },
                                    artistId = route.id,
                                    fallbackTitle = route.name,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onItemClick = ::openItem,
                                    onSongMenu = { menuItem = it to null },
                                    onBrowse = { open(MobileRoute.Browse(it)) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            is MobileRoute.AboutArtist -> {
                                Box(Modifier.fillMaxSize().padding(routePadding)) {
                                    MobileAboutArtistScreen(route, onBack = ::back, bottomContentPadding = playerContentPadding)
                                }
                            }

                            is MobileRoute.Playlist -> {
                                if (route.id.startsWith("MPSP")) {
                                    MobilePodcastScreen(
                                        bottomContentPadding = playerContentPadding,
                                        podcastId = route.id,
                                        fallbackTitle = route.title,
                                        database = database,
                                        playbackController = playbackController,
                                        onSaveError = onSwipeFeedback,
                                        onBack = ::back,
                                        onShare = { scope.launch { clipboard.setText(it) } },
                                        onSongMenu = { menuItem = it to null },
                                        onChannelClick = { open(MobileRoute.Artist(it, "")) },
                                        modifier = Modifier.fillMaxSize().padding(routePadding),
                                    )
                                } else if (route.id.isLikedMusicPlaylistId()) {
                                    MobileSongCollectionScreen(
                                        bottomContentPadding = playerContentPadding,
                                        onDownload = downloadSongs,
                                        onRemoveDownloads = removeDownloads,
                                        onAddToPlaylist = playlistWorkflow::select,
                                        onSwipeFeedback = onSwipeFeedback,
                                        type = "liked",
                                        title = route.title.ifBlank { likedSongsName },
                                        localPlaylistId = null,
                                        database = database,
                                        playbackController = playbackController,
                                        onBack = ::back,
                                        onMoreOptions = { menuItem = it to null },
                                        onSongMenu = { song, remove, removeLabel ->
                                            menuItem = song to remove
                                            menuRemoveLabel = removeLabel
                                        },
                                        modifier = Modifier.fillMaxSize().padding(routePadding),
                                    )
                                } else {
                                    MobilePlaylistScreen(
                                        bottomContentPadding = playerContentPadding,
                                        onDownload = downloadSongs,
                                        onAddToPlaylist = playlistWorkflow::select,
                                        database = database,
                                        onSwipeFeedback = onSwipeFeedback,
                                        playlistId = route.id,
                                        fallbackTitle = route.title,
                                        playbackController = playbackController,
                                        onBack = ::back,
                                        onArtistClick = { open(MobileRoute.Artist(it, "")) },
                                        onMoreOptions = { menuItem = it to null },
                                        onEdit = { playlistEditor.show(it, deleting = false) },
                                        onSongMenu = { menuItem = it to null },
                                        modifier = Modifier.fillMaxSize().padding(routePadding),
                                    )
                                }
                            }

                            is MobileRoute.Podcast -> {
                                MobilePodcastScreen(
                                    bottomContentPadding = playerContentPadding,
                                    podcastId = route.id,
                                    fallbackTitle = route.title,
                                    database = database,
                                    playbackController = playbackController,
                                    onSaveError = onSwipeFeedback,
                                    onBack = ::back,
                                    onShare = { scope.launch { clipboard.setText(it) } },
                                    onSongMenu = { menuItem = it to null },
                                    onChannelClick = { open(MobileRoute.Artist(it, "")) },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }
                        }
                    }

                    SwipeBackLayout(
                        enabled = routeStack.isNotEmpty(),
                        onBack = ::back,
                        previousContent = { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) },
                    ) {
                        val navigationMotion = rememberNavigationMotion()
                        NavSharedTransitionLayout {
                            AnimatedContent(
                                targetState = Triple(routeStack.size, routeStack.lastOrNull(), currentRoute),
                                transitionSpec = { navigationMotion.transition() },
                                label = "mobileNavigation",
                            ) { (_, entry, route) ->
                                NavigationDestination(route.motionScreen, this) { RenderRoute(route, entry) }
                            }
                        }
                    }
                }
            }

            PopupContent(menuItem) { (item, removeFromPlaylist) ->
                MobileItemMenu(
                    item = item,
                    onShowSongDetails = { detailsSong = it },
                    onError = onSwipeFeedback,
                    removeFromPlaylist = removeFromPlaylist,
                    removeLabel = menuRemoveLabel,
                    onRenamePlaylist = { playlistEditor.show(it, deleting = false) },
                    onDeletePlaylist = { playlistEditor.show(it, deleting = true) },
                    database = database,
                    playbackController = playbackController,
                    playerSession = playerSession,
                    listenTogetherManager = listenTogetherManager,
                    downloadedSongIds = downloadedSongIds,
                    onDownloadSong = { song -> downloadSongs(listOf(song)) },
                    onRemoveDownloads = removeDownloads,
                    onDownloadSongs = downloadSongs,
                    onDownloadPlaylist = { id -> reportDownloads(Res.plurals.queued_downloads) { onDownloadPlaylist(id) } },
                    onRemovePlaylistDownloads = { id, ids ->
                        reportDownloads(Res.plurals.removed_downloads) { onRemovePlaylistDownloads(id, ids) }
                    },
                    onDismiss = {
                        menuItem = null
                        menuRemoveLabel = null
                    },
                    onOpenJournal = { journalSong = it },
                    onAddToPlaylist = playlistWorkflow::select,
                    onOpenItem = ::openItem,
                    onOpenArtist = { open(MobileRoute.Artist(it, "")) },
                    onOpenAlbum = { id, title -> open(MobileRoute.Album(id, title)) },
                    onCopyText = { text -> scope.launch { clipboard.setText(text) } },
                    onShareText = playerServices::shareText,
                    scope = scope,
                )
            }

            PopupContent(journalSong) { song ->
                SongJournalEditorSheet(
                    song = song,
                    database = database,
                    onDismiss = { journalSong = null },
                    onOpenTimeline = {
                        journalSong = null
                        open(MobileRoute.SongJournal)
                    },
                )
            }

            PopupContent(detailsSong) { song ->
                val state by playbackController.state.collectAsState()
                MobileSongDetailsSheet(
                    state = state,
                    song = song,
                    database = database,
                    onDismiss = { detailsSong = null },
                )
            }
            MobilePlaylistEditDialog(playlistEditor)

            PopupContent(videoLookup.failedVideoId) { videoId ->
                AlertDialog(
                    onDismissRequest = videoLookup::dismissFailure,
                    title = { Text(stringResource(Res.string.error)) },
                    text = { Text(stringResource(Res.string.playback_error_unable_to_play_link)) },
                    confirmButton = {
                        TextButton(
                            onClick = { playVideo(videoId) },
                            shapes = ButtonDefaults.shapes(),
                        ) { Text(stringResource(Res.string.retry)) }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = videoLookup::dismissFailure,
                            shapes = ButtonDefaults.shapes(),
                        ) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

            if (playlistWorkflow.song != null || playlistWorkflow.creating || playlistWorkflow.duplicate != null) {
                MobilePlaylistActions(playlistWorkflow, database)
            }

            YouTubeSyncSnackbar(snackbarHostState)
            PopupVisibility(visible = YouTubeSessionState.showExpiredSessionNotice.collectAsState().value) {
                AlertDialog(
                    onDismissRequest = YouTubeSessionState::dismissExpiredSessionNotice,
                    title = { Text(stringResource(Res.string.youtube_session_expired_title)) },
                    text = { Text(stringResource(Res.string.youtube_session_expired_message)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                YouTubeSessionState.dismissExpiredSessionNotice()
                                open(MobileRoute.Login(isSwitchingChannel = false))
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.action_login))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = YouTubeSessionState::dismissExpiredSessionNotice, shapes = ButtonDefaults.shapes()) {
                            Text(stringResource(Res.string.action_not_now))
                        }
                    },
                )
            }
            PopupVisibility(
                visible =
                    ScrobbleSessions.showLastFmExpiredNotice.collectAsState().value &&
                        !YouTubeSessionState.showExpiredSessionNotice.collectAsState().value,
            ) {
                AlertDialog(
                    onDismissRequest = ScrobbleSessions::dismissLastFmExpiredNotice,
                    title = { Text(stringResource(Res.string.lastfm_session_expired_title)) },
                    text = { Text(stringResource(Res.string.lastfm_session_expired_description)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                ScrobbleSessions.dismissLastFmExpiredNotice()
                                open(MobileRoute.Settings(initialPage = SettingsPageId.LAST_FM))
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.action_login))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = ScrobbleSessions::dismissLastFmExpiredNotice, shapes = ButtonDefaults.shapes()) {
                            Text(stringResource(Res.string.action_not_now))
                        }
                    },
                )
            }

            PopupVisibility(visible = showContinuePlaybackPrompt) {
                AlertDialog(
                    onDismissRequest = {
                        Settings.shared.pendingContinuePlayback = false
                        showContinuePlaybackPrompt = false
                    },
                    title = { Text(stringResource(Res.string.continue_playback_title)) },
                    text = {
                        Text(
                            stringResource(
                                Res.string.continue_playback_message,
                                playerState.currentSong?.title.orEmpty(),
                            ),
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                Settings.shared.pendingContinuePlayback = false
                                showContinuePlaybackPrompt = false
                                if (!playerState.isPlaying) {
                                    playbackController.togglePlayPause()
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.play))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                Settings.shared.pendingContinuePlayback = false
                                showContinuePlaybackPrompt = false
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.action_not_now))
                        }
                    },
                )
            }

            if (playbackState.currentSong != null && miniPlayerBounds != null && currentRoute != MobileRoute.Wrapped) {
                var playerRootOffset by remember { mutableStateOf(Offset.Zero) }
                BoxWithConstraints(
                    Modifier.fillMaxSize().onGloballyPositioned { playerRootOffset = it.positionInRoot() },
                ) {
                    val density = LocalDensity.current
                    val playerWidth = maxWidth
                    val collapsedBounds = miniPlayerBounds!!
                    val collapsedBound = maxHeight - with(density) { (collapsedBounds.top - playerRootOffset.y).toDp() }
                    val collapsedLeft = with(density) { (collapsedBounds.left - playerRootOffset.x).toDp() }.coerceIn(0.dp, playerWidth)
                    val collapsedRight =
                        (playerWidth - with(density) { (collapsedBounds.right - playerRootOffset.x).toDp() }).coerceIn(0.dp, playerWidth)
                    val sheetState =
                        rememberBottomSheetState(
                            dismissedBound = 0.dp,
                            collapsedBound = collapsedBound.coerceIn(0.dp, maxHeight),
                            expandedBound = maxHeight,
                            initialAnchor = COLLAPSED_ANCHOR,
                        )
                    LaunchedEffect(sheetState) {
                        snapshotFlow { sheetState.targetAnchor }.drop(1).collect { anchor ->
                            showPlayer = anchor == EXPANDED_ANCHOR
                        }
                    }
                    LaunchedEffect(showPlayer) {
                        if (showPlayer && sheetState.targetAnchor != EXPANDED_ANCHOR) {
                            sheetState.expandSoft()
                        } else if (!showPlayer && sheetState.targetAnchor != COLLAPSED_ANCHOR) {
                            sheetState.collapseSoft()
                        }
                    }
                    SideEffect { playerSheetSettled = sheetState.isSettledExpanded }
                    DisposableEffect(Unit) {
                        onDispose {
                            playerSheetSettled = false
                            playerSheetCoversSnackbars = false
                        }
                    }
                    val playerPlatform =
                        remember(
                            database,
                            downloadSongs,
                            removeDownloads,
                            listenTogetherManager,
                            touchExplorationEnabled,
                            lyricsShareAction,
                        ) {
                            MobilePlayerPlatform(
                                database,
                                downloadSongs,
                                removeDownloads,
                                playlistWorkflow::select,
                                listenTogetherManager,
                                touchExplorationEnabled,
                                lyricsShareAction,
                                onOpenJournal = { journalSong = it },
                            )
                        }
                    val playerUiState by playerViewModel.uiState.collectAsState()
                    val expandedPlayerVisible by remember(sheetState) {
                        derivedStateOf { sheetState.progress > 0f && !sheetState.isCollapsed }
                    }
                    SideEffect { playerSheetCoversSnackbars = expandedPlayerVisible }
                    IosPlayerVisibilityEffect(
                        expandedPlayerVisible = expandedPlayerVisible,
                        lyricsVisible = playerUiState.isLyricsVisible,
                        lyricsFullscreenVisible = playerUiState.isLyricsVisible && playerUiState.isLyricsExpanded,
                        isPlaying = playerUiState.isPlaying,
                    )
                    CompositionLocalProvider(
                        LocalContentObscured provides false,
                        LocalPlayerSession provides playerSession,
                        LocalPlayerPlatform provides playerPlatform,
                    ) {
                        BottomSheet(
                            state = sheetState,
                            modifier =
                                Modifier.drawWithContent {
                                    val bottom =
                                        if (sheetState.progress <= 0f) {
                                            collapsedBounds.bottom - playerRootOffset.y
                                        } else {
                                            size.height
                                        }
                                    clipRect(bottom = bottom.coerceIn(0f, size.height)) {
                                        this@drawWithContent.drawContent()
                                    }
                                },
                            collapsedHeaderHeight = miniPlayerHeight,
                            isCollapsedContentClickable = false,
                            preserveContentWhenCollapsed = true,
                            morphCollapsedContainer = true,
                            collapsedContent = {
                                val miniPlayerActive = !sheetState.isExpanded
                                val positionMs = playerSession.currentPosition.collectWhilePlayerActive(miniPlayerActive)
                                val song = playbackState.currentSong
                                val isLiked = SongLikeState.isLikedAsState(song.id)
                                val artist = song.artists.firstOrNull { !it.id.isNullOrBlank() }
                                val artistId = artist?.id
                                val isArtistSubscribed = rememberArtistSubscription(database, artistId)
                                val subscribedMessage = stringResource(Res.string.subscribed_to_artist, artist?.displayName.orEmpty())
                                val subscriptionError = stringResource(Res.string.error_occurred)
                                Box(
                                    Modifier.absolutePadding(
                                        left = collapsedLeft,
                                        right = collapsedRight,
                                    ),
                                ) {
                                    MiniPlayer(
                                        isActive = miniPlayerActive,
                                        song = song,
                                        isPlaying = playbackState.isPlaying,
                                        isLoading = playbackState.isLoading,
                                        positionMs = { positionMs.value },
                                        durationMs = playbackState.durationMs,
                                        isLiked = isLiked,
                                        onLike = { SongLikeState.toggleLike(song) },
                                        artistId = artistId,
                                        isArtistSubscribed = isArtistSubscribed,
                                        onSubscribeToggle =
                                            if (artistId != null) {
                                                {
                                                    toggleArtistSubscription(
                                                        scope,
                                                        database,
                                                        GlobalYouTubeRepository.instance,
                                                        artistId,
                                                        artist.displayName,
                                                        onSubscriptionChanged = { subscribed ->
                                                            if (subscribed) onSwipeFeedback(subscribedMessage)
                                                        },
                                                        onError = { onSwipeFeedback(subscriptionError) },
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                        onAddToPlaylist = { playlistWorkflow.select(song) },
                                        onTogglePlay = playbackController::togglePlayPause,
                                        onSkipNext = playbackController::skipToNext,
                                        onSkipPrevious = playbackController::skipToPrevious,
                                        canSkipNext = !isListenTogetherGuest && playbackController.canSkipNext,
                                        canSkipPrevious = !isListenTogetherGuest && playbackController.canSkipPrevious,
                                        playbackEnabled = !isListenTogetherGuest,
                                        compact = navigationCollapsedEffective,
                                        error =
                                            playbackState.error?.let {
                                                stringResource(
                                                    Res.string.playback_error_no_playable_stream,
                                                )
                                            },
                                        onExpand = { setPlayerVisible(true) },
                                    )
                                }
                            },
                        ) {
                            PlayerScreen(
                                viewModel = playerViewModel,
                                bottomSheetState = sheetState,
                                onClose = { setPlayerVisible(false) },
                                onNavigateToListenTogether = {
                                    showPlayer = false
                                    open(MobileRoute.ListenTogether())
                                },
                                onNavigateToArtist = { artistId ->
                                    showPlayer = false
                                    open(
                                        MobileRoute.Artist(
                                            artistId,
                                            playerState.currentSong
                                                ?.artists
                                                ?.firstOrNull { it.id == artistId }
                                                ?.name ?: "",
                                        ),
                                    )
                                },
                                onNavigateToAlbum = { albumId ->
                                    showPlayer = false
                                    open(
                                        MobileRoute.Album(
                                            albumId,
                                            playerState.currentSong?.album?.name ?: (playerState.currentSong?.title ?: ""),
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    if (expandedPlayerVisible) {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier =
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .windowInsetsPadding(
                                        WindowInsets.statusBars.union(
                                            WindowInsets.displayCutout.only(WindowInsetsSides.Top),
                                        ),
                                    ).padding(top = 12.dp, start = 16.dp, end = 16.dp)
                                    .zIndex(100f),
                        ) { snackbarData ->
                            DynamicNotificationPill(snackbarData)
                        }
                    }
                }
            }
        }
    }
}
