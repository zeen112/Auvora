package com.auvora.shared.spotify

import androidx.compose.runtime.snapshotFlow
import com.auvora.shared.db.MusicDatabase
import com.auvora.shared.model.SongItem
import com.auvora.shared.playlistimport.ImportSourceType
import com.auvora.shared.playlistimport.PlaylistImportManager
import com.auvora.shared.playlistimport.UnifiedPlaylistImporter
import com.auvora.shared.settings.Settings
import com.auvora.shared.state.GlobalYouTubeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.koin.mp.KoinPlatform

/**
 * A Spotify playlist owned or followed by the signed-in user.
 *
 * [trackCount] is 0 when the count is unknown: the library query the app
 * uses does not return a track count for regular playlists. Liked Songs
 * carries its real count.
 */
data class SpotifyPlaylist(
    val id: String,
    val name: String,
    val description: String,
    val coverUrl: String?,
    val trackCount: Int,
    val ownerName: String,
)

/**
 * A track from a Spotify playlist or Liked Songs.
 *
 * [id] is the full Spotify URI (for example `spotify:track:…`).
 * [coverUrl] is always null for now: the track parser the app uses does not
 * capture cover art, so callers must fall back to the matched YouTube Music
 * artwork or a placeholder.
 */
data class SpotifyTrack(
    val id: String,
    val name: String,
    val artists: String,
    val album: String,
    val coverUrl: String?,
    val durationMs: Long,
)

/**
 * Reads the signed-in user's Spotify library and plays or imports it through
 * YouTube Music. This is NOT the official Spotify Web API: there is no OAuth
 * client and no OAuth scopes in the app at all. The session is the Spotify
 * web-player session cookie (`sp_dc`, stored in [Settings.spotifySession]
 * after the user signs in from the import flow), exchanged for a web-player
 * access token that can call the same partner GraphQL endpoints the Spotify
 * web player itself uses (`libraryV3`, `fetchPlaylistContents`,
 * `fetchLibraryTracks`). That session can read the user's own playlists and
 * Liked Songs, which is what this repository exposes; it cannot do anything
 * the web player cannot do.
 *
 * Declared as an `expect object` because the Spotify client itself
 * (`meow.nyx.spotlib`) is JVM-only: Android and desktop share the
 * `jvmSharedMain` actual, iOS has a stub actual that fails library reads
 * with a clear message. The public API is identical on every platform.
 */
expect object SpotifyLibraryRepository {
    /**
     * True while a Spotify session is stored. Driven by
     * [Settings.spotifySession], so it flips to false when the session is
     * cleared (sign-out or expiry).
     */
    val isConnected: StateFlow<Boolean>

    /** One page of the user's playlists, Liked Songs first. */
    suspend fun loadUserPlaylists(
        offset: Int = 0,
        limit: Int = 50,
    ): Result<List<SpotifyPlaylist>>

    /**
     * One page of a playlist's tracks. [playlistId] is the bare playlist id
     * from [SpotifyPlaylist.id], or `spotify:collection:tracks` for Liked
     * Songs (which is also what [loadLikedSongs] reads).
     */
    suspend fun loadPlaylistTracks(
        playlistId: String,
        offset: Int = 0,
        limit: Int = 50,
    ): Result<List<SpotifyTrack>>

    /** One page of the user's Liked Songs. */
    suspend fun loadLikedSongs(
        offset: Int = 0,
        limit: Int = 50,
    ): Result<List<SpotifyTrack>>

    /**
     * Matches [track] against YouTube Music with the same matcher the
     * playlist importer uses, then hands the match to the playback handler
     * installed with [setPlaybackHandler]. Fails when no match is found or
     * when no handler is installed; nothing is ever played from Spotify
     * itself.
     */
    suspend fun playTrack(track: SpotifyTrack): Result<Unit>

    /**
     * Imports the playlist into the local library through
     * [UnifiedPlaylistImporter], capped at
     * [UnifiedPlaylistImporter.PLAYLIST_COPY_MAX_TRACKS] songs like every
     * other playlist copy.
     */
    suspend fun importPlaylist(playlistId: String): Result<Unit>

    /**
     * Installs the player callback [playTrack] uses. There is no global
     * player in shared code — the playback controller only exists behind a
     * composition local — so the UI layer that owns it (the Pustaka screen)
     * must install a handler such as `playback::play` once. Pass null to
     * uninstall.
     */
    fun setPlaybackHandler(handler: ((SongItem) -> Unit)?)
}

/** [SpotifyLibraryRepository.isConnected] shared by every platform actual. */
internal object SpotifyConnectionState {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val isConnected: StateFlow<Boolean> =
        snapshotFlow { Settings.shared.spotifySession.isNotBlank() }
            .stateIn(scope, SharingStarted.Eagerly, Settings.shared.spotifySession.isNotBlank())
}

/** The player callback installed by [SpotifyLibraryRepository.setPlaybackHandler]. */
internal object SpotifyPlaybackBridge {
    var handler: ((SongItem) -> Unit)? = null
}

internal fun spotifyTrackToCsvTrack(track: SpotifyTrack): PlaylistImportManager.CsvTrack =
    PlaylistImportManager.CsvTrack(
        title = track.name,
        artist = track.artists,
        videoId = null,
        album = track.album,
        // A zero duration means "unknown": a literal 0 would make the matcher
        // reject every real song.
        durationSeconds = track.durationMs.takeIf { it > 0 }?.div(1000),
    )

/**
 * Resolves a Spotify track to the YouTube Music song it matches, reusing the
 * playlist importer's resolution (search + best-match) instead of inventing
 * a second matcher.
 */
internal suspend fun resolveSpotifyTrack(track: SpotifyTrack): Result<SongItem> =
    try {
        val database = KoinPlatform.getKoin().get<MusicDatabase>()
        val manager = PlaylistImportManager(database, GlobalYouTubeRepository.instance)
        val matches =
            manager.resolveImportTracks(
                tracks = listOf(spotifyTrackToCsvTrack(track)),
                destination = null,
                provider = ImportSourceType.SPOTIFY,
            )
        val song = matches.firstOrNull()?.second
        if (song == null) {
            Result.failure(IllegalStateException("No YouTube Music match found for this Spotify track"))
        } else {
            Result.success(song)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

/**
 * Saves already-loaded Spotify tracks as a new local playlist through the
 * shared import pipeline, capped at
 * [UnifiedPlaylistImporter.PLAYLIST_COPY_MAX_TRACKS] songs.
 */
internal suspend fun executeSpotifyImport(
    title: String,
    tracks: List<PlaylistImportManager.CsvTrack>,
    coverUrl: String?,
): Result<Unit> =
    try {
        val database = KoinPlatform.getKoin().get<MusicDatabase>()
        val manager = PlaylistImportManager(database, GlobalYouTubeRepository.instance)
        UnifiedPlaylistImporter
            .executeImport(
                manager = manager,
                title = title,
                tracks = tracks,
                destination = PlaylistImportManager.Destination.NewLocal,
                provider = ImportSourceType.SPOTIFY,
                coverUrl = coverUrl,
                onStateUpdate = {},
            ).map { }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
