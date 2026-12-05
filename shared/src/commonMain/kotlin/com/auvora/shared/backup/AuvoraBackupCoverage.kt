/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora: full backup coverage (v2). A backup already contains the whole
// Room database (including the `event` table that streaks and Wrapped are
// derived from) plus every portable setting, because exportBackupSettings
// exports all setting keys except the non-portable ones. This helper makes
// that coverage explicit and checkable: given an exported settings
// snapshot, it lists the Auvora settings that are missing from it, so a
// future setting can never silently fall out of backups.

package com.auvora.shared.backup

import com.auvora.shared.constants.EqualizerActiveProfileIdKey
import com.auvora.shared.constants.EqualizerCurrentProfileJsonKey
import com.auvora.shared.constants.EqualizerEnabledKey
import com.auvora.shared.constants.EqualizerProfilesJsonKey
import com.auvora.shared.constants.LiquidGlassEnabledKey
import com.auvora.shared.constants.LyricsShareImageStyleKey
import com.auvora.shared.constants.LyricsShareVideoStyleKey
import com.auvora.shared.constants.ShowStreakOnHomeKey
import com.auvora.shared.constants.ThemeStyleKey
import com.auvora.shared.settings.PortableSettings

object AuvoraBackupCoverage {
    /** Settings that must survive a backup for Auvora to restore fully. */
    val requiredSettingKeys: List<String> =
        listOf(
            ThemeStyleKey,
            LiquidGlassEnabledKey,
            LyricsShareImageStyleKey,
            LyricsShareVideoStyleKey,
            EqualizerProfilesJsonKey,
            EqualizerCurrentProfileJsonKey,
            EqualizerActiveProfileIdKey,
            EqualizerEnabledKey,
            ShowStreakOnHomeKey,
            "audioQuality",
            "crossfadeEnabled",
            "crossfadeDuration",
            "automixCrossfade",
        )

    /** Database tables that must be present for history, streaks and Wrapped. */
    val requiredDatabaseTables: List<String> =
        listOf(
            "song",
            "playlist",
            "playlist_song_map",
            "event",
            "lyrics",
            "search_history",
            "speed_dial",
            // Auvora journal entries and time capsules live in the same Room
            // database file, so they are backed up and restored with it.
            "song_journal",
            "time_capsule",
        )

    /** Required setting keys absent from [backup]. Empty means full coverage. */
    fun missingSettingKeys(backup: PortableSettings): List<String> {
        val present = backup.entries.mapTo(mutableSetOf()) { it.key }
        return requiredSettingKeys.filterNot { it in present }
    }

    /** True when [backup] covers every required Auvora setting. */
    fun coversAllSettings(backup: PortableSettings): Boolean = missingSettingKeys(backup).isEmpty()
}
