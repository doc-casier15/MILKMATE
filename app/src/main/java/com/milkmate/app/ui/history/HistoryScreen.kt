package com.milkmate.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.domain.model.MilkType
import com.milkmate.app.ui.components.EmptyState
import com.milkmate.app.ui.components.MilkMateCard
import com.milkmate.app.ui.components.SegmentedSelector
import com.milkmate.app.ui.theme.AccentIndigo
import com.milkmate.app.ui.theme.Danger
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.Formatters
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private enum class HistoryView { LIST, CALENDAR }

@Composable
fun HistoryScreen(
    onAddEntry: () -> Unit,
    onEditEntry: (Long) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    var view by remember { mutableStateOf(HistoryView.LIST) }
    var pendingDelete by remember { mutableStateOf<MilkEntryEntity?>(null) }

    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete entry?") },
            text = { Text("This will permanently remove the entry of ${Formatters.bags(entry.bags)} bags on ${DateUtils.formatDisplay(entry.date)}.") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(entry); pendingDelete = null }) { Text("Delete", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = Spacing.md)) {
                Spacer(Modifier.height(Spacing.md))
                Text("Milk History", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(Spacing.sm))
                OutlinedTextField(
                    value = ui.filters.query,
                    onValueChange = viewModel::setQuery,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Search entries") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                )
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    HistoryRange.entries.forEach { range ->
                        FilterChip(
                            selected = ui.filters.range == range,
                            onClick = { viewModel.setRange(range) },
                            label = { Text(range.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = Spacing.md)) {
                Spacer(Modifier.height(Spacing.sm))
                SummaryStrip(ui)
                Spacer(Modifier.height(Spacing.sm))
                SegmentedSelector(
                    options = HistoryView.entries,
                    selected = view,
                    label = { if (it == HistoryView.LIST) "List" else "Calendar" },
                    onSelect = { view = it }
                )
                Spacer(Modifier.height(Spacing.sm))
                if (ui.filters.vendorId != null || ui.filters.milkType != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        ui.filters.vendorId?.let { id ->
                            val name = ui.vendors.firstOrNull { it.id == id }?.name ?: "Vendor"
                            FilterChip(selected = true, onClick = { viewModel.setVendor(null) }, label = { Text("$name ✕") })
                        }
                        ui.filters.milkType?.let { type ->
                            FilterChip(selected = true, onClick = { viewModel.setMilkType(null) }, label = { Text("${type.label} ✕") })
                        }
                    }
                    Spacer(Modifier.height(Spacing.sm))
                }
            }
        }

        if (view == HistoryView.LIST) {
            val grouped = ui.entries.groupBy { it.date }.toSortedMap(compareByDescending { it })
            if (grouped.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.SearchOff,
                        title = "No entries found",
                        subtitle = "Try a different filter, or add your first milk entry.",
                        actionText = "Add Entry",
                        onAction = onAddEntry
                    )
                }
            } else {
                grouped.forEach { (date, dayEntries) ->
                    item(key = "header_$date") {
                        Column(Modifier.padding(horizontal = Spacing.md)) {
                            Spacer(Modifier.height(Spacing.sm))
                            DayHeader(date, dayEntries.sumOf { it.totalAmount }, dayEntries.sumOf { it.bags })
                        }
                    }
                    items(dayEntries, key = { it.id }) { entry ->
                        Column(Modifier.padding(horizontal = Spacing.md)) {
                            HistoryEntryCard(
                                entry = entry,
                                vendorName = ui.vendors.firstOrNull { it.id == entry.vendorId }?.name ?: "Unassigned",
                                onEdit = { onEditEntry(entry.id) },
                                onDelete = { pendingDelete = entry }
                            )
                            Spacer(Modifier.height(Spacing.xs))
                        }
                    }
                }
            }
        } else {
            item {
                Column(Modifier.padding(horizontal = Spacing.md)) {
                    CalendarView(
                        entries = ui.entries,
                        onDayClick = { day ->
                            val start = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            viewModel.setCustomRange(start, start + DateUtils.DAY_MS)
                            view = HistoryView.LIST
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStrip(ui: HistoryUiState) {
    MilkMateCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Row {
            SummaryCell("Total", Formatters.money(ui.totalAmount), Modifier.weight(1.3f))
            SummaryCell("Bags", Formatters.bags(ui.totalBags), Modifier.weight(1f))
            SummaryCell("Entries", ui.entryCount.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun DayHeader(date: Long, amount: Double, bags: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(DateUtils.formatDay(date), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "${Formatters.money(amount)} • ${Formatters.bags(bags)} bags",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HistoryEntryCard(
    entry: MilkEntryEntity,
    vendorName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MilkMateCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${Formatters.bags(entry.bags)} bags • ${entry.milkType}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "$vendorName • ${entry.deliveryTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.notes.isNotBlank()) {
                    Text(entry.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Formatters.money(entry.totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "@${Formatters.money(entry.pricePerBag)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(Spacing.xs))
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = AccentIndigo) }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Danger) }
        }
    }
}

@Composable
private fun CalendarView(entries: List<MilkEntryEntity>, onDayClick: (LocalDate) -> Unit) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    val byDay: Map<LocalDate, Double> = entries.groupBy {
        java.time.Instant.ofEpochMilli(it.date).atZone(ZoneId.systemDefault()).toLocalDate()
    }.mapValues { e -> e.value.sumOf { it.totalAmount } }
    val maxAmount = (byDay.values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)

    MilkMateCard {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { month = month.minusMonths(1) }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                }
                Text(
                    DateUtils.formatMonth(month.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = { month = month.plusMonths(1) }) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                }
            }
            val weekLabels = listOf("M", "T", "W", "T", "F", "S", "S")
            Row(Modifier.fillMaxWidth()) {
                weekLabels.forEach {
                    Text(
                        it,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(Spacing.xs))
            val firstDay = month.atDay(1)
            val leading = firstDay.dayOfWeek.value - 1
            val daysInMonth = month.lengthOfMonth()
            val cells = leading + daysInMonth
            val rows = (cells + 6) / 7
            for (row in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNumber = cellIndex - leading + 1
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp)) {
                            if (dayNumber in 1..daysInMonth) {
                                val date = month.atDay(dayNumber)
                                val amount = byDay[date] ?: 0.0
                                val intensity = (amount / maxAmount).toFloat().coerceIn(0f, 1f)
                                DayCell(dayNumber, intensity, amount > 0) { onDayClick(date) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: Int, intensity: Float, hasData: Boolean, onClick: () -> Unit) {
    val bg = if (hasData) AccentIndigo.copy(alpha = 0.2f + 0.6f * intensity) else MaterialTheme.colorScheme.surface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            day.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = if (intensity > 0.5f) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}
