package com.milkmate.app.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.milkmate.app.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * WorkManager persists its queue across reboots, but OEM battery managers on
 * devices such as the Vivo Y21 sometimes drop it. Re-enqueueing here guarantees
 * the reminders keep firing even after the device is restarted.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                NotificationHelper.createChannels(appContext)
                val settings = HiltEntryPoint.of(appContext).settingsDataStore().settings.first()
                if (settings.notificationsEnabled) {
                    ReminderScheduler.rescheduleAll(
                        context = appContext,
                        paymentHour = settings.paymentReminderHour,
                        paymentMinute = settings.paymentReminderMinute,
                        missedHour = settings.missedEntryHour,
                        missedMinute = settings.missedEntryMinute
                    )
                }
            }
            pendingResult.finish()
        }
    }
}
