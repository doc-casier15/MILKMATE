package com.milkmate.app.data.repository

import com.milkmate.app.data.local.dao.ReminderHistoryDao
import com.milkmate.app.data.local.entity.ReminderHistoryEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepository @Inject constructor(
    private val reminderDao: ReminderHistoryDao
) {
    fun observeAll(): Flow<List<ReminderHistoryEntity>> = reminderDao.observeAll()

    suspend fun getAllOnce(): List<ReminderHistoryEntity> = reminderDao.getAllOnce()

    suspend fun log(entry: ReminderHistoryEntity): Long = reminderDao.insert(entry)

    /** Used to guarantee the same reminder is never shown twice. */
    suspend fun alreadySent(dedupeKey: String): Boolean = reminderDao.countByKey(dedupeKey) > 0

    suspend fun markSeen(id: Long) = reminderDao.markSeen(id)

    suspend fun delete(id: Long) = reminderDao.deleteById(id)

    suspend fun restore(entries: List<ReminderHistoryEntity>) {
        entries.forEach { reminderDao.insert(it) }
    }

    suspend fun clear() = reminderDao.deleteAll()
}
