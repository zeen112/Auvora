@file:OptIn(ExperimentalMaterial3Api::class)

package com.auvora.shared.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.back
import com.auvora.shared.generated.resources.import_playlist
import com.auvora.shared.generated.resources.imported_playlist
import com.auvora.shared.generated.resources.kamu_spotify
import com.auvora.shared.generated.resources.kamu_spotify_not_connected_desc
import com.auvora.shared.generated.resources.library_load_failed
import com.auvora.shared.generated.resources.play
import com.auvora.shared.generated.resources.retry
import com.auvora.shared.generated.resources.show_more
import com.auvora.shared.generated.resources.song_count
import com.auvora.shared.generated.resources.spotify_collection_empty
import com.auvora.shared.generated.resources.spotify_collection_import_failed
import com.auvora.shared.generated.resources.spotify_collection_import_limit
import com.auvora.shared.generated.resources.spotify_collection_no_tracks
import com.auvora.shared.generated.resources.spotify_collection_play_failed
import com.auvora.shared.generated.resources.spotify_sign_in
import com.auvora.shared.playlistimport.UnifiedPlaylistImporter
import com.auvora.shared.spotify.SpotifyLibraryRepository
import com.auvora.shared.spotify.SpotifyPlaylist
import com.auvora.shared.spotify.SpotifyTrack
import com.auvora.shared.ui.components.ContainedLoadingIndicator
import com.auvora.shared.ui.components.LoadingScreen
import com.auvora.shared.ui.components.images.AsyncImage
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.theme.AuvoraShapes
import com.auvora.shared.ui.theme.GlassPanel
import com.auvora.shared.ui.theme.MdSpacing
import com.auvora.shared.utils.formatDuration
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * URI pseudo-playlist Lagu yang Disukai. `loadUserPlaylists` mengembalikan
 * Lagu yang Disukai sebagai entri pertama dengan id ini, jadi barisnya
 * tidak dibuat terpisah di layar daftar; layar detail memakainya untuk
 * memanggil [SpotifyLibraryRepository.loadLikedSongs] alih-alih
 * [SpotifyLibraryRepository.loadPlaylistTracks].
 */
private const val SPOTIFY_LIKED_SONGS_URI = "spotify:collection:tracks"

private const val SPOTIFY_PAGE_SIZE = 50
private val SPOTIFY_GREEN = Color(0xFF1DB954)

/**
 * Koleksi Spotify di Pustaka: daftar playlist Spotify pengguna, dibuka dari
 * baris "Spotify" di daftar Koleksi. Semua data dibaca dari
 * [SpotifyLibraryRepository]; tidak ada playlist atau lagu palsu. Kalau
 * Spotify belum terhubung, layar menampilkan ajakan menghubungkan akun.
 */
