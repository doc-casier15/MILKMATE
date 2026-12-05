package com.milkmate.app.ui.payments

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmate.app.data.local.entity.PaymentEntity
import com.milkmate.app.domain.model.PaymentMethod
import com.milkmate.app.domain.model.PaymentStatus
import com.milkmate.app.domain.model.PeriodSummary
import com.milkmate.app.ui.components.EmptyState
import com.milkmate.app.ui.components.InfoRow
import com.milkmate.app.ui.components.MilkMateCard
import com.milkmate.app.ui.components.PillTag
import com.milkmate.app.ui.components.ProgressMeter
import com.milkmate.app.ui.components.SectionTitle
import com.milkmate.app.ui.theme.AccentIndigo
import com.milkmate.app.ui.theme.Danger
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.ui.theme.Success
import com.milkmate.app.ui.theme.Warning
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.Formatters
import com.milkmate.app.util.WhatsAppShare
import com.milkmate.app.util.startOfDayMillis
import java.time.Instant
import java.time.ZoneOffset

private data class PaymentTarget(val billingStart: Long, val billingEnd: Long, val amount: Double)

@Composable
fun PaymentsScreen(
    onOpenVendors: () -> Unit,
    viewModel: PaymentsViewModel = hiltViewModel()
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var target by remember { mutableStateOf<PaymentTarget?>(null) }
    var pendingDelete by remember { mutableStateOf<PaymentEntity?>(null) }

    target?.let { t ->
        RecordPaymentDialog(
            defaultAmount = t.amount,
            periodStart = t.billingStart,
            periodEnd = t.billingEnd,
            onDismiss = { target = null },
            onConfirm = { amount, method, date, ref, notes ->
                viewModel.recordPayment(t.billingStart, t.billingEnd, amount, method, date, ref, notes)
                target = null
            }
        )
    }

    pendingDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete payment?") },
            text = { Text("Remove the ${Formatters.money(p.amount)} payment recorded on ${DateUtils.formatDisplay(p.paymentDate)}?") },
            confirmButton = { TextButton(onClick = { viewModel.deletePayment(p); pendingDelete = null }) { Text("Delete", color = Danger) } },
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
                Text("Payments", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    "Total pending across vendors: ${Formatters.money(ui.totalPending)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ui.totalPending > 0) Danger else Success
                )
            }
        }

        if (ui.vendors.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Payments,
                    title = "No vendor yet",
                    subtitle = "Add a milk vendor first to track payments and pending balances.",
                    actionText = "Manage Vendors",
                    onAction = onOpenVendors
                )
            }
            return@LazyColumn
        }

        item {
            Column(Modifier.padding(horizontal = Spacing.md)) {
                Spacer(Modifier.height(Spacing.sm))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    items(ui.vendors, key = { it.id }) { vendor ->
                        FilterChip(
                            selected = ui.selectedVendor?.id == vendor.id,
                            onClick = { viewModel.selectVendor(vendor.id) },
                            label = { Text(vendor.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        ui.currentSummary?.let { summary ->
            item {
                Column(Modifier.padding(horizontal = Spacing.md)) {
                    Spacer(Modifier.height(Spacing.md))
                    CurrentPeriodCard(
                        summary = summary,
                        cycleDays = ui.cycleDays,
                        onRecord = { target = PaymentTarget(summary.period.start, summary.period.end, summary.pending) },
                        onShare = {
                            val message = viewModel.buildShareMessage(ui, summary)
                            val number = viewModel.preferredNumber(ui)
                            WhatsAppShare.launch(context, number, message)
                            viewModel.recordShare(ui, number, message, summary.pending)
                        }
                    )
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = Spacing.md)) {
                Spacer(Modifier.height(Spacing.lg))
                SectionTitle("Billing Periods")
                Spacer(Modifier.height(Spacing.sm))
            }
        }

        items(ui.periods) { pw ->
            Column(Modifier.padding(horizontal = Spacing.md)) {
                PeriodCard(
                    summary = pw.summary,
                    payments = pw.payments,
                    onRecord = { target = PaymentTarget(pw.summary.period.start, pw.summary.period.end, pw.summary.pending) }
                )
                Spacer(Modifier.height(Spacing.xs))
            }
        }

        item {
            Column(Modifier.padding(horizontal = Spacing.md)) {
                Spacer(Modifier.height(Spacing.lg))
                SectionTitle("Payment History")
                Spacer(Modifier.height(Spacing.sm))
            }
        }

        if (ui.payments.isEmpty()) {
            item {
                Column(Modifier.padding(horizontal = Spacing.md)) {
                    MilkMateCard {
                        Text(
                            "No payments recorded yet. Payments are always entered manually so nothing is marked paid automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(ui.payments, key = { it.id }) { payment ->
                Column(Modifier.padding(horizontal = Spacing.md)) {
                    PaymentCard(payment, onDelete = { pendingDelete = payment })
                    Spacer(Modifier.height(Spacing.xs))
                }
            }
        }
    }
}

@Composable
private fun CurrentPeriodCard(
    summary: PeriodSummary,
    cycleDays: Int,
    onRecord: () -> Unit,
    onShare: () -> Unit
) {
    val (label, color) = when (summary.status) {
        PaymentStatus.PAID -> "PAID" to Success
        PaymentStatus.PARTIAL -> "PARTIAL" to Warning
        PaymentStatus.UNPAID -> "UNPAID" to Danger
    }
    MilkMateCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Current Billing Period", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                PillTag(label, color)
            }
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                "${DateUtils.formatPeriod(summary.period.start, summary.period.end)} • $cycleDays-day cycle",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Spacing.md))
            Text(
                Formatters.money(summary.pending),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = if (summary.pending > 0) Danger else Success
            )
            Text("Pending Amount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(Spacing.sm))
            if (summary.totalAmount > 0) {
                ProgressMeter(fraction = (summary.paid / summary.totalAmount).toFloat())
                Spacer(Modifier.height(Spacing.xs))
            }
            InfoRow("Total Expenses", Formatters.money(summary.totalAmount))
            InfoRow("Total Paid", Formatters.money(summary.paid), valueColor = Success)
            InfoRow("Total Bags", Formatters.bags(summary.totalBags))
            InfoRow("Due Date", DateUtils.formatDisplay(summary.period.end))
            Spacer(Modifier.height(Spacing.md))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ActionButton(
                    text = "Record Payment",
                    icon = Icons.Filled.Add,
                    container = MaterialTheme.colorScheme.primary,
                    onClick = onRecord,
                    modifier = Modifier.weight(1f)
                )
                ActionButton(
                    text = "Share",
                    icon = Icons.Filled.Share,
                    container = Success,
                    onClick = onShare,
                    modifier = Modifier.width(120.dp)
                )
            }
        }
    }
}

@Composable
private fun PeriodCard(
    summary: PeriodSummary,
    payments: List<PaymentEntity>,
    onRecord: () -> Unit
) {
    val (label, color) = when (summary.status) {
        PaymentStatus.PAID -> "PAID" to Success
        PaymentStatus.PARTIAL -> "PARTIAL" to Warning
        PaymentStatus.UNPAID -> "UNPAID" to Danger
    }
    MilkMateCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(DateUtils.formatPeriod(summary.period.start, summary.period.end), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${Formatters.bags(summary.totalBags)} bags • ${summary.entryCount} entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PillTag(label, color)
            }
            Spacer(Modifier.height(Spacing.xs))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Expense ${Formatters.money(summary.totalAmount)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Pending ${Formatters.money(summary.pending)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = if (summary.pending > 0) Danger else Success)
                }
                if (summary.pending > 0.001 || payments.isNotEmpty()) {
                    TextButton(onClick = onRecord) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pay")
                    }
                }
            }
            if (payments.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.xxs))
                payments.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Success, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(Spacing.xxs))
                        Text(
                            "${Formatters.money(p.amount)} • ${p.method} • ${DateUtils.formatShort(p.paymentDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentCard(payment: PaymentEntity, onDelete: () -> Unit) {
    MilkMateCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Success.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Payments, contentDescription = null, tint = Success, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(Spacing.sm))
            Column(Modifier.weight(1f)) {
                Text(Formatters.money(payment.amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${payment.method} • ${DateUtils.formatDisplay(payment.paymentDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (payment.reference.isNotBlank()) {
                    Text("Ref: ${payment.reference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Danger) }
        }
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(container)
            .clickable { onClick() }
            .padding(horizontal = Spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(Spacing.xxs))
            Text(text, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordPaymentDialog(
    defaultAmount: Double,
    periodStart: Long,
    periodEnd: Long,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod, Long, String, String) -> Unit
) {
    var amount by remember { mutableStateOf(Formatters.moneyNoSymbol(defaultAmount).replace(",", "")) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var date by remember { mutableStateOf(DateUtils.todayStart()) }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    val amountValue = amount.toDoubleOrNull() ?: 0.0

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { raw ->
                        val d = Instant.ofEpochMilli(raw).atZone(ZoneOffset.UTC).toLocalDate()
                        date = d.startOfDayMillis()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment") },
        text = {
            Column {
                Text(
                    "Billing period: ${DateUtils.formatPeriod(periodStart, periodEnd)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(Spacing.sm))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount") },
                    prefix = { Text("₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Spacing.sm))
                Text("Method", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(Spacing.xxs))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    items(PaymentMethod.entries) { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.sm))
                OutlinedTextField(
                    value = DateUtils.formatDisplay(date),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Payment Date") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        TextButton(onClick = { showDatePicker = true }) { Text("Pick") }
                    }
                )
                Spacer(Modifier.height(Spacing.sm))
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Reference / Receipt no.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Spacing.sm))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = amountValue > 0,
                onClick = { onConfirm(amountValue, method, date, reference, notes) }
            ) { Text("Confirm") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
