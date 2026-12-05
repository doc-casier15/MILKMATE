package com.milkmate.app.worker

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.milkmate.app.data.local.entity.ReminderHistoryEntity
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.NotificationHelper
import kotlinx.coroutines.flow.first

/**
 * Smart missed-entry reminder (Section 11).
 *
 * If no entry - and no explicit "No Milk Today" marker - exists for the day by
 * the configured time, a notification is raised that ASKS the user whether milk
 * was purchased. A missing record is never treated as zero consumption; the
 * user either adds the missed entry or explicitly marks the day as no-milk.
 */
class MissedEntryWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entryPoint = HiltEntryPoint.of(context)
        val settings = entryPoint.settingsDataStore().settings.first()
        if (!settings.notificationsEnabled || !settings.missedEntryRemindersEnabled) return Result.success()

        val today = DateUtils.todayStart()
        val hasEntry = entryPoint.milkRepository().countBetween(today, today + DateUtils.DAY_MS) > 0
        if (hasEntry) return Result.success()
        if (entryPoint.milkRepository().isNoMilkDay(today)) return Result.success()

        val reminderRepository = entryPoint.reminderRepository()
        val dedupeKey = "missed_$today"
        if (reminderRepository.alreadySent(dedupeKey)) return Result.success()

        val notificationId = dedupeKey.hashCode()

        val addEntryAction = NotificationCompat.Action.Builder(
            0,
            "Add Entry",
            reminderActionIntent(ReminderActions.ACTION_ADD_ENTRY, notificationId)
        ).build()

        val noMilkAction = NotificationCompat.Action.Builder(
            0,
            "No Milk Today",
            reminderActionIntent(ReminderActions.ACTION_NO_MILK_TODAY, notificationId)
        ).build()

        val title = "MilkMate: Did you buy milk today?"
        val message = "You haven't recorded a milk entry for today. Tap Add Entry to log it, " +
            "or mark No Milk Today if there was no purchase."

        NotificationHelper.showMissedEntry(
            context = context,
            id = notificationId,
            title = title,
            message = message,
            addEntryAction = addEntryAction,
            noMilkAction = noMilkAction
        )

        reminderRepository.log(
            ReminderHistoryEntity(
                type = "MISSED_ENTRY",
                title = title,
                message = message,
                billingStart = today,
                billingEnd = today + DateUtils.DAY_MS,
                dedupeKey = dedupeKey
            )
        )

        return Result.success()
    }

    private fun reminderActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val NAME = "MissedEntryWorker"
    }
}
