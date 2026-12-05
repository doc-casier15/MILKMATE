package com.milkmate.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.milkmate.app.util.DateUtils
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Schedules the two recurring local jobs. Both jobs are periodic (roughly once
 * a day) with an initial delay so the very first run lands on the user's chosen
 * reminder time. No network constraint is used because reminders must work
 * completely offline.
 */
object ReminderScheduler {

    const val PAYMENT_WORK = "milkmate_payment_reminder"
    const val MISSED_WORK = "milkmate_missed_entry"

    private val constraints = Constraints.Builder().build()

    fun schedulePaymentReminder(context: Context, hour: Int, minute: Int) {
        val initialDelay = millisUntil(hour, minute)
        val request = PeriodicWorkRequestBuilder<PaymentReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PAYMENT_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleMissedEntry(context: Context, hour: Int, minute: Int) {
        val initialDelay = millisUntil(hour, minute)
        val request = PeriodicWorkRequestBuilder<MissedEntryWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            MISSED_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PAYMENT_WORK)
        WorkManager.getInstance(context).cancelUniqueWork(MISSED_WORK)
    }

    fun rescheduleAll(context: Context, paymentHour: Int, paymentMinute: Int, missedHour: Int, missedMinute: Int) {
        schedulePaymentReminder(context, paymentHour, paymentMinute)
        scheduleMissedEntry(context, missedHour, missedMinute)
    }

    /** Millis from now until the next occurrence of [hour]:[minute]. */
    private fun millisUntil(hour: Int, minute: Int): Long {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        if (!target.isAfter(now)) target = target.plusDays(1)
        val delay = java.time.Duration.between(now, target).toMillis()
        return if (delay < 60_000L) DateUtils.DAY_MS else delay
    }
}
