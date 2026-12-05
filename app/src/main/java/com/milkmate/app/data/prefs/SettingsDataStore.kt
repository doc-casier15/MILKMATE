package com.milkmate.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.milkmate.app.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Immutable snapshot of every user preference. */
data class UserSettings(
    val userName: String = "Milk Lover",
    val defaultMilkRate: Double = 30.0,
    val paymentCycleDays: Int = 10,
    val paymentReminderHour: Int = 20,
    val paymentReminderMinute: Int = 0,
    val missedEntryHour: Int = 21,
    val missedEntryMinute: Int = 0,
    val notificationsEnabled: Boolean = true,
    val paymentRemindersEnabled: Boolean = true,
    val missedEntryRemindersEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val billingStartMillis: Long = 0L
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "milkmate_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val userName = stringPreferencesKey("user_name")
        val defaultRate = doublePreferencesKey("default_rate")
        val cycleDays = intPreferencesKey("cycle_days")
        val reminderHour = intPreferencesKey("reminder_hour")
        val reminderMinute = intPreferencesKey("reminder_minute")
        val missedHour = intPreferencesKey("missed_hour")
        val missedMinute = intPreferencesKey("missed_minute")
        val notifications = booleanPreferencesKey("notifications_enabled")
        val paymentReminders = booleanPreferencesKey("payment_reminders_enabled")
        val missedReminders = booleanPreferencesKey("missed_reminders_enabled")
        val themeMode = stringPreferencesKey("theme_mode")
        val billingStart = longPreferencesKey("billing_start")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.userName] ?: "Milk Lover",
            defaultMilkRate = prefs[Keys.defaultRate] ?: 30.0,
            paymentCycleDays = prefs[Keys.cycleDays] ?: 10,
            paymentReminderHour = prefs[Keys.reminderHour] ?: 20,
            paymentReminderMinute = prefs[Keys.reminderMinute] ?: 0,
            missedEntryHour = prefs[Keys.missedHour] ?: 21,
            missedEntryMinute = prefs[Keys.missedMinute] ?: 0,
            notificationsEnabled = prefs[Keys.notifications] ?: true,
            paymentRemindersEnabled = prefs[Keys.paymentReminders] ?: true,
            missedEntryRemindersEnabled = prefs[Keys.missedReminders] ?: true,
            themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.themeMode] ?: ThemeMode.SYSTEM.name) }
                .getOrDefault(ThemeMode.SYSTEM),
            billingStartMillis = prefs[Keys.billingStart] ?: 0L
        )
    }

    suspend fun setUserName(value: String) = edit { it[Keys.userName] = value }
    suspend fun setDefaultRate(value: Double) = edit { it[Keys.defaultRate] = value }
    suspend fun setCycleDays(value: Int) = edit { it[Keys.cycleDays] = value }
    suspend fun setReminderTime(hour: Int, minute: Int) = edit {
        it[Keys.reminderHour] = hour; it[Keys.reminderMinute] = minute
    }
    suspend fun setMissedEntryTime(hour: Int, minute: Int) = edit {
        it[Keys.missedHour] = hour; it[Keys.missedMinute] = minute
    }
    suspend fun setNotificationsEnabled(value: Boolean) = edit { it[Keys.notifications] = value }
    suspend fun setPaymentRemindersEnabled(value: Boolean) = edit { it[Keys.paymentReminders] = value }
    suspend fun setMissedEntryRemindersEnabled(value: Boolean) = edit { it[Keys.missedReminders] = value }
    suspend fun setThemeMode(value: ThemeMode) = edit { it[Keys.themeMode] = value.name }
    suspend fun setBillingStart(value: Long) = edit { it[Keys.billingStart] = value }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }
}
