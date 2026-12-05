package com.milkmate.app.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.milkmate.app.MainActivity
import com.milkmate.app.R

/**
 * Thin wrapper around the Android notification APIs. All notifications are
 * generated locally - MilkMate works with no internet connection whatsoever.
 */
object NotificationHelper {

    const val CHANNEL_PAYMENT = "milkmate_payment_reminders"
    const val CHANNEL_MISSED = "milkmate_missed_entries"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val paymentChannel = NotificationChannel(
            CHANNEL_PAYMENT,
            context.getString(R.string.channel_payment_reminder),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_payment_reminder_desc)
            enableVibration(true)
        }

        val missedChannel = NotificationChannel(
            CHANNEL_MISSED,
            context.getString(R.string.channel_missed_entry),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_missed_entry_desc)
        }

        manager.createNotificationChannel(paymentChannel)
        manager.createNotificationChannel(missedChannel)
    }

    fun canNotify(context: Context): Boolean {
        val permissionOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
        return permissionOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showPaymentReminder(context: Context, id: Int, title: String, message: String) {
        show(context, id, CHANNEL_PAYMENT, title, message, NotificationCompat.PRIORITY_HIGH, navigateTo = null, actions = emptyList())
    }

    /**
     * Missed-entry reminder. Carries two actionable buttons - "Add Entry"
     * (opens the Add Entry screen) and "No Milk Today" (records an explicit
     * no-milk marker) - so the user is never forced into assuming zero
     * consumption for a missing day.
     */
    fun showMissedEntry(
        context: Context,
        id: Int,
        title: String,
        message: String,
        addEntryAction: NotificationCompat.Action? = null,
        noMilkAction: NotificationCompat.Action? = null
    ) {
        show(
            context,
            id,
            CHANNEL_MISSED,
            title,
            message,
            NotificationCompat.PRIORITY_DEFAULT,
            navigateTo = MainActivity.EXTRA_NAV_ADD_ENTRY,
            actions = listOfNotNull(addEntryAction, noMilkAction)
        )
    }

    private fun show(
        context: Context,
        id: Int,
        channelId: String,
        title: String,
        message: String,
        priority: Int,
        navigateTo: String?,
        actions: List<NotificationCompat.Action>
    ) {
        if (!canNotify(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (navigateTo != null) putExtra(MainActivity.EXTRA_NAV_TARGET, navigateTo)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        actions.forEach { builder.addAction(it) }

        runCatching { NotificationManagerCompat.from(context).notify(id, builder.build()) }
    }
}
