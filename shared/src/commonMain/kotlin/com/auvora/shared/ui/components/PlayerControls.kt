@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.action_like
import com.auvora.shared.generated.resources.copied
import com.auvora.shared.generated.resources.link_copied_to_clipboard
import com.auvora.shared.generated.resources.loading
import com.auvora.shared.generated.resources.more_options
import com.auvora.shared.generated.resources.next
import com.auvora.shared.generated.resources.previous
import com.auvora.shared.generated.resources.share
import com.auvora.shared.generated.resources.shuffle
import com.auvora.shared.model.RepeatMode
import com.auvora.shared.settings.PlayerBackgroundStyle
import com.auvora.shared.settings.Settings
import com.auvora.shared.ui.LocalIsTv
import com.auvora.shared.ui.haptics.HapticEvent
import com.auvora.shared.ui.haptics.rememberAuvoraHaptics
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.navigation.navigationPopupSource
import com.auvora.shared.ui.theme.AuvoraDesign
import com.auvora.shared.ui.theme.AuvoraGlass
import com.auvora.shared.ui.theme.isLiquidGlass
import com.auvora.shared.ui.theme.rememberAuvoraGlassColors
import com.auvora.shared.ui.tv.tvFocusHighlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

data class PlayerControlAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val checked: Boolean? = null,
    val enabled: Boolean = true,
    val text: String? = null,
    val wide: Boolean = false,
    val trailingText: String? = null,
)

@Composable
internal fun playerInactiveControlContainerColor(): Color {
    val darkTheme = Settings.shared.getCurrentThemeIsDark()
    // Jangan menimpa alpha skema dengan 1f: dalam mode Liquid Glass
    // secondaryContainer sudah translusen (kaca) dan harus tetap begitu.
    val base = MaterialTheme.colorScheme.secondaryContainer
    return base.copy(alpha = base.alpha * if (darkTheme) 0.5f else 1f)
}

internal val LocalPlayerControlBlendMode = compositionLocalOf<BlendMode?> { null }

@Composable
fun Modifier.playerControlBlend(): Modifier {
    val playerBackground = Settings.shared.playerBackgroundStyle
    val darkTheme = Settings.shared.getCurrentThemeIsDark()
    val blendMode = LocalPlayerControlBlendMode.current
    return graphicsLayer {
        this.blendMode =
            blendMode ?: if (playerBackground != PlayerBackgroundStyle.SOLID && darkTheme) BlendMode.Screen else BlendMode.SrcOver
        compositingStrategy = CompositingStrategy.Offscreen
    }
}

