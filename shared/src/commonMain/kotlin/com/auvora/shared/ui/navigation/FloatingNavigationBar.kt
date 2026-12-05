@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.auvora.shared.ui.components.focusOutline
import com.auvora.shared.ui.theme.AuvoraDesign
import com.auvora.shared.ui.theme.AuvoraDimensions
import com.auvora.shared.ui.theme.isLiquidGlass
import com.auvora.shared.ui.theme.liquidGlassBorder
import com.auvora.shared.ui.theme.rememberLiquidGlassColors

val LocalFloatingNavBar = compositionLocalOf { false }

private val FloatingBarHeight = 64.dp
private val FloatingItemHeight = 48.dp
private val FloatingBarShadow = 2.dp

// Jarak geser minimum untuk pindah tab lewat nav bawah.
private val TabSwipeThreshold = 48.dp

/**
 * Geser horizontal pada kontrol nav bawah untuk pindah tab: geser ke arah
 * baca maju (kiri di LTR) ke tab berikut, sebaliknya ke tab sebelumnya.
 * Ketuk tetap berfungsi seperti biasa — detektor hanya bereaksi pada
 * gerakan yang melewati ambang — dan gerakan vertikal tidak dipakai,
 * sehingga scroll daftar di belakangnya tidak terganggu.
 */
@Composable
internal fun <T> Modifier.swipeToSwitchTab(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
): Modifier {
    if (items.size < 2) return this
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val thresholdPx = with(density) { TabSwipeThreshold.toPx() }
    return pointerInput(items, selectedKey, layoutDirection) {
        var totalDrag = 0f
        detectHorizontalDragGestures(
            onDragStart = { totalDrag = 0f },
            onDragEnd = {
                val currentIndex = items.indexOfFirst { it.key == selectedKey }.takeIf { it >= 0 } ?: 0
                val forward = if (layoutDirection == LayoutDirection.Ltr) -totalDrag else totalDrag
                val targetIndex =
                    when {
                        forward > thresholdPx -> (currentIndex + 1).coerceAtMost(items.lastIndex)
                        forward < -thresholdPx -> (currentIndex - 1).coerceAtLeast(0)
                        else -> currentIndex
                    }
                if (targetIndex != currentIndex) onSelect(items[targetIndex].key)
            },
            onDragCancel = { totalDrag = 0f },
            onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
        )
    }
}

@Composable
internal fun <T> FloatingNavigation(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    navigationVisible: Boolean,
    separateKey: T?,
    itemModifier: @Composable (T) -> Modifier,
    onBarHeightChanged: (Dp) -> Unit,
    modifier: Modifier = Modifier,
    // Nav menciut: pil penuh diganti satu tombol bulat berisi ikon tab
    // aktif. Pemilik state (MobileApp/AuvoraApp) yang memutuskan kapan
    // menciut (scroll ke bawah) dan membuka lagi (scroll ke atas / ketuk).
    collapsed: Boolean = false,
    onCollapsedClick: () -> Unit = {},
) {
    val density = LocalDensity.current
    AnimatedVisibility(
        visible = navigationVisible,
        modifier = modifier,
        enter =
            expandVertically(
                animationSpec = AuvoraMotion.spatialSpec(),
                expandFrom = Alignment.Bottom,
            ),
        exit =
            shrinkVertically(
                animationSpec = AuvoraMotion.spatialSpec(),
                shrinkTowards = Alignment.Bottom,
            ),
    ) {
        FloatingNavigationBar(
            items = items,
            selectedKey = selectedKey,
            onSelect = onSelect,
            separateKey = separateKey,
            itemModifier = itemModifier,
            collapsed = collapsed,
            onCollapsedClick = onCollapsedClick,
            modifier =
                Modifier.onSizeChanged { size ->
                    onBarHeightChanged(with(density) { size.height.toDp() })
                },
        )
    }
}

