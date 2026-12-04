/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.db.daos

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import com.metrolist.shared.db.entities.SongJournalEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface SongJournalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SongJournalEntry): Long

    @Update
    suspend fun update(entry: SongJournalEntry)

    @Query("DELETE FROM song_journal WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM song_journal WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SongJournalEntry?

    @Query("SELECT * FROM song_journal WHERE songId = :songId ORDER BY createdAtMs DESC")
    fun entriesForSong(songId: String): Flow<List<SongJournalEntry>>

    @Query("SELECT * FROM song_journal WHERE songId = :songId ORDER BY createdAtMs DESC LIMIT 1")
    suspend fun latestForSong(songId: String): SongJournalEntry?

    @Query("SELECT * FROM song_journal ORDER BY createdAtMs DESC LIMIT :limit")
    fun recent(limit: Int): Flow<List<SongJournalEntry>>
}
