package com.auvora.shared.spotify

import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.import_default_imported_playlist_title
import com.auvora.shared.model.SongItem
import com.auvora.shared.network.sharedHttpEngine
import com.auvora.shared.playlistimport.UnifiedPlaylistImporter
import com.auvora.shared.settings.Settings
import com.auvora.shared.spotifyimport.SpotifyImportManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import meow.nyx.spotlib.LogLevel
import meow.nyx.spotlib.PlaylistMeta
import meow.nyx.spotlib.SpotifyClient
import meow.nyx.spotlib.SpotifyConfig
import meow.nyx.spotlib.SpotifySession
import meow.nyx.spotlib.SpotifySessionExpiredException
import meow.nyx.spotlib.TrackItem
import org.jetbrains.compose.resources.getString

/**
 * JVM actual for [SpotifyLibraryRepository], shared by Android and desktop.
 *
 * Reads go through the app's existing web-player client (`SpotifyClient`
 * over `api-partner.spotify.com/pathfinder/v2/query`): the stored
 * `sp_dc` session is exchanged for a web-player access token, exactly like
 * the playlist import flow does. There is no OAuth token and no
 * `api.spotify.com` call anywhere in the app.
 *
 * The client is rebuilt whenever the stored session changes, so signing in,
 * out, or switching accounts in the import flow is picked up here without
 * restarting the app. Playlist and track pages are cached in memory as a
 * growing prefix per playlist, so paging forward never re-fetches pages that
 * were already loaded; the cache is dropped when the session is rebuilt.
 */
