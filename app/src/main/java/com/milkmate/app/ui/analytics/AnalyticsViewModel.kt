package com.milkmate.app.ui.analytics

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.data.local.entity.PaymentEntity
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.data.repository.ExportRepository
import com.milkmate.app.data.repository.MilkRepository
import com.milkmate.app.data.repository.PaymentRepository
import com.milkmate.app.data.repository.VendorRepository
import com.milkmate.app.domain.model.ChartBar
import com.milkmate.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

enum class ReportRange(val label: String) {
    WEEK("Weekly"), MONTH("Monthly"), YEAR("Yearly"), VENDORS("Vendors")
}

data class VendorSlice(val name: String, val amount: Double, val bags: Double)

data class AnalyticsUiState(
    val range: ReportRange = ReportRange.WEEK,
    val totalAmount: Double = 0.0,
    val totalBags: Double = 0.0,
    val entryCount: Int = 0,
    val averageDaily: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalPending: Double = 0.0,
    val chart: List<ChartBar> = emptyList(),
    val vendorSlices: List<VendorSlice> = emptyList(),
    val periodLabel: String = ""
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val milkRepository: MilkRepository,
    paymentRepository: PaymentRepository,
    vendorRepository: VendorRepository,
    private val exportRepository: ExportRepository
) : ViewModel() {

    private val range = MutableStateFlow(ReportRange.WEEK)

    val uiState: StateFlow<AnalyticsUiState> = combine(
        milkRepository.observeAll(),
        paymentRepository.observeAll(),
        vendorRepository.observeAll(),
        range
    ) { entries, payments, vendors, selected ->
        buildState(entries, payments, vendors, selected)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())

    fun setRange(value: ReportRange) { range.value = value }

    fun exportCsv(uri: Uri, onDone: (Int) -> Unit) {
        viewModelScope.launch { onDone(exportRepository.exportEntriesCsv(uri)) }
    }

    fun exportPdf(uri: Uri, onDone: (Int) -> Unit) {
        viewModelScope.launch { onDone(exportRepository.exportPdf(uri)) }
    }

    private fun buildState(
        entries: List<MilkEntryEntity>,
        payments: List<PaymentEntity>,
        vendors: List<VendorEntity>,
        selected: ReportRange
    ): AnalyticsUiState {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start: Long = when (selected) {
            ReportRange.WEEK -> DateUtils.startOfWeek()
            ReportRange.MONTH -> DateUtils.startOfMonth()
            ReportRange.YEAR -> DateUtils.startOfYear()
            ReportRange.VENDORS -> Long.MIN_VALUE
        }
        val end: Long = when (selected) {
            ReportRange.WEEK -> DateUtils.startOfWeek() + 7 * DateUtils.DAY_MS
            ReportRange.MONTH -> DateUtils.endOfMonth()
            ReportRange.YEAR -> DateUtils.startOfYear() + 366L * DateUtils.DAY_MS
            ReportRange.VENDORS -> Long.MAX_VALUE
        }
        val inRange = entries.filter { it.date in start until end }
        val totalAmount = inRange.sumOf { it.totalAmount }
        val totalBags = inRange.sumOf { it.bags }
        val totalPaid = payments.sumOf { it.amount }

        val daysCovered = when (selected) {
            ReportRange.WEEK -> 7
            ReportRange.MONTH -> today.dayOfMonth
            ReportRange.YEAR -> today.dayOfYear
            ReportRange.VENDORS -> inRange.map { it.date }.distinct().size.coerceAtLeast(1)
        }
        val averageDaily = if (daysCovered > 0) totalAmount / daysCovered else 0.0

        val chart = when (selected) {
            ReportRange.WEEK -> (6 downTo 0).map { offset ->
                val day = today.minusDays(offset.toLong())
                val millis = day.atStartOfDay(zone).toInstant().toEpochMilli()
                ChartBar(day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(1), inRange.filter { it.date == millis }.sumOf { it.totalAmount })
            }
            ReportRange.MONTH -> (4 downTo 0).map { weekOffset ->
                val weekStart = today.minusDays((weekOffset * 7 + (today.dayOfWeek.value - 1)).toLong())
                val ws = weekStart.atStartOfDay(zone).toInstant().toEpochMilli()
                ChartBar("W${(4 - weekOffset) + 1}", inRange.filter { it.date in ws until (ws + 7 * DateUtils.DAY_MS) }.sumOf { it.totalAmount })
            }
            ReportRange.YEAR -> (11 downTo 0).map { offset ->
                val ym = YearMonth.from(today.minusMonths(offset.toLong()))
                ChartBar(ym.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), inRange.filter { it.date in DateUtils.monthStartOf(ym) until DateUtils.monthEndOf(ym) }.sumOf { it.totalAmount })
            }
            ReportRange.VENDORS -> emptyList()
        }

        val vendorSlices = vendors.map { v ->
            val vEntries = entries.filter { it.vendorId == v.id }
            VendorSlice(v.name, vEntries.sumOf { it.totalAmount }, vEntries.sumOf { it.bags })
        }.sortedByDescending { it.amount }

        val periodLabel = when (selected) {
            ReportRange.WEEK -> "This week"
            ReportRange.MONTH -> DateUtils.currentMonthLabel()
            ReportRange.YEAR -> DateUtils.currentYear().toString()
            ReportRange.VENDORS -> "All time"
        }

        val vendor = vendors.firstOrNull { it.isDefault } ?: vendors.firstOrNull()
        val pending = if (vendor != null) {
            vendorSlices.firstOrNull { it.name == vendor.name }?.let { slice ->
                (slice.amount - paymentTotalForVendor(payments, vendor.id)).coerceAtLeast(0.0)
            } ?: (totalAmount - totalPaid).coerceAtLeast(0.0)
        } else (totalAmount - totalPaid).coerceAtLeast(0.0)

        return AnalyticsUiState(
            range = selected,
            totalAmount = totalAmount,
            totalBags = totalBags,
            entryCount = inRange.size,
            averageDaily = averageDaily,
            totalPaid = totalPaid,
            totalPending = pending,
            chart = chart,
            vendorSlices = vendorSlices,
            periodLabel = periodLabel
        )
    }

    private fun paymentTotalForVendor(payments: List<PaymentEntity>, vendorId: Long): Double =
        payments.filter { it.vendorId == vendorId }.sumOf { it.amount }
}
