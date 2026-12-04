/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Song Journal: a note a listener writes about a song, with the
// moment it belongs to. Title and artist are snapshotted so an entry still
// reads if the song later leaves the library. No foreign key on purpose:
// deleting a song must not delete the memory attached to it.

package com.metrolist.shared.db.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "song_journal",
    indices = [
        Index(
            value = ["songId", "createdAtMs"],
            unique = false,
        ),
    ],
)
data class SongJournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: String,
    val title: String,
    val artist: String,
    val note: String,
    val momentLabel: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)
