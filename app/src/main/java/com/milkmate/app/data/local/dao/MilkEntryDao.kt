package com.milkmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.milkmate.app.data.local.entity.MilkEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MilkEntryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MilkEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<MilkEntryEntity>)

    @Update
    suspend fun update(entry: MilkEntryEntity)

    @Delete
    suspend fun delete(entry: MilkEntryEntity)

    @Query("DELETE FROM milk_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM milk_entries")
    suspend fun deleteAll()

    @Query("SELECT * FROM milk_entries WHERE id = :id")
    suspend fun getById(id: Long): MilkEntryEntity?

    @Query("SELECT * FROM milk_entries ORDER BY date DESC, createdAt DESC")
    fun observeAll(): Flow<List<MilkEntryEntity>>

    @Query("SELECT * FROM milk_entries ORDER BY date DESC, createdAt DESC")
    suspend fun getAllOnce(): List<MilkEntryEntity>

    @Query("SELECT * FROM milk_entries WHERE date >= :start AND date < :end ORDER BY date DESC, createdAt DESC")
    fun observeBetween(start: Long, end: Long): Flow<List<MilkEntryEntity>>

    @Query("SELECT * FROM milk_entries WHERE date >= :start AND date < :end ORDER BY date DESC, createdAt DESC")
    suspend fun getBetween(start: Long, end: Long): List<MilkEntryEntity>

    @Query("SELECT * FROM milk_entries WHERE vendorId = :vendorId ORDER BY date DESC, createdAt DESC")
    fun observeByVendor(vendorId: Long): Flow<List<MilkEntryEntity>>

    @Query("SELECT * FROM milk_entries WHERE vendorId = :vendorId ORDER BY date DESC, createdAt DESC")
    suspend fun getByVendorOnce(vendorId: Long): List<MilkEntryEntity>

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM milk_entries WHERE date >= :start AND date < :end")
    fun observeAmountBetween(start: Long, end: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM milk_entries WHERE date >= :start AND date < :end")
    suspend fun getAmountBetween(start: Long, end: Long): Double

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM milk_entries WHERE date >= :start AND date < :end AND vendorId = :vendorId")
    suspend fun getAmountBetweenForVendor(vendorId: Long, start: Long, end: Long): Double

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM milk_entries WHERE date >= :start AND date < :end AND vendorId = :vendorId")
    fun observeAmountBetweenForVendor(vendorId: Long, start: Long, end: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(bags), 0.0) FROM milk_entries WHERE date >= :start AND date < :end")
    suspend fun getBagsBetween(start: Long, end: Long): Double

    @Query("SELECT COALESCE(SUM(bags), 0.0) FROM milk_entries WHERE date >= :start AND date < :end AND vendorId = :vendorId")
    suspend fun getBagsBetweenForVendor(vendorId: Long, start: Long, end: Long): Double

    @Query("SELECT COALESCE(SUM(bags), 0.0) FROM milk_entries")
    fun observeTotalBags(): Flow<Double>

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM milk_entries")
    fun observeTotalAmount(): Flow<Double>

    @Query("SELECT COUNT(*) FROM milk_entries WHERE date >= :start AND date < :end")
    suspend fun countBetween(start: Long, end: Long): Int

    @Query("SELECT COUNT(*) FROM milk_entries WHERE date = :date AND vendorId IS :vendorId")
    suspend fun countOnDate(date: Long, vendorId: Long?): Int

    @Query("SELECT DISTINCT date FROM milk_entries WHERE date >= :start AND date < :end")
    suspend fun distinctDaysBetween(start: Long, end: Long): List<Long>

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM milk_entries WHERE date = :date")
    fun observeAmountOnDate(date: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM milk_entries WHERE date = :date")
    suspend fun getAmountOnDate(date: Long): Double
}
