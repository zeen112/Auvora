package com.auvora.shared.settings

import com.auvora.shared.model.CollectionSort
import com.auvora.shared.model.PlaylistSongSort
import com.auvora.shared.model.SortDirection
import kotlinx.serialization.Serializable

@Serializable
data class SavedPlaylistSongSorting(
    val sort: PlaylistSongSort,
    val direction: SortDirection,
)

@Serializable
data class SavedPlaylistCollectionSorting(
    val sort: CollectionSort,
    val direction: SortDirection,
)
