/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Home header: the daily streak card (3 measured minutes a day) and the
// Auvora Mix shelf. Both are derived from the listening history already stored
// in the database, so they need no new tracking and they follow backup and
// restore together with that history.

package com.auvora.shared.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auvora.shared.db.AUVORA_STREAK_MIN_LISTEN_MS
import com.auvora.shared.db.AuvoraStreakState
import com.auvora.shared.db.MusicDatabase
import com.auvora.shared.db.auvoraStreak
import com.auvora.shared.db.historyChanges
import com.auvora.shared.db.historyStatisticsSnapshot
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.auvora_mix
import com.auvora.shared.generated.resources.auvora_mix_play_all
import com.auvora.shared.generated.resources.auvora_mix_subtitle
import com.auvora.shared.generated.resources.auvora_streak_days
import com.auvora.shared.generated.resources.auvora_streak_hint
import com.auvora.shared.generated.resources.auvora_streak_today
import com.auvora.shared.generated.resources.recognize_music
import com.auvora.shared.model.SongItem
import com.auvora.shared.model.applyAutomixCrossfade
import com.auvora.shared.model.orderAutomixSongs
import com.auvora.shared.ui.components.images.AsyncImage
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.theme.LiquidGlassHeroRadius
import com.auvora.shared.ui.theme.isLiquidGlass
import com.auvora.shared.ui.theme.liquidGlassBorder
import com.auvora.shared.ui.theme.rememberLiquidGlassColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.random.Random
import kotlin.time.Clock

private const val AUVORA_MIX_HISTORY_DAYS = 30
private const val AUVORA_MIX_CANDIDATES = 20
private const val AUVORA_MIX_SIZE = 10

private suspend fun loadAuvoraMix(
    database: MusicDatabase,
    today: LocalDate,
): List<SongItem> {
    val zone = TimeZone.currentSystemDefault()
    val sinceMs = today.minus(AUVORA_MIX_HISTORY_DAYS, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
    val snapshot = database.historyStatisticsSnapshot(sinceMs, Clock.System.now().toEpochMilliseconds())
    val byId = snapshot.songItems.associateBy { it.id }
    val ranked =
        snapshot.songs
            .sortedByDescending { it.playTimeMs }
            .mapNotNull { byId[it.songId] }
            .take(AUVORA_MIX_CANDIDATES)
    if (ranked.isEmpty()) return emptyList()
    // The order is seeded by the day, so the mix is stable within a day and
    // refreshed the next morning; Automix keeps consecutive songs in-genre.
    val daily = ranked.shuffled(Random(today.toEpochDays()))
    return orderAutomixSongs(daily.firstOrNull(), daily).take(AUVORA_MIX_SIZE)
}

/**
 * Streak card + Auvora Mix shelf for the top of Home. [onRecognizeClick] is
 * null on platforms without a recognition screen, and the microphone button
 * is hidden then.
 */
@Composable
fun AuvoraHomeHeader(
    database: MusicDatabase,
    onPlayMix: (List<SongItem>) -> Unit,
    onRecognizeClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var streak by remember { mutableStateOf<AuvoraStreakState?>(null) }
    var mix by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    LaunchedEffect(database) {
        database.historyChanges().collectLatest {
            val today =
                Clock.System
                    .now()
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                    .date
            streak = database.auvoraStreak(today)
            mix = loadAuvoraMix(database, today)
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        streak?.let { AuvoraStreakCard(it, onRecognizeClick) }
        if (mix.isNotEmpty()) {
            AuvoraMixShelf(mix) { songs ->
                applyAutomixCrossfade()
                onPlayMix(songs)
            }
        }
    }
}

@Composable
private fun AuvoraStreakCard(
    streak: AuvoraStreakState,
    onRecognizeClick: (() -> Unit)?,
) {
    val glass = rememberLiquidGlassColors()
    val progress = (streak.todayMs.toFloat() / AUVORA_STREAK_MIN_LISTEN_MS).coerceIn(0f, 1f)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(LiquidGlassHeroRadius),
        color = if (isLiquidGlass()) glass.surfaceStrong else MaterialTheme.colorScheme.surfaceContainer,
        border = if (isLiquidGlass()) liquidGlassBorder(glass) else null,
    ) {
        Row(
            Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(64.dp)
                    .background(Color(0xFFFF6D00).copy(alpha = 0.16f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                FlameMark(Modifier.size(34.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        streak.currentDays.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        pluralStringResource(Res.plurals.auvora_streak_days, streak.currentDays, streak.currentDays),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                    )
                }
                if (streak.todayQualified) {
                    Text(
                        stringResource(
                            Res.string.auvora_streak_today,
                            statisticsDuration(streak.todayMs),
                            statisticsDuration(AUVORA_STREAK_MIN_LISTEN_MS),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        stringResource(Res.string.auvora_streak_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = Color(0xFFFF6D00),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
            if (onRecognizeClick != null) {
                // Big Auvalys-style microphone button, tinted with the Auvora
                // cream accent instead of Auvalys' plain icon button.
                Box(
                    Modifier
                        .size(52.dp)
                        .background(glass.accentCream.copy(alpha = 0.22f), CircleShape)
                        .border(liquidGlassBorder(glass), CircleShape)
                        .clip(CircleShape)
                        .clickable(onClick = onRecognizeClick),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        AuvoraIcons.Rounded.Mic,
                        contentDescription = stringResource(Res.string.recognize_music),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AuvoraMixShelf(
    mix: List<SongItem>,
    onPlayMix: (List<SongItem>) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.auvora_mix), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(Res.string.auvora_mix_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = { onPlayMix(mix) }) {
                Text(stringResource(Res.string.auvora_mix_play_all))
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(mix, key = { _, song -> song.id }) { index, song ->
                Column(
                    Modifier
                        .width(160.dp)
                        .clickable { onPlayMix(mix.drop(index)) },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AsyncImage(
                        song.thumbnail,
                        Modifier.size(160.dp),
                        contentScale = ContentScale.Crop,
                        shape = RoundedCornerShape(20.dp),
                    )
                    Text(
                        song.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artists.joinToString { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Small stylised flame for the streak card; there is no flame in the icon set. */
@Composable
private fun FlameMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path =
            Path().apply {
                moveTo(w * 0.5f, h * 0.02f)
                cubicTo(w * 0.74f, h * 0.30f, w * 0.94f, h * 0.46f, w * 0.94f, h * 0.68f)
                cubicTo(w * 0.94f, h * 0.90f, w * 0.74f, h, w * 0.5f, h)
                cubicTo(w * 0.26f, h, w * 0.06f, h * 0.90f, w * 0.06f, h * 0.68f)
                cubicTo(w * 0.06f, h * 0.50f, w * 0.30f, h * 0.36f, w * 0.5f, h * 0.02f)
                close()
            }
        drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFB300), Color(0xFFFF6D00))))
    }
}
