package com.milkmate.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.milkmate.app.data.local.entity.ShareHistoryEntity
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.data.prefs.SettingsDataStore
import com.milkmate.app.data.repository.MilkRepository
import com.milkmate.app.data.repository.PaymentRepository
import com.milkmate.app.data.repository.ReminderRepository
import com.milkmate.app.data.repository.ShareRepository
import com.milkmate.app.data.repository.VendorRepository
import com.milkmate.app.domain.BillingComputer
import com.milkmate.app.domain.model.DashboardData
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.WhatsAppShare
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val data: DashboardData = DashboardData(),
    val userName: String = "",
    val greeting: String = "",
    val todayLabel: String = "",
    val defaultVendor: VendorEntity? = null,
    val defaultRecipientNumber: String = "",
    val defaultRecipientName: String = "",
    val loading: Boolean = true
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    milkRepository: MilkRepository,
    paymentRepository: PaymentRepository,
    vendorRepository: VendorRepository,
    reminderRepository: ReminderRepository,
    private val shareRepository: ShareRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        milkRepository.observeAll(),
        paymentRepository.observeAll(),
        vendorRepository.observeAll(),
        shareRepository.observeRecipients(),
        settingsDataStore.settings
    ) { entries, payments, vendors, recipients, settings ->
        val data = BillingComputer.dashboard(
            entries = entries,
            payments = payments,
            vendors = vendors,
            fallbackCycleDays = settings.paymentCycleDays,
            fallbackBillingStart = settings.billingStartMillis
        )
        val recipient = recipients.firstOrNull { it.isDefault } ?: recipients.firstOrNull()
        DashboardUiState(
            data = data,
            userName = settings.userName,
            greeting = DateUtils.greeting(),
            todayLabel = DateUtils.formatDay(DateUtils.todayStart()),
            defaultVendor = vendors.firstOrNull { it.isDefault } ?: vendors.firstOrNull(),
            defaultRecipientNumber = recipient?.number ?: "",
            defaultRecipientName = recipient?.name ?: "",
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    /** Pre-filled WhatsApp summary for the current pending balance. */
    fun buildShareMessage(state: DashboardUiState): String? {
        val summary = state.data.currentPeriodSummary ?: return null
        val due = state.data.nextDueDate ?: summary.period.end
        return WhatsAppShare.buildSummaryMessage(
            vendorName = state.defaultVendor?.name ?: state.data.vendorName,
            period = summary.period,
            summary = summary,
            dueDateMillis = due
        )
    }

    /** Number to pre-target in WhatsApp, preferring the vendor's own number. */
    fun preferredNumber(state: DashboardUiState): String {
        val vendorNumber = state.defaultVendor?.whatsappNumber?.takeIf { it.isNotBlank() }
            ?: state.defaultVendor?.mobileNumber?.takeIf { it.isNotBlank() }
        return vendorNumber ?: state.defaultRecipientNumber
    }

    fun recordShare(state: DashboardUiState, number: String, message: String) {
        val amount = state.data.currentPeriodSummary?.pending ?: 0.0
        viewModelScope.launch {
            shareRepository.logShare(
                ShareHistoryEntity(
                    recipientName = state.defaultRecipientName.ifBlank { "WhatsApp contact" },
                    recipientNumber = number,
                    vendorName = state.defaultVendor?.name ?: state.data.vendorName,
                    message = message,
                    amount = amount
                )
            )
        }
    }
}
