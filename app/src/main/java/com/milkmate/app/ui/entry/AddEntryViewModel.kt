package com.milkmate.app.ui.entry

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.data.prefs.SettingsDataStore
import com.milkmate.app.data.repository.MilkRepository
import com.milkmate.app.data.repository.VendorRepository
import com.milkmate.app.domain.model.DeliveryTime
import com.milkmate.app.domain.model.MilkType
import com.milkmate.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddEntryUiState(
    val vendors: List<VendorEntity> = emptyList(),
    val selectedVendorId: Long? = null,
    val dateMillis: Long = DateUtils.todayStart(),
    val bags: String = "1",
    val pricePerBag: String = "",
    val milkType: MilkType = MilkType.COW,
    val deliveryTime: DeliveryTime = DeliveryTime.MORNING,
    val notes: String = "",
    val isEditing: Boolean = false,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val duplicatePrompt: Boolean = false,
    val error: String? = null,
    val defaultRate: Double = 30.0
) {
    val bagsValue: Double get() = bags.toDoubleOrNull() ?: 0.0
    val priceValue: Double get() = pricePerBag.toDoubleOrNull() ?: 0.0
    val total: Double get() = bagsValue * priceValue
}

@HiltViewModel
class AddEntryViewModel @Inject constructor(
    private val milkRepository: MilkRepository,
    private val vendorRepository: VendorRepository,
    private val settingsDataStore: SettingsDataStore,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val editId: Long = savedStateHandle.get<Long>("entryId") ?: 0L

    private val _state = MutableStateFlow(AddEntryUiState(isEditing = editId > 0))
    val state: StateFlow<AddEntryUiState> = _state.asStateFlow()

    /** Emits the id of the saved entry so the UI can navigate back. */
    private val _savedEvent = MutableStateFlow<Long?>(null)
    val savedEvent: StateFlow<Long?> = _savedEvent.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsDataStore.settings.first()
            val vendors = vendorRepository.getAllOnce()
            val defaultVendor = vendors.firstOrNull { it.isDefault } ?: vendors.firstOrNull()

            if (editId > 0) {
                val entry = milkRepository.getById(editId)
                if (entry != null) {
                    _state.value = _state.value.copy(
                        vendors = vendors,
                        selectedVendorId = entry.vendorId ?: defaultVendor?.id,
                        dateMillis = entry.date,
                        bags = trimNumber(entry.bags),
                        pricePerBag = trimNumber(entry.pricePerBag),
                        milkType = MilkType.from(entry.milkType),
                        deliveryTime = DeliveryTime.from(entry.deliveryTime),
                        notes = entry.notes,
                        loading = false,
                        defaultRate = settings.defaultMilkRate
                    )
                    return@launch
                }
            }

            // Prefer the vendor's rate, then the last used rate, then the default.
            val initialRate = defaultVendor?.pricePerBag?.takeIf { it > 0 }
                ?: settings.defaultMilkRate

            _state.value = _state.value.copy(
                vendors = vendors,
                selectedVendorId = defaultVendor?.id,
                pricePerBag = trimNumber(initialRate),
                defaultRate = settings.defaultMilkRate,
                loading = false
            )
        }
    }

    fun onVendorSelected(id: Long?) {
        val vendor = _state.value.vendors.firstOrNull { it.id == id }
        _state.value = _state.value.copy(
            selectedVendorId = id,
            pricePerBag = if (vendor != null && vendor.pricePerBag > 0) trimNumber(vendor.pricePerBag) else _state.value.pricePerBag,
            milkType = vendor?.let { MilkType.from(it.milkType) } ?: _state.value.milkType
        )
    }

    fun onDateChange(millis: Long) {
        _state.value = _state.value.copy(dateMillis = millis)
    }

    fun onBagsChange(value: String) {
        _state.value = _state.value.copy(bags = value.filter { it.isDigit() || it == '.' }, error = null)
    }

    fun onPriceChange(value: String) {
        _state.value = _state.value.copy(pricePerBag = value.filter { it.isDigit() || it == '.' }, error = null)
    }

    fun stepBags(delta: Double) {
        val next = (_state.value.bagsValue + delta).coerceAtLeast(0.0)
        _state.value = _state.value.copy(bags = trimNumber(next))
    }

    fun onMilkTypeChange(type: MilkType) { _state.value = _state.value.copy(milkType = type) }

    fun onDeliveryTimeChange(time: DeliveryTime) { _state.value = _state.value.copy(deliveryTime = time) }

    fun onNotesChange(value: String) { _state.value = _state.value.copy(notes = value) }

    fun dismissError() { _state.value = _state.value.copy(error = null) }

    fun dismissDuplicate() { _state.value = _state.value.copy(duplicatePrompt = false) }

    /** Validation then optional duplicate confirmation. */
    fun save(force: Boolean = false) {
        val current = _state.value
        if (current.bagsValue <= 0.0) {
            _state.value = current.copy(error = "Enter a valid number of bags")
            return
        }
        if (current.priceValue <= 0.0) {
            _state.value = current.copy(error = "Enter a valid price per bag")
            return
        }
        viewModelScope.launch {
            if (!force && editId == 0L) {
                val duplicate = milkRepository.hasDuplicate(current.dateMillis, current.selectedVendorId)
                if (duplicate) {
                    _state.value = _state.value.copy(duplicatePrompt = true)
                    return@launch
                }
            }
            persist()
        }
    }

    private suspend fun persist() {
        val current = _state.value
        _state.value = current.copy(saving = true)
        val id = if (editId > 0 && milkRepository.getById(editId) != null) {
            milkRepository.updateEntry(
                com.milkmate.app.data.local.entity.MilkEntryEntity(
                    id = editId,
                    vendorId = current.selectedVendorId,
                    date = current.dateMillis,
                    bags = current.bagsValue,
                    pricePerBag = current.priceValue,
                    totalAmount = current.total,
                    milkType = current.milkType.label,
                    deliveryTime = current.deliveryTime.label,
                    notes = current.notes
                )
            )
            editId
        } else {
            milkRepository.addEntry(
                vendorId = current.selectedVendorId,
                date = current.dateMillis,
                bags = current.bagsValue,
                pricePerBag = current.priceValue,
                milkType = current.milkType.label,
                deliveryTime = current.deliveryTime.label,
                notes = current.notes
            )
        }
        milkRepository.recordRate(current.selectedVendorId, current.milkType.label, current.priceValue)
        _state.value = _state.value.copy(saving = false, duplicatePrompt = false)
        _savedEvent.value = id
    }

    fun onSavedHandled() { _savedEvent.value = null }

    private fun trimNumber(value: Double): String =
        if (value == Math.floor(value)) value.toInt().toString() else value.toString()
}