actual object SpotifyLibraryRepository {
    actual val isConnected: StateFlow<Boolean> = SpotifyConnectionState.isConnected

    /** Liked Songs pseudo-playlist URI, also used as its [SpotifyPlaylist.id]. */
    private const val LIKED_SONGS_URI = "spotify:collection:tracks"

    private val sessionJson = Json { ignoreUnknownKeys = true }

    private val clientMutex = Mutex()
    private var client: SpotifyClient? = null

    /** Stored session JSON the current [client] was built from. */
    private var lastStoredSession: String? = null

    private val cacheMutex = Mutex()
    private var playlistsCache: List<PlaylistMeta>? = null

    /** Loaded track prefix per playlist URI. */
    private val tracksCache = mutableMapOf<String, List<TrackItem>>()

    actual suspend fun loadUserPlaylists(
        offset: Int,
        limit: Int,
    ): Result<List<SpotifyPlaylist>> {
        if (offset < 0 || limit <= 0) {
            return Result.failure(IllegalArgumentException("offset must be >= 0 and limit must be > 0"))
        }
        return withClient { active ->
            val cached = cacheMutex.withLock { playlistsCache }
            val metas =
                cached ?: active.listPlaylists(includeLikedSongs = true).also { loaded ->
                    cacheMutex.withLock { if (playlistsCache == null) playlistsCache = loaded }
                }
            metas.drop(offset).take(limit).map { it.toSpotifyPlaylist() }
        }
    }

    actual suspend fun loadPlaylistTracks(
        playlistId: String,
        offset: Int,
        limit: Int,
    ): Result<List<SpotifyTrack>> {
        if (offset < 0 || limit <= 0) {
            return Result.failure(IllegalArgumentException("offset must be >= 0 and limit must be > 0"))
        }
        if (playlistId.isBlank()) {
            return Result.failure(IllegalArgumentException("playlistId must not be blank"))
        }
        if (playlistId == LIKED_SONGS_URI || playlistId == "liked") {
            return loadLikedSongs(offset, limit)
        }
        val uri = playlistId.takeIf { it.startsWith("spotify:") } ?: "spotify:playlist:$playlistId"
        return loadTracks(uri, offset, limit)
    }

    actual suspend fun loadLikedSongs(
        offset: Int,
        limit: Int,
    ): Result<List<SpotifyTrack>> {
        if (offset < 0 || limit <= 0) {
            return Result.failure(IllegalArgumentException("offset must be >= 0 and limit must be > 0"))
        }
        return loadTracks(LIKED_SONGS_URI, offset, limit)
    }

    actual suspend fun playTrack(track: SpotifyTrack): Result<Unit> {
        val song = resolveSpotifyTrack(track).getOrElse { return Result.failure(it) }
        val handler =
            SpotifyPlaybackBridge.handler
                ?: return Result.failure(
                    IllegalStateException(
                        "Spotify playback is not wired yet: install a handler with setPlaybackHandler first",
                    ),
                )
        return try {
            handler(song)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun importPlaylist(playlistId: String): Result<Unit> {
        if (playlistId.isBlank()) {
            return Result.failure(IllegalArgumentException("playlistId must not be blank"))
        }
        val isLiked = playlistId == LIKED_SONGS_URI || playlistId == "liked"
        val meta = playlistMetaFor(playlistId)
        val title = meta?.name ?: getString(Res.string.import_default_imported_playlist_title)
        val tracks =
            if (isLiked) {
                loadLikedSongs(0, UnifiedPlaylistImporter.PLAYLIST_COPY_MAX_TRACKS)
            } else {
                loadPlaylistTracks(playlistId, 0, UnifiedPlaylistImporter.PLAYLIST_COPY_MAX_TRACKS)
            }.getOrElse { return Result.failure(it) }
        if (tracks.isEmpty()) {
            return Result.failure(IllegalStateException("The Spotify playlist has no importable tracks"))
        }
        return executeSpotifyImport(title, tracks.map(::spotifyTrackToCsvTrack), meta?.image)
    }

    actual fun setPlaybackHandler(handler: ((SongItem) -> Unit)?) {
        SpotifyPlaybackBridge.handler = handler
    }

    private suspend fun loadTracks(
        uri: String,
        offset: Int,
        limit: Int,
    ): Result<List<SpotifyTrack>> =
        withClient { active ->
            val cached = cacheMutex.withLock { tracksCache[uri].orEmpty() }
            val items =
                if (cached.size >= offset + limit) {
                    cached
                } else {
                    // spotlib pages from the start of the playlist, so
                    // extend the cached prefix up to the requested end.
                    val loaded =
                        if (uri == LIKED_SONGS_URI) {
                            active.likedSongs(offset + limit)
                        } else {
                            active.playlistTracks(uri, offset + limit)
                        }
                    cacheMutex.withLock { tracksCache[uri] = loaded }
                    loaded
                }
            items.drop(offset).take(limit).map { it.toSpotifyTrack() }
        }

    private suspend fun playlistMetaFor(playlistId: String): PlaylistMeta? {
        fun findInCache(): PlaylistMeta? = playlistsCache?.firstOrNull { it.uri == playlistId || it.toSpotifyPlaylist().id == playlistId }

        cacheMutex.withLock { findInCache() }?.let { return it }
        // Populate the cache from the library (loads every playlist, not
        // just the returned page), then look again.
        loadUserPlaylists(0, 50).getOrNull()
        return cacheMutex.withLock { findInCache() }
    }

    /**
     * Runs [block] with an authenticated client, persisting refreshed tokens
     * afterwards and clearing the stored session when Spotify reports it
     * expired, mirroring [SpotifyImportManager].
     */
    private suspend fun <T> withClient(block: suspend (SpotifyClient) -> T): Result<T> =
        try {
            val active = authenticatedClient()
            val result = block(active)
            clientMutex.withLock { persistAfterUseLocked() }
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SpotifySessionExpiredException) {
            clientMutex.withLock { invalidateSessionLocked() }
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }

    private suspend fun authenticatedClient(): SpotifyClient {
        val stored = Settings.shared.spotifySession
        if (stored.isBlank()) {
            clientMutex.withLock { closeClientLocked() }
            throw IllegalStateException("Sign in to Spotify first")
        }
        return clientMutex.withLock {
            val active = client
            if (active != null && stored == lastStoredSession) return@withLock active
            closeClientLocked()
            val candidate = createClient()
            try {
                val session = runCatching { sessionJson.decodeFromString<SpotifySession>(stored) }.getOrNull()
                if (session?.hasLoginCookie == true) {
                    candidate.attachSession(session)
                    candidate.ensureAuth()
                } else {
                    // Stored value is a bare sp_dc cookie rather than session JSON.
                    candidate.loginWithSession(stored)
                }
                // The returned value is the stored session the client was
                // built from: when another flow replaced the session
                // meanwhile, this is the old value, so the next call
                // rebuilds the client instead of reusing a stale one.
                lastStoredSession = persistSessionLocked(candidate, stored)
                client = candidate
                candidate
            } catch (e: CancellationException) {
                candidate.close()
                throw e
            } catch (e: SpotifySessionExpiredException) {
                candidate.close()
                clearStoredSessionLocked()
                throw e
            } catch (e: Exception) {
                candidate.close()
                throw e
            }
        }
    }

    private fun createClient(): SpotifyClient =
        SpotifyClient.create(
            SpotifyConfig(
                engine = sharedHttpEngine,
                // No platform logger is available in shared JVM code; the
                // import flows log with their own platform loggers.
                logLevel = LogLevel.NONE,
            ),
        )

    /**
     * Persists the candidate's (possibly refreshed) session, unless another
     * flow replaced the stored session meanwhile. Returns the stored value
     * the client was built from, so the caller can record it in
     * [lastStoredSession].
     */
    private fun persistSessionLocked(
        candidate: SpotifyClient,
        expectedStored: String,
    ): String {
        if (Settings.shared.spotifySession != expectedStored) return expectedStored
        val encoded = sessionJson.encodeToString(candidate.session)
        if (encoded != expectedStored) Settings.shared.spotifySession = encoded
        return Settings.shared.spotifySession
    }

    private fun persistAfterUseLocked() {
        val active = client ?: return
        if (Settings.shared.spotifySession != lastStoredSession) return
        val encoded = sessionJson.encodeToString(active.session)
        if (encoded != lastStoredSession) {
            Settings.shared.spotifySession = encoded
            lastStoredSession = encoded
        }
    }

    private suspend fun invalidateSessionLocked() {
        closeClientLocked()
        clearStoredSessionLocked()
    }

    private suspend fun closeClientLocked() {
        client?.close()
        client = null
        lastStoredSession = null
        // The cached library belongs to the old session.
        cacheMutex.withLock {
            playlistsCache = null
            tracksCache.clear()
        }
    }

    private fun clearStoredSessionLocked() {
        // Called only while holding clientMutex; the cache is already
        // dropped by closeClientLocked, and clearing the stored value flips
        // isConnected to false.
        Settings.shared.spotifySession = ""
    }
}

private fun PlaylistMeta.toSpotifyPlaylist(): SpotifyPlaylist {
    val id =
        when {
            uri == "spotify:collection:tracks" -> uri
            uri.startsWith("spotify:playlist:") -> uri.removePrefix("spotify:playlist:")
            else -> uri
        }
    return SpotifyPlaylist(
        id = id,
        name = name,
        description = description,
        coverUrl = image,
        // libraryV3 reports no track count for regular playlists; Liked
        // Songs is the only entry with a real count.
        trackCount = trackCount,
        ownerName = owner.orEmpty(),
    )
}

private fun TrackItem.toSpotifyTrack(): SpotifyTrack =
    SpotifyTrack(
        id = uri,
        name = name,
        artists = artists.joinToString(", "),
        album = album.orEmpty(),
        // spotlib's track parser does not capture cover art.
        coverUrl = null,
        durationMs = durationMs ?: 0L,
    )
