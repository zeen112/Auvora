/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.android.ui.components

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.media3.common.util.UnstableApi
import coil3.imageLoader
import com.auvora.android.LocalListenTogetherManager
import com.auvora.android.LocalPlaylistAdder
import com.auvora.android.playback.LocalPlayerConnection
import com.auvora.android.ui.player.MusicVideoSurface
import com.auvora.android.ui.theme.PlayerColorExtractor
import com.auvora.shared.constants.ModernMiniPlayerHorizontalPadding
import com.auvora.shared.db.MusicDatabase
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.error_occurred
import com.auvora.shared.generated.resources.mute
import com.auvora.shared.generated.resources.next
import com.auvora.shared.generated.resources.pause
import com.auvora.shared.generated.resources.play
import com.auvora.shared.generated.resources.previous
import com.auvora.shared.generated.resources.subscribed_to_artist
import com.auvora.shared.generated.resources.unmute
import com.auvora.shared.listentogether.ListenTogetherRoomRole
import com.auvora.shared.model.SongItem
import com.auvora.shared.model.isLive
import com.auvora.shared.model.previewThumbnailUrl
import com.auvora.shared.playback.interpolatePlaybackPosition
import com.auvora.shared.settings.Settings
import com.auvora.shared.settings.displayName
import com.auvora.shared.state.GlobalYouTubeRepository
import com.auvora.shared.state.SongLikeState
import com.auvora.shared.state.SongMetadataState
import com.auvora.shared.state.rememberArtistSubscription
import com.auvora.shared.state.toggleArtistSubscription
import com.auvora.shared.ui.LocalIsTv
import com.auvora.shared.ui.components.BlurredArtworkBackground
import com.auvora.shared.ui.components.BottomSheetState
import com.auvora.shared.ui.components.CrossfadeArtwork
import com.auvora.shared.ui.components.MiniPlayerActions
import com.auvora.shared.ui.components.PlayerSheetSurface
import com.auvora.shared.ui.components.focusOutline
import com.auvora.shared.ui.components.images.AsyncImage
import com.auvora.shared.ui.components.isLikedAsState
import com.auvora.shared.ui.components.rememberTrackMarquee
import com.auvora.shared.ui.components.sliders.collectPlaybackDisplayState
import com.auvora.shared.ui.components.sliders.progressAtPixel
import com.auvora.shared.ui.design.expressive.components.ExpressiveMiniPlayer
import com.auvora.shared.ui.design.expressive.components.ExpressiveMiniPlayerHeight
import com.auvora.shared.ui.haptics.AuvoraHaptics
import com.auvora.shared.ui.haptics.HapticEvent
import com.auvora.shared.ui.haptics.rememberAuvoraHaptics
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.player.shouldShowMusicVideoSurface
import com.auvora.shared.ui.tv.tvFocusHighlight
import com.auvora.shared.ui.utils.nativeBlurCompat
import com.auvora.shared.ui.utils.supportsNativeBlur
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import timber.log.Timber
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

private val MiniPlayerProgressDiameter = 48.dp

