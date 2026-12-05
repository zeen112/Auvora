package com.auvora.shared.spotify

import com.auvora.shared.model.SongItem
import com.auvora.shared.playlistimport.UnifiedPlaylistImporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow

/**
 * iOS actual for [SpotifyLibraryRepository].
 *
 * The Spotify client (`meow.nyx.spotlib`) is JVM-only, and there is no
 * Spotify sign-in on iOS, so reading the user's library and Liked Songs is
 * not possible here: those functions fail with a clear message instead of
 * pretending to work. Two operations do not need a session and keep working:
 * [playTrack] resolves the given track against YouTube Music and hands it to
 * the playback handler, and [importPlaylist] imports a *public* playlist
 * through the public embed reader the playlist importer already uses
 * (private playlists fail with the importer's own error).
 */
actual object SpotifyLibraryRepository {
    actual val isConnected: StateFlow<Boolean> = SpotifyConnectionState.isConnected

    actual suspend fun loadUserPlaylists(
        offset: Int,
        limit: Int,
    ): Result<List<SpotifyPlaylist>> =
        Result.failure(
            IllegalStateException("Spotify library is not available on iOS: Spotify sign-in is Android/desktop only"),
        )

    actual suspend fun loadPlaylistTracks(
        playlistId: String,
        offset: Int,
        limit: Int,
    ): Result<List<SpotifyTrack>> =
        Result.failure(
            IllegalStateException("Spotify library is not available on iOS: Spotify sign-in is Android/desktop only"),
        )

    actual suspend fun loadLikedSongs(
        offset: Int,
        limit: Int,
    ): Result<List<SpotifyTrack>> =
        Result.failure(
            IllegalStateException("Spotify library is not available on iOS: Spotify sign-in is Android/desktop only"),
        )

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
        val bareId = playlistId.removePrefix("spotify:playlist:").trim()
        if (bareId.isBlank() || bareId.startsWith("spotify:")) {
            return Result.failure(IllegalArgumentException("playlistId must be a Spotify playlist id"))
        }
        return try {
            val data =
                UnifiedPlaylistImporter.parseFromInput("https://open.spotify.com/playlist/$bareId").getOrThrow()
            executeSpotifyImport(data.title, data.tracks, data.coverUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual fun setPlaybackHandler(handler: ((SongItem) -> Unit)?) {
        SpotifyPlaybackBridge.handler = handler
    }
}
