@file:Suppress("FunctionName")

package com.auvora.shared.ui.mobile

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auvora.shared.db.MusicDatabase
import com.auvora.shared.db.StoredHistoryRow
import com.auvora.shared.db.deleteHistoryEntries
import com.auvora.shared.db.historyChanges
import com.auvora.shared.db.historyHasRemoteTokens
import com.auvora.shared.db.historySong
import com.auvora.shared.db.syncYouTubeHistory
import com.auvora.shared.db.updateHistorySong
import com.auvora.shared.db.visibleHistoryIds
import com.auvora.shared.db.visibleHistoryPage
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.delete_failed
import com.auvora.shared.generated.resources.error
import com.auvora.shared.model.BuiltinPlaylist
import com.auvora.shared.model.HistoryEntryUi
import com.auvora.shared.model.HistorySortMode
import com.auvora.shared.model.SongItem
import com.auvora.shared.model.SortDirection
import com.auvora.shared.model.defaultDirection
import com.auvora.shared.settings.Settings
import com.auvora.shared.state.GlobalYouTubeRepository
import com.auvora.shared.ui.menu.BuiltinPlaylistMenuButton
import com.auvora.shared.ui.playback.PlaybackController
import com.auvora.shared.ui.screens.HistoryContent
import com.auvora.shared.ui.screens.HistorySourceFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MobileHistoryScreen(
    database: MusicDatabase,
    playbackController: PlaybackController,
    onBack: () -> Unit,
    formatMonth: (Long) -> String,
    onSongMenu: (SongItem) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val scope = rememberCoroutineScope()
    val loader =
        remember(database) {
            MobileHistoryLoader { limit, offset, query, mode, direction ->
                database.visibleHistoryPage(limit, offset, query, mode, direction, catalogArtistIds = true, preserveUnicodeOrder = true)
            }
        }
    val rows = loader.rows
    var entries by remember(database) { mutableStateOf(emptyList<HistoryEntryUi>()) }
    var displayedEntries by remember(database) { mutableStateOf(emptyList<HistoryEntryUi>()) }
    var sourceFilter by remember { mutableStateOf(HistorySourceFilter.LOCAL) }
    val hasMore = loader.hasMore
    var query by remember { mutableStateOf("") }
    var sortDirection by remember { mutableStateOf(SortDirection.DESCENDING) }
    var sortMode by remember { mutableStateOf(HistorySortMode.NEWEST) }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var selectionJob by remember { mutableStateOf<Job?>(null) }
    var selectionRevision by remember { mutableLongStateOf(0L) }
    var selectedHasRemoteEntries by remember(database) { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var failedDeletion by remember { mutableStateOf<Pair<Set<String>, Boolean>?>(null) }
    var failedUpdate by remember { mutableStateOf<(() -> Unit)?>(null) }
    var refreshKey by remember(database) { mutableIntStateOf(0) }
    LaunchedEffect(
        query,
        sortMode,
        sortDirection,
        database,
        refreshKey,
        Settings.shared.innerTubeCookie,
        Settings.shared.dataSyncId,
        Settings.shared.innerTubeAuthUser,
        Settings.shared.ytmSync,
        Settings.shared.pauseListenHistory,
    ) {
        database.historyChanges().collectLatest { loader.refresh(query, sortMode, sortDirection) }
    }
    LaunchedEffect(
        database,
        refreshKey,
        Settings.shared.innerTubeCookie,
        Settings.shared.dataSyncId,
        Settings.shared.innerTubeAuthUser,
        Settings.shared.ytmSync,
        Settings.shared.pauseListenHistory,
    ) {
        try {
            database.syncYouTubeHistory()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
        }
    }
    LaunchedEffect(rows, query, sortMode, sortDirection, sourceFilter) {
        val result =
            withContext(Dispatchers.Default) {
                val context = currentCoroutineContext()
                val ui =
                    rows
                        // Tab sumber diterapkan di sisi klien pada halaman yang
                        // sudah dimuat: entri YOUTUBE adalah riwayat yang
                        // disinkronkan, sisanya putaran di ponsel ini.
                        .filter {
                            when (sourceFilter) {
                                HistorySourceFilter.LOCAL -> it.source != "YOUTUBE"
                                HistorySourceFilter.YOUTUBE -> it.source == "YOUTUBE"
                            }
                        }.map {
                            context.ensureActive()
                            it.toHistoryEntry()
                        }
                ui
            }
        entries = result
        displayedEntries = result
        val selectedQuery = query
        while (selectedIds.isNotEmpty()) {
            val selectedAtRead = selectedIds
            val revisionAtRead = selectionRevision
            val visibleIds =
                database
                    .visibleHistoryIds(
                        selectedQuery,
                        catalogArtistIds = true,
                        preserveUnicodeOrder = true,
                    ).mapTo(mutableSetOf(), Long::toString)
            currentCoroutineContext().ensureActive()
            if (query != selectedQuery) break
            if (selectionRevision == revisionAtRead && selectedIds === selectedAtRead) {
                selectedIds = selectedAtRead.intersect(visibleIds)
                break
            }
            // A newer choice superseded this read. Recheck only if it still needs pruning.
            if (selectedIds.all(visibleIds::contains)) break
        }
    }

    LaunchedEffect(selectedIds, rows) {
        selectedHasRemoteEntries = false
        try {
            selectedHasRemoteEntries = database.historyHasRemoteTokens(selectedIds.mapTo(mutableSetOf(), String::toLong))
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            selectedHasRemoteEntries = false
        }
    }

    fun deleteEntries(
        ids: Set<String>,
        alsoRemote: Boolean,
    ) {
        if (ids.isEmpty() || isDeleting) return
        selectionJob?.cancel()
        selectionRevision++
        isDeleting = true
        failedDeletion = null
        failedUpdate = null
        scope.launch {
            try {
                database.deleteHistoryEntries(
                    ids.mapTo(mutableSetOf(), String::toLong),
                    removeRemote =
                        if (alsoRemote) {
                            { tokens -> GlobalYouTubeRepository.instance.removeHistoryItems(tokens) }
                        } else {
                            null
                        },
                )
                selectedIds = emptySet()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failedDeletion = ids to alsoRemote
            } finally {
                isDeleting = false
            }
        }
    }

    fun updateEntry(
        songId: String,
        title: String,
        artists: String,
        album: String?,
    ) {
        failedUpdate = null
        failedDeletion = null
        scope.launch {
            try {
                database.updateHistorySong(songId, title, artists, album)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failedUpdate = { updateEntry(songId, title, artists, album) }
            }
        }
    }

    HistoryContent(
        headerActions = { BuiltinPlaylistMenuButton(BuiltinPlaylist.HISTORY, database) },
        entries = entries,
        displayedEntries = displayedEntries,
        query = query,
        sortMode = sortMode,
        sortDirection = sortDirection,
        onSortDirectionChange = { sortDirection = it },
        selectedIds = selectedIds,
        isLoading = loader.isLoading,
        onLoadMore = if (hasMore) ({ scope.launch { loader.loadMore() } }) else null,
        isDeleting = isDeleting,
        error =
            when {
                failedDeletion != null -> stringResource(Res.string.delete_failed)
                failedUpdate != null || loader.failed -> stringResource(Res.string.error)
                else -> null
            },
        canDeleteRemote = GlobalYouTubeRepository.instance.isHistorySyncEnabled(),
        selectedHasRemoteEntries = selectedHasRemoteEntries,
        onQueryChange = { value ->
            if (query != value) {
                selectionJob?.cancel()
                selectionRevision++
            }
            query = value
        },
        onSortChange = {
            sortMode = it
            sortDirection = it.defaultDirection
        },
        onRefresh = {
            when {
                failedDeletion != null -> failedDeletion?.let { deleteEntries(it.first, it.second) }
                failedUpdate != null -> failedUpdate?.invoke()
                else -> refreshKey++
            }
        },
        onPlay = { entry -> scope.launch { database.historySong(entry.id.toLong())?.let(playbackController::play) } },
        onSongMenu = { entry -> scope.launch { database.historySong(entry.id.toLong())?.let(onSongMenu) } },
        onToggleSelection = { id ->
            selectionJob?.cancel()
            selectionRevision++
            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
        },
        onSelectAll = { ids ->
            selectionJob?.cancel()
            selectionRevision++
            if (ids.isEmpty() || ids.size < selectedIds.size) {
                selectedIds = emptySet()
            } else {
                val selectedQuery = query
                selectionJob =
                    scope.launch {
                        val allIds =
                            database
                                .visibleHistoryIds(
                                    selectedQuery,
                                    catalogArtistIds = true,
                                    preserveUnicodeOrder = true,
                                ).mapTo(mutableSetOf(), Long::toString)
                        currentCoroutineContext().ensureActive()
                        if (query == selectedQuery) {
                            selectedIds = allIds
                            selectionRevision++
                        }
                    }
            }
        },
        onUpdate = { entry, title, artists, album -> updateEntry(entry.songId, title, artists, album) },
        onDelete = { entry, alsoRemote -> deleteEntries(setOf(entry.id), alsoRemote) },
        onDeleteSelected = ::deleteEntries,
        onNavigateBack = onBack,
        formatMonth = formatMonth,
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        modifier = modifier,
        canRefresh = true,
        sourceFilter = sourceFilter,
        onSourceFilterChange = { sourceFilter = it },
    )
}

private fun StoredHistoryRow.toHistoryEntry() =
    HistoryEntryUi(
        id.toString(),
        songId,
        title,
        artists,
        album,
        thumbnailUrl,
        playedAt,
        remoteFeedbackToken,
        playTimeMs,
        remoteDateLabel,
        remoteOrder,
        hasEstimatedDate = source == "YOUTUBE" && playTimeMs == null,
    )
