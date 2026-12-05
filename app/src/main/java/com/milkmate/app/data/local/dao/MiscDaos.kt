package com.milkmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.milkmate.app.data.local.entity.ShareHistoryEntity
import com.milkmate.app.data.local.entity.RateHistoryEntity
import com.milkmate.app.data.local.entity.NoMilkDayEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShareHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ShareHistoryEntity): Long

    @Query("DELETE FROM share_history")
    suspend fun deleteAll()

    @Query("SELECT * FROM share_history ORDER BY sharedAt DESC")
    fun observeAll(): Flow<List<ShareHistoryEntity>>

    @Query("SELECT * FROM share_history ORDER BY sharedAt DESC")
    suspend fun getAllOnce(): List<ShareHistoryEntity>

    @Query("DELETE FROM share_history WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface RateHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: RateHistoryEntity): Long

    @Query("DELETE FROM rate_history")
    suspend fun deleteAll()

    @Query("SELECT * FROM rate_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RateHistoryEntity>>

    @Query("SELECT * FROM rate_history ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<RateHistoryEntity>

    @Query("SELECT * FROM rate_history WHERE vendorId IS :vendorId ORDER BY effectiveFrom DESC, createdAt DESC LIMIT 1")
    suspend fun latestForVendor(vendorId: Long?): RateHistoryEntity?
}

@Dao
interface NoMilkDayDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: NoMilkDayEntity): Long

    @Query("DELETE FROM no_milk_days")
    suspend fun deleteAll()

    @Query("SELECT * FROM no_milk_days ORDER BY date DESC")
    fun observeAll(): Flow<List<NoMilkDayEntity>>

    @Query("SELECT * FROM no_milk_days ORDER BY date DESC")
    suspend fun getAllOnce(): List<NoMilkDayEntity>

    @Query("SELECT COUNT(*) FROM no_milk_days WHERE date = :date")
    suspend fun countOnDate(date: Long): Int

    @Query("DELETE FROM no_milk_days WHERE date = :date")
    suspend fun deleteOnDate(date: Long)
}
