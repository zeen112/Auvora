/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora daily streak: a day only counts when the user really listened for at
// least [AUVORA_STREAK_MIN_LISTEN_MS]. The streak is derived from the measured
// play time already stored in the `event` table, so it needs no new tracking
// and it survives backup and restore together with the listening history.

package com.metrolist.shared.db

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Measured listening that qualifies one day for the Auvora streak. */
const val AUVORA_STREAK_MIN_LISTEN_MS = 3 * 60_000L

/** How far back the streak is counted; older days cannot extend a live streak. */
const val AUVORA_STREAK_LOOKBACK_DAYS = 730

data class DailyListening(
    val day: LocalDate,
    val playTimeMs: Long,
)

data class AuvoraStreakState(
    val currentDays: Int,
    val todayMs: Long,
    val todayQualified: Boolean,
)

fun qualifiedStreakDays(
    daily: List<DailyListening>,
    minMs: Long = AUVORA_STREAK_MIN_LISTEN_MS,
): Set<LocalDate> = daily.filter { it.playTimeMs >= minMs }.mapTo(mutableSetOf()) { it.day }

/** Consecutive qualified days ending today, or yesterday when today is not qualified yet. */
fun currentStreakDays(
    qualifiedDays: Set<LocalDate>,
    today: LocalDate,
): Int {
    var cursor = if (today in qualifiedDays) today else today.minus(1, DateTimeUnit.DAY)
    if (cursor !in qualifiedDays) return 0
    var count = 0
    while (cursor in qualifiedDays) {
        count++
        cursor = cursor.minus(1, DateTimeUnit.DAY)
    }
    return count
}

suspend fun MusicDatabase.auvoraStreak(today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())): AuvoraStreakState {
    val zone = TimeZone.currentSystemDefault()
    val sinceMs =
        today
            .minus(AUVORA_STREAK_LOOKBACK_DAYS, DateTimeUnit.DAY)
            .atStartOfDayIn(zone)
            .toEpochMilliseconds()
    val daily = dailyListeningTimes(sinceMs, Clock.System.now().toEpochMilliseconds())
    val qualified = qualifiedStreakDays(daily)
    val todayMs = daily.firstOrNull { it.day == today }?.playTimeMs ?: 0L
    return AuvoraStreakState(
        currentDays = currentStreakDays(qualified, today),
        todayMs = todayMs,
        todayQualified = todayMs >= AUVORA_STREAK_MIN_LISTEN_MS,
    )
}
