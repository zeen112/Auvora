package com.auvora.shared.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.auvora.shared.model.SongItem
import com.auvora.shared.playlist.LibraryBookmarkMutations
import com.auvora.shared.state.SongLibraryState
import com.auvora.shared.state.SongLikeState
import com.auvora.shared.state.SongMetadataState

@Composable
fun SongLikeState.isLikedAsState(songId: String): Boolean {
    val ids = likedSongIds.collectAsState().value
    val preview = remotePreview.collectAsState().value
    return songId.isNotBlank() && (songId in ids || preview?.containsKey(songId) == true)
}

@Composable
fun SongLikeState.isDislikedAsState(songId: String): Boolean = songId.isNotBlank() && songId in dislikedSongIds.collectAsState().value

@Composable
fun SongLibraryState.isInLibraryAsState(song: SongItem): Boolean {
    val storedInLibrary = SongMetadataState.isInLibraryAsState(song)
    return LibraryBookmarkMutations.choice("song:${song.id}") ?: storedInLibrary
}
