package com.milkmate.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.milkmate.app.BuildConfig
import com.milkmate.app.data.prefs.SettingsDataStore
import com.milkmate.app.data.prefs.UserSettings
import com.milkmate.app.data.repository.BackupResult
import com.milkmate.app.data.repository.ExportRepository
import com.milkmate.app.data.repository.RestoreResult
import com.milkmate.app.ui.theme.ThemeMode
import com.milkmate.app.util.NotificationHelper
import com.milkmate.app.worker.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val exportRepository: ExportRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsDataStore.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val appVersion: String = BuildConfig.VERSION_NAME

    fun setUserName(value: String) = launch { settingsDataStore.setUserName(value) }

    fun setDefaultRate(value: Double) = launch { settingsDataStore.setDefaultRate(value) }

    fun setCycleDays(value: Int) = launch {
        settingsDataStore.setCycleDays(value)
        reschedule()
    }

    fun setReminderTime(hour: Int, minute: Int) = launch {
        settingsDataStore.setReminderTime(hour, minute)
        reschedule()
    }

    fun setMissedEntryTime(hour: Int, minute: Int) = launch {
        settingsDataStore.setMissedEntryTime(hour, minute)
        reschedule()
    }

    fun setNotificationsEnabled(value: Boolean) = launch {
        settingsDataStore.setNotificationsEnabled(value)
        if (value) {
            NotificationHelper.createChannels(context)
            reschedule()
        } else {
            ReminderScheduler.cancelAll(context)
        }
    }

    fun setPaymentRemindersEnabled(value: Boolean) = launch {
        settingsDataStore.setPaymentRemindersEnabled(value)
        reschedule()
    }

    fun setMissedEntryRemindersEnabled(value: Boolean) = launch {
        settingsDataStore.setMissedEntryRemindersEnabled(value)
        reschedule()
    }

    fun setThemeMode(mode: ThemeMode) = launch { settingsDataStore.setThemeMode(mode) }

    // ---- Backup / Restore / Export ----

    fun exportBackup(uri: Uri, onDone: (BackupResult) -> Unit) = launch {
        onDone(exportRepository.exportBackup(uri))
    }

    fun importBackup(uri: Uri, onDone: (RestoreResult) -> Unit) = launch {
        onDone(exportRepository.importBackup(uri))
    }

    fun exportEntriesCsv(uri: Uri, onDone: (Int) -> Unit) = launch { onDone(exportRepository.exportEntriesCsv(uri)) }

    fun exportPaymentsCsv(uri: Uri, onDone: (Int) -> Unit) = launch { onDone(exportRepository.exportPaymentsCsv(uri)) }

    fun exportPdf(uri: Uri, onDone: (Int) -> Unit) = launch { onDone(exportRepository.exportPdf(uri)) }

    fun suggestedBackupName() = exportRepository.suggestedBackupName()

    fun suggestedCsvName() = exportRepository.suggestedCsvName()

    fun suggestedPaymentCsvName() = exportRepository.suggestedPaymentCsvName()

    fun suggestedPdfName() = exportRepository.suggestedPdfName()

    private fun reschedule() {
        val current = settings.value
        if (current.notificationsEnabled) {
            ReminderScheduler.rescheduleAll(
                context = context,
                paymentHour = current.paymentReminderHour,
                paymentMinute = current.paymentReminderMinute,
                missedHour = current.missedEntryHour,
                missedMinute = current.missedEntryMinute
            )
        }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
