package com.milkmate.app.data.repository

import com.milkmate.app.data.local.dao.ShareHistoryDao
import com.milkmate.app.data.local.dao.WhatsAppRecipientDao
import com.milkmate.app.data.local.entity.ShareHistoryEntity
import com.milkmate.app.data.local.entity.WhatsAppRecipientEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Saved WhatsApp recipients + a purely local log of manual shares. */
@Singleton
class ShareRepository @Inject constructor(
    private val recipientDao: WhatsAppRecipientDao,
    private val shareDao: ShareHistoryDao
) {
    fun observeRecipients(): Flow<List<WhatsAppRecipientEntity>> = recipientDao.observeAll()

    suspend fun getRecipientsOnce(): List<WhatsAppRecipientEntity> = recipientDao.getAllOnce()

    suspend fun getDefaultRecipient(): WhatsAppRecipientEntity? = recipientDao.getDefault()

    suspend fun saveRecipient(recipient: WhatsAppRecipientEntity): Long {
        val id = recipientDao.insert(recipient)
        if (recipient.isDefault) {
            recipientDao.clearDefaults()
            recipientDao.insert(recipient.copy(id = id, isDefault = true))
        }
        return id
    }

    suspend fun deleteRecipient(recipient: WhatsAppRecipientEntity) = recipientDao.delete(recipient)

    fun observeShareHistory(): Flow<List<ShareHistoryEntity>> = shareDao.observeAll()

    suspend fun getSharesOnce(): List<ShareHistoryEntity> = shareDao.getAllOnce()

    suspend fun logShare(entry: ShareHistoryEntity): Long = shareDao.insert(entry)

    suspend fun deleteShare(id: Long) = shareDao.deleteById(id)

    suspend fun restoreRecipients(list: List<WhatsAppRecipientEntity>) = recipientDao.insertAll(list)

    suspend fun restoreShares(list: List<ShareHistoryEntity>) {
        list.forEach { shareDao.insert(it) }
    }

    suspend fun clearRecipients() = recipientDao.deleteAll()

    suspend fun clearShares() = shareDao.deleteAll()
}