@Composable
fun SpotifyCollectionScreen(
    onBack: () -> Unit,
    onOpenPlaylist: (SpotifyPlaylist) -> Unit,
    onOpenAccountSettings: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val isConnected by SpotifyLibraryRepository.isConnected.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var playlists by remember { mutableStateOf<List<SpotifyPlaylist>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf(false) }
    var loadErrorMessage by remember { mutableStateOf<String?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val loadFailedText = stringResource(Res.string.library_load_failed)

    LaunchedEffect(isConnected, refreshKey) {
        if (!isConnected) return@LaunchedEffect
        isLoading = true
        loadError = false
        loadErrorMessage = null
        SpotifyLibraryRepository
            .loadUserPlaylists(offset = 0, limit = SPOTIFY_PAGE_SIZE)
            .onSuccess { page ->
                playlists = page
                hasMore = page.size >= SPOTIFY_PAGE_SIZE
            }.onFailure {
                loadError = true
                loadErrorMessage = it.message
            }
        isLoading = false
    }

    fun loadMore() {
        if (isLoadingMore || !hasMore) return
        scope.launch {
            isLoadingMore = true
            SpotifyLibraryRepository
                .loadUserPlaylists(offset = playlists.size, limit = SPOTIFY_PAGE_SIZE)
                .onSuccess { page ->
                    playlists = playlists + page
                    hasMore = page.size >= SPOTIFY_PAGE_SIZE
                }.onFailure {
                    onMessage(it.message ?: loadFailedText)
                }
            isLoadingMore = false
        }
    }

    Column(modifier.fillMaxSize()) {
        SpotifyCollectionTopBar(title = stringResource(Res.string.kamu_spotify), onBack = onBack)
        when {
            !isConnected -> {
                SpotifyNotConnected(onOpenAccountSettings, Modifier.fillMaxSize())
            }

            isLoading && playlists.isEmpty() -> {
                LoadingScreen(Modifier.fillMaxSize())
            }

            loadError && playlists.isEmpty() -> {
                SpotifyErrorState(
                    detail = loadErrorMessage,
                    onRetry = { refreshKey++ },
                    Modifier.fillMaxSize(),
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = bottomContentPadding),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        SpotifyCollectionRow(
                            title = playlist.name,
                            subtitle =
                                listOfNotNull(
                                    playlist.ownerName.takeIf { it.isNotBlank() },
                                    // trackCount 0 berarti tidak diketahui
                                    // (query library tidak mengembalikannya
                                    // untuk playlist biasa); jangan tampilkan
                                    // "0 lagu".
                                    if (playlist.trackCount > 0) {
                                        pluralStringResource(
                                            Res.plurals.song_count,
                                            playlist.trackCount,
                                            playlist.trackCount,
                                        )
                                    } else {
                                        null
                                    },
                                ).joinToString(" • "),
                            onClick = { onOpenPlaylist(playlist) },
                            leading = {
                                SpotifyCover(
                                    url = playlist.coverUrl,
                                    contentDescription = playlist.name,
                                    modifier = Modifier.size(56.dp),
                                )
                            },
                        )
                    }
                    if (playlists.isEmpty()) {
                        item(key = "spotify_empty") {
                            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    stringResource(Res.string.spotify_collection_empty),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    item(key = "spotify_footer") {
                        SpotifyLoadMoreFooter(
                            hasMore = hasMore,
                            isLoadingMore = isLoadingMore,
                            onLoadMore = ::loadMore,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Detail satu playlist Spotify: daftar lagunya dengan aksi putar per lagu
 * dan tombol impor playlist. Untuk Lagu yang Disukai ([SPOTIFY_LIKED_SONGS_URI])
 * lagunya dibaca lewat [SpotifyLibraryRepository.loadLikedSongs] dan tombol
 * impor disembunyikan, karena lagu yang disukai bukan sebuah playlist.
 */
@Composable
fun SpotifyPlaylistDetailScreen(
    playlistId: String,
    title: String,
    coverUrl: String?,
    trackCount: Int,
    onBack: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val isLikedSongs = playlistId == SPOTIFY_LIKED_SONGS_URI
    val isConnected by SpotifyLibraryRepository.isConnected.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var tracks by remember { mutableStateOf<List<SpotifyTrack>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf(false) }
    var loadErrorMessage by remember { mutableStateOf<String?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val loadFailedText = stringResource(Res.string.library_load_failed)
    val playFailedText = stringResource(Res.string.spotify_collection_play_failed)
    val importFailedText = stringResource(Res.string.spotify_collection_import_failed)
    val importedText = stringResource(Res.string.imported_playlist)

    LaunchedEffect(playlistId, isConnected, refreshKey) {
        if (!isConnected) return@LaunchedEffect
        isLoading = true
        loadError = false
        loadErrorMessage = null
        val result =
            if (isLikedSongs) {
                SpotifyLibraryRepository.loadLikedSongs(offset = 0, limit = SPOTIFY_PAGE_SIZE)
            } else {
                SpotifyLibraryRepository.loadPlaylistTracks(playlistId, offset = 0, limit = SPOTIFY_PAGE_SIZE)
            }
        result
            .onSuccess { page ->
                tracks = page
                hasMore = page.size >= SPOTIFY_PAGE_SIZE
            }.onFailure {
                loadError = true
                loadErrorMessage = it.message
            }
        isLoading = false
    }

    fun loadMore() {
        if (isLoadingMore || !hasMore) return
        scope.launch {
            isLoadingMore = true
            val result =
                if (isLikedSongs) {
                    SpotifyLibraryRepository.loadLikedSongs(offset = tracks.size, limit = SPOTIFY_PAGE_SIZE)
                } else {
                    SpotifyLibraryRepository.loadPlaylistTracks(playlistId, offset = tracks.size, limit = SPOTIFY_PAGE_SIZE)
                }
            result
                .onSuccess { page ->
                    tracks = tracks + page
                    hasMore = page.size >= SPOTIFY_PAGE_SIZE
                }.onFailure {
                    onMessage(it.message ?: loadFailedText)
                }
            isLoadingMore = false
        }
    }

    fun playTrack(track: SpotifyTrack) {
        scope.launch {
            SpotifyLibraryRepository
                .playTrack(track)
                .onFailure {
                    onMessage(playFailedText)
                }
        }
    }

    fun importPlaylist() {
        if (isImporting) return
        scope.launch {
            isImporting = true
            SpotifyLibraryRepository
                .importPlaylist(playlistId)
                .onSuccess {
                    onMessage(importedText)
                }.onFailure {
                    onMessage(importFailedText)
                }
            isImporting = false
        }
    }

    // trackCount dari rute adalah jumlah aslinya (untuk Lagu yang Disukai
    // pun asli); kalau 0 berarti tidak diketahui, tampilkan jumlah yang
    // sudah termuat setelah semua halaman habis, supaya angkanya tidak
    // menipu.
    val subtitle =
        when {
            trackCount > 0 -> pluralStringResource(Res.plurals.song_count, trackCount, trackCount)
            !hasMore && tracks.isNotEmpty() -> pluralStringResource(Res.plurals.song_count, tracks.size, tracks.size)
            else -> null
        }

    Column(modifier.fillMaxSize()) {
        SpotifyCollectionTopBar(title = title, onBack = onBack)
        when {
            !isConnected -> {
                SpotifyNotConnected(onOpenAccountSettings, Modifier.fillMaxSize())
            }

            isLoading && tracks.isEmpty() -> {
                LoadingScreen(Modifier.fillMaxSize())
            }

            loadError && tracks.isEmpty() -> {
                SpotifyErrorState(
                    detail = loadErrorMessage,
                    onRetry = { refreshKey++ },
                    Modifier.fillMaxSize(),
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = bottomContentPadding),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "spotify_detail_header") {
                        Column(
                            Modifier.fillMaxWidth().padding(MdSpacing.sm),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                        ) {
                            SpotifyCover(
                                url = coverUrl,
                                contentDescription = title,
                                modifier = Modifier.size(160.dp),
                                cornerRadius = 24.dp,
                                iconSize = 64.dp,
                            )
                            Text(
                                title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            subtitle?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!isLikedSongs) {
                                FilledTonalButton(
                                    onClick = ::importPlaylist,
                                    enabled = !isImporting,
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Icon(
                                        AuvoraIcons.Outlined.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                    Text(stringResource(Res.string.import_playlist))
                                }
                                Text(
                                    stringResource(
                                        Res.string.spotify_collection_import_limit,
                                        UnifiedPlaylistImporter.PLAYLIST_COPY_MAX_TRACKS,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    if (tracks.isEmpty()) {
                        item(key = "spotify_no_tracks") {
                            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    stringResource(Res.string.spotify_collection_no_tracks),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    itemsIndexed(tracks, key = { index, track -> "${track.id}_$index" }) { _, track ->
                        SpotifyTrackRow(track = track, onPlay = { playTrack(track) })
                    }
                    item(key = "spotify_footer") {
                        SpotifyLoadMoreFooter(
                            hasMore = hasMore,
                            isLoadingMore = isLoadingMore,
                            onLoadMore = ::loadMore,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyCollectionTopBar(
    title: String,
    onBack: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
            IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    AuvoraIcons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.back),
                )
            }
        },
        // Bar atas memakai background scheme supaya latar smoke terlihat
        // saat Liquid Glass hidup (default TopAppBar memakai surface).
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun SpotifyNotConnected(
    onOpenAccountSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.padding(MdSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
    ) {
        GlassPanel(shape = AuvoraShapes.card) {
            Column(
                Modifier.fillMaxWidth().padding(MdSpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            ) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(SPOTIFY_GREEN.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AuvoraIcons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = SPOTIFY_GREEN,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    stringResource(Res.string.kamu_spotify),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(Res.string.kamu_spotify_not_connected_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onOpenAccountSettings, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.spotify_sign_in))
                }
            }
        }
    }
}

@Composable
private fun SpotifyErrorState(
    detail: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
    ) {
        Text(
            stringResource(Res.string.library_load_failed),
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        // Pesan kegagalan dari API diteruskan apa adanya, supaya alasan
        // sebenarnya terlihat — misalnya di iOS, pustaka Spotify memang
        // tidak tersedia karena tidak ada login Spotify di sana.
        detail?.takeIf { it.isNotBlank() }?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        TextButton(onClick = onRetry, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.retry))
        }
    }
}

@Composable
private fun SpotifyCollectionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
    ) {
        leading()
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            AuvoraIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SpotifyTrackRow(
    track: SpotifyTrack,
    onPlay: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
    ) {
        // coverUrl lagu selalu null dari API saat ini (parser tidak
        // menangkap cover art), jadi placeholder nada adalah tampilan
        // normal di sini, bukan kotak rusak.
        SpotifyCover(
            url = track.coverUrl,
            contentDescription = track.name,
            modifier = Modifier.size(48.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                track.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(
                    track.artists.takeIf { it.isNotBlank() },
                    track.album.takeIf { it.isNotBlank() },
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            formatDuration(track.durationMs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(onClick = onPlay, shapes = IconButtonDefaults.shapes()) {
            Icon(
                AuvoraIcons.Filled.PlayArrow,
                contentDescription = stringResource(Res.string.play),
            )
        }
    }
}

@Composable
private fun SpotifyCover(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    iconSize: Dp = 28.dp,
) {
    if (url != null) {
        AsyncImage(
            url,
            modifier,
            contentDescription = contentDescription,
            shape = RoundedCornerShape(cornerRadius),
        )
    } else {
        Box(
            modifier
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(cornerRadius)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                AuvoraIcons.Outlined.MusicNote,
                contentDescription = null,
                tint = SPOTIFY_GREEN,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun SpotifyLoadMoreFooter(
    hasMore: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        isLoadingMore -> {
            Box(modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                ContainedLoadingIndicator()
            }
        }

        hasMore -> {
            TextButton(
                onClick = onLoadMore,
                shapes = ButtonDefaults.shapes(),
                modifier = modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.show_more))
            }
        }
    }
}
