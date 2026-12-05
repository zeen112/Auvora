/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.auvora.shared.constants.MiniPlayerHeight
import com.auvora.shared.constants.ModernMiniPlayerHorizontalPadding
import com.auvora.shared.constants.modernMiniPlayerHeight
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.loading
import com.auvora.shared.generated.resources.next
import com.auvora.shared.generated.resources.pause
import com.auvora.shared.generated.resources.play
import com.auvora.shared.generated.resources.previous
import com.auvora.shared.model.SongItem
import com.auvora.shared.model.isLive
import com.auvora.shared.model.isVideoSong
import com.auvora.shared.model.previewThumbnailUrl
import com.auvora.shared.settings.MiniPlayerType
import com.auvora.shared.settings.Settings
import com.auvora.shared.settings.displayName
import com.auvora.shared.ui.components.images.AsyncImage
import com.auvora.shared.ui.design.expressive.components.ExpressiveMiniPlayer
import com.auvora.shared.ui.haptics.playPause
import com.auvora.shared.ui.haptics.rememberAuvoraHaptics
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.navigation.AuvoraMotion
import com.auvora.shared.ui.theme.AuvoraDesign
import com.auvora.shared.ui.theme.AuvoraDimensions
import com.auvora.shared.ui.theme.LiquidGlassCardRadius
import com.auvora.shared.ui.theme.getGradientColors
import com.auvora.shared.ui.theme.isLiquidGlass
import com.auvora.shared.ui.theme.liquidGlassBorder
import com.auvora.shared.ui.theme.rememberArtworkSeedColor
import com.auvora.shared.ui.theme.rememberLiquidGlassColors
import com.auvora.shared.ui.theme.rememberReducedMotion
import com.auvora.shared.ui.utils.artworkBlur
import com.auvora.shared.ui.utils.supportsNativeBlur
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue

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
     * Varian mengecil untuk dipakai saat nav bawah menciut: pill 48dp,
     * cover bulat 36dp, judul + artis, dan hanya tombol play/pause
     * lingkaran putih + next. Aksi suka/langganan disembunyikan.
     */
    compact: Boolean = false,
) {
    val haptics = rememberAuvoraHaptics()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val active = isActive && lifecycleState == Lifecycle.State.RESUMED
    if (Settings.shared.miniPlayerType == MiniPlayerType.EXPRESSIVE) {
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
        return
    }
    val isModern = Settings.shared.miniPlayerType == MiniPlayerType.MODERN
    val isVideoSong = song.isVideoSong
    // Cover bulat berputar seperti piringan saat lagu diputar; berhenti
    // (snap ke sudut simetri) saat jeda atau saat reduced motion aktif.
    // Video memakai sampul persegi statis, jadi rotasi hanya untuk lagu.
    val coverRotation =
        rememberArtworkShapeRotation(
            spinning = active && isPlaying,
            motionEnabled = !rememberReducedMotion(),
        )
    // In Liquid Glass mode the classic mini player floats like the modern one:
    // a slim glass card with side margins instead of a full-width bar.
    val liquidGlass = isLiquidGlass()
    val cornerRadius =
        when {
            isModern -> modernMiniPlayerHeight(LocalDensity.current) / 2
            liquidGlass -> LiquidGlassCardRadius
            else -> 16.dp
        }

    val bgStyle = Settings.shared.miniPlayerBackgroundStyle
    val useSolidBlack = bgStyle == "SOLID_BLACK"
    val useBlur = bgStyle == "BLURRED_ARTWORK" && song.thumbnail != null
    val useGradient = bgStyle == "GRADIENT"
    val baseSeedColor = MaterialTheme.colorScheme.primary
    val artworkSeedColor = if (useGradient && active) rememberArtworkSeedColor(song.thumbnail) else null
    val effectiveSeedColor = artworkSeedColor ?: baseSeedColor
    val gradientColors = remember(effectiveSeedColor) { getGradientColors(effectiveSeedColor) }

    val glassColors = rememberLiquidGlassColors()
    val backgroundColor =
        if (liquidGlass && !useSolidBlack && !useBlur && !useGradient) {
            glassColors.surface
        } else if (useSolidBlack) {
            Color.Black
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    val contentColor = if (useSolidBlack || useBlur || useGradient) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryContentColor = if (useBlur) contentColor else contentColor.copy(alpha = 0.7f)
    val buttonBorderColor = contentColor.copy(alpha = 0.25f)

    val layoutDirection = LocalLayoutDirection.current
    val playbackAction = stringResource(if (isPlaying) Res.string.pause else Res.string.play)
    val coroutineScope = rememberCoroutineScope()
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var returnAnimation by remember { mutableStateOf<Job?>(null) }
    val sensitivityFactor = (173f - Settings.shared.swipeSensitivity.coerceIn(0f, 100f)) / 100f
    val swipeThreshold = with(LocalDensity.current) { 80.dp.toPx() } * sensitivityFactor
    val progress = { if (durationMs > 0L) (positionMs().toFloat() / durationMs).coerceIn(0f, 1f) else 0f }
    val horizontalPadding =
        when {
            isModern -> ModernMiniPlayerHorizontalPadding
            liquidGlass -> 12.dp
            else -> 0.dp
        }

    PlayerSheetSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .height(
                    if (compact) {
                        AuvoraDimensions.MiniPlayerCompactHeight
                    } else if (isModern) {
                        modernMiniPlayerHeight(LocalDensity.current)
                    } else {
                        MiniPlayerHeight
                    },
                ).padding(horizontal = horizontalPadding)
                .graphicsLayer {
                    translationX = dragOffsetX
                }.pointerInput(canSkipNext, canSkipPrevious, layoutDirection, swipeThreshold) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            returnAnimation?.cancel()
                            dragOffsetX = 0f
                        },
                        onDragEnd = {
                            val logicalOffset = if (layoutDirection == LayoutDirection.Rtl) -dragOffsetX else dragOffsetX
                            if (logicalOffset < -swipeThreshold && canSkipNext) {
                                onSkipNext()
                            } else if (logicalOffset > swipeThreshold && canSkipPrevious) {
                                onSkipPrevious()
                            }
                            returnAnimation?.cancel()
                            returnAnimation =
                                coroutineScope.launch {
                                    Animatable(dragOffsetX).animateTo(
                                        targetValue = 0f,
                                        animationSpec = AuvoraMotion.miniPlayerReturnSpec(),
                                    ) {
                                        dragOffsetX = value
                                    }
                                }
                        },
                        onDragCancel = {
                            returnAnimation?.cancel()
                            returnAnimation =
                                coroutineScope.launch {
                                    Animatable(dragOffsetX).animateTo(0f, AuvoraMotion.miniPlayerReturnSpec()) { dragOffsetX = value }
                                }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            dragOffsetX += dragAmount
                            change.consume()
                        },
                    )
                },
        onClick = onExpand,
        cornerRadius = cornerRadius,
        // Ronde 2: bayangan lebih tipis — miniplayer mengambang tenang,
        // bukan lempeng yang menonjol.
        elevation = 4.dp,
        color = backgroundColor,
        border =
            if (liquidGlass) {
                liquidGlassBorder(glassColors)
            } else {
                BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                )
            },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (useBlur) {
                if (!supportsNativeBlur()) {
                    BlurredArtworkBackground(
                        url = song.previewThumbnailUrl,
                        modifier = Modifier.fillMaxSize(),
                        blurRadiusPx = with(LocalDensity.current) { 24.dp.toPx() },
                        crossfade = true,
                    )
                } else {
                    AsyncImage(
                        url = song.previewThumbnailUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().artworkBlur(24.dp, backgroundColor),
                        contentScale = ContentScale.Crop,
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                )
            } else if (useGradient) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(gradientColors))
                            .background(Color.Black.copy(alpha = 0.2f)),
                )
            }

            if (isModern) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = if (compact) 0.dp else 8.dp),
                ) {
                    val trackColor = buttonBorderColor.copy(alpha = 0.2f)
                    // Cincin progres memakai aksen Auvora dalam mode kaca —
                    // progres adalah aksen aktif.
                    val primaryColor = if (liquidGlass) AuvoraDesign.Accent else MaterialTheme.colorScheme.primary
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(if (compact) 40.dp else 48.dp)
                                .drawWithCache {
                                    val strokeWidthPx = 3.dp.toPx()
                                    val inset = strokeWidthPx / 2
                                    val outline =
                                        Path().apply {
                                            addRoundRect(
                                                RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(6.dp.toPx())),
                                                direction = Path.Direction.Clockwise,
                                            )
                                        }
                                    val measure = PathMeasure().apply { setPath(outline, false) }
                                    val playedOutline = Path()
                                    onDrawWithContent {
                                        drawContent()
                                        if (isVideoSong) {
                                            drawPath(outline, trackColor, style = Stroke(strokeWidthPx))
                                            playedOutline.reset()
                                            measure.getSegment(0f, measure.length * progress(), playedOutline)
                                            drawPath(playedOutline, primaryColor, style = Stroke(strokeWidthPx, cap = StrokeCap.Round))
                                        } else {
                                            val diameter = size.minDimension - strokeWidthPx
                                            val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
                                            val arcSize = Size(diameter, diameter)

                                            drawArc(
                                                color = trackColor,
                                                startAngle = 0f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokeWidthPx),
                                            )
                                            drawArc(
                                                color = primaryColor,
                                                startAngle = -90f,
                                                sweepAngle = 360f * progress(),
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                                            )
                                        }
                                    }
                                }.clip(if (isVideoSong) RoundedCornerShape(6.dp) else CircleShape)
                                .semantics { contentDescription = playbackAction }
                                .clickable(enabled = playbackEnabled, role = Role.Button, onClick = {
                                    haptics.toggle(!isPlaying)
                                    onTogglePlay()
                                }),
                    ) {
                        AsyncImage(
                            url = song.previewThumbnailUrl,
                            contentDescription = null,
                            modifier =
                                if (isVideoSong) {
                                    Modifier.size(38.dp).clip(RoundedCornerShape(6.dp))
                                } else {
                                    Modifier
                                        .size(if (compact) AuvoraDimensions.MiniPlayerCompactCoverSize else 38.dp)
                                        .clip(CircleShape)
                                        .graphicsLayer { rotationZ = coverRotation.value }
                                },
                            contentScale = ContentScale.Crop,
                        )

                        if (isLoading && active) {
                            val loadingText = stringResource(Res.string.loading)
                            LoadingIndicator(
                                modifier = Modifier.size(24.dp).semantics { contentDescription = loadingText },
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else if (!isPlaying) {
                            Box(
                                modifier =
                                    (
                                        if (isVideoSong) {
                                            Modifier.size(38.dp).clip(RoundedCornerShape(6.dp))
                                        } else {
                                            Modifier.size(38.dp).clip(CircleShape)
                                        }
                                    ).background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AuvoraIcons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // Judul + artis tidak memakai marquee: teks panjang
                        // dipotong rapi dengan elipsis, bukan digulir
                        // sehingga potongan tengah string tampak terbelah.
                        Text(
                            text = song.title,
                            color = contentColor,
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Text(
                            text = song.artists.joinToString { it.displayName }.takeIf { it.isNotBlank() } ?: "",
                            color = secondaryContentColor,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Varian mengecil menyembunyikan aksi suka/langganan:
                    // hanya judul + artis dan tombol putar/next yang tersisa.
                    if (!compact) {
                        MiniPlayerActions(
                            isLiked = isLiked,
                            isArtistSubscribed = isArtistSubscribed,
                            onAddToPlaylist = onAddToPlaylist,
                            onLike = onLike,
                            onSubscribeToggle = onSubscribeToggle.takeIf { artistId != null },
                            borderColor = buttonBorderColor,
                            contentColor = secondaryContentColor,
                        )
                    }
                }
            } else {
                Row(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = if (compact) 0.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Cover bulat yang berputar saat lagu diputar (piringan).
                    AsyncImage(
                        url = song.previewThumbnailUrl,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(
                                    if (compact) {
                                        AuvoraDimensions.MiniPlayerCompactCoverSize
                                    } else {
                                        AuvoraDimensions.MiniPlayerCoverSize
                                    },
                                ).clip(CircleShape)
                                .graphicsLayer { rotationZ = if (isVideoSong) 0f else coverRotation.value },
                        contentScale = ContentScale.Crop,
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // Tanpa marquee, seperti varian modern di atas:
                        // judul + artis satu baris dengan elipsis.
                        Text(
                            text = song.title,
                            color = contentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = song.artists.joinToString { it.displayName }.takeIf { it.isNotBlank() } ?: "",
                            color = secondaryContentColor,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Tombol putar/jeda: lingkaran putih dengan ikon
                        // gelap — tombol utama spek definitif.
                        IconButton(
                            onClick = {
                                haptics.playPause(isPlaying)
                                onTogglePlay()
                            },
                            enabled = playbackEnabled,
                            modifier = Modifier.size(AuvoraDimensions.MiniPlayerPlayButtonSize),
                            colors =
                                IconButtonDefaults.iconButtonColors(
                                    containerColor = Color.White,
                                    contentColor = AuvoraDesign.Ink,
                                    disabledContainerColor = Color.White.copy(alpha = 0.38f),
                                    disabledContentColor = AuvoraDesign.Ink.copy(alpha = 0.38f),
                                ),
                            shapes = IconButtonDefaults.shapes(shape = CircleShape),
                        ) {
                            if (isLoading && active) {
                                val loadingText = stringResource(Res.string.loading)
                                LoadingIndicator(
                                    modifier = Modifier.size(24.dp).semantics { contentDescription = loadingText },
                                    color = AuvoraDesign.Ink,
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) AuvoraIcons.Rounded.Pause else AuvoraIcons.Rounded.PlayArrow,
                                    contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                                    tint = AuvoraDesign.Ink,
                                    modifier = Modifier.size(AuvoraDimensions.MiniPlayerPlayIconSize),
                                )
                            }
                        }

                        IconButton(
                            onClick = onSkipNext,
                            enabled = canSkipNext,
                            colors =
                                IconButtonDefaults.iconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                imageVector = AuvoraIcons.Rounded.SkipNext,
                                contentDescription = stringResource(Res.string.next),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                val progressColor = if (liquidGlass) AuvoraDesign.Accent else MaterialTheme.colorScheme.primary
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(AuvoraDimensions.MiniPlayerProgressThickness)
                            .background(contentColor.copy(alpha = 0.1f))
                            .drawWithContent {
                                drawContent()
                                val width = size.width * progress()
                                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                                drawRect(progressColor, topLeft = Offset(left, 0f), size = Size(width, size.height))
                            },
                )
            }
        }
    }
}
