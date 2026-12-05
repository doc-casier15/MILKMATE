package com.milkmate.app.ui.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.milkmate.app.data.local.entity.PaymentEntity
import com.milkmate.app.data.local.entity.ShareHistoryEntity
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.data.prefs.SettingsDataStore
import com.milkmate.app.data.repository.MilkRepository
import com.milkmate.app.data.repository.PaymentRepository
import com.milkmate.app.data.repository.ShareRepository
import com.milkmate.app.data.repository.VendorRepository
import com.milkmate.app.domain.BillingCalculator
import com.milkmate.app.domain.BillingComputer
import com.milkmate.app.domain.model.BillingPeriod
import com.milkmate.app.domain.model.PaymentMethod
import com.milkmate.app.domain.model.PeriodSummary
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.WhatsAppShare
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PeriodWithSummary(val summary: PeriodSummary, val payments: List<PaymentEntity>)

data class PaymentsUiState(
    val vendors: List<VendorEntity> = emptyList(),
    val selectedVendor: VendorEntity? = null,
    val currentPeriod: BillingPeriod? = null,
    val currentSummary: PeriodSummary? = null,
    val periods: List<PeriodWithSummary> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val totalPending: Double = 0.0,
    val cycleDays: Int = 10
)

@HiltViewModel
class PaymentsViewModel @Inject constructor(
    private val milkRepository: MilkRepository,
    private val vendorRepository: VendorRepository,
    private val paymentRepository: PaymentRepository,
    private val shareRepository: ShareRepository,
    settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val selectedVendorId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<PaymentsUiState> = combine(
        milkRepository.observeAll(),
        paymentRepository.observeAll(),
        vendorRepository.observeAll(),
        selectedVendorId,
        settingsDataStore.settings
    ) { entries, payments, vendors, selectedId, settings ->
        val vendor = vendors.firstOrNull { it.id == selectedId } ?: vendors.firstOrNull()
        val cycleDays = vendor?.paymentCycleDays ?: settings.paymentCycleDays
        val anchor = vendor?.billingStartDate ?: settings.billingStartMillis

        val currentPeriod = vendor?.let { BillingCalculator.currentPeriod(it.billingStartDate, it.paymentCycleDays) }
        val currentSummary = currentPeriod?.let { BillingComputer.summarize(vendor?.id, it, entries, payments) }

        val periodList = vendor?.let {
            BillingCalculator.recentPeriods(it.billingStartDate, it.paymentCycleDays, 6).reversed().map { period ->
                val summary = BillingComputer.summarize(vendor.id, period, entries, payments)
                val periodPayments = payments.filter {
                    it.vendorId == vendor.id && it.billingStart == period.start && it.billingEnd == period.end
                }
                PeriodWithSummary(summary, periodPayments)
            }
        } ?: emptyList()

        val totalPending = vendors.sumOf { v ->
            val p = BillingCalculator.currentPeriod(v.billingStartDate, v.paymentCycleDays)
            BillingComputer.summarize(v.id, p, entries, payments).pending
        }

        PaymentsUiState(
            vendors = vendors,
            selectedVendor = vendor,
            currentPeriod = currentPeriod,
            currentSummary = currentSummary,
            periods = periodList,
            payments = payments.filter { vendor == null || it.vendorId == vendor.id },
            totalPending = totalPending,
            cycleDays = cycleDays
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PaymentsUiState())

    fun selectVendor(id: Long?) { selectedVendorId.value = id }

    fun recordPayment(
        billingStart: Long,
        billingEnd: Long,
        amount: Double,
        method: PaymentMethod,
        paymentDate: Long,
        reference: String,
        notes: String
    ) {
        val vendor = uiState.value.selectedVendor ?: return
        viewModelScope.launch {
            paymentRepository.addPayment(
                vendorId = vendor.id,
                amount = amount,
                paymentDate = DateUtils.todayStart().let { if (paymentDate <= 0) it else paymentDate },
                method = method.label,
                billingStart = billingStart,
                billingEnd = billingEnd,
                reference = reference,
                notes = notes
            )
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch { paymentRepository.delete(payment) }
    }

    fun buildShareMessage(state: PaymentsUiState, summary: PeriodSummary): String =
        WhatsAppShare.buildSummaryMessage(
            vendorName = state.selectedVendor?.name ?: "Milk Vendor",
            period = summary.period,
            summary = summary,
            dueDateMillis = summary.period.end
        )

    fun preferredNumber(state: PaymentsUiState): String {
        val vendor = state.selectedVendor
        return vendor?.whatsappNumber?.takeIf { it.isNotBlank() }
            ?: vendor?.mobileNumber?.takeIf { it.isNotBlank() }
            ?: ""
    }

    fun recordShare(state: PaymentsUiState, number: String, message: String, amount: Double) {
        viewModelScope.launch {
            shareRepository.logShare(
                ShareHistoryEntity(
                    recipientName = state.selectedVendor?.name ?: "WhatsApp contact",
                    recipientNumber = number,
                    vendorName = state.selectedVendor?.name ?: "",
                    message = message,
                    amount = amount
                )
            )
        }
    }
}
