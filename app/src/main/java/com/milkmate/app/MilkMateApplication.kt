package com.milkmate.app

import android.app.Application
import com.milkmate.app.data.prefs.SettingsDataStore
import com.milkmate.app.util.NotificationHelper
import com.milkmate.app.worker.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltAndroidApp
class MilkMateApplication : Application() {

    @Inject lateinit var settingsDataStore: SettingsDataStore

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()

        // Notification channels must exist before any reminder can be posted.
        NotificationHelper.createChannels(this)

        // Align the WorkManager jobs with the user's saved reminder times. Jobs
        // are unique, so re-scheduling on every launch is safe and idempotent.
        appScope.launch {
            val settings = runCatching { settingsDataStore.settings.first() }.getOrNull() ?: return@launch
            if (settings.notificationsEnabled) {
                ReminderScheduler.rescheduleAll(
                    context = this@MilkMateApplication,
                    paymentHour = settings.paymentReminderHour,
                    paymentMinute = settings.paymentReminderMinute,
                    missedHour = settings.missedEntryHour,
                    missedMinute = settings.missedEntryMinute
                )
            } else {
                ReminderScheduler.cancelAll(this@MilkMateApplication)
            }
        }
    }
}
