package com.milkmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A saved WhatsApp recipient (personal or vendor contact) for manual sharing. */
@Entity(tableName = "whatsapp_recipients")
data class WhatsAppRecipientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val number: String,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
