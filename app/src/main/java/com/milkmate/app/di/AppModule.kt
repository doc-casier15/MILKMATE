package com.milkmate.app.di

import android.content.Context
import androidx.room.Room
import com.milkmate.app.data.local.MilkMateDatabase
import com.milkmate.app.data.local.dao.MilkEntryDao
import com.milkmate.app.data.local.dao.NoMilkDayDao
import com.milkmate.app.data.local.dao.PaymentDao
import com.milkmate.app.data.local.dao.RateHistoryDao
import com.milkmate.app.data.local.dao.ReminderHistoryDao
import com.milkmate.app.data.local.dao.ShareHistoryDao
import com.milkmate.app.data.local.dao.VendorDao
import com.milkmate.app.data.local.dao.WhatsAppRecipientDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MilkMateDatabase =
        Room.databaseBuilder(context, MilkMateDatabase::class.java, MilkMateDatabase.DATABASE_NAME)
            // No destructive migration: user records must survive app updates.
            .build()

    @Provides fun provideMilkEntryDao(db: MilkMateDatabase): MilkEntryDao = db.milkEntryDao()
    @Provides fun provideVendorDao(db: MilkMateDatabase): VendorDao = db.vendorDao()
    @Provides fun providePaymentDao(db: MilkMateDatabase): PaymentDao = db.paymentDao()
    @Provides fun provideReminderDao(db: MilkMateDatabase): ReminderHistoryDao = db.reminderHistoryDao()
    @Provides fun provideRecipientDao(db: MilkMateDatabase): WhatsAppRecipientDao = db.whatsAppRecipientDao()
    @Provides fun provideShareDao(db: MilkMateDatabase): ShareHistoryDao = db.shareHistoryDao()
    @Provides fun provideRateDao(db: MilkMateDatabase): RateHistoryDao = db.rateHistoryDao()
    @Provides fun provideNoMilkDayDao(db: MilkMateDatabase): NoMilkDayDao = db.noMilkDayDao()
}
