@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.wrapped

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.wrapped_home_body
import com.auvora.shared.generated.resources.wrapped_home_card_dismissed
import com.auvora.shared.generated.resources.wrapped_home_title
import com.auvora.shared.settings.Settings
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.theme.AuvoraDesign
import com.auvora.shared.ui.theme.AuvoraShapes
import com.auvora.shared.ui.theme.isLiquidGlass
import com.auvora.shared.ui.theme.liquidGlassBorder
import com.auvora.shared.ui.theme.rememberLiquidGlassColors
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

internal fun wrappedHomeCardPending(today: LocalDate): Boolean =
    today.month == Month.DECEMBER && Settings.shared.wrappedCardDismissedYear != today.year

/** The Home card runs from December 3 until it is swiped away or the recap is watched to its last chapter. */
internal fun wrappedHomeCardDue(today: LocalDate): Boolean = wrappedHomeCardPending(today) && today.day >= 3

/**
 * A December Home card announcing this year's Auvora Wrapped. Tapping opens the recap; swiping it away
 * retires it for the year and reports where Wrapped stays available through [onDismissed].
 */
@Composable
fun WrappedHomeCard(
    onClick: () -> Unit,
    onDismissed: (message: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    var dismissed by remember { mutableStateOf(false) }
    if (dismissed || !wrappedHomeCardDue(today)) return
    val message = stringResource(Res.string.wrapped_home_card_dismissed, today.year.toString())
    val state =
        remember {
            SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, positionalThreshold = { it * 0.4f })
        }
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        backgroundContent = {},
        onDismiss = {
            Settings.shared.wrappedCardDismissedYear = today.year
            dismissed = true
            onDismissed(message)
        },
    ) {
        WrappedHomeCardContent(today.year.toString(), onClick)
    }
}

@Composable
private fun WrappedHomeCardContent(
    year: String,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val dark = c.surface.luminance() < 0.5f
    val container = if (dark) c.primaryContainer else c.primaryFixed
    val content = if (dark) c.onPrimaryContainer else c.onPrimaryFixed
    // Lencana tahun memakai aksen Auvora di atas tinta — bukan warna
    // tersier sistem — supaya kartu Wrapped langsung terasa Auvora.
    val badge = AuvoraDesign.Accent
    val onBadge = AuvoraDesign.Ink
    val glass = rememberLiquidGlassColors()
    val liquidGlass = isLiquidGlass()
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = AuvoraShapes.card,
        color = if (liquidGlass) glass.surfaceStrong else container,
        contentColor = content,
        border = if (liquidGlass) liquidGlassBorder(glass) else null,
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                // Lencana tahun statis berbentuk lingkaran aksen —
                // tanpa putaran dan tanpa bentuk starburst yang ramai.
                Box(
                    Modifier
                        .matchParentSize()
                        .background(badge, CircleShape),
                )
                Text(year.takeLast(2), color = onBadge, style = wrappedLabelStyle())
            }
            Column(Modifier.weight(1f)) {
                // Judul 20sp (bukan 24sp) + lencana/jarak yang lebih ramping:
                // "Wrapped 2026-mu sudah tiba" muat 2 baris tanpa terpotong
                // di tengah kata; elipsis tetap jadi pengaman di layar sempit.
                Text(
                    stringResource(Res.string.wrapped_home_title, year),
                    style = wrappedTitleStyle().copy(fontSize = 20.sp, lineHeight = 24.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(stringResource(Res.string.wrapped_home_body), style = MaterialTheme.typography.bodyMedium)
            }
            Icon(AuvoraIcons.AutoMirrored.Filled.ArrowForward, null)
        }
    }
}
