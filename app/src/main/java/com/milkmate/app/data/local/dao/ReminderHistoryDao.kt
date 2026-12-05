package com.milkmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.milkmate.app.data.local.entity.ReminderHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderHistoryEntity): Long

    @Query("DELETE FROM reminder_history")
    suspend fun deleteAll()

    @Query("SELECT * FROM reminder_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReminderHistoryEntity>>

    @Query("SELECT * FROM reminder_history ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<ReminderHistoryEntity>

    @Query("SELECT COUNT(*) FROM reminder_history WHERE dedupeKey = :key")
    suspend fun countByKey(key: String): Int

    @Query("SELECT * FROM reminder_history WHERE dedupeKey = :key LIMIT 1")
    suspend fun getByKey(key: String): ReminderHistoryEntity?

    @Query("UPDATE reminder_history SET seen = 1 WHERE id = :id")
    suspend fun markSeen(id: Long)

    @Query("DELETE FROM reminder_history WHERE id = :id")
    suspend fun deleteById(id: Long)
}