@UnstableApi
@Composable
fun MiniPlayer(
    useDesktopLayout: Boolean,
    modifier: Modifier = Modifier,
    onExpand: () -> Unit = {},
    onDpadExpand: () -> Unit = onExpand,
    bottomSheetState: BottomSheetState? = null,
    cardFocusRequester: FocusRequester? = null,
    // Varian mengecil saat nav bawah menciut (speks definitif): pill 48dp,
    // hanya judul + artis + play/pause + next.
    compact: Boolean = false,
) {
    val playerConnection = LocalPlayerConnection.current ?: return

    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val isPlaying by playerConnection.isPlaying.collectAsState(initial = false)
    val volume by playerConnection.volume.collectAsState(initial = 1f)
    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRole by listenTogetherManager?.role?.collectAsState()
        ?: remember { mutableStateOf(ListenTogetherRoomRole.NONE) }
    val isInListenTogetherRoom by listenTogetherManager?.isInRoom?.collectAsState()
        ?: remember { mutableStateOf(false) }
    val isListenTogetherGuest = isInListenTogetherRoom && listenTogetherRole == ListenTogetherRoomRole.GUEST
    val isMuted = volume <= 0.01f
    val isPlaybackLoading by playerConnection.isPlaybackLoading.collectAsState(initial = false)
    val playbackResource by playerConnection.currentPlaybackResource.collectAsState(initial = null)
    val isLive = currentSong?.isLive == true || playbackResource?.isLive == true
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val miniPlayerActive = bottomSheetState?.isCollapsed != false && lifecycleState == Lifecycle.State.RESUMED
    val isExpressiveMiniPlayer = !useDesktopLayout
    val expressiveProgressEnabled = isExpressiveMiniPlayer && Settings.shared.showExpressiveMiniPlayerProgress
    val progressActive = miniPlayerActive && (!isExpressiveMiniPlayer || expressiveProgressEnabled) && !useDesktopLayout && !isLive
    val progressLengthPx =
        if (expressiveProgressEnabled) {
            (with(LocalDensity.current) { MiniPlayerProgressDiameter.toPx() } * PI).roundToInt()
        } else {
            0
        }
    val duration by playerConnection.duration.collectAsState(initial = 0L)
    val playbackSpeed by playerConnection.playbackSpeedFlow.collectPlaybackDisplayState(progressActive) { it }
    val isCasting by playerConnection.castState.collectPlaybackDisplayState(progressActive) { it.isConnected }
    val interpolationSpeed = if (isCasting) 1f else playbackSpeed
    val isProgressAnimating = progressActive && duration > 0L && isPlaying && !isPlaybackLoading
    val progress =
        key(
            playerConnection,
            currentSong?.id,
            progressActive,
            isLive,
            duration,
            interpolationSpeed,
            isProgressAnimating,
            progressLengthPx,
        ) {
            fun positionProgress(position: Long): Float =
                if (isLive) {
                    1f
                } else if (duration > 0L) {
                    progressAtPixel(position.toFloat() / duration, progressLengthPx)
                } else {
                    0f
                }

            produceState(remember { positionProgress(playerConnection.currentPosition.value) }) {
                if (!progressActive || duration <= 0L) return@produceState
                if (isProgressAnimating) {
                    var sampledPosition = playerConnection.currentPosition.value
                    var sampleFrameNanos = 0L
                    while (true) {
                        withFrameNanos { frameNanos ->
                            val newSample = playerConnection.currentPosition.value
                            if (newSample != sampledPosition || sampleFrameNanos == 0L) {
                                sampledPosition = newSample
                                sampleFrameNanos = frameNanos
                            }
                            value =
                                positionProgress(
                                    interpolatePlaybackPosition(
                                        sampledPositionMs = sampledPosition,
                                        elapsedRealtimeMs = (frameNanos - sampleFrameNanos) / 1_000_000L,
                                        playbackSpeed = interpolationSpeed,
                                        durationMs = duration,
                                    ),
                                )
                        }
                    }
                } else {
                    playerConnection.currentPosition.collect { value = positionProgress(it) }
                }
            }
        }
    val canSkipNext by playerConnection.canSkipNext.collectAsState(initial = false)
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState(initial = false)
    val crossfadeState = if (miniPlayerActive) playerConnection.crossfadeState.collectAsState() else remember { mutableStateOf(null) }
    val isVideoModeActive by playerConnection.isVideoModeActive.collectAsState()
    val isVideoViewerVisible by playerConnection.isVideoViewerVisible.collectAsState()

    if (currentSong == null) return
    val metadataRevision by SongMetadataState.revision.collectAsState()
    val song = remember(currentSong, metadataRevision) { SongMetadataState.apply(currentSong!!) }
    val nextArtworkUrl by remember(crossfadeState, song.id) {
        derivedStateOf {
            val transition = crossfadeState.value ?: return@derivedStateOf null
            if (transition.progress >= 1f) {
                null
            } else if (transition.nextSong.id == song.id) {
                transition.outgoingSong?.previewThumbnailUrl
            } else {
                transition.nextSong.previewThumbnailUrl
            }
        }
    }
    val artworkCrossfadeProgress =
        remember(crossfadeState, song.id) {
            {
                val transition = crossfadeState.value
                if (transition?.nextSong?.id == song.id) 1f - transition.progress else transition?.progress ?: 0f
            }
        }

    val coroutineScope = rememberCoroutineScope()
    val hapticManager = rememberAuvoraHaptics()
    val context = LocalContext.current

    val layoutDirection = LocalLayoutDirection.current
    val dragOffset = remember { mutableStateOf(Offset.Zero) }
    var offsetResetJob by remember { mutableStateOf<Job?>(null) }
    val animationSpec = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow) }

    fun resetDragOffset() {
        offsetResetJob?.cancel()
        val startOffset = dragOffset.value
        offsetResetJob =
            coroutineScope.launch {
                Animatable(0f).animateTo(1f, animationSpec) {
                    dragOffset.value = startOffset * (1f - value)
                }
                dragOffset.value = Offset.Zero
            }
    }

    // At 73 percent sensitivity the multiplier is 1; it ranges from 1.73 at 0 to 0.73 at 100.
    val sensitivityFactor = (173f - Settings.shared.swipeSensitivity) / 100f
    val swipeThreshold = with(LocalDensity.current) { 100.dp.toPx() } * sensitivityFactor

    val marqueeModifier = rememberTrackMarquee(song.id, miniPlayerActive, 10_000L)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(
                    // Tinggi tetap: kapsul 64dp, layout desktop 112dp.
                    // Tidak lagi 48dp saat nav menciut.
                    if (useDesktopLayout) {
                        DesktopMiniPlayerHeight
                    } else {
                        ExpressiveMiniPlayerHeight
                    },
                ).then(
                    if (isExpressiveMiniPlayer) {
                        Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(horizontal = ModernMiniPlayerHorizontalPadding)
                    } else {
                        Modifier
                    },
                ).miniPlayerGestures(
                    layoutDirection = layoutDirection,
                    hapticManager = hapticManager,
                    dragOffset = dragOffset,
                    onDragStart = {
                        offsetResetJob?.cancel()
                        dragOffset.value = Offset.Zero
                    },
                    onResetDragOffset = ::resetDragOffset,
                    swipeThreshold = swipeThreshold,
                    canSkipNext = canSkipNext && !isListenTogetherGuest,
                    canSkipPrevious = canSkipPrevious && !isListenTogetherGuest,
                    onSkipNext = { playerConnection.skipToNext() },
                    onSkipPrevious = { playerConnection.skipToPrevious() },
                ),
    ) {
        if (isExpressiveMiniPlayer) {
            val database: MusicDatabase = koinInject()
            val artist = song.artists.firstOrNull { !it.id.isNullOrBlank() }
            val artistId = artist?.id
            val isArtistSubscribed =
                if (miniPlayerActive && Settings.shared.showExpressiveMiniPlayerSubscribeButton) {
                    rememberArtistSubscription(database, artistId)
                } else {
                    false
                }
            val subscribedMessage = stringResource(Res.string.subscribed_to_artist, artist?.displayName.orEmpty())
            val subscriptionError = stringResource(Res.string.error_occurred)
            val addToPlaylist = LocalPlaylistAdder.current
            ExpressiveMiniPlayer(
                song = song,
                isPlaying = isPlaying,
                isLoading = isPlaybackLoading && miniPlayerActive,
                active = miniPlayerActive,
                onTogglePlay = {
                    hapticManager.perform(HapticEvent.PRESS)
                    if (isListenTogetherGuest) {
                        playerConnection.setVolume(if (volume > 0.01f) 0f else 1f)
                    } else {
                        playerConnection.togglePlayPause()
                    }
                },
                onSkipNext = {
                    hapticManager.perform(HapticEvent.PRESS)
                    playerConnection.skipToNext()
                },
                onSkipPrevious = { playerConnection.skipToPrevious() },
                onExpand = {
                    hapticManager.perform(HapticEvent.PRESS)
                    onExpand()
                },
                canSkipNext = canSkipNext && !isListenTogetherGuest,
                canSkipPrevious = canSkipPrevious && !isListenTogetherGuest,
                playbackEnabled = true,
                swipeThresholdPx = swipeThreshold,
                isVisible = true,
                modifier =
                    Modifier
                        .then(if (cardFocusRequester != null) Modifier.focusRequester(cardFocusRequester) else Modifier)
                        .tvFocusHighlight(scale = 1f)
                        .graphicsLayer { translationX = dragOffset.value.x },
                onDpadExpand = {
                    hapticManager.perform(HapticEvent.PRESS)
                    onDpadExpand()
                },
                playbackActionLabel =
                    if (isListenTogetherGuest) {
                        stringResource(
                            if (isMuted) Res.string.unmute else Res.string.mute,
                        )
                    } else {
                        null
                    },
                playbackActionIcon =
                    if (isListenTogetherGuest) {
                        if (isMuted) AuvoraIcons.AutoMirrored.Filled.VolumeOff else AuvoraIcons.AutoMirrored.Filled.VolumeUp
                    } else {
                        null
                    },
                swipeEnabled = false,
                progress = { progress.value },
                progressAvailable = !isLive && duration > 0L,
                compact = compact,
                isLiked = SongLikeState.isLikedAsState(song.id),
                isArtistSubscribed = isArtistSubscribed,
                onLike = { SongLikeState.toggleLike(song) },
                onSubscribeToggle =
                    if (artistId != null) {
                        {
                            toggleArtistSubscription(
                                coroutineScope,
                                database,
                                GlobalYouTubeRepository.instance,
                                artistId,
                                artist.displayName,
                                onSubscriptionChanged = { subscribed ->
                                    if (subscribed) Toast.makeText(context, subscribedMessage, Toast.LENGTH_SHORT).show()
                                },
                                onError = { Toast.makeText(context, subscriptionError, Toast.LENGTH_SHORT).show() },
                            )
                        }
                    } else {
                        null
                    },
                onAddToPlaylist = { addToPlaylist(listOf(song)) },
            )
            return
        }
        MiniPlayerCard(
            currentSong = song,
            modifier = Modifier,
            marqueeModifier = marqueeModifier,
            nextArtworkUrl = nextArtworkUrl,
            active = miniPlayerActive,
            artworkCrossfadeProgress = artworkCrossfadeProgress,
            isPlaying = isPlaying,
            isPlaybackLoading = isPlaybackLoading && miniPlayerActive,
            dragOffset = dragOffset,
            onExpand = {
                hapticManager.perform(HapticEvent.PRESS)
                onExpand()
            },
            onDpadExpand = {
                hapticManager.perform(HapticEvent.PRESS)
                onDpadExpand()
            },
            onTogglePlayPause = {
                hapticManager.toggle(if (isListenTogetherGuest) isMuted else !isPlaying)
                if (isListenTogetherGuest) {
                    playerConnection.setVolume(if (volume > 0.01f) 0f else 1f)
                } else {
                    playerConnection.togglePlayPause()
                }
            },
            canSkipPrevious = canSkipPrevious && !isListenTogetherGuest,
            onSkipPrevious = { playerConnection.skipToPrevious() },
            canSkipNext = canSkipNext && !isListenTogetherGuest,
            onSkipNext = {
                hapticManager.perform(HapticEvent.PRESS)
                playerConnection.skipToNext()
            },
            isListenTogetherGuest = isListenTogetherGuest,
            isMuted = isMuted,
            onLike = { songId ->
                hapticManager.toggle(!SongLikeState.isLiked(songId))
                SongLikeState.toggleLike(song)
            },
            videoPlayer = playerConnection.videoPlayer,
            showVideo =
                shouldShowMusicVideoSurface(
                    isVideoModeActive = isVideoModeActive,
                    isVideoViewerVisible = isVideoViewerVisible,
                    hasVideo = playbackResource?.hasVideo == true,
                    presentationAllowed =
                        Settings.shared.playVideosInMiniPlayer &&
                            miniPlayerActive,
                ),
            focusRequester = cardFocusRequester,
        )
    }
}

