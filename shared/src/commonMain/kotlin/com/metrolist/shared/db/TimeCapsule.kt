/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Time Capsule. Two parts share this file: the automatic "a year
// ago today" playlist, read straight from the stored play history, and the
// helpers for sealed capsules, whose song ids live as a JSON array in the
// `time_capsule` table. Both survive backup and restore with the whole
// Room database, so no backup format change is needed.

package com.metrolist.shared.db

import com.metrolist.shared.db.entities.TimeCapsule
import com.metrolist.shared.model.SongItem
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/** Songs played on this calendar day last year, most played first. Empty when that day has no history. */
suspend fun MusicDatabase.lastYearTodaySongs(
    today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
): List<SongItem> {
    val zone = TimeZone.currentSystemDefault()
    val lastYear = today.minus(1, DateTimeUnit.YEAR)
    val sinceMs = lastYear.atStartOfDayIn(zone).toEpochMilliseconds()
    val untilMs = lastYear.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds() - 1
    val groups = historySongStatistics(sinceMs, untilMs)
    return statisticsSongs(groups)
}

/** The calendar day a capsule's songs were sealed for, one year after [today]. */
fun timeCapsuleDefaultUnlockDate(today: LocalDate): LocalDate = today.plus(1, DateTimeUnit.YEAR)

fun timeCapsuleSongIdsJson(songIds: List<String>): String = Json.encodeToString(songIds)

/** Stored ids, in order. A malformed row reads as empty rather than crashing the list. */
fun TimeCapsule.songIdList(): List<String> =
    runCatching { Json.decodeFromString<List<String>>(songIds) }.getOrDefault(emptyList())

fun TimeCapsule.isUnlocked(nowMs: Long = Clock.System.now().toEpochMilliseconds()): Boolean = nowMs >= unlockAtMs

/** Milliseconds left until the capsule opens; zero once unlocked. */
fun TimeCapsule.remainingMs(nowMs: Long = Clock.System.now().toEpochMilliseconds()): Long =
    (unlockAtMs - nowMs).coerceAtLeast(0L)
