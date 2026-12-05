package com.milkmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single milk delivery record. Multiple entries per day are allowed (e.g. a
 * morning and an evening delivery) which is why there is no uniqueness
 * constraint on [date].
 */
@Entity(
    tableName = "milk_entries",
    foreignKeys = [
        ForeignKey(
            entity = VendorEntity::class,
            parentColumns = ["id"],
            childColumns = ["vendorId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("vendorId"), Index("date")]
)
data class MilkEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Nullable so an entry survives even if its vendor is later removed. */
    val vendorId: Long? = null,
    /** Start-of-day epoch millis in the device time zone. */
    val date: Long,
    val bags: Double,
    val pricePerBag: Double,
    /** bags * pricePerBag, persisted for fast aggregation. */
    val totalAmount: Double,
    val milkType: String = "Cow",
    /** "Morning" or "Evening". */
    val deliveryTime: String = "Morning",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
