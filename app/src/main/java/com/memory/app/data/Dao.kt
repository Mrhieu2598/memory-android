package com.memory.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM events")
    fun eventsFlow(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events")
    suspend fun events(): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun event(id: Long): EventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(e: EventEntity): Long

    @Delete
    suspend fun deleteEvent(e: EventEntity)

    @Query("SELECT * FROM memories ORDER BY date DESC")
    fun memoriesFlow(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY date DESC")
    suspend fun memories(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(m: MemoryEntity): Long

    @Delete
    suspend fun deleteMemory(m: MemoryEntity)

    @Query("DELETE FROM events WHERE isSample = 1")
    suspend fun deleteSampleEvents()

    @Query("DELETE FROM memories WHERE isSample = 1")
    suspend fun deleteSampleMemories()
}
