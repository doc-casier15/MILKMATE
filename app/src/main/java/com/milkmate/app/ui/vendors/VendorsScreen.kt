package com.milkmate.app.ui.vendors

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.domain.model.MilkType
import com.milkmate.app.ui.components.EmptyState
import com.milkmate.app.ui.components.MilkMateCard
import com.milkmate.app.ui.components.PillTag
import com.milkmate.app.ui.components.PrimaryButton
import com.milkmate.app.ui.components.SectionTitle
import com.milkmate.app.ui.components.SegmentedSelector
import com.milkmate.app.ui.theme.AccentIndigo
import com.milkmate.app.ui.theme.Danger
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.ui.theme.Success
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.Formatters
import com.milkmate.app.util.startOfDayMillis
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorsScreen(
    onBack: () -> Unit,
    viewModel: VendorsViewModel = hiltViewModel()
) {
    val vendors by viewModel.vendors.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<VendorEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<VendorEntity?>(null) }

    if (showEditor) {
        VendorEditorDialog(
            initial = editing,
            onDismiss = { showEditor = false; editing = null },
            onSave = { viewModel.save(it); showEditor = false; editing = null }
        )
    }

    pendingDelete?.let { vendor ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete vendor?") },
            text = { Text("Removing ${vendor.name} keeps existing entries but unlinks them from this vendor. This cannot be undone.") },
            confirmButton = { TextButton(onClick = { viewModel.delete(vendor); pendingDelete = null }) { Text("Delete", color = Danger) } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Milk Vendors", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) { Icon(Icons.Filled.Add, contentDescription = "Add vendor") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 96.dp, top = Spacing.sm)
        ) {
            if (vendors.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Storefront,
                        title = "No vendors yet",
                        subtitle = "Add the milk vendor you buy from. Each vendor keeps its own billing cycle and payments.",
                        actionText = "Add Vendor",
                        onAction = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(vendors, key = { it.id }) { vendor ->
                    Column(Modifier.padding(horizontal = Spacing.md)) {
                        VendorCard(
                            vendor = vendor,
                            onEdit = { editing = vendor; showEditor = true },
                            onDelete = { pendingDelete = vendor },
                            onSetDefault = { viewModel.setDefault(vendor.id) }
                        )
                        Spacer(Modifier.height(Spacing.xs))
                    }
                }
            }
        }
    }
}

@Composable
private fun VendorCard(
    vendor: VendorEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSetDefault: () -> Unit
) {
    MilkMateCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentIndigo.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = AccentIndigo, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(Spacing.sm))
                Column(Modifier.weight(1f)) {
                    Text(vendor.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${vendor.milkType} • ${Formatters.money(vendor.pricePerBag)}/bag • ${vendor.paymentCycleDays}-day cycle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (vendor.mobileNumber.isNotBlank()) {
                        Text(vendor.mobileNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (vendor.isDefault) PillTag("DEFAULT", Success) else PillTag("SET DEFAULT", AccentIndigo)
            }
            if (!vendor.isDefault) {
                TextButton(onClick = onSetDefault) { Text("Make default") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = Danger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = Danger)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VendorEditorDialog(
    initial: VendorEntity?,
    onDismiss: () -> Unit,
    onSave: (VendorEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var mobile by remember { mutableStateOf(initial?.mobileNumber ?: "") }
    var whatsapp by remember { mutableStateOf(initial?.whatsappNumber ?: "") }
    var milkType by remember { mutableStateOf(initial?.let { MilkType.from(it.milkType) } ?: MilkType.COW) }
    var rate by remember { mutableStateOf(initial?.pricePerBag?.takeIf { it > 0 }?.let { it.toInt().toString() } ?: "30") }
    var cycleDays by remember { mutableStateOf(initial?.paymentCycleDays ?: 10) }
    var billingStart by remember { mutableStateOf(initial?.billingStartDate ?: DateUtils.todayStart()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var isDefault by remember { mutableStateOf(initial?.isDefault ?: false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = billingStart)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { raw ->
                        billingStart = Instant.ofEpochMilli(raw).atZone(ZoneOffset.UTC).toLocalDate().startOfDayMillis()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Vendor" else "Edit Vendor") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Vendor name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(Spacing.xs))
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile number") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(Spacing.xs))
                OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp number") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(Spacing.sm))
                Text("Milk type", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(Spacing.xxs))
                SegmentedSelector(options = MilkType.entries, selected = milkType, label = { it.label }, onSelect = { milkType = it })
                Spacer(Modifier.height(Spacing.sm))
                OutlinedTextField(value = rate, onValueChange = { rate = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Price per bag") }, prefix = { Text("₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(Spacing.sm))
                Text("Payment cycle", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(Spacing.xxs))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    items(listOf(7, 10, 15, 30)) { days ->
                        FilterChip(
                            selected = cycleDays == days,
                            onClick = { cycleDays = days },
                            label = { Text("$days days") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.xs))
                OutlinedTextField(
                    value = cycleDays.toString(),
                    onValueChange = { input -> input.filter { it.isDigit() }.toIntOrNull()?.let { cycleDays = it.coerceIn(1, 365) } },
                    label = { Text("Custom cycle (days)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Spacing.sm))
                OutlinedTextField(
                    value = DateUtils.formatDisplay(billingStart),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Billing start date") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = { TextButton(onClick = { showDatePicker = true }) { Text("Pick") } }
                )
                Spacer(Modifier.height(Spacing.xs))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(Spacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                    Spacer(Modifier.width(Spacing.xs))
                    Text("Set as default vendor", style = MaterialTheme.typography.bodyMedium)
                }
                error?.let {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(it, color = Danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) { error = "Vendor name is required"; return@TextButton }
                val entity = (initial ?: VendorEntity(name = name, billingStartDate = billingStart)).copy(
                    name = name,
                    mobileNumber = mobile,
                    whatsappNumber = whatsapp,
                    milkType = milkType.label,
                    pricePerBag = rate.toDoubleOrNull() ?: 0.0,
                    paymentCycleDays = cycleDays,
                    billingStartDate = billingStart,
                    notes = notes,
                    isDefault = isDefault
                )
                onSave(entity)
            }) { Icon(Icons.Filled.Check, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
