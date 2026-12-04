/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Song Journal editor: write or edit the note for one song, with an
// optional moment label. Saving updates the song's latest entry, or creates
// the first one. Entries are stored in the Room database, so they ride
// along with backups.

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.SongJournalEntry
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.delete
import com.metrolist.shared.generated.resources.save
import com.metrolist.shared.generated.resources.song_journal
import com.metrolist.shared.generated.resources.song_journal_moment_hint
import com.metrolist.shared.generated.resources.song_journal_note_hint
import com.metrolist.shared.generated.resources.song_journal_view_all
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.components.ModalBottomSheet
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.components.rememberModalSheetState
import com.metrolist.shared.ui.theme.ComponentShapes
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
fun SongJournalEditorSheet(
    song: SongItem,
    database: MusicDatabase,
    entry: SongJournalEntry? = null,
    onDismiss: () -> Unit,
    onOpenTimeline: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var existing by remember(song.id, entry) { mutableStateOf(entry) }
    var note by remember(song.id, entry) { mutableStateOf(entry?.note.orEmpty()) }
    var moment by remember(song.id, entry) { mutableStateOf(entry?.momentLabel.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(song.id, entry) {
        if (entry == null) {
            existing = database.songJournalDao().latestForSong(song.id)
            existing?.let {
                note = it.note
                moment = it.momentLabel.orEmpty()
            }
        }
    }
    ModalBottomSheet(
        sheetState = rememberModalSheetState(SheetValue.Hidden),
        onDismissRequest = onDismiss,
        shape = ComponentShapes.BottomSheetShape,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (song.thumbnail != null) {
                    AsyncImage(
                        song.thumbnail,
                        Modifier.size(56.dp),
                        contentDescription = null,
                        shape = RoundedCornerShape(12.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        song.artists.joinToString(", ") { it.name },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(onClick = {
                    onDismiss()
                    onOpenTimeline()
                }) {
                    Text(stringResource(Res.string.song_journal_view_all))
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth().height(160.dp),
                label = { Text(stringResource(Res.string.song_journal)) },
                placeholder = { Text(stringResource(Res.string.song_journal_note_hint)) },
                minLines = 4,
            )
            OutlinedTextField(
                value = moment,
                onValueChange = { moment = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.song_journal_moment_hint)) },
                singleLine = true,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existing != null) {
                    TextButton(
                        onClick = {
                            val id = existing?.id ?: return@TextButton
                            scope.launch {
                                database.songJournalDao().delete(id)
                                onDismiss()
                            }
                        },
                    ) {
                        Text(stringResource(Res.string.delete))
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.cancel))
                }
                Button(
                    onClick = {
                        val trimmed = note.trim()
                        if (trimmed.isEmpty() || saving) return@Button
                        saving = true
                        scope.launch {
                            val now = Clock.System.now().toEpochMilliseconds()
                            val current = existing
                            if (current != null) {
                                database.songJournalDao().update(
                                    current.copy(
                                        note = trimmed,
                                        momentLabel = moment.trim().takeIf { it.isNotEmpty() },
                                        updatedAtMs = now,
                                    ),
                                )
                            } else {
                                database.songJournalDao().insert(
                                    SongJournalEntry(
                                        songId = song.id,
                                        title = song.title,
                                        artist = song.artists.joinToString(", ") { it.name },
                                        note = trimmed,
                                        momentLabel = moment.trim().takeIf { it.isNotEmpty() },
                                        createdAtMs = now,
                                        updatedAtMs = now,
                                    ),
                                )
                            }
                            onDismiss()
                        }
                    },
                    enabled = note.trim().isNotEmpty() && !saving,
                ) {
                    Text(stringResource(Res.string.save))
                }
            }
        }
    }
}