private fun Modifier.miniPlayerGestures(
    layoutDirection: LayoutDirection,
    hapticManager: AuvoraHaptics,
    dragOffset: MutableState<Offset>,
    onDragStart: () -> Unit,
    onResetDragOffset: () -> Unit,
    swipeThreshold: Float,
    canSkipNext: Boolean,
    canSkipPrevious: Boolean,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
) = pointerInput(layoutDirection, swipeThreshold, canSkipNext, canSkipPrevious) {
    var accumulatedX = 0f

    detectHorizontalDragGestures(
        onDragStart = {
            accumulatedX = 0f
            onDragStart()
        },
        onDragCancel = {
            onResetDragOffset()
        },
        onHorizontalDrag = { change, dragAmount ->
            val adjustedDragAmount =
                if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
            val tryingToSwipeRight = adjustedDragAmount > 0
            val tryingToSwipeLeft = adjustedDragAmount < 0
            val allowLeft = tryingToSwipeLeft && canSkipNext
            val allowRight = tryingToSwipeRight && canSkipPrevious

            val canReturnToCenter =
                (tryingToSwipeRight && !canSkipPrevious && dragOffset.value.x < 0) ||
                    (tryingToSwipeLeft && !canSkipNext && dragOffset.value.x > 0)

            if (allowLeft || allowRight || canReturnToCenter) {
                accumulatedX += adjustedDragAmount
                dragOffset.value = Offset(accumulatedX, 0f)
                change.consume()
            }
        },
        onDragEnd = {
            onHorizontalDragEnd(
                currentOffset = dragOffset.value.x,
                swipeThreshold = swipeThreshold,
                hapticManager = hapticManager,
                canSkipNext = canSkipNext,
                canSkipPrevious = canSkipPrevious,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
            )
            onResetDragOffset()
        },
    )
}

