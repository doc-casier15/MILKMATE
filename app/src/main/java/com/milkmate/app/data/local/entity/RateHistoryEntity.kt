package com.milkmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Historical record of a milk rate change, kept for reporting/audit. */
@Entity(
    tableName = "rate_history",
    indices = [Index("vendorId")]
)
data class RateHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vendorId: Long? = null,
    val milkType: String = "Cow",
    val pricePerBag: Double,
    val effectiveFrom: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)
