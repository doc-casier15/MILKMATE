package com.milkmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local log of manual WhatsApp shares. Purely informational - MilkMate never
 * claims a message was delivered because sending is always performed by the
 * user inside WhatsApp.
 */
@Entity(tableName = "share_history")
data class ShareHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipientName: String,
    val recipientNumber: String,
    val vendorName: String = "",
    val message: String,
    val amount: Double = 0.0,
    val sharedAt: Long = System.currentTimeMillis()
)
