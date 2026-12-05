package com.milkmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Explicitly marks a day on which no milk was purchased. A missing entry is
 * NEVER assumed to mean zero consumption - this record is what confirms it.
 */
@Entity(
    tableName = "no_milk_days",
    indices = [Index(value = ["date"], unique = true)]
)
data class NoMilkDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Start-of-day epoch millis. */
    val date: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
