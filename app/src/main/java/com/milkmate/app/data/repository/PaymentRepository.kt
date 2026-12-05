package com.milkmate.app.data.repository

import com.milkmate.app.data.local.dao.PaymentDao
import com.milkmate.app.data.local.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentRepository @Inject constructor(
    private val paymentDao: PaymentDao
) {
    fun observeAll(): Flow<List<PaymentEntity>> = paymentDao.observeAll()

    fun observeByVendor(vendorId: Long?): Flow<List<PaymentEntity>> = paymentDao.observeByVendor(vendorId)

    suspend fun getAllOnce(): List<PaymentEntity> = paymentDao.getAllOnce()

    suspend fun getById(id: Long): PaymentEntity? = paymentDao.getById(id)

    suspend fun addPayment(
        vendorId: Long?,
        amount: Double,
        paymentDate: Long,
        method: String,
        billingStart: Long,
        billingEnd: Long,
        reference: String,
        notes: String
    ): Long {
        val payment = PaymentEntity(
            vendorId = vendorId,
            amount = amount,
            paymentDate = paymentDate,
            method = method,
            billingStart = billingStart,
            billingEnd = billingEnd,
            reference = reference.trim(),
            notes = notes.trim()
        )
        return paymentDao.insert(payment)
    }

    suspend fun update(payment: PaymentEntity) = paymentDao.update(payment)

    suspend fun delete(payment: PaymentEntity) = paymentDao.delete(payment)

    suspend fun deleteById(id: Long) = paymentDao.deleteById(id)

    suspend fun totalPaid(): Double = paymentDao.getTotalPaid()

    suspend fun paidBetweenForVendor(vendorId: Long?, start: Long, end: Long): Double =
        paymentDao.getPaidBetweenForVendor(vendorId, start, end)

    suspend fun totalPaidForVendor(vendorId: Long?): Double = paymentDao.getTotalPaidForVendor(vendorId)

    suspend fun getForPeriod(vendorId: Long?, start: Long, end: Long): List<PaymentEntity> =
        paymentDao.getForPeriod(vendorId, start, end)

    suspend fun countForPeriod(vendorId: Long?, start: Long, end: Long): Int =
        paymentDao.countForPeriod(vendorId, start, end)

    suspend fun restore(payments: List<PaymentEntity>) = paymentDao.insertAll(payments)

    suspend fun clear() = paymentDao.deleteAll()
}
