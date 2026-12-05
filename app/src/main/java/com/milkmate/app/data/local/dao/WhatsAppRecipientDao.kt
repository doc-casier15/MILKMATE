package com.milkmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.milkmate.app.data.local.entity.WhatsAppRecipientEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WhatsAppRecipientDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recipient: WhatsAppRecipientEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recipients: List<WhatsAppRecipientEntity>)

    @Update
    suspend fun update(recipient: WhatsAppRecipientEntity)

    @Delete
    suspend fun delete(recipient: WhatsAppRecipientEntity)

    @Query("DELETE FROM whatsapp_recipients")
    suspend fun deleteAll()

    @Query("SELECT * FROM whatsapp_recipients ORDER BY isDefault DESC, name ASC")
    fun observeAll(): Flow<List<WhatsAppRecipientEntity>>

    @Query("SELECT * FROM whatsapp_recipients ORDER BY isDefault DESC, name ASC")
    suspend fun getAllOnce(): List<WhatsAppRecipientEntity>

    @Query("SELECT * FROM whatsapp_recipients WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefault(): WhatsAppRecipientEntity?

    @Query("UPDATE whatsapp_recipients SET isDefault = 0")
    suspend fun clearDefaults()
}
