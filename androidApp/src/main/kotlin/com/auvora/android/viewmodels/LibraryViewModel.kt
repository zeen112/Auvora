package com.auvora.android.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auvora.shared.db.MusicDatabase
import com.auvora.shared.model.PlaylistItem
import com.auvora.shared.playlist.createStoredLocalPlaylist
import com.auvora.shared.playlist.createStoredPlaylist
import com.auvora.shared.playlist.deleteStoredPlaylist
import com.auvora.shared.playlist.renameStoredPlaylist
import com.auvora.shared.state.GlobalYouTubeRepository
import kotlinx.coroutines.launch
import com.auvora.shared.viewmodels.LibraryViewModel as SharedLibraryViewModel

class LibraryViewModel(
    private val database: MusicDatabase,
) : ViewModel() {
    val shared = SharedLibraryViewModel(viewModelScope, database)

    fun createPlaylist(
        name: String,
        local: Boolean,
        onResult: (Result<String>) -> Unit,
    ) {
        viewModelScope.launch {
            val result =
                if (local) {
                    createStoredLocalPlaylist(database, name).map { it.id }
                } else {
                    val repository = GlobalYouTubeRepository.instance
                    if (repository.canManagePlaylists()) {
                        createStoredPlaylist(database, repository, name)
                    } else {
                        Result.failure(IllegalStateException())
                    }
                }
            if (result.isSuccess) shared.refresh()
            onResult(result)
        }
    }

    fun renamePlaylist(
        playlist: PlaylistItem,
        name: String,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = renameStoredPlaylist(database, GlobalYouTubeRepository.instance, playlist.id, name)
            if (result.isSuccess) shared.refresh()
            onResult(result)
        }
    }

    fun deletePlaylist(
        playlist: PlaylistItem,
        onResult: (Result<Unit>) -> Unit,
    ) = viewModelScope.launch {
        val result = deleteStoredPlaylist(database, GlobalYouTubeRepository.instance, playlist.id)
        if (result.isSuccess) {
            shared.onItemDeleted(playlist)
            shared.refresh(force = true)
        }
        onResult(result)
    }
}
