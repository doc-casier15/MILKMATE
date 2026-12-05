package com.milkmate.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.data.repository.MilkRepository
import com.milkmate.app.data.repository.VendorRepository
import com.milkmate.app.domain.model.MilkType
import com.milkmate.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistoryRange(val label: String) {
    ALL("All"), TODAY("Today"), WEEK("Week"), MONTH("Month"), YEAR("Year"), CUSTOM("Custom")
}

data class HistoryFilters(
    val range: HistoryRange = HistoryRange.MONTH,
    val customStart: Long? = null,
    val customEnd: Long? = null,
    val vendorId: Long? = null,
    val milkType: MilkType? = null,
    val query: String = ""
)

data class HistoryUiState(
    val entries: List<MilkEntryEntity> = emptyList(),
    val vendors: List<VendorEntity> = emptyList(),
    val filters: HistoryFilters = HistoryFilters(),
    val totalAmount: Double = 0.0,
    val totalBags: Double = 0.0,
    val entryCount: Int = 0,
    val startMillis: Long = 0,
    val endMillis: Long = 0
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val milkRepository: MilkRepository,
    vendorRepository: VendorRepository
) : ViewModel() {

    private val filters = MutableStateFlow(HistoryFilters())

    val uiState: StateFlow<HistoryUiState> = combine(
        milkRepository.observeAll(),
        vendorRepository.observeAll(),
        filters
    ) { entries, vendors, filter ->
        val (start, end) = resolveRange(filter)
        val filtered = entries.filter { entry ->
            entry.date in start until end &&
                (filter.vendorId == null || entry.vendorId == filter.vendorId) &&
                (filter.milkType == null || entry.milkType.equals(filter.milkType.label, ignoreCase = true)) &&
                matchesQuery(entry, filter.query, vendors)
        }
        HistoryUiState(
            entries = filtered,
            vendors = vendors,
            filters = filter,
            totalAmount = filtered.sumOf { it.totalAmount },
            totalBags = filtered.sumOf { it.bags },
            entryCount = filtered.size,
            startMillis = start,
            endMillis = end
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setRange(range: HistoryRange) {
        filters.value = filters.value.copy(range = range)
    }

    fun setCustomRange(start: Long?, end: Long?) {
        filters.value = filters.value.copy(range = HistoryRange.CUSTOM, customStart = start, customEnd = end)
    }

    fun setVendor(vendorId: Long?) { filters.value = filters.value.copy(vendorId = vendorId) }

    fun setMilkType(type: MilkType?) { filters.value = filters.value.copy(milkType = type) }

    fun setQuery(query: String) { filters.value = filters.value.copy(query = query) }

    fun delete(entry: MilkEntryEntity) {
        viewModelScope.launch { milkRepository.deleteEntry(entry) }
    }

    private fun resolveRange(filter: HistoryFilters): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        return when (filter.range) {
            HistoryRange.ALL -> Long.MIN_VALUE to Long.MAX_VALUE
            HistoryRange.TODAY -> DateUtils.todayStart() to DateUtils.todayStart() + DateUtils.DAY_MS
            HistoryRange.WEEK -> DateUtils.startOfWeek() to DateUtils.startOfWeek() + 7 * DateUtils.DAY_MS
            HistoryRange.MONTH -> DateUtils.startOfMonth() to DateUtils.endOfMonth()
            HistoryRange.YEAR -> DateUtils.startOfYear() to (DateUtils.startOfYear() + 366L * DateUtils.DAY_MS)
            HistoryRange.CUSTOM -> (filter.customStart ?: 0L) to (filter.customEnd ?: now)
        }
    }

    private fun matchesQuery(entry: MilkEntryEntity, query: String, vendors: List<VendorEntity>): Boolean {
        if (query.isBlank()) return true
        val q = query.trim().lowercase()
        val vendorName = vendors.firstOrNull { it.id == entry.vendorId }?.name ?: ""
        return entry.notes.lowercase().contains(q) ||
            entry.milkType.lowercase().contains(q) ||
            entry.deliveryTime.lowercase().contains(q) ||
            vendorName.lowercase().contains(q) ||
            entry.totalAmount.toString().contains(q)
    }
}
