package com.milkmate.app.worker

import android.content.Context
import com.milkmate.app.data.prefs.SettingsDataStore
import com.milkmate.app.data.repository.MilkRepository
import com.milkmate.app.data.repository.PaymentRepository
import com.milkmate.app.data.repository.ReminderRepository
import com.milkmate.app.data.repository.VendorRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Lets WorkManager workers obtain Hilt-provided dependencies without needing a
 * custom WorkerFactory.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppEntryPoint {
    fun milkRepository(): MilkRepository
    fun vendorRepository(): VendorRepository
    fun paymentRepository(): PaymentRepository
    fun reminderRepository(): ReminderRepository
    fun settingsDataStore(): SettingsDataStore
}

object HiltEntryPoint {
    fun of(context: Context): AppEntryPoint =
        EntryPointAccessors.fromApplication(context.applicationContext, AppEntryPoint::class.java)
}
