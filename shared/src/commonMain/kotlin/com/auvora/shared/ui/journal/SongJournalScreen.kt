/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Song Journal timeline: newest notes first, each with its song's
// cover. Tapping a row plays the song; the pencil opens the note for
// editing. Entries are read from the Room database, so the timeline is
// the same list that backups restore.

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auvora.shared.db.MusicDatabase
import com.auvora.shared.db.entities.SongJournalEntry
import com.auvora.shared.db.entities.toSongItem
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.back
import com.auvora.shared.generated.resources.song_journal
import com.auvora.shared.generated.resources.song_journal_empty
import com.auvora.shared.model.SongItem
import com.auvora.shared.ui.components.images.AsyncImage
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.playback.PlaybackController
import com.auvora.shared.ui.statistics.rememberStatisticsFormatter
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun SongJournalScreen(
    database: MusicDatabase,
    playbackController: PlaybackController,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberStatisticsFormatter()
    val entries by database.songJournalDao().recent(200).collectAsState(initial = emptyList())
    var songs by remember { mutableStateOf<Map<String, SongItem>>(emptyMap()) }
    LaunchedEffect(entries) {
        val ids = entries.map { it.songId }.distinct()
        songs =
            if (ids.isEmpty()) {
                emptyMap()
            } else {
                runCatching { database.dao().getSongsByIds(ids) }
                    .getOrDefault(emptyList())
                    .associate { it.id to it.toSongItem() }
            }
    }
    var editing by remember { mutableStateOf<Pair<SongItem, SongJournalEntry>?>(null) }
    editing?.let { (song, entry) ->
        SongJournalEditorSheet(
            song = song,
            database = database,
            entry = entry,
            onDismiss = { editing = null },
            onOpenTimeline = { editing = null },
        )
    }
    Column(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(AuvoraIcons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.back))
            }
            Text(
                stringResource(Res.string.song_journal),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.song_journal_empty), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(entries, key = { it.id }) { entry ->
                    SongJournalRow(
                        entry = entry,
                        song = songs[entry.songId],
                        dateLabel =
                            formatter.date(
                                Instant
                                    .fromEpochMilliseconds(entry.createdAtMs)
                                    .toLocalDateTime(TimeZone.currentSystemDefault())
                                    .date,
                            ),
                        onPlay = { song -> playbackController.play(song) },
                        onEdit = { song -> editing = song to entry },
                    )
                }
            }
        }
    }
}

@Composable
private fun SongJournalRow(
    entry: SongJournalEntry,
    song: SongItem?,
    dateLabel: String,
    onPlay: (SongItem) -> Unit,
    onEdit: (SongItem) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
            .then(if (song != null) Modifier.clickable { onPlay(song) } else Modifier)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val thumbnail = song?.thumbnail
        Box(
            Modifier.size(56.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbnail != null) {
                AsyncImage(thumbnail, Modifier.fillMaxSize(), contentDescription = null, shape = RoundedCornerShape(12.dp))
            } else {
                Icon(
                    AuvoraIcons.Outlined.MusicNote,
                    null,
                    Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(entry.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!entry.momentLabel.isNullOrBlank()) {
                Text(
                    entry.momentLabel,
                    Modifier
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(entry.note, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(dateLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (song != null) {
            IconButton(onClick = { onEdit(song) }) {
                Icon(AuvoraIcons.Outlined.Edit, null)
            }
        }
    }
}
