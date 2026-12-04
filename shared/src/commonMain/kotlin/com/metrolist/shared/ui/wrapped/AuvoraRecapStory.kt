/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Recap story view: five full-screen pages (cover, minutes, top
// song, top artist, summary) on the cover-driven Recap palette, with story
// segment progress, big page numbers and fade-and-scale page transitions.
// Sharing still goes through the existing StatisticsShareDialog owned by
// WrappedScreen; this file only renders the story and calls back to it.

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.wrapped

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.db.HistoryStatisticsSnapshot
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.n_album
import com.metrolist.shared.generated.resources.n_artist
import com.metrolist.shared.generated.resources.recap_story
import com.metrolist.shared.generated.resources.statistics_plays
import com.metrolist.shared.generated.resources.statistics_plays_label
import com.metrolist.shared.generated.resources.time_capsule_open
import com.metrolist.shared.generated.resources.wrapped_chapter
import com.metrolist.shared.generated.resources.wrapped_minutes_listened
import com.metrolist.shared.generated.resources.wrapped_share_summary
import com.metrolist.shared.generated.resources.wrapped_summary
import com.metrolist.shared.generated.resources.wrapped_top_artist
import com.metrolist.shared.generated.resources.wrapped_top_song
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.playback.PlaybackController
import com.metrolist.shared.ui.screens.StatisticsUiState
import com.metrolist.shared.ui.screens.statisticsDuration
import com.metrolist.shared.ui.statistics.rememberStatisticsFormatter
import com.metrolist.shared.ui.theme.rememberArtworkSeedColor
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private const val RECAP_STORY_PAGE_MILLIS = 8_000
private const val RECAP_STORY_PAGES = 5

@Composable
fun AuvoraRecapStory(
    state: StatisticsUiState,
    snapshot: HistoryStatisticsSnapshot,
    title: String,
    playbackController: PlaybackController,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onOpenTimeCapsule: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberStatisticsFormatter()
    val topSong = state.tracks.firstOrNull()
    val seed = rememberArtworkSeedColor(topSong?.thumbnailUrl)
    val palette = auvoraRecapPalette(seed)
    val pager = rememberPagerState { RECAP_STORY_PAGES }
    val motionEnabled = wrappedMotionEnabled()
    val scope = rememberCoroutineScope()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    fun moveTo(page: Int) {
        val target = page.coerceIn(0, RECAP_STORY_PAGES - 1)
        scope.launch {
            if (motionEnabled) pager.animateScrollToPage(target, animationSpec = spatialSpec) else pager.scrollToPage(target)
        }
    }

    var held by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    var progressPage by remember { mutableStateOf<Int?>(null) }
    val settledPage = pager.settledPage
    LaunchedEffect(settledPage, held, motionEnabled) {
        if (progressPage != settledPage) {
            progressPage = settledPage
            progress.snapTo(0f)
        }
        // Pages advance on their own like stories; holding still pauses one.
        if (!motionEnabled || held || pager.isScrollInProgress) return@LaunchedEffect
        val remaining = ((1f - progress.value) * RECAP_STORY_PAGE_MILLIS).toInt()
        progress.animateTo(1f, tween(remaining, easing = LinearEasing))
        if (settledPage < RECAP_STORY_PAGES - 1) moveTo(settledPage + 1)
    }

    val density = LocalDensity.current
    val topInset = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    val bottomInset = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val direction = LocalLayoutDirection.current
    Box(
        modifier
            .fillMaxSize()
            .background(palette.backgroundBrush)
            .auvoraRecapGrain(seed = pager.currentPage),
    ) {
        Box(Modifier.matchParentSize().background(auvoraRecapScrim()))
        HorizontalPager(
            state = pager,
            flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = if (motionEnabled) spatialSpec else snap()),
            modifier =
                Modifier.fillMaxSize().pointerInput(pager, motionEnabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        held = true
                        try {
                            val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                            if (up.id != down.id ||
                                up.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis
                            ) {
                                return@awaitEachGesture
                            }
                            if ((up.position - down.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
                            // The leading 30% goes back: the left edge in LTR, the right edge in RTL.
                            val leading =
                                if (direction == LayoutDirection.Ltr) {
                                    down.position.x < size.width * 0.3f
                                } else {
                                    down.position.x > size.width * 0.7f
                                }
                            val target = (pager.currentPage + if (leading) -1 else 1).coerceIn(0, RECAP_STORY_PAGES - 1)
                            if (target != pager.currentPage) {
                                up.consume()
                                moveTo(target)
                            }
                        } finally {
                            held = false
                        }
                    }
                },
            verticalAlignment = Alignment.Top,
        ) { page ->
            val offset = pager.currentPage - page + pager.currentPageOffsetFraction
            val visible = abs(offset) < 0.5f
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Pages fade and shrink away instead of only sliding.
                        alpha = (1f - abs(offset) * 0.65f).coerceIn(0f, 1f)
                        val scale = 1f - abs(offset) * 0.12f
                        scaleX = scale
                        scaleY = scale
                    }.padding(start = 24.dp, top = topInset + 96.dp, end = 24.dp, bottom = bottomInset + 32.dp),
            ) {
                // A giant ghost page number behind the content, unique to Recap.
                Text(
                    (page + 1).toString().padStart(2, '0'),
                    Modifier.align(Alignment.TopEnd),
                    color = palette.ink.copy(alpha = 0.1f),
                    style = MaterialTheme.typography.displayLargeEmphasized.copy(fontSize = 160.sp, lineHeight = 160.sp),
                    maxLines = 1,
                )
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                ) {
                    when (page) {
                        0 -> RecapStoryCover(state, palette, visible, motionEnabled)
                        1 -> RecapStoryMinutes(state, palette, visible, motionEnabled)
                        2 ->
                            RecapStoryTopSong(
                                state,
                                snapshot,
                                palette,
                                playbackController,
                                visible,
                                motionEnabled,
                            )

                        3 -> RecapStoryTopArtist(state, palette, visible, motionEnabled)
                        else ->
                            RecapStorySummary(
                                state,
                                title,
                                palette,
                                visible,
                                motionEnabled,
                                onShare,
                                onOpenTimeCapsule,
                            )
                    }
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = topInset + 8.dp, end = 16.dp),
        ) {
            AuvoraRecapRail(RECAP_STORY_PAGES, pager.currentPage, { progress.value }, palette, Modifier.fillMaxWidth()) {
                moveTo(it)
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(MetrolistIcons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.back), tint = palette.ink)
                }
                Text(
                    stringResource(
                        Res.string.wrapped_chapter,
                        formatter.number((pager.currentPage + 1).toLong()),
                        formatter.number(RECAP_STORY_PAGES.toLong()),
                    ),
                    color = palette.ink,
                    style = wrappedNumberStyle().copy(fontSize = 20.sp),
                )
            }
        }
    }
}

