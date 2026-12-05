package com.milkmate.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.milkmate.app.data.local.entity.ReminderHistoryEntity
import com.milkmate.app.domain.BillingCalculator
import com.milkmate.app.domain.BillingComputer
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.Formatters
import com.milkmate.app.util.NotificationHelper
import kotlinx.coroutines.flow.first

/**
 * Scans every vendor's current billing period and raises a local notification
 * when an unpaid balance exists. It repeats at most once per day while money is
 * still owed, and never raises two notifications for the same day.
 */
class PaymentReminderWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entryPoint = HiltEntryPoint.of(context)
        val settings = entryPoint.settingsDataStore().settings.first()
        if (!settings.notificationsEnabled || !settings.paymentRemindersEnabled) return Result.success()

        val vendors = entryPoint.vendorRepository().getAllOnce()
        val entries = entryPoint.milkRepository().getAllOnce()
        val payments = entryPoint.paymentRepository().getAllOnce()
        val reminderRepository = entryPoint.reminderRepository()

        val today = DateUtils.todayStart()

        vendors.forEach { vendor ->
            val period = BillingCalculator.currentPeriod(vendor.billingStartDate, vendor.paymentCycleDays)
            val summary = BillingComputer.summarize(vendor.id, period, entries, payments)
            if (summary.pending <= 0.001) return@forEach

            val dedupeKey = "payment_${vendor.id}_${period.start}_$today"
            if (reminderRepository.alreadySent(dedupeKey)) return@forEach

            val periodLabel = DateUtils.formatPeriod(period.start, period.end)
            val message = "Your milk payment of ${Formatters.money(summary.pending)} is due. " +
                "$periodLabel • Open the app to review your payment."
            val title = "MilkMate: ${vendor.name} payment due"

            NotificationHelper.showPaymentReminder(context, dedupeKey.hashCode(), title, message)
            reminderRepository.log(
                ReminderHistoryEntity(
                    type = "PAYMENT_DUE",
                    vendorId = vendor.id,
                    title = title,
                    message = message,
                    amount = summary.pending,
                    billingStart = period.start,
                    billingEnd = period.end,
                    dedupeKey = dedupeKey
                )
            )
        }

        return Result.success()
    }

    companion object {
        const val NAME = "PaymentReminderWorker"
    }
}