@Composable
private fun <T> FloatingNavigationBar(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    separateKey: T?,
    itemModifier: @Composable (T) -> Modifier,
    modifier: Modifier = Modifier,
    collapsed: Boolean = false,
    onCollapsedClick: () -> Unit = {},
) {
    val selectedItem = items.firstOrNull { it.key == selectedKey } ?: items.firstOrNull()
    if (collapsed && selectedItem != null) {
        // Nav menciut: satu tombol bulat putih berisi ikon tab aktif.
        // Ketuk untuk mengembalikan pil nav penuh; geser horizontal
        // untuk pindah tab.
        Row(
            modifier =
                modifier
                    .wrapContentWidth()
                    .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets)
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                    .swipeToSwitchTab(items = items, selectedKey = selectedKey, onSelect = onSelect),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onCollapsedClick,
                modifier = Modifier.size(AuvoraDimensions.NavigationCollapsedSize).then(itemModifier(selectedItem.key)),
                shape = CircleShape,
                color = AuvoraDesign.Accent,
                contentColor = AuvoraDesign.Ink,
                shadowElevation = FloatingBarShadow,
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = selectedItem.selectedIcon,
                        contentDescription = selectedItem.label,
                    )
                }
            }
        }
        return
    }
    val pillItems = items.filter { it.key != separateKey }
    val separateItem = items.firstOrNull { it.key == separateKey }
    val liquidGlass = isLiquidGlass()
    val glassColors = rememberLiquidGlassColors()

    Row(
        modifier =
            modifier
                .wrapContentWidth()
                .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                .swipeToSwitchTab(items = items, selectedKey = selectedKey, onSelect = onSelect),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.wrapContentWidth().height(FloatingBarHeight),
            shape = CircleShape,
            color = if (liquidGlass) glassColors.surface else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = FloatingBarShadow,
            border = if (liquidGlass) liquidGlassBorder(glassColors) else null,
        ) {
            Row(
                modifier = Modifier.wrapContentWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pillItems.forEach { item ->
                    FloatingNavigationItem(
                        item = item,
                        selected = item.key == selectedKey,
                        onClick = { onSelect(item.key) },
                        modifier = itemModifier(item.key),
                    )
                }
            }
        }

        if (separateItem != null) {
            val selected = separateItem.key == selectedKey
            val container by animateColorAsState(
                if (selected) {
                    AuvoraDesign.Accent
                } else if (liquidGlass) {
                    glassColors.surface
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                label = "floatingSearchContainer",
            )
            val content by animateColorAsState(
                if (selected) AuvoraDesign.Ink else MaterialTheme.colorScheme.onSurface,
                label = "floatingSearchContent",
            )
            Surface(
                onClick = { onSelect(separateItem.key) },
                modifier = Modifier.size(FloatingBarHeight).then(itemModifier(separateItem.key)),
                shape = CircleShape,
                color = container,
                contentColor = content,
                shadowElevation = FloatingBarShadow,
                border = if (liquidGlass && !selected) liquidGlassBorder(glassColors) else null,
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = if (selected) separateItem.selectedIcon else separateItem.icon,
                        contentDescription = separateItem.label,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> FloatingNavigationItem(
    item: AdaptiveNavigationItem<T>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Indikator terpilih adalah aksen putih Auvora di atas tinta — bukan
    // secondaryContainer sistem — supaya tab aktif langsung terbaca sebagai
    // Auvora di mana pun bar mengambang ini muncul. Ikon + label di atas
    // pil aksen memakai tinta gelap.
    val indicator by animateColorAsState(
        if (selected) AuvoraDesign.Accent else AuvoraDesign.Accent.copy(alpha = 0f),
        label = "floatingItemIndicator",
    )
    val contentColor by animateColorAsState(
        if (selected) AuvoraDesign.Ink else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "floatingItemContent",
    )
    Row(
        modifier =
            modifier
                .height(FloatingItemHeight)
                .clip(CircleShape)
                .background(indicator)
                .focusOutline(CircleShape)
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.Tab,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                ).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(AuvoraMotion.effectsSpec()) + expandHorizontally(AuvoraMotion.spatialSpec()),
            exit = fadeOut(AuvoraMotion.effectsSpec()) + shrinkHorizontally(AuvoraMotion.spatialSpec()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = item.selectedIcon, contentDescription = null, tint = contentColor)
                Spacer(Modifier.width(8.dp))
            }
        }
        Text(
            text = item.label,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