@Composable
private fun AuvoraRecapRail(
    count: Int,
    current: Int,
    progress: () -> Float,
    palette: AuvoraRecapPalette,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    val formatter = rememberStatisticsFormatter()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { index ->
            val label =
                stringResource(
                    Res.string.wrapped_chapter,
                    formatter.number((index + 1).toLong()),
                    formatter.number(count.toLong()),
                )
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 32.dp)
                    .clickable(onClickLabel = label) { onSelect(index) }
                    .semantics {
                        contentDescription = label
                        selected = index == current
                    }.drawBehind {
                        val height = 5.dp.toPx()
                        val top = (size.height - height) / 2f
                        val radius = CornerRadius(height / 2f)
                        drawRoundRect(palette.ink.copy(alpha = 0.3f), Offset(0f, top), Size(size.width, height), radius)
                        val fill =
                            when {
                                index < current -> 1f
                                index == current -> progress().coerceIn(0f, 1f)
                                else -> 0f
                            }
                        val start = if (layoutDirection == LayoutDirection.Rtl) size.width * (1f - fill) else 0f
                        if (fill > 0f) drawRoundRect(palette.ink, Offset(start, top), Size(size.width * fill, height), radius)
                    },
            )
        }
    }
}

@Composable
private fun RecapStoryCover(
    state: StatisticsUiState,
    palette: AuvoraRecapPalette,
    visible: Boolean,
    motionEnabled: Boolean,
) {
    val topSong = state.tracks.firstOrNull()
    Text(
        stringResource(Res.string.recap_story),
        Modifier.wrappedEntrance(visible, motionEnabled, 0),
        color = palette.accent,
        style = wrappedLabelStyle(),
    )
    topSong?.thumbnailUrl?.let { url ->
        Box(
            Modifier
                .size(240.dp)
                .wrappedEntrance(visible, motionEnabled, 1)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.ink.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(url, Modifier.fillMaxSize(), contentDescription = null)
        }
    }
    Text(
        checkNotNull(state.dateRange).start.year.toString(),
        Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 2),
        color = palette.ink,
        style = MaterialTheme.typography.displayLargeEmphasized.copy(fontSize = 120.sp, lineHeight = 120.sp),
        maxLines = 1,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            pluralStringResource(Res.plurals.statistics_plays, state.totalPlays, state.totalPlays),
            Modifier.background(palette.ink.copy(alpha = 0.16f), CircleShape).padding(horizontal = 16.dp, vertical = 10.dp),
            color = palette.ink,
            style = wrappedNumberStyle(),
            maxLines = 1,
        )
        Text(
            pluralStringResource(Res.plurals.n_artist, state.artistCount, state.artistCount),
            Modifier.background(palette.ink.copy(alpha = 0.16f), CircleShape).padding(horizontal = 16.dp, vertical = 10.dp),
            color = palette.ink,
            style = wrappedNumberStyle(),
            maxLines = 1,
        )
        Text(
            pluralStringResource(Res.plurals.n_album, state.albumCount, state.albumCount),
            Modifier.background(palette.ink.copy(alpha = 0.16f), CircleShape).padding(horizontal = 16.dp, vertical = 10.dp),
            color = palette.ink,
            style = wrappedNumberStyle(),
            maxLines = 1,
        )
    }
}

