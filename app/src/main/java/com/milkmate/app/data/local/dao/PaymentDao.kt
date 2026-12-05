package com.milkmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.milkmate.app.data.local.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<PaymentEntity>)

    @Update
    suspend fun update(payment: PaymentEntity)

    @Delete
    suspend fun delete(payment: PaymentEntity)

    @Query("DELETE FROM payments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM payments")
    suspend fun deleteAll()

    @Query("SELECT * FROM payments WHERE id = :id")
    suspend fun getById(id: Long): PaymentEntity?

    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, createdAt DESC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, createdAt DESC")
    suspend fun getAllOnce(): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE vendorId IS :vendorId ORDER BY paymentDate DESC, createdAt DESC")
    fun observeByVendor(vendorId: Long?): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE billingStart = :start AND billingEnd = :end AND vendorId IS :vendorId ORDER BY paymentDate DESC")
    suspend fun getForPeriod(vendorId: Long?, start: Long, end: Long): List<PaymentEntity>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments")
    fun observeTotalPaid(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments")
    suspend fun getTotalPaid(): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments WHERE vendorId IS :vendorId AND paymentDate >= :start AND paymentDate < :end")
    suspend fun getPaidBetweenForVendor(vendorId: Long?, start: Long, end: Long): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments WHERE paymentDate >= :start AND paymentDate < :end")
    suspend fun getPaidBetween(start: Long, end: Long): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments WHERE vendorId IS :vendorId")
    suspend fun getTotalPaidForVendor(vendorId: Long?): Double

    @Query("SELECT COUNT(*) FROM payments WHERE billingStart = :start AND billingEnd = :end AND vendorId IS :vendorId")
    suspend fun countForPeriod(vendorId: Long?, start: Long, end: Long): Int
}
