package com.milkmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A payment made to a vendor. Partial payments are supported: the pending
 * balance is always recomputed as (expenses in period - payments in period),
 * so expenses are never silently marked as paid.
 */
@Entity(
    tableName = "payments",
    indices = [Index("vendorId"), Index("paymentDate")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vendorId: Long? = null,
    val amount: Double,
    val paymentDate: Long,
    /** Cash / UPI / Bank Transfer / Cheque / Other. */
    val method: String = "Cash",
    /** Billing period this payment settles (inclusive start, exclusive end). */
    val billingStart: Long,
    val billingEnd: Long,
    /** Human readable receipt / reference number. */
    val reference: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