@Composable
private fun RecapStoryMinutes(
    state: StatisticsUiState,
    palette: AuvoraRecapPalette,
    visible: Boolean,
    motionEnabled: Boolean,
) {
    val formatter = rememberStatisticsFormatter()
    Text(
        formatter.number(state.totalTimeMs / 60_000),
        Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 0),
        color = palette.ink,
        style = MaterialTheme.typography.displayLargeEmphasized.copy(fontSize = 104.sp, lineHeight = 104.sp),
        maxLines = 1,
    )
    Text(
        stringResource(Res.string.wrapped_minutes_listened),
        Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 1),
        color = palette.ink,
        style = wrappedLabelStyle(),
        textAlign = TextAlign.Start,
    )
    Text(
        statisticsDuration(state.totalTimeMs),
        Modifier
            .wrappedEntrance(visible, motionEnabled, 2)
            .background(palette.ink.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        color = palette.ink,
        style = wrappedNumberStyle(),
        maxLines = 1,
    )
}

@Composable
private fun RecapStoryTopSong(
    state: StatisticsUiState,
    snapshot: HistoryStatisticsSnapshot,
    palette: AuvoraRecapPalette,
    playbackController: PlaybackController,
    visible: Boolean,
    motionEnabled: Boolean,
) {
    val formatter = rememberStatisticsFormatter()
    val topSong = state.tracks.firstOrNull() ?: return
    val stats = snapshot.songs.firstOrNull()
    val song = stats?.let { group -> snapshot.songItems.firstOrNull { it.id == group.songId } }
    Text(
        stringResource(Res.string.wrapped_top_song),
        Modifier.wrappedEntrance(visible, motionEnabled, 0),
        color = palette.accent,
        style = wrappedLabelStyle(),
    )
    topSong.thumbnailUrl?.let { url ->
        Box(
            Modifier
                .size(220.dp)
                .wrappedEntrance(visible, motionEnabled, 1)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.ink.copy(alpha = 0.12f))
                .then(if (song != null) Modifier.clickable { playbackController.play(song) } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(url, Modifier.fillMaxSize(), contentDescription = null)
        }
    }
    Text(
        topSong.title,
        Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 2),
        color = palette.ink,
        style = MaterialTheme.typography.displaySmallEmphasized.copy(fontSize = 44.sp, lineHeight = 48.sp),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    // StatisticsItem.subtitle carries plays and duration, not the artist.
    stats?.artists?.takeIf { it.isNotBlank() }?.let { artists ->
        Text(
            artists,
            Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 3),
            color = palette.muted,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (stats != null) {
        Text(
            pluralStringResource(Res.plurals.statistics_plays, stats.playCount, stats.playCount) +
                " · " + formatter.number(stats.playTimeMs / 60_000) + " " +
                stringResource(Res.string.wrapped_minutes_listened),
            Modifier
                .wrappedEntrance(visible, motionEnabled, 4)
                .background(palette.ink.copy(alpha = 0.16f), CircleShape)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            color = palette.ink,
            style = wrappedNumberStyle(),
            maxLines = 1,
        )
    }
}

@Composable
private fun RecapStoryTopArtist(
    state: StatisticsUiState,
    palette: AuvoraRecapPalette,
    visible: Boolean,
    motionEnabled: Boolean,
) {
    val topArtist = state.artists.firstOrNull() ?: return
    Text(
        stringResource(Res.string.wrapped_top_artist),
        Modifier.wrappedEntrance(visible, motionEnabled, 0),
        color = palette.accent,
        style = wrappedLabelStyle(),
    )
    topArtist.thumbnailUrl?.let { url ->
        Box(
            Modifier
                .size(220.dp)
                .wrappedEntrance(visible, motionEnabled, 1)
                .clip(CircleShape)
                .background(palette.ink.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(url, Modifier.fillMaxSize(), contentDescription = null)
        }
    }
    Text(
        topArtist.title,
        Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 2),
        color = palette.ink,
        style = MaterialTheme.typography.displaySmallEmphasized.copy(fontSize = 44.sp, lineHeight = 48.sp),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        topArtist.subtitle,
        Modifier
            .wrappedEntrance(visible, motionEnabled, 3)
            .background(palette.ink.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        color = palette.ink,
        style = wrappedNumberStyle(),
        maxLines = 1,
    )
}

@Composable
private fun RecapStorySummary(
    state: StatisticsUiState,
    title: String,
    palette: AuvoraRecapPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    onShare: () -> Unit,
    onOpenTimeCapsule: (() -> Unit)?,
) {
    val formatter = rememberStatisticsFormatter()
    Text(
        stringResource(Res.string.wrapped_summary),
        Modifier.wrappedEntrance(visible, motionEnabled, 0),
        color = palette.accent,
        style = wrappedLabelStyle(),
    )
    Text(
        title,
        Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 1),
        color = palette.ink,
        style = MaterialTheme.typography.displaySmallEmphasized.copy(fontSize = 52.sp, lineHeight = 56.sp),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        formatter.number(state.totalPlays.toLong()),
        Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 2),
        color = palette.ink,
        style = MaterialTheme.typography.displayLargeEmphasized.copy(fontSize = 88.sp, lineHeight = 88.sp),
        maxLines = 1,
    )
    Text(
        stringResource(Res.string.statistics_plays_label),
        Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 3),
        color = palette.muted,
        style = wrappedLabelStyle(),
    )
    Button(
        onClick = onShare,
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).wrappedEntrance(visible, motionEnabled, 4),
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.buttonColors(containerColor = palette.ink, contentColor = palette.gradient.last()),
    ) {
        Icon(MetrolistIcons.Outlined.Share, null)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(Res.string.wrapped_share_summary), style = wrappedLabelStyle(), maxLines = 1)
    }
    if (onOpenTimeCapsule != null) {
        Button(
            onClick = onOpenTimeCapsule,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).wrappedEntrance(visible, motionEnabled, 5),
            shapes = ButtonDefaults.shapes(),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = palette.ink.copy(alpha = 0.16f),
                    contentColor = palette.ink,
                ),
        ) {
            Icon(MetrolistIcons.Outlined.History, null)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(Res.string.time_capsule_open), style = wrappedLabelStyle(), maxLines = 1)
        }
    }
}
