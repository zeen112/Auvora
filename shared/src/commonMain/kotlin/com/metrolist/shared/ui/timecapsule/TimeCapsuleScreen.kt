/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Time Capsule: seal favourite songs in a capsule that only opens
// on its date. Locked capsules show a countdown and cannot be played;
// opened ones play their songs. Capsules live in the Room database, so
// they are backed up and restored with everything else.

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.timecapsule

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.metrolist.shared.db.entities.TimeCapsule
import com.metrolist.shared.db.entities.toSongItem
import com.metrolist.shared.db.historySongStatistics
import com.metrolist.shared.db.isUnlocked
import com.metrolist.shared.db.remainingMs
import com.metrolist.shared.db.songIdList
import com.metrolist.shared.db.statisticsSongs
import com.metrolist.shared.db.timeCapsuleDefaultUnlockDate
import com.metrolist.shared.db.timeCapsuleSongIdsJson
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.delete
import com.metrolist.shared.generated.resources.save
import com.metrolist.shared.generated.resources.time_capsule
import com.metrolist.shared.generated.resources.time_capsule_create
import com.metrolist.shared.generated.resources.time_capsule_days_left
import com.metrolist.shared.generated.resources.time_capsule_empty
import com.metrolist.shared.generated.resources.time_capsule_hours_left
import com.metrolist.shared.generated.resources.time_capsule_locked
import com.metrolist.shared.generated.resources.time_capsule_pick_at_least_one
import com.metrolist.shared.generated.resources.time_capsule_pick_songs
import com.metrolist.shared.generated.resources.time_capsule_play
import com.metrolist.shared.generated.resources.time_capsule_title_hint
import com.metrolist.shared.generated.resources.time_capsule_unlock_date
import com.metrolist.shared.generated.resources.time_capsule_unlocked
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.playback.PlaybackController
import com.metrolist.shared.ui.statistics.rememberStatisticsFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@Composable
fun TimeCapsuleScreen(
    database: MusicDatabase,
    playbackController: PlaybackController,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val capsules by database.timeCapsuleDao().all().collectAsState(initial = emptyList())
    var showCreate by remember { mutableStateOf(false) }
    // Countdowns tick once a minute; the list itself is a Flow from Room.
    var nowMs by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1.minutes)
            nowMs = Clock.System.now().toEpochMilliseconds()
        }
    }
    Column(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(MetrolistIcons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.back))
            }
            Text(
                stringResource(Res.string.time_capsule),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = { showCreate = !showCreate }) {
                Text(stringResource(Res.string.time_capsule_create))
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showCreate) {
                item(key = "create") {
                    TimeCapsuleCreateForm(
                        database = database,
                        onCreated = { showCreate = false },
                    )
                }
            }
            if (capsules.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(Res.string.time_capsule_empty), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            } else {
                items(capsules, key = { it.id }) { capsule ->
                    TimeCapsuleRow(
                        capsule = capsule,
                        nowMs = nowMs,
                        onPlay = { songs -> playbackController.playQueue(songs) },
                        database = database,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeCapsuleRow(
    capsule: TimeCapsule,
    nowMs: Long,
    onPlay: (List<SongItem>) -> Unit,
    database: MusicDatabase,
) {
    val formatter = rememberStatisticsFormatter()
    val scope = rememberCoroutineScope()
    val unlocked = capsule.isUnlocked(nowMs)
    val remaining = capsule.remainingMs(nowMs)
    val countdown =
        when {
            unlocked -> stringResource(Res.string.time_capsule_unlocked)
            remaining >= 86_400_000L -> {
                val days = (remaining / 86_400_000L).toInt()
                pluralStringResource(Res.plurals.time_capsule_days_left, days, days)
            }

            else -> {
                val hours = (remaining / 3_600_000L).toInt().coerceAtLeast(1)
                pluralStringResource(Res.plurals.time_capsule_hours_left, hours, hours)
            }
        }
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (unlocked) MetrolistIcons.Rounded.LockOpen else MetrolistIcons.Rounded.Lock,
            null,
            Modifier.size(28.dp),
            tint = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(capsule.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(Res.string.time_capsule_unlock_date) + " · " +
                    formatter.date(
                        Instant.fromEpochMilliseconds(capsule.unlockAtMs)
                            .toLocalDateTime(TimeZone.currentSystemDefault()).date,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (unlocked) countdown else stringResource(Res.string.time_capsule_locked) + " · " + countdown,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (unlocked) {
            TextButton(
                onClick = {
                    scope.launch {
                        val ids = capsule.songIdList()
                        val songs =
                            runCatching { database.dao().getSongsByIds(ids) }.getOrDefault(emptyList())
                                .associateBy { it.id }
                        val ordered = ids.mapNotNull { songs[it]?.toSongItem() }
                        if (ordered.isNotEmpty()) onPlay(ordered)
                    }
                },
            ) {
                Text(stringResource(Res.string.time_capsule_play))
            }
        }
        IconButton(onClick = {
            scope.launch { database.timeCapsuleDao().delete(capsule.id) }
        }) {
            Icon(MetrolistIcons.Outlined.Delete, stringResource(Res.string.delete))
        }
    }
}

@Composable
private fun TimeCapsuleCreateForm(
    database: MusicDatabase,
    onCreated: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val formatter = rememberStatisticsFormatter()
    var title by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val defaultUnlock = timeCapsuleDefaultUnlockDate(today)
    val zone = TimeZone.currentSystemDefault()
    // The unlock instant is the start of the chosen day in UTC, matching
    // what the date picker returns, so the shown date never shifts a day.
    var unlockMs by remember { mutableStateOf(defaultUnlock.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()) }
    var showDatePicker by remember { mutableStateOf(false) }
    val likedSongs by SongLikeState.likedSongsFlow.collectAsState()
    var recentSongs by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    LaunchedEffect(database) {
        val sinceMs = today.minus(30, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
        val groups = runCatching { database.historySongStatistics(sinceMs, Clock.System.now().toEpochMilliseconds()) }
            .getOrDefault(emptyList())
        recentSongs = runCatching { database.statisticsSongs(groups) }.getOrDefault(emptyList()).take(20)
    }
    val candidates = remember(likedSongs, recentSongs) { (likedSongs + recentSongs).distinctBy { it.id } }
    if (showDatePicker) {
        val minUnlockMs = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        val dateState =
            rememberDatePickerState(
                initialSelectedDateMillis = unlockMs,
                selectableDates =
                    object : SelectableDates {
                        override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= minUnlockMs
                    },
            )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { unlockMs = it }
                    showDatePicker = false
                }) {
                    Text(stringResource(Res.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        ) {
            DatePicker(state = dateState)
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.time_capsule_title_hint)) },
            singleLine = true,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(Res.string.time_capsule_unlock_date), style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = { showDatePicker = true }) {
                Text(
                    formatter.date(
                        Instant.fromEpochMilliseconds(unlockMs).toLocalDateTime(TimeZone.UTC).date,
                    ),
                )
            }
        }
        Text(stringResource(Res.string.time_capsule_pick_songs), style = MaterialTheme.typography.titleMedium)
        if (candidates.isEmpty()) {
            Text(stringResource(Res.string.time_capsule_pick_at_least_one), style = MaterialTheme.typography.bodyMedium)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                candidates.take(10).forEach { song ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds =
                                    if (song.id in selectedIds) selectedIds - song.id else selectedIds + song.id
                            }.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = song.id in selectedIds,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) selectedIds + song.id else selectedIds - song.id
                            },
                        )
                        if (song.thumbnail != null) {
                            AsyncImage(
                                song.thumbnail,
                                Modifier.size(40.dp),
                                contentDescription = null,
                                shape = RoundedCornerShape(8.dp),
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(song.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                song.artists.joinToString(", ") { it.name },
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
        Button(
            onClick = {
                if (title.trim().isEmpty() || selectedIds.isEmpty()) return@Button
                scope.launch {
                    val ordered = candidates.filter { it.id in selectedIds }.map { it.id }
                    database.timeCapsuleDao().insert(
                        TimeCapsule(
                            title = title.trim(),
                            songIds = timeCapsuleSongIdsJson(ordered),
                            unlockAtMs = unlockMs,
                            createdAtMs = Clock.System.now().toEpochMilliseconds(),
                        ),
                    )
                    onCreated()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = title.trim().isNotEmpty() && selectedIds.isNotEmpty(),
        ) {
            Text(stringResource(Res.string.time_capsule_create))
        }
    }
}
