/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.db.daos

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.metrolist.shared.db.entities.TimeCapsule
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeCapsuleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(capsule: TimeCapsule): Long

    @Query("DELETE FROM time_capsule WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM time_capsule WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TimeCapsule?

    @Query("SELECT * FROM time_capsule ORDER BY unlockAtMs ASC")
    fun all(): Flow<List<TimeCapsule>>
}
