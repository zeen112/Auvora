package com.auvora.shared.viewmodels

import com.auvora.shared.db.daos.SpeedDialDao
import com.auvora.shared.model.AlbumItem
import com.auvora.shared.model.ArtistItem
import com.auvora.shared.model.PlaylistItem
import com.auvora.shared.model.PodcastItem
import com.auvora.shared.model.SongItem
import com.auvora.shared.model.YTItem
import com.auvora.shared.model.canonicalHomeItemId

internal const val SPEED_DIAL_ITEM_LIMIT = SpeedDialDao.MAX_PINNED_ITEMS

fun shouldShowSpeedDialSurprise(
    mediaItemCount: Int,
    isPinned: Boolean,
): Boolean = isPinned || mediaItemCount > 0

/**
 * Kunci dedup Speed Dial berdasarkan judul yang dinormalisasi (huruf kecil,
 * spasi berlebih diratakan): dua rekaman berbeda dari lagu yang sama — mis.
 * "Negoro Angin" oleh Niken Salindry dan Andy A — punya ID video berbeda,
 * jadi distinctBy(canonicalHomeItemId) tidak menangkapnya dan keduanya
 * tampil berdampingan. Satu judul hanya tampil sekali; kemunculan pertama
 * dipertahankan. Item tanpa judul memakai ID supaya tidak saling menelan.
 */
internal fun speedDialTitleDedupKey(item: YTItem): String =
    item.title
        .trim()
        .replace(Regex("\\s+"), " ")
        .lowercase()
        .takeIf { it.isNotBlank() } ?: canonicalHomeItemId(item)

internal fun List<YTItem>.distinctBySpeedDialTitle(): List<YTItem> = distinctBy(::speedDialTitleDedupKey)

internal fun speedDialRecommendations(
    quickPicks: List<SongItem>,
    otherShelves: List<List<YTItem>>,
    localFallback: List<SongItem>,
    excludedPlaylistIds: Set<String> = emptySet(),
): List<YTItem> {
    val balancedHomeItems =
        buildList {
            repeat(otherShelves.maxOfOrNull { it.size } ?: 0) { index ->
                otherShelves.forEach { shelf -> shelf.getOrNull(index)?.let(::add) }
            }
        }
    return (quickPicks + balancedHomeItems)
        .filterNot { it is PlaylistItem && (it.isEditable || canonicalHomeItemId(it) in excludedPlaylistIds) }
        .distinctBy(::canonicalHomeItemId)
        .distinctBySpeedDialTitle()
        .ifEmpty { localFallback.distinctBy(::canonicalHomeItemId).distinctBySpeedDialTitle() }
}

internal fun <T> personalizedSection(
    apiItems: List<T>,
    localFallback: List<T>,
    isFiltered: Boolean,
): List<T> = apiItems.takeIf { it.isNotEmpty() } ?: localFallback.takeUnless { isFiltered }.orEmpty()

internal fun mergeSpeedDialItems(
    pinned: List<YTItem>,
    recommendations: List<YTItem>,
): List<YTItem> {
    val pins =
        enrichSpeedDialPins(pinned, recommendations.associateBy { it.id })
            .distinctBy(::canonicalHomeItemId)
            .distinctBySpeedDialTitle()
    val mediaItemLimit = maxOf(SPEED_DIAL_ITEM_LIMIT - 1, pins.size)
    return (pins + recommendations)
        .distinctBy(::canonicalHomeItemId)
        .distinctBySpeedDialTitle()
        .take(mediaItemLimit)
}

internal fun enrichSpeedDialPins(
    pinned: List<YTItem>,
    metadata: Map<String, YTItem>,
): List<YTItem> =
    pinned.map { pin ->
        val stored = metadata[pin.id]
        when {
            pin is SongItem && stored is SongItem -> {
                stored.withFallbackMetadata(pin)
            }

            pin is AlbumItem && stored is AlbumItem -> {
                stored.copy(
                    title = stored.title.ifBlank { pin.title },
                    thumbnail = stored.thumbnail.orFallback(pin.thumbnail),
                    artists = stored.artists.withFallbackMetadata(pin.artists),
                    year = stored.year.orFallback(pin.year),
                    playlistId = stored.playlistId.orFallback(pin.playlistId),
                    isExplicit = stored.isExplicit || pin.isExplicit,
                    type = stored.type.orFallback(pin.type),
                    isNew = stored.isNew || pin.isNew,
                )
            }

            pin is ArtistItem && stored is ArtistItem -> {
                stored.copy(
                    title = stored.title.ifBlank { pin.title },
                    thumbnail = stored.thumbnail.orFallback(pin.thumbnail),
                    subscribers = stored.subscribers.orFallback(pin.subscribers),
                    banner = stored.banner.orFallback(pin.banner),
                    description = stored.description.orFallback(pin.description),
                    monthlyListeners = stored.monthlyListeners.orFallback(pin.monthlyListeners),
                    viewCount = stored.viewCount.orFallback(pin.viewCount),
                    radioEndpointParams = stored.radioEndpointParams.orFallback(pin.radioEndpointParams),
                    isSubscribed = stored.isSubscribed || pin.isSubscribed,
                )
            }

            pin is PlaylistItem && stored is PlaylistItem -> {
                stored.copy(
                    title = stored.title.ifBlank { pin.title },
                    thumbnail = pin.thumbnail.orFallback(stored.thumbnail),
                    author = stored.author.orFallback(pin.author),
                    songCount = stored.songCount.orFallback(pin.songCount),
                    playEndpointParams = stored.playEndpointParams.orFallback(pin.playEndpointParams),
                    radioEndpointParams = stored.radioEndpointParams.orFallback(pin.radioEndpointParams),
                    isEditable = stored.isEditable || pin.isEditable,
                    description = stored.description.orFallback(pin.description),
                )
            }

            pin is PlaylistItem && stored == null && !pin.isLocal -> {
                pin.withRemoteBrowseAlias(metadata)
            }

            pin is PodcastItem && stored is PodcastItem -> {
                stored.copy(
                    title = stored.title.ifBlank { pin.title },
                    thumbnail = stored.thumbnail.orFallback(pin.thumbnail),
                    author = stored.author.orFallback(pin.author),
                    episodeCount = stored.episodeCount.orFallback(pin.episodeCount),
                    channelId = stored.channelId.orFallback(pin.channelId),
                )
            }

            else -> {
                pin
            }
        }
    }

private fun PlaylistItem.withRemoteBrowseAlias(metadata: Map<String, YTItem>): PlaylistItem {
    val alias = if (id.startsWith("VL")) id.removePrefix("VL") else "VL$id"
    val remote = (metadata[alias] as? PlaylistItem)?.takeUnless { it.isLocal } ?: return this
    return copy(
        thumbnail = thumbnail.orFallback(remote.thumbnail),
        playEndpointParams = playEndpointParams.orFallback(remote.playEndpointParams),
        radioEndpointParams = radioEndpointParams.orFallback(remote.radioEndpointParams),
    )
}

private fun String?.orFallback(fallback: String?): String? = takeUnless { it.isNullOrBlank() } ?: fallback
