package com.milkmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local audit log of every reminder that was generated. Used to prevent
 * duplicate notifications for the same billing period and to power the
 * "Reminder History" screen.
 */
@Entity(
    tableName = "reminder_history",
    indices = [Index("vendorId"), Index("createdAt")]
)
data class ReminderHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** PAYMENT_DUE or MISSED_ENTRY. */
    val type: String,
    val vendorId: Long? = null,
    val title: String,
    val message: String,
    val amount: Double = 0.0,
    val billingStart: Long = 0,
    val billingEnd: Long = 0,
    /** Stable key used to avoid sending the same reminder twice. */
    val dedupeKey: String = "",
    val seen: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