private fun onHorizontalDragEnd(
    currentOffset: Float,
    swipeThreshold: Float,
    hapticManager: AuvoraHaptics,
    canSkipNext: Boolean,
    canSkipPrevious: Boolean,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
) {
    if (currentOffset.absoluteValue > swipeThreshold) {
        if (currentOffset > 0 && canSkipPrevious) {
            Timber.tag("Haptics").d("Trigger MiniPlayer swipe previous")
            hapticManager.perform(HapticEvent.CONFIRM)
            onSkipPrevious()
        } else if (currentOffset < 0 && canSkipNext) {
            Timber.tag("Haptics").d("Trigger MiniPlayer swipe next")
            hapticManager.perform(HapticEvent.CONFIRM)
            onSkipNext()
        }
    }
}

@UnstableApi
@Composable
internal fun MiniPlayerCard(
    // Kartu ini hanya dipakai untuk layout desktop (bar 112dp); mini player
    // ponsel selalu memakai kapsul Expressive.
    currentSong: SongItem,
    modifier: Modifier = Modifier,
    marqueeModifier: Modifier,
    nextArtworkUrl: String? = null,
    artworkCrossfadeProgress: () -> Float = { 0f },
    active: Boolean = true,
    isPlaying: Boolean,
    isPlaybackLoading: Boolean,
    dragOffset: State<Offset>,
    onExpand: () -> Unit,
    onDpadExpand: () -> Unit,
    canSkipPrevious: Boolean,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    canSkipNext: Boolean,
    onSkipNext: () -> Unit,
    isListenTogetherGuest: Boolean,
    isMuted: Boolean,
    onLike: (songId: String) -> Unit,
    videoPlayer: androidx.media3.common.Player?,
    showVideo: Boolean,
    focusRequester: FocusRequester?,
) {
    val miniPlayerBlurRadiusPx = with(LocalDensity.current) { 60.dp.toPx() }
    val previousLabel = stringResource(Res.string.previous)
    val nextLabel = stringResource(Res.string.next)
    val isTv = LocalIsTv.current
    val artworkUrl = currentSong.previewThumbnailUrl
    val useBlurMiniPlayer =
        Settings.shared.miniPlayerBackgroundStyle == "BLURRED_ARTWORK" && artworkUrl != null
    val useGradientMiniPlayer =
        Settings.shared.miniPlayerBackgroundStyle == "GRADIENT" && artworkUrl != null
    val useSolidBlackMiniPlayer = Settings.shared.miniPlayerBackgroundStyle == "SOLID_BLACK"
    val context = LocalContext.current
    var gradientColors by remember(artworkUrl) { mutableStateOf<List<Color>>(emptyList()) }
    LaunchedEffect(artworkUrl, useGradientMiniPlayer, active) {
        if (!useGradientMiniPlayer) {
            gradientColors = emptyList()
        } else if (active) {
            gradientColors =
                try {
                    PlayerColorExtractor.extractColors(context, context.imageLoader, artworkUrl, Color.Black)?.gradient.orEmpty()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    emptyList()
                }
        }
    }
    val backgroundColor = if (useSolidBlackMiniPlayer) Color.Black else MaterialTheme.colorScheme.surfaceContainer
    val contentColor =
        if (useSolidBlackMiniPlayer || useGradientMiniPlayer || useBlurMiniPlayer) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryContentColor = contentColor.copy(alpha = 0.7f)
    val buttonBorderColor = contentColor.copy(alpha = 0.3f)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedScale =
        animateFloatAsState(
            targetValue = if (isPressed) 0.98f else 1f,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "miniPlayerScale",
        )

    // Kartu desktop: sudut persegi, tinggi tetap 112dp.
    val cornerRadius = 0.dp

    PlayerSheetSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .height(DesktopMiniPlayerHeight)
                .graphicsLayer {
                    translationX = dragOffset.value.x
                    scaleX = animatedScale.value
                    scaleY = animatedScale.value
                }.clip(RoundedCornerShape(cornerRadius))
                .then(if (!isTv && focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .focusProperties { canFocus = !isTv }
                .testTag("mini_player_card")
                .focusOutline(RoundedCornerShape(cornerRadius), borderWidth = 4.dp)
                .semantics { selected = isFocused }
                .onPreviewKeyEvent { event ->
                    if (isFocused && event.type == KeyEventType.KeyUp && (event.key == Key.Enter || event.key == Key.DirectionCenter)) {
                        onDpadExpand()
                        true
                    } else {
                        false
                    }
                }.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onExpand,
                ).semantics {
                    customActions =
                        buildList {
                            if (canSkipPrevious) {
                                add(
                                    CustomAccessibilityAction(previousLabel) {
                                        onSkipPrevious()
                                        true
                                    },
                                )
                            }
                            if (canSkipNext) {
                                add(
                                    CustomAccessibilityAction(nextLabel) {
                                        onSkipNext()
                                        true
                                    },
                                )
                            }
                        }
                },
        cornerRadius = cornerRadius,
        elevation = 8.dp,
        color = backgroundColor,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (useBlurMiniPlayer) {
                if (!supportsNativeBlur()) {
                    BlurredArtworkBackground(
                        url = artworkUrl,
                        modifier = Modifier.matchParentSize(),
                        blurRadiusPx = miniPlayerBlurRadiusPx,
                        crossfade = true,
                    )
                } else {
                    AsyncImage(
                        url = artworkUrl,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .matchParentSize()
                                .nativeBlurCompat(miniPlayerBlurRadiusPx),
                        contentScale = ContentScale.Crop,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .background(
                                Color.Black.copy(alpha = 0.45f),
                            ),
                )
            }

            if (useGradientMiniPlayer) {
                val colors =
                    if (gradientColors.isNotEmpty()) {
                        gradientColors
                    } else {
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainer,
                            MaterialTheme.colorScheme.surfaceContainer,
                        )
                    }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(colors),
                        ).background(Color.Black.copy(alpha = 0.15f)),
                )
            }

            val subscribeDatabase: MusicDatabase = koinInject()
            val subscribeArtist = currentSong.artists.firstOrNull { !it.id.isNullOrBlank() }
            val subscribeArtistId = subscribeArtist?.id
            val isArtistSubscribed =
                if (active && Settings.shared.showMiniPlayerSubscribeButton) {
                    rememberArtistSubscription(subscribeDatabase, subscribeArtistId)
                } else {
                    false
                }
            val subscribeScope = rememberCoroutineScope()
            val subscribeHaptics = rememberAuvoraHaptics()
            val subscribedMessage = stringResource(Res.string.subscribed_to_artist, subscribeArtist?.displayName.orEmpty())
            val subscriptionError = stringResource(Res.string.error_occurred)
            val addToPlaylist = LocalPlaylistAdder.current

            MiniPlayerContent(
                active = active,
                currentSong = currentSong,
                marqueeModifier = marqueeModifier,
                artworkUrl = artworkUrl,
                nextArtworkUrl = nextArtworkUrl,
                artworkCrossfadeProgress = artworkCrossfadeProgress,
                isPlaying = isPlaying,
                isPlaybackLoading = isPlaybackLoading,
                contentColor = contentColor,
                secondaryContentColor = secondaryContentColor,
                buttonBorderColor = buttonBorderColor,
                onTogglePlayPause = onTogglePlayPause,
                isListenTogetherGuest = isListenTogetherGuest,
                isMuted = isMuted,
                onLike = onLike,
                onAddToPlaylist = { addToPlaylist(listOf(currentSong)) },
                artistId = subscribeArtistId,
                isArtistSubscribed = isArtistSubscribed,
                onSubscribeToggle =
                    if (subscribeArtistId != null) {
                        {
                            subscribeHaptics.toggle(!isArtistSubscribed)
                            toggleArtistSubscription(
                                subscribeScope,
                                subscribeDatabase,
                                GlobalYouTubeRepository.instance,
                                subscribeArtistId,
                                subscribeArtist.displayName,
                                onSubscriptionChanged = { subscribed ->
                                    if (subscribed) Toast.makeText(context, subscribedMessage, Toast.LENGTH_SHORT).show()
                                },
                                onError = { Toast.makeText(context, subscriptionError, Toast.LENGTH_SHORT).show() },
                            )
                        }
                    } else {
                        null
                    },
                videoPlayer = videoPlayer,
                showVideo = showVideo,
            )
        }
    }
}

