package com.milkmate.app.ui.vendors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.data.repository.VendorRepository
import com.milkmate.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VendorsViewModel @Inject constructor(
    private val vendorRepository: VendorRepository
) : ViewModel() {

    val vendors: StateFlow<List<VendorEntity>> = vendorRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(vendor: VendorEntity) {
        viewModelScope.launch {
            vendorRepository.save(
                vendor.copy(
                    name = vendor.name.trim(),
                    mobileNumber = vendor.mobileNumber.trim(),
                    whatsappNumber = vendor.whatsappNumber.trim(),
                    billingStartDate = if (vendor.billingStartDate > 0) vendor.billingStartDate else DateUtils.todayStart()
                )
            )
        }
    }

    fun setDefault(id: Long) {
        viewModelScope.launch { vendorRepository.setDefault(id) }
    }

    fun delete(vendor: VendorEntity) {
        viewModelScope.launch { vendorRepository.delete(vendor) }
    }
}
