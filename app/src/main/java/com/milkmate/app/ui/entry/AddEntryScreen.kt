package com.milkmate.app.ui.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmate.app.domain.model.DeliveryTime
import com.milkmate.app.domain.model.MilkType
import com.milkmate.app.ui.components.MilkMateCard
import com.milkmate.app.ui.components.PrimaryButton
import com.milkmate.app.ui.components.SectionTitle
import com.milkmate.app.ui.components.SegmentedSelector
import com.milkmate.app.ui.theme.AccentIndigo
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.Formatters
import com.milkmate.app.util.startOfDayMillis
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEntryScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: AddEntryViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val savedEvent by viewModel.savedEvent.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(savedEvent) {
        if (savedEvent != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.onSavedHandled()
            onSaved()
        }
    }

    if (ui.duplicatePrompt) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDuplicate() },
            title = { Text("Duplicate entry") },
            text = { Text("A milk entry already exists for ${DateUtils.formatDisplay(ui.dateMillis)}. Add another entry anyway? Multiple deliveries in a day are allowed.") },
            confirmButton = { TextButton(onClick = { viewModel.save(force = true) }) { Text("Add anyway") } },
            dismissButton = { TextButton(onClick = { viewModel.dismissDuplicate() }) { Text("Cancel") } }
        )
    }

    ui.error?.let { error ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissError() },
            title = { Text("Check your entry") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = { viewModel.dismissError() }) { Text("OK") } }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = ui.dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { raw ->
                        val localDate = Instant.ofEpochMilli(raw).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.onDateChange(localDate.startOfDayMillis())
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (ui.isEditing) "Edit Milk Entry" else "Add Milk Entry", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md)
        ) {
            Spacer(Modifier.height(Spacing.sm))

            // ---- Date ----
            MilkMateCard(onClick = { showDatePicker = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentIndigo.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = AccentIndigo, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(Spacing.sm))
                    Column(Modifier.weight(1f)) {
                        Text("Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(DateUtils.formatDay(ui.dateMillis), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Change", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(Modifier.height(Spacing.md))

            // ---- Vendor ----
            if (ui.vendors.isNotEmpty()) {
                SectionTitle("Vendor")
                Spacer(Modifier.height(Spacing.xs))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    items(ui.vendors, key = { it.id }) { vendor ->
                        FilterChip(
                            selected = ui.selectedVendorId == vendor.id,
                            onClick = { viewModel.onVendorSelected(vendor.id) },
                            label = { Text(vendor.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            // ---- Bags ----
            SectionTitle("Number of Bags")
            Spacer(Modifier.height(Spacing.xs))
            MilkMateCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepButton(icon = Icons.Filled.Remove) { viewModel.stepBags(-1.0) }
                    OutlinedTextField(
                        value = ui.bags,
                        onValueChange = viewModel::onBagsChange,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = Spacing.sm),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = { Text("Bags") }
                    )
                    StepButton(icon = Icons.Filled.Add) { viewModel.stepBags(1.0) }
                }
            }

            Spacer(Modifier.height(Spacing.md))

            // ---- Price ----
            SectionTitle("Price per Bag")
            Spacer(Modifier.height(Spacing.xs))
            MilkMateCard {
                Column {
                    OutlinedTextField(
                        value = ui.pricePerBag,
                        onValueChange = viewModel::onPriceChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        prefix = { Text("₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = { Text("Rate per bag") }
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        listOf(ui.defaultRate, ui.defaultRate + 5, ui.defaultRate + 10).distinct().forEach { rate ->
                            FilterChip(
                                selected = ui.priceValue == rate,
                                onClick = { viewModel.onPriceChange(rate.toInt().toString()) },
                                label = { Text(Formatters.money(rate)) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(Spacing.md))

            // ---- Total ----
            MilkMateCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Total Amount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            "${Formatters.bags(ui.bagsValue)} × ${Formatters.money(ui.priceValue)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        Formatters.money(ui.total),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.height(Spacing.md))

            // ---- Milk type ----
            SectionTitle("Milk Type")
            Spacer(Modifier.height(Spacing.xs))
            SegmentedSelector(
                options = MilkType.entries,
                selected = ui.milkType,
                label = { it.label },
                onSelect = viewModel::onMilkTypeChange
            )

            Spacer(Modifier.height(Spacing.md))

            // ---- Delivery time ----
            SectionTitle("Delivery Time")
            Spacer(Modifier.height(Spacing.xs))
            SegmentedSelector(
                options = DeliveryTime.entries,
                selected = ui.deliveryTime,
                label = { it.label },
                onSelect = viewModel::onDeliveryTimeChange
            )

            Spacer(Modifier.height(Spacing.md))

            // ---- Notes ----
            SectionTitle("Notes")
            Spacer(Modifier.height(Spacing.xs))
            OutlinedTextField(
                value = ui.notes,
                onValueChange = viewModel::onNotesChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                label = { Text("Optional note") },
                placeholder = { Text("e.g. extra curd pack") }
            )

            Spacer(Modifier.height(Spacing.lg))

            PrimaryButton(
                text = if (ui.isEditing) "Update Entry" else "Save Entry",
                icon = Icons.Filled.Check,
                enabled = !ui.saving,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.save()
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}
