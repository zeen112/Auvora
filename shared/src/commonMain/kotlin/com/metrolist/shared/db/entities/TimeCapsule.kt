/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Time Capsule: a sealed set of songs that only opens on
// [unlockAtMs]. Song ids are stored as a JSON array in [songIds]; no
// foreign key, so a capsule survives songs leaving the library.

package com.metrolist.shared.db.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "time_capsule")
data class TimeCapsule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val songIds: String,
    val unlockAtMs: Long,
    val createdAtMs: Long,
)
