package com.milkmate.app.ui.reminder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.milkmate.app.data.local.entity.ReminderHistoryEntity
import com.milkmate.app.data.repository.ReminderRepository
import com.milkmate.app.ui.components.EmptyState
import com.milkmate.app.ui.components.MilkMateCard
import com.milkmate.app.ui.components.PillTag
import com.milkmate.app.ui.theme.Danger
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.ui.theme.Success
import com.milkmate.app.ui.theme.Warning
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReminderHistoryViewModel @Inject constructor(
    private val reminderRepository: ReminderRepository
) : ViewModel() {

    val reminders: StateFlow<List<ReminderHistoryEntity>> = reminderRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun markSeen(id: Long) = viewModelScope.launch { reminderRepository.markSeen(id) }

    fun delete(id: Long) = viewModelScope.launch { reminderRepository.delete(id) }
}

@Composable
fun ReminderHistoryScreen(
    onBack: () -> Unit,
    viewModel: ReminderHistoryViewModel = hiltViewModel()
) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Reminder History", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
        ) {
            if (reminders.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.NotificationsActive,
                        title = "No reminders yet",
                        subtitle = "Payment due and missed-entry reminders that MilkMate generates will be listed here."
                    )
                }
            } else {
                items(reminders, key = { it.id }) { reminder ->
                    Column(Modifier.padding(bottom = Spacing.xs)) {
                        ReminderCard(
                            reminder = reminder,
                            onSeen = { viewModel.markSeen(reminder.id) },
                            onDelete = { viewModel.delete(reminder.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderCard(
    reminder: ReminderHistoryEntity,
    onSeen: () -> Unit,
    onDelete: () -> Unit
) {
    val isPayment = reminder.type == "PAYMENT_DUE"
    val accent = if (isPayment) Warning else Color(0xFF3B82F6)
    MilkMateCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(accent.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPayment) Icons.Filled.WaterDrop else Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(Spacing.sm))
                Column(Modifier.weight(1f)) {
                    Text(reminder.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(DateUtils.formatDisplay(reminder.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (reminder.seen) PillTag("SEEN", Success) else PillTag(if (isPayment) "PAYMENT" else "MISSED", accent)
            }
            Spacer(Modifier.height(Spacing.xs))
            Text(reminder.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (reminder.amount > 0) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(Formatters.money(reminder.amount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Row {
                if (!reminder.seen) {
                    TextButtonText("Mark seen", onSeen)
                }
                TextButtonText("Delete", onDelete, Danger)
            }
        }
    }
}

@Composable
private fun TextButtonText(text: String, onClick: () -> Unit, color: Color = MaterialTheme.colorScheme.primary) {
    androidx.compose.material3.TextButton(onClick = onClick) {
        Text(text, color = color, style = MaterialTheme.typography.labelMedium)
    }
}