@Composable
private fun MiniPlayerContent(
    active: Boolean,
    modifier: Modifier = Modifier,
    currentSong: SongItem,
    marqueeModifier: Modifier,
    artworkUrl: String?,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    isPlaying: Boolean,
    isPlaybackLoading: Boolean,
    contentColor: Color,
    secondaryContentColor: Color,
    buttonBorderColor: Color,
    onTogglePlayPause: () -> Unit,
    isListenTogetherGuest: Boolean,
    isMuted: Boolean,
    onLike: (songId: String) -> Unit,
    onAddToPlaylist: () -> Unit,
    artistId: String?,
    isArtistSubscribed: Boolean,
    onSubscribeToggle: (() -> Unit)?,
    videoPlayer: androidx.media3.common.Player?,
    showVideo: Boolean,
) {
    // MiniPlayerCard hanya dipakai untuk layout desktop; satu-satunya isi
    // yang tersisa adalah konten desktop. Varian Modern/Vintage dihapus
    // bersama mode mini player-nya (kapsul satu-satunya mode).
    DesktopMiniPlayerContent(
        song = currentSong,
        isPlaying = isPlaying,
        isLoading = isPlaybackLoading,
        isGuest = isListenTogetherGuest,
        isMuted = isMuted,
        active = active,
        onTogglePlayPause = onTogglePlayPause,
        marqueeModifier = marqueeModifier,
        contentColor = contentColor,
        secondaryContentColor = secondaryContentColor,
        modifier = modifier,
        artwork = {
            if (showVideo) {
                MusicVideoSurface(
                    player = videoPlayer,
                    artworkUrl = artworkUrl,
                    fillContainer = true,
                    showControls = false,
                    modifier = Modifier.size(48.dp),
                )
            } else {
                CrossfadeArtwork(
                    currentUrl = artworkUrl,
                    nextUrl = nextArtworkUrl,
                    progress = artworkCrossfadeProgress,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                    animate = active,
                )
            }
        },
        actions = {
            MiniPlayerActions(
                isLiked = SongLikeState.isLikedAsState(currentSong.id),
                isArtistSubscribed = isArtistSubscribed,
                onAddToPlaylist = onAddToPlaylist,
                onLike = { onLike(currentSong.id) },
                onSubscribeToggle = onSubscribeToggle.takeIf { artistId != null },
                borderColor = buttonBorderColor,
                contentColor = secondaryContentColor,
            )
        },
    )
}