@Composable
fun PlayerPrimaryControls(
    isPlaying: Boolean,
    isLoading: Boolean,
    playText: String,
    pauseText: String,
    onSkipPrevious: (() -> Unit)?,
    onTogglePlay: () -> Unit,
    onSkipNext: (() -> Unit)?,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 96.dp,
    sideButtonHeight: Dp? = null,
    showLabels: Boolean = true,
    sideButtonContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    sideButtonContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    // Rombakan kaca total: default tombol play utama (aksen putih / tinta)
    // diganti di badan fungsi dengan lempeng kaca LIQUID + konten aksen —
    // konsisten dengan tombol play mini player. Nilai eksplisit dari
    // pemanggil tetap dipakai apa adanya.
    centerButtonContainerColor: Color = AuvoraDesign.Accent,
    centerButtonContentColor: Color = AuvoraDesign.Ink,
    useRoundedRect: Boolean = false,
    playPauseFocusRequester: FocusRequester? = null,
    previousText: String = stringResource(Res.string.previous),
    nextText: String = stringResource(Res.string.next),
    showLoadingIndicator: Boolean = true,
    // Spek pemutar penuh Auvora: play/pause besar berupa ikon putih polos
    // tanpa lingkaran atau wadah, diapit acak dan ulangi. Hanya dipakai
    // pemutar penuh portrait; pemakaian lain tetap memakai tombol pill.
    barePlayPause: Boolean = false,
    bareContentColor: Color = Color.White,
    onShuffleClick: (() -> Unit)? = null,
    isShuffled: Boolean = false,
    onRepeatClick: (() -> Unit)? = null,
    repeatMode: RepeatMode = RepeatMode.OFF,
) {
    val haptics = rememberAuvoraHaptics()
    if (barePlayPause) {
        BarePlayerPrimaryControls(
            isPlaying = isPlaying,
            isLoading = isLoading,
            showLoadingIndicator = showLoadingIndicator,
            playText = playText,
            pauseText = pauseText,
            onSkipPrevious = onSkipPrevious,
            onTogglePlay = onTogglePlay,
            onSkipNext = onSkipNext,
            contentColor = bareContentColor,
            onShuffleClick = onShuffleClick,
            isShuffled = isShuffled,
            onRepeatClick = onRepeatClick,
            repeatMode = repeatMode,
            previousText = previousText,
            nextText = nextText,
            modifier = modifier,
            playPauseFocusRequester = playPauseFocusRequester,
        )
        return
    }
    val prevInteractionSource = remember { MutableInteractionSource() }
    val nextInteractionSource = remember { MutableInteractionSource() }
    val playPauseInteractionSource = remember { MutableInteractionSource() }

    // Tombol play/pause utama: lempeng kaca LIQUID saat kaca hidup, pil
    // putih solid saat kaca mati (Auvalys bawaan) — konsisten dengan tombol
    // play mini player. Warna yang diteruskan eksplisit oleh pemanggil
    // (mis. desktop) tetap dihormati.
    val glassColors = rememberAuvoraGlassColors()
    val glassOn = isLiquidGlass()
    val effectiveCenterContainerColor =
        if (glassOn && centerButtonContainerColor == AuvoraDesign.Accent) glassColors.surfaceStrong else centerButtonContainerColor
    val effectiveCenterContentColor =
        if (glassOn && centerButtonContentColor == AuvoraDesign.Ink) MaterialTheme.colorScheme.primary else centerButtonContentColor

    val isPrevPressed by prevInteractionSource.collectIsPressedAsState()
    val isNextPressed by nextInteractionSource.collectIsPressedAsState()
    val isPlayPausePressed by playPauseInteractionSource.collectIsPressedAsState()

    val compactFactor = if (buttonHeight < 48.dp) 0.55f else 1f
    val playPauseWeight by animateFloatAsState(
        targetValue =
            (
                if (isPlayPausePressed) {
                    2.2f
                } else if (isPrevPressed || isNextPressed) {
                    1.3f
                } else {
                    1.9f
                }
            ) * compactFactor,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "playPauseWeight",
    )
    val backButtonWeight by animateFloatAsState(
        targetValue =
            if (isPrevPressed) {
                0.9f
            } else if (isPlayPausePressed) {
                0.4f
            } else if (isNextPressed) {
                0.5f
            } else {
                0.6f
            },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "backButtonWeight",
    )
    val nextButtonWeight by animateFloatAsState(
        targetValue =
            if (isNextPressed) {
                0.9f
            } else if (isPlayPausePressed) {
                0.4f
            } else if (isPrevPressed) {
                0.5f
            } else {
                0.6f
            },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "nextButtonWeight",
    )

    val effectiveSideButtonHeight = sideButtonHeight ?: buttonHeight
    val isCompact = buttonHeight < 52.dp
    val minPlayWidth =
        if (buttonHeight < 40.dp) {
            44.dp
        } else if (buttonHeight < 48.dp) {
            80.dp
        } else if (isCompact) {
            100.dp
        } else {
            160.dp
        }
    val sideShape = RoundedCornerShape(effectiveSideButtonHeight / 2)
    val playShape =
        if (useRoundedRect) {
            RoundedCornerShape(16.dp)
        } else if (isCompact) {
            if (isPlaying) RoundedCornerShape(14.dp) else RoundedCornerShape(28.dp)
        } else {
            if (isPlaying) RoundedCornerShape(20.dp) else RoundedCornerShape(48.dp)
        }
    val iconSize = if (isCompact) 20.dp else 24.dp
    val loadingText = stringResource(Res.string.loading)

    Row(
        modifier = modifier.wrapContentWidth(Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        FilledTonalButton(
            onClick = { onSkipPrevious?.invoke() },
            enabled = onSkipPrevious != null,
            shapes = ButtonDefaults.shapes(shape = sideShape),
            interactionSource = prevInteractionSource,
            colors =
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = sideButtonContainerColor.copy(alpha = 0.8f),
                    contentColor = sideButtonContentColor,
                ),
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
            modifier =
                Modifier
                    .height(effectiveSideButtonHeight)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .weight(backButtonWeight)
                    .tvFocusHighlight(sideShape, scale = 1f)
                    .playerControlBlend(),
        ) {
            Icon(AuvoraIcons.Rounded.SkipPrevious, previousText, modifier = Modifier.size(iconSize))
        }

        Spacer(Modifier.width(if (isCompact) 6.dp else 8.dp))

        FilledTonalButton(
            onClick = {
                haptics.toggle(!isPlaying)
                onTogglePlay()
            },
            shapes = ButtonDefaults.shapes(shape = playShape),
            interactionSource = playPauseInteractionSource,
            colors =
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = effectiveCenterContainerColor,
                    contentColor = effectiveCenterContentColor,
                ),
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
            modifier =
                Modifier
                    .height(buttonHeight)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .widthIn(min = minPlayWidth)
                    .weight(playPauseWeight)
                    .tvFocusHighlight(playShape, scale = 1f, color = effectiveCenterContentColor)
                    .then(
                        if (playPauseFocusRequester != null) {
                            Modifier.focusRequester(playPauseFocusRequester)
                        } else {
                            Modifier
                        },
                    ),
        ) {
            if (isLoading && showLoadingIndicator) {
                LoadingIndicator(
                    modifier =
                        Modifier.size(if (isCompact) 20.dp else 28.dp).semantics {
                            contentDescription = loadingText
                        },
                    color = LocalContentColor.current,
                )
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = if (isCompact) 0.dp else 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (isPlaying) AuvoraIcons.Rounded.Pause else AuvoraIcons.Rounded.PlayArrow,
                        if (showLabels) {
                            null
                        } else if (isPlaying) {
                            pauseText
                        } else {
                            playText
                        },
                        modifier =
                            Modifier.size(
                                if (isCompact) {
                                    20.dp
                                } else if (showLabels) {
                                    28.dp
                                } else {
                                    IconButtonDefaults.largeIconSize
                                },
                            ),
                    )
                    if (showLabels) {
                        val playPauseText = if (isPlaying) pauseText else playText
                        val labelEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                        val labelSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntSize>()
                        Spacer(Modifier.width(if (isCompact) 6.dp else 10.dp))
                        AnimatedContent(
                            targetState = playPauseText,
                            modifier =
                                Modifier.weight(1f, fill = false).clearAndSetSemantics {
                                    text = AnnotatedString(playPauseText)
                                },
                            transitionSpec = {
                                (fadeIn(labelEffectsSpec) togetherWith fadeOut(labelEffectsSpec))
                                    .using(SizeTransform { _, _ -> labelSpatialSpec })
                            },
                            contentAlignment = Alignment.Center,
                            label = "playPauseLabel",
                        ) { labelText ->
                            Text(
                                labelText,
                                style =
                                    (if (isCompact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleLarge).copy(
                                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                                    ),
                                autoSize =
                                    if (isCompact) {
                                        null
                                    } else {
                                        TextAutoSize.StepBased(
                                            minFontSize = MaterialTheme.typography.labelSmall.fontSize,
                                            maxFontSize = MaterialTheme.typography.titleLarge.fontSize,
                                        )
                                    },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.width(if (isCompact) 6.dp else 8.dp))

        FilledTonalButton(
            onClick = { onSkipNext?.invoke() },
            enabled = onSkipNext != null,
            shapes = ButtonDefaults.shapes(shape = sideShape),
            interactionSource = nextInteractionSource,
            colors =
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = sideButtonContainerColor.copy(alpha = 0.85f),
                    contentColor = sideButtonContentColor,
                ),
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
            modifier =
                Modifier
                    .height(effectiveSideButtonHeight)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .weight(nextButtonWeight)
                    .tvFocusHighlight(sideShape, scale = 1f)
                    .playerControlBlend(),
        ) {
            Icon(AuvoraIcons.Rounded.SkipNext, nextText, modifier = Modifier.size(iconSize))
        }
    }
}

/**
 * Baris kontrol pemutar penuh spek Auvora: acak, sebelumnya, play/pause
 * besar berupa ikon putih polos tanpa wadah, berikutnya, ulangi. Ikon
 * aktif (acak/ulangi menyala) memakai aksen supaya statusnya terbaca.
 */
@Composable
private fun BarePlayerPrimaryControls(
    isPlaying: Boolean,
    isLoading: Boolean,
    showLoadingIndicator: Boolean,
    playText: String,
    pauseText: String,
    onSkipPrevious: (() -> Unit)?,
    onTogglePlay: () -> Unit,
    onSkipNext: (() -> Unit)?,
    contentColor: Color,
    onShuffleClick: (() -> Unit)?,
    isShuffled: Boolean,
    onRepeatClick: (() -> Unit)?,
    repeatMode: RepeatMode,
    previousText: String,
    nextText: String,
    modifier: Modifier = Modifier,
    playPauseFocusRequester: FocusRequester? = null,
) {
    val haptics = rememberAuvoraHaptics()
    val shuffleText = stringResource(Res.string.shuffle)
    val loadingText = stringResource(Res.string.loading)
    // Varian bare memakai lempeng kaca LIQUID yang sama untuk tombol
    // play/pause besar saat kaca hidup; saat kaca mati tetap tanpa wadah
    // (bare). Ukuran 80.dp dan tint ikon tidak berubah.
    val glassColors = rememberAuvoraGlassColors()
    val glassOn = isLiquidGlass()
    Row(
        modifier = modifier.wrapContentWidth(Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (onShuffleClick != null) {
            IconButton(
                onClick = {
                    haptics.toggle(!isShuffled)
                    onShuffleClick()
                },
                modifier = Modifier.size(48.dp).tvFocusHighlight(CircleShape, scale = 1f),
                shapes = IconButtonDefaults.shapes(shape = CircleShape),
            ) {
                Icon(
                    AuvoraIcons.Rounded.Shuffle,
                    contentDescription = shuffleText,
                    tint = if (isShuffled) AuvoraDesign.Accent else contentColor,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        IconButton(
            onClick = { onSkipPrevious?.invoke() },
            enabled = onSkipPrevious != null,
            modifier = Modifier.size(56.dp).tvFocusHighlight(CircleShape, scale = 1f),
            shapes = IconButtonDefaults.shapes(shape = CircleShape),
        ) {
            Icon(
                AuvoraIcons.Rounded.SkipPrevious,
                contentDescription = previousText,
                tint = contentColor,
                modifier = Modifier.size(36.dp),
            )
        }
        IconButton(
            onClick = {
                haptics.toggle(!isPlaying)
                onTogglePlay()
            },
            modifier =
                Modifier
                    .size(80.dp)
                    .background(if (glassOn) glassColors.surfaceStrong else Color.Transparent, CircleShape)
                    .border(AuvoraGlass.border(glassColors), CircleShape)
                    .tvFocusHighlight(CircleShape, scale = 1f)
                    .then(
                        if (playPauseFocusRequester != null) {
                            Modifier.focusRequester(playPauseFocusRequester)
                        } else {
                            Modifier
                        },
                    ),
            shapes = IconButtonDefaults.shapes(shape = CircleShape),
        ) {
            if (isLoading && showLoadingIndicator) {
                LoadingIndicator(
                    modifier =
                        Modifier.size(32.dp).semantics {
                            contentDescription = loadingText
                        },
                    color = contentColor,
                )
            } else {
                Icon(
                    if (isPlaying) AuvoraIcons.Rounded.Pause else AuvoraIcons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) pauseText else playText,
                    tint = contentColor,
                    modifier = Modifier.size(64.dp),
                )
            }
        }
        IconButton(
            onClick = { onSkipNext?.invoke() },
            enabled = onSkipNext != null,
            modifier = Modifier.size(56.dp).tvFocusHighlight(CircleShape, scale = 1f),
            shapes = IconButtonDefaults.shapes(shape = CircleShape),
        ) {
            Icon(
                AuvoraIcons.Rounded.SkipNext,
                contentDescription = nextText,
                tint = contentColor,
                modifier = Modifier.size(36.dp),
            )
        }
        if (onRepeatClick != null) {
            IconButton(
                onClick = {
                    haptics.perform(HapticEvent.PRESS)
                    onRepeatClick()
                },
                modifier = Modifier.size(48.dp).tvFocusHighlight(CircleShape, scale = 1f),
                shapes = IconButtonDefaults.shapes(shape = CircleShape),
            ) {
                Icon(
                    if (repeatMode == RepeatMode.ONE) AuvoraIcons.Rounded.RepeatOne else AuvoraIcons.Rounded.Repeat,
                    contentDescription = repeatContentDescription(repeatMode),
                    tint = if (repeatMode != RepeatMode.OFF) AuvoraDesign.Accent else contentColor,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
fun PlayerLikeShareButtons(
    isLiked: Boolean,
    onLikeClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    groupHeight: Dp = 36.dp,
    buttonWidth: Dp = groupHeight,
    iconSize: Dp = 18.dp,
    onMoreClick: (() -> Unit)? = null,
    isMoreActive: Boolean = false,
    onAltShareClick: ((onCopied: () -> Unit) -> Unit)? = null,
) {
    val isTv = LocalIsTv.current
    val darkTheme = Settings.shared.getCurrentThemeIsDark()

    var isCopied by remember { mutableStateOf(false) }
    var copyAttempt by remember { mutableStateOf(0L) }
    var copyJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val coroutineScope = rememberCoroutineScope()
    var isShiftPressed by remember { mutableStateOf(false) }

    val shareInteractionSource = remember { MutableInteractionSource() }
    val likeInteractionSource = remember { MutableInteractionSource() }
    val hapticFeedback = rememberAuvoraHaptics()

    val linkCopiedDesc = stringResource(Res.string.link_copied_to_clipboard)
    val shareDesc = stringResource(Res.string.share)
    val likeDesc = stringResource(Res.string.action_like)
    val moreDesc = stringResource(Res.string.more_options)

    val triggerCopied = {
        isCopied = true
        copyJob?.cancel()
        copyJob =
            coroutineScope.launch {
                delay(800.milliseconds)
                isCopied = false
            }
    }

    val handleAltShareClick = {
        hapticFeedback.perform(HapticEvent.LONG_PRESS)
        val attempt = ++copyAttempt
        copyJob?.cancel()
        isCopied = false
        if (onAltShareClick != null) {
            onAltShareClick { if (attempt == copyAttempt) triggerCopied() }
        } else {
            onShareClick()
        }
    }

    val handleShareClick = {
        if (isShiftPressed && onAltShareClick != null) {
            handleAltShareClick()
        } else {
            copyAttempt++
            copyJob?.cancel()
            isCopied = false
            onShareClick()
        }
    }

    val buttonColors =
        ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (darkTheme) 0.5f else 1f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    val likeButtonColors =
        ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
        )

    Row(
        modifier = modifier.height(groupHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ButtonGroup(
            overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
            expandedRatio = 1f,
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .height(groupHeight)
                    .playerControlBlend(),
        ) {
            if (!isTv) {
                customItem(
                    buttonGroupContent = {
                        val shareShape = ButtonGroupDefaults.connectedLeadingButtonShape
                        Surface(
                            shape = shareShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier =
                                Modifier
                                    .size(width = buttonWidth, height = groupHeight)
                                    .animateWidth(shareInteractionSource, 12.dp)
                                    .pointerInput(Unit) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                isShiftPressed = event.keyboardModifiers.isShiftPressed
                                            }
                                        }
                                    }.clip(shareShape)
                                    .combinedClickable(
                                        hapticFeedbackEnabled = false,
                                        interactionSource = shareInteractionSource,
                                        indication = ripple(),
                                        onClick = { handleShareClick() },
                                        onLongClick = onAltShareClick?.let { { handleAltShareClick() } },
                                    ).tvFocusHighlight(shareShape, scale = 1f)
                                    .semantics {
                                        contentDescription = if (isCopied) linkCopiedDesc else shareDesc
                                        role = Role.Button
                                        if (onAltShareClick != null) {
                                            onLongClick {
                                                handleAltShareClick()
                                                true
                                            }
                                        }
                                    },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Icon(
                                    if (isCopied) AuvoraIcons.Default.Check else AuvoraIcons.Outlined.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(iconSize),
                                )
                            }
                        }
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    if (isCopied) AuvoraIcons.Default.Check else AuvoraIcons.Outlined.Share,
                                    contentDescription = null,
                                )
                            },
                            text = { Text(if (isCopied) stringResource(Res.string.copied) else stringResource(Res.string.share)) },
                            onClick = {
                                if (isShiftPressed && onAltShareClick != null) {
                                    handleAltShareClick()
                                } else {
                                    handleShareClick()
                                }
                                menuState.dismiss()
                            },
                        )
                    },
                )
            }
            customItem(
                buttonGroupContent = {
                    ToggleButton(
                        checked = isLiked,
                        onCheckedChange = { onLikeClick() },
                        shapes =
                            if (isTv) {
                                ToggleButtonDefaults.shapesFor(groupHeight)
                            } else {
                                ButtonGroupDefaults.connectedTrailingButtonShapes(
                                    checkedShape = ButtonGroupDefaults.connectedTrailingButtonShape,
                                )
                            },
                        contentPadding = PaddingValues(0.dp),
                        colors = likeButtonColors,
                        interactionSource = likeInteractionSource,
                        modifier =
                            Modifier
                                .size(width = buttonWidth, height = groupHeight)
                                .animateWidth(likeInteractionSource, 12.dp)
                                .tvFocusHighlight(
                                    if (isTv) RoundedCornerShape(50) else ButtonGroupDefaults.connectedTrailingButtonShape,
                                    scale = 1f,
                                    color = if (isLiked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                ).semantics { contentDescription = likeDesc },
                    ) {
                        Icon(
                            if (isLiked) AuvoraIcons.Default.Favorite else AuvoraIcons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(iconSize),
                        )
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                if (isLiked) AuvoraIcons.Default.Favorite else AuvoraIcons.Outlined.FavoriteBorder,
                                contentDescription = null,
                            )
                        },
                        text = { Text(stringResource(Res.string.action_like)) },
                        onClick = {
                            onLikeClick()
                            menuState.dismiss()
                        },
                    )
                },
            )
        }

        if (onMoreClick != null) {
            Spacer(Modifier.width(8.dp))
            ToggleButton(
                checked = isMoreActive,
                onCheckedChange = { onMoreClick() },
                shapes =
                    ToggleButtonDefaults.shapesFor(groupHeight),
                contentPadding = PaddingValues(0.dp),
                colors = buttonColors,
                modifier =
                    Modifier
                        .size(buttonWidth, groupHeight)
                        .semantics { contentDescription = moreDesc }
                        .navigationPopupSource(),
            ) {
                Icon(
                    AuvoraIcons.Default.MoreVert,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}
