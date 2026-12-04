/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Automix: the next song is picked at random *within* the same genre as the
// song before it, instead of a pure shuffle. YouTube Music rarely reports a
// genre per song — SongItem.genre is only filled for recognised songs — so the
// genre is a best-effort signal: same artist is the fallback, and when neither
// is known the songs keep YouTube radio order instead of being forced into an
// unrelated group.

package com.metrolist.shared.model

import com.metrolist.shared.settings.Settings
import kotlin.random.Random

fun SongItem.automixGenreKey(): String? = genre?.trim()?.lowercase()?.takeIf { it.isNotBlank() }

fun SongItem.automixArtistKey(): String? =
    artists
        .firstOrNull()
        ?.name
        ?.trim()
        ?.lowercase()
        ?.takeIf { it.isNotBlank() }

/** Grouping key for Automix ordering: genre first, then the lead artist. */
fun SongItem.automixGroupKey(): String? = automixGenreKey() ?: automixArtistKey()

/**
 * Orders [songs] so consecutive songs stay in the same genre (or artist):
 * the seed's group first, then the other groups largest first, shuffled
 * inside each group. Songs without any grouping signal keep their radio
 * order at the end. With no seed the input order is preserved.
 */
fun orderAutomixSongs(
    seed: SongItem?,
    songs: List<SongItem>,
    random: Random = Random.Default,
): List<SongItem> {
    if (songs.size < 2) return songs
    val seedKey = seed?.automixGroupKey()
    val grouped = songs.groupBy { it.automixGroupKey() }
    val known = grouped.filterKeys { it != null }
    if (known.isEmpty()) return songs
    val orderedKeys =
        buildList {
            seedKey?.let { if (it in known) add(it) }
            addAll(known.keys.filterNot { it == seedKey }.sortedByDescending { known.getValue(it).size })
        }
    return orderedKeys.flatMap { known.getValue(it).shuffled(random) } + grouped[null].orEmpty()
}

/** Picks the next song: same genre first, then same artist, then any unplayed song. */
fun pickNextAutomixSong(
    current: SongItem?,
    candidates: List<SongItem>,
    playedIds: Set<String>,
    random: Random = Random.Default,
): SongItem? {
    val fresh = candidates.filter { it.id !in playedIds && it.id.isNotBlank() }
    if (fresh.isEmpty()) return null
    val genre = current?.automixGenreKey()
    val sameGenre = genre?.let { key -> fresh.filter { it.automixGenreKey() == key } }.orEmpty()
    if (sameGenre.isNotEmpty()) return sameGenre.random(random)
    val artist = current?.automixArtistKey()
    val sameArtist = artist?.let { key -> fresh.filter { it.automixArtistKey() == key } }.orEmpty()
    if (sameArtist.isNotEmpty()) return sameArtist.random(random)
    return fresh.random(random)
}

/**
 * Turns crossfade on for an Automix queue when the Automix crossfade setting
 * is on. The player reads Settings.shared.crossfadeEnabled live, so this
 * takes effect for the transitions that follow. It never turns crossfade off.
 */
fun applyAutomixCrossfade() {
    if (Settings.shared.automixCrossfade) Settings.shared.crossfadeEnabled = true
}
