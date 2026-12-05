package com.milkmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A milk vendor. Every vendor keeps an independent billing cycle so payments
 * and pending balances never leak between suppliers.
 */
@Entity(tableName = "vendors")
data class VendorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mobileNumber: String = "",
    val whatsappNumber: String = "",
    val milkType: String = "Cow",
    val pricePerBag: Double = 0.0,
    /** Payment cycle length in days (7 / 10 / 15 / 30 / custom). */
    val paymentCycleDays: Int = 10,
    /** First day of the very first billing period (epoch millis, start of day). */
    val billingStartDate: Long,
    val notes: String = "",
    val isDefault: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
