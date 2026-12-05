/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Home header: the daily streak card (3 measured minutes a day) and the
// Auvora Mix shelf. Both are derived from the listening history already stored
// in the database, so they need no new tracking and they follow backup and
// restore together with that history.

package com.auvora.shared.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.auvora.shared.generated.resources.auvora_greeting_afternoon
import com.auvora.shared.generated.resources.auvora_greeting_evening
import com.auvora.shared.generated.resources.auvora_greeting_morning
import com.auvora.shared.generated.resources.auvora_greeting_night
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
import com.auvora.shared.settings.Settings
import com.auvora.shared.ui.components.AuvoraFlame
import com.auvora.shared.ui.components.images.AsyncImage
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.navigation.auvoraPress
import com.auvora.shared.ui.theme.AuvoraDesign
import com.auvora.shared.ui.theme.AuvoraGlassVariant
import com.auvora.shared.ui.theme.AuvoraShapes
import com.auvora.shared.ui.theme.GlassPanel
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
import org.jetbrains.compose.resources.StringResource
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
 * Sapaan Beranda mengikuti jam sistem — judul besar tebal di puncak Beranda,
 * konten pertama sebelum quick-pick (referensi Auvalys: tanpa bar atas).
 */
@Composable
fun AuvoraHomeGreeting(modifier: Modifier = Modifier) {
    Text(
        stringResource(homeGreetingResource()),
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
    )
}

/**
 * Kartu streak "hari ini" untuk zona setelah quick-pick. Streak dihitung dari
 * riwayat yang sudah tersimpan; kartu hanya tampil bila setting "Streak di
 * Beranda" aktif — streak tetap dihitung dan tetap tampil di Statistik.
 */
@Composable
fun AuvoraHomeStreak(
    database: MusicDatabase,
    onRecognizeClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var streak by remember { mutableStateOf<AuvoraStreakState?>(null) }
    LaunchedEffect(database) {
        database.historyChanges().collectLatest {
            val today =
                Clock.System
                    .now()
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                    .date
            streak = database.auvoraStreak(today)
        }
    }
    if (Settings.shared.showStreakOnHome) {
        streak?.let { AuvoraStreakCard(it, onRecognizeClick, modifier.padding(horizontal = 16.dp)) }
    }
}

/**
 * Rak Auvora Mix untuk zona setelah quick-pick: lagu yang paling sering
 * didengar 30 hari terakhir, diacak stabil per hari. Hanya tampil bila ada
 * riwayat yang cukup.
 */
@Composable
fun AuvoraHomeMix(
    database: MusicDatabase,
    onPlayMix: (List<SongItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mix by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    LaunchedEffect(database) {
        database.historyChanges().collectLatest {
            val today =
                Clock.System
                    .now()
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                    .date
            mix = loadAuvoraMix(database, today)
        }
    }
    if (mix.isNotEmpty()) {
        AuvoraMixShelf(mix, modifier) { songs ->
            applyAutomixCrossfade()
            onPlayMix(songs)
        }
    }
}

/**
 * Sapaan Beranda mengikuti jam sistem: pagi 04.00–09.59, siang 10.00–14.59,
 * sore 15.00–17.59, malam 18.00–03.59.
 */
private fun homeGreetingResource(): StringResource {
    val hour =
        Clock.System
            .now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .hour
    return when (hour) {
        in 4..9 -> Res.string.auvora_greeting_morning
        in 10..14 -> Res.string.auvora_greeting_afternoon
        in 15..17 -> Res.string.auvora_greeting_evening
        else -> Res.string.auvora_greeting_night
    }
}

@Composable
internal fun AuvoraStreakCard(
    streak: AuvoraStreakState,
    onRecognizeClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val glass = rememberLiquidGlassColors()
    val progress = (streak.todayMs.toFloat() / AUVORA_STREAK_MIN_LISTEN_MS).coerceIn(0f, 1f)
    val micPressSource = remember { MutableInteractionSource() }
    // Kartu "hari ini": satu panel kaca tenang (varian FROSTED) dengan tile
    // droplet berisi api yang hidup — apinya tetap ciri khas kartu ini,
    // tapi tile dan gradasi apinya lebih kecil dan redup supaya kartu tidak
    // mendominasi Home. Progres memakai aksen Auvora; oranye hanya milik api.
    // Dipakai ulang di tab Kamu tanpa tombol mikrofon (onRecognizeClick null)
    // dan tanpa padding horizontal bawaan — pemanggil yang mengatur lebar.
    GlassPanel(
        modifier = modifier.fillMaxWidth(),
        shape = AuvoraShapes.hero,
        variant = AuvoraGlassVariant.FROSTED,
    ) {
        Row(
            Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                AuvoraDesign.FlameLight.copy(alpha = 0.20f),
                                AuvoraDesign.Flame.copy(alpha = 0.08f),
                            ),
                        ),
                        AuvoraShapes.droplet,
                    ).border(liquidGlassBorder(glass), AuvoraShapes.droplet),
                contentAlignment = Alignment.Center,
            ) {
                // Api hidup Subagen B: tiga lapis (amber luar, amber tengah,
                // inti krem) yang bernapas, bergoyang, dan berkedip pada
                // siklus masing-masing. Animasinya lokal di Canvas ini saja.
                AuvoraFlame(Modifier.size(32.dp))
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
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                    color = AuvoraDesign.Accent,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                )
            }
            if (onRecognizeClick != null) {
                // Tombol mikrofon — pintu masuk kenali musik, satu-satunya
                // aksi bulat di kartu ini. Tint aksennya dibuat samar supaya
                // tidak berebut perhatian dengan progres aksen.
                Box(
                    Modifier
                        .size(52.dp)
                        .background(glass.accent.copy(alpha = 0.14f), CircleShape)
                        .border(liquidGlassBorder(glass), CircleShape)
                        .clip(CircleShape)
                        .clickable(interactionSource = micPressSource, onClick = onRecognizeClick)
                        .auvoraPress(micPressSource),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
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
    modifier: Modifier = Modifier,
    onPlayMix: (List<SongItem>) -> Unit,
) {
    val glass = rememberLiquidGlassColors()
    val liquidGlass = isLiquidGlass()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                val tilePressSource = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .width(160.dp)
                        .clickable(
                            interactionSource = tilePressSource,
                            onClick = { onPlayMix(mix.drop(index)) },
                        ).auvoraPress(tilePressSource),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AsyncImage(
                        song.thumbnail,
                        Modifier
                            .size(160.dp)
                            .then(
                                if (liquidGlass) {
                                    Modifier.border(liquidGlassBorder(glass), AuvoraShapes.tile)
                                } else {
                                    Modifier
                                },
                            ),
                        contentScale = ContentScale.Crop,
                        shape = AuvoraShapes.tile,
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
