package com.milkmate.app.worker

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.milkmate.app.MainActivity
import com.milkmate.app.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Actions surfaced by the missed-entry notification. */
object ReminderActions {
    const val ACTION_ADD_ENTRY = "com.milkmate.app.action.ADD_ENTRY"
    const val ACTION_NO_MILK_TODAY = "com.milkmate.app.action.NO_MILK_TODAY"
}

/**
 * Handles the two missed-entry notification buttons without opening the app for
 * the "No Milk Today" case (it simply records the marker in the background).
 */
class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val notificationId = intent.getIntExtra(NotificationCompat.EXTRA_NOTIFICATION_ID, 0)

        when (intent.action) {
            ReminderActions.ACTION_NO_MILK_TODAY -> {
                val appContext = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching {
                        HiltEntryPoint.of(appContext)
                            .milkRepository()
                            .markNoMilkToday(DateUtils.todayStart(), "Marked from reminder")
                    }
                    (appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                        ?.cancel(notificationId)
                    pendingResult.finish()
                }
            }

            ReminderActions.ACTION_ADD_ENTRY -> {
                val launch = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_NAV_TARGET, MainActivity.EXTRA_NAV_ADD_ENTRY)
                }
                context.startActivity(launch)
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                    ?.cancel(notificationId)
                pendingResult.finish()
            }

            else -> pendingResult.finish()
        }
    }
}
