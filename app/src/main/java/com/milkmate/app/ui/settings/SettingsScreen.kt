package com.milkmate.app.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmate.app.data.prefs.UserSettings
import com.milkmate.app.ui.components.MilkMateCard
import com.milkmate.app.ui.components.SectionTitle
import com.milkmate.app.ui.components.SegmentedSelector
import com.milkmate.app.ui.theme.AccentIndigo
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.ui.theme.ThemeMode
import java.util.Locale

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenVendors: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onOpenReminderHistory: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val backupCreate = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            viewModel.exportBackup(it) { result ->
                Toast.makeText(context, "Backup saved • ${result.entries} entries, ${result.payments} payments", Toast.LENGTH_LONG).show()
            }
        }
    }
    val restoreOpen = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { pendingRestoreUri = it } }
    val csvCreate = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.exportEntriesCsv(it) { count -> Toast.makeText(context, "Exported $count entries", Toast.LENGTH_LONG).show() } }
    }
    val pdfCreate = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { viewModel.exportPdf(it) { count -> Toast.makeText(context, "Report exported ($count entries)", Toast.LENGTH_LONG).show() } }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore backup?") },
            text = { Text("This will replace all current vendors, entries, payments and settings data with the contents of the backup file. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.importBackup(uri) { result ->
                        Toast.makeText(context, "Restored ${result.entries} entries and ${result.payments} payments", Toast.LENGTH_LONG).show()
                    }
                    pendingRestoreUri = null
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { pendingRestoreUri = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(padding),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
        ) {
            item {
                SectionTitle("Profile")
                Spacer(Modifier.height(Spacing.sm))
                MilkMateCard {
                    Column {
                        OutlinedTextField(
                            value = settings.userName,
                            onValueChange = viewModel::setUserName,
                            label = { Text("Your name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        RateField(
                            rate = settings.defaultMilkRate,
                            onChange = viewModel::setDefaultRate
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            item {
                SectionTitle("Payment Cycle")
                Spacer(Modifier.height(Spacing.sm))
                MilkMateCard {
                    Column {
                        Text(
                            "MilkMate reminds you every ${settings.paymentCycleDays} days. Expenses are never auto-marked as paid.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            listOf(7, 10, 15, 30).forEach { days ->
                                FilterChip(
                                    selected = settings.paymentCycleDays == days,
                                    onClick = { viewModel.setCycleDays(days) },
                                    label = { Text("$days d") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(Spacing.sm))
                        OutlinedTextField(
                            value = settings.paymentCycleDays.toString(),
                            onValueChange = { input -> input.filter { it.isDigit() }.toIntOrNull()?.let { viewModel.setCycleDays(it.coerceIn(1, 365)) } },
                            label = { Text("Custom cycle (days)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            item {
                SectionTitle("Reminders")
                Spacer(Modifier.height(Spacing.sm))
                MilkMateCard {
                    Column {
                        TimeRow(
                            label = "Payment reminder time",
                            hour = settings.paymentReminderHour,
                            minute = settings.paymentReminderMinute,
                            onChange = viewModel::setReminderTime
                        )
                        TimeRow(
                            label = "Missed-entry reminder time",
                            hour = settings.missedEntryHour,
                            minute = settings.missedEntryMinute,
                            onChange = viewModel::setMissedEntryTime
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            item {
                SectionTitle("Notifications")
                Spacer(Modifier.height(Spacing.sm))
                MilkMateCard {
                    Column {
                        ToggleRow("Enable notifications", settings.notificationsEnabled, viewModel::setNotificationsEnabled)
                        ToggleRow("Payment due reminders", settings.paymentRemindersEnabled, viewModel::setPaymentRemindersEnabled)
                        ToggleRow("Missed entry reminders", settings.missedEntryRemindersEnabled, viewModel::setMissedEntryRemindersEnabled)
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            item {
                SectionTitle("Appearance")
                Spacer(Modifier.height(Spacing.sm))
                MilkMateCard {
                    Column {
                        Text("Theme", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(Spacing.xs))
                        SegmentedSelector(
                            options = ThemeMode.entries.toList(),
                            selected = settings.themeMode,
                            label = { mode -> mode.name.lowercase().replaceFirstChar { it.uppercase() } },
                            onSelect = viewModel::setThemeMode
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            item {
                SectionTitle("Manage")
                Spacer(Modifier.height(Spacing.sm))
                MilkMateCard(contentPadding = PaddingValues(vertical = Spacing.xxs)) {
                    Column {
                        NavRow("Milk Vendors", Icons.Filled.Storefront, AccentIndigo, onOpenVendors)
                        NavRow("WhatsApp Recipients", Icons.Filled.Share, Color(0xFF25D366), onOpenWhatsApp)
                        NavRow("Reminder History", Icons.Filled.History, Color(0xFF3B82F6), onOpenReminderHistory)
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            item {
                SectionTitle("Backup & Restore")
                Spacer(Modifier.height(Spacing.sm))
                MilkMateCard {
                    Column {
                        Text(
                            "All data stays on this device. Backups are written to a folder you choose and are never uploaded anywhere.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        ActionRow("Export JSON backup", Icons.Filled.Backup, AccentIndigo) { backupCreate.launch(viewModel.suggestedBackupName()) }
                        ActionRow("Restore from backup", Icons.Filled.Restore, Color(0xFFF59E0B)) { restoreOpen.launch(arrayOf("application/json", "*/*")) }
                        ActionRow("Export entries CSV", Icons.Filled.Description, Color(0xFF22C55E)) { csvCreate.launch(viewModel.suggestedCsvName()) }
                        ActionRow("Export PDF report", Icons.Filled.PictureAsPdf, Color(0xFFEF4444)) { pdfCreate.launch(viewModel.suggestedPdfName()) }
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            item {
                SectionTitle("About")
                Spacer(Modifier.height(Spacing.sm))
                MilkMateCard {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(Spacing.sm))
                            Column {
                                Text("MilkMate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Version ${viewModel.appVersion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            "Offline-first milk expense & payment manager. No account, no cloud, no internet required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("Currency: ₹ INR", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(Spacing.xxl))
            }
        }
    }
}

@Composable
private fun RateField(rate: Double, onChange: (Double) -> Unit) {
    var text by remember(rate) { mutableStateOf(if (rate == Math.floor(rate)) rate.toInt().toString() else rate.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            text = input.filter { it.isDigit() || it == '.' }
            text.toDoubleOrNull()?.let(onChange)
        },
        label = { Text("Default milk rate (per bag)") },
        prefix = { Text("₹") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TimeRow(label: String, hour: Int, minute: Int, onChange: (Int, Int) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(Spacing.sm))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(formatTime(hour, minute), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    }
    if (showPicker) {
        val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(label) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = { onChange(state.hour, state.minute); showPicker = false }) { Text("Set") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } }
        )
    }
}

private fun formatTime(hour: Int, minute: Int): String {
    val ampm = if (hour < 12) "AM" else "PM"
    val h = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.ENGLISH, "%d:%02d %s", h, minute, ampm)
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun NavRow(label: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(color.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(Spacing.sm))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ActionRow(label: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.sm))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
