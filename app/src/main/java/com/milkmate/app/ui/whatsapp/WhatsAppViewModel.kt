package com.milkmate.app.ui.whatsapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.milkmate.app.data.local.entity.ShareHistoryEntity
import com.milkmate.app.data.local.entity.WhatsAppRecipientEntity
import com.milkmate.app.data.repository.ShareRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WhatsAppViewModel @Inject constructor(
    private val shareRepository: ShareRepository
) : ViewModel() {

    val recipients: StateFlow<List<WhatsAppRecipientEntity>> = shareRepository.observeRecipients()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val shareHistory: StateFlow<List<ShareHistoryEntity>> = shareRepository.observeShareHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(recipient: WhatsAppRecipientEntity) {
        viewModelScope.launch {
            shareRepository.saveRecipient(recipient.copy(name = recipient.name.trim(), number = recipient.number.trim()))
        }
    }

    fun delete(recipient: WhatsAppRecipientEntity) {
        viewModelScope.launch { shareRepository.deleteRecipient(recipient) }
    }

    fun deleteShare(id: Long) {
        viewModelScope.launch { shareRepository.deleteShare(id) }
    }
}
