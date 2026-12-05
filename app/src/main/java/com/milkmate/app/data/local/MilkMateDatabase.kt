package com.milkmate.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.milkmate.app.data.local.dao.MilkEntryDao
import com.milkmate.app.data.local.dao.NoMilkDayDao
import com.milkmate.app.data.local.dao.PaymentDao
import com.milkmate.app.data.local.dao.RateHistoryDao
import com.milkmate.app.data.local.dao.ReminderHistoryDao
import com.milkmate.app.data.local.dao.ShareHistoryDao
import com.milkmate.app.data.local.dao.VendorDao
import com.milkmate.app.data.local.dao.WhatsAppRecipientDao
import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.data.local.entity.NoMilkDayEntity
import com.milkmate.app.data.local.entity.PaymentEntity
import com.milkmate.app.data.local.entity.RateHistoryEntity
import com.milkmate.app.data.local.entity.ReminderHistoryEntity
import com.milkmate.app.data.local.entity.ShareHistoryEntity
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.data.local.entity.WhatsAppRecipientEntity

/**
 * Offline-first SQLite database. Everything MilkMate needs is stored here; no
 * network or cloud backend is ever required.
 *
 * The schema is exported to `schemas/` so that future versions can ship
 * explicit migrations that preserve user records across app updates.
 */
@Database(
    entities = [
        MilkEntryEntity::class,
        VendorEntity::class,
        PaymentEntity::class,
        ReminderHistoryEntity::class,
        WhatsAppRecipientEntity::class,
        ShareHistoryEntity::class,
        RateHistoryEntity::class,
        NoMilkDayEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MilkMateDatabase : RoomDatabase() {
    abstract fun milkEntryDao(): MilkEntryDao
    abstract fun vendorDao(): VendorDao
    abstract fun paymentDao(): PaymentDao
    abstract fun reminderHistoryDao(): ReminderHistoryDao
    abstract fun whatsAppRecipientDao(): WhatsAppRecipientDao
    abstract fun shareHistoryDao(): ShareHistoryDao
    abstract fun rateHistoryDao(): RateHistoryDao
    abstract fun noMilkDayDao(): NoMilkDayDao

    companion object {
        const val DATABASE_NAME = "milkmate.db"
    }
}
