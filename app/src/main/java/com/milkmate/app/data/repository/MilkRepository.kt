package com.milkmate.app.data.repository

import com.milkmate.app.data.local.dao.MilkEntryDao
import com.milkmate.app.data.local.dao.NoMilkDayDao
import com.milkmate.app.data.local.dao.RateHistoryDao
import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.data.local.entity.NoMilkDayEntity
import com.milkmate.app.data.local.entity.RateHistoryEntity
import com.milkmate.app.util.startOfDay
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * All milk-entry related persistence. Every write immediately hits SQLite, so
 * the dashboard (which observes the same tables) refreshes automatically.
 */
@Singleton
class MilkRepository @Inject constructor(
    private val entryDao: MilkEntryDao,
    private val noMilkDayDao: NoMilkDayDao,
    private val rateHistoryDao: RateHistoryDao
) {
    fun observeAll(): Flow<List<MilkEntryEntity>> = entryDao.observeAll()

    fun observeBetween(start: Long, end: Long): Flow<List<MilkEntryEntity>> =
        entryDao.observeBetween(start, end)

    fun observeByVendor(vendorId: Long): Flow<List<MilkEntryEntity>> =
        entryDao.observeByVendor(vendorId)

    suspend fun getById(id: Long): MilkEntryEntity? = entryDao.getById(id)

    suspend fun getAllOnce(): List<MilkEntryEntity> = entryDao.getAllOnce()

    suspend fun addEntry(
        vendorId: Long?,
        date: Long,
        bags: Double,
        pricePerBag: Double,
        milkType: String,
        deliveryTime: String,
        notes: String
    ): Long {
        val entry = MilkEntryEntity(
            vendorId = vendorId,
            date = date.startOfDay(),
            bags = bags,
            pricePerBag = pricePerBag,
            totalAmount = bags * pricePerBag,
            milkType = milkType,
            deliveryTime = deliveryTime,
            notes = notes.trim()
        )
        return entryDao.insert(entry)
    }

    suspend fun updateEntry(entry: MilkEntryEntity) {
        entryDao.update(
            entry.copy(
                date = entry.date.startOfDay(),
                totalAmount = entry.bags * entry.pricePerBag,
                notes = entry.notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteEntry(entry: MilkEntryEntity) = entryDao.delete(entry)

    suspend fun deleteEntryById(id: Long) = entryDao.deleteById(id)

    /** True when an entry already exists for the same day + vendor (duplicate warning). */
    suspend fun hasDuplicate(date: Long, vendorId: Long?): Boolean =
        entryDao.countOnDate(date.startOfDay(), vendorId) > 0

    suspend fun bagsBetween(start: Long, end: Long): Double = entryDao.getBagsBetween(start, end)

    suspend fun amountBetween(start: Long, end: Long): Double = entryDao.getAmountBetween(start, end)

    suspend fun amountBetweenForVendor(vendorId: Long, start: Long, end: Long): Double =
        entryDao.getAmountBetweenForVendor(vendorId, start, end)

    suspend fun bagsBetweenForVendor(vendorId: Long, start: Long, end: Long): Double =
        entryDao.getBagsBetweenForVendor(vendorId, start, end)

    suspend fun countBetween(start: Long, end: Long): Int = entryDao.countBetween(start, end)

    // ---- "No milk today" markers -------------------------------------------------

    fun observeNoMilkDays(): Flow<List<NoMilkDayEntity>> = noMilkDayDao.observeAll()

    suspend fun markNoMilkToday(date: Long, note: String = "") {
        noMilkDayDao.insert(NoMilkDayEntity(date = date.startOfDay(), note = note.trim()))
    }

    suspend fun isNoMilkDay(date: Long): Boolean = noMilkDayDao.countOnDate(date.startOfDay()) > 0

    suspend fun clearNoMilkDay(date: Long) = noMilkDayDao.deleteOnDate(date.startOfDay())

    // ---- Rate history ------------------------------------------------------------

    suspend fun recordRate(vendorId: Long?, milkType: String, pricePerBag: Double) {
        rateHistoryDao.insert(
            RateHistoryEntity(
                vendorId = vendorId,
                milkType = milkType,
                pricePerBag = pricePerBag,
                effectiveFrom = System.currentTimeMillis()
            )
        )
    }

    fun observeRateHistory(): Flow<List<RateHistoryEntity>> = rateHistoryDao.observeAll()

    // ---- Backup support ----------------------------------------------------------

    suspend fun restoreEntries(entries: List<MilkEntryEntity>) = entryDao.insertAll(entries)

    suspend fun clearEntries() = entryDao.deleteAll()

    suspend fun restoreNoMilkDays(days: List<NoMilkDayEntity>) {
        days.forEach { noMilkDayDao.insert(it) }
    }

    suspend fun getAllNoMilkDays(): List<NoMilkDayEntity> = noMilkDayDao.getAllOnce()

    suspend fun clearNoMilkDays() = noMilkDayDao.deleteAll()
}
