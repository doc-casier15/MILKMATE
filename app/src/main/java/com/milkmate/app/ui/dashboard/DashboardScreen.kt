package com.milkmate.app.ui.dashboard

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.domain.model.DashboardData
import com.milkmate.app.domain.model.PaymentStatus
import com.milkmate.app.ui.components.BarChart
import com.milkmate.app.ui.components.MilkMateCard
import com.milkmate.app.ui.components.PillTag
import com.milkmate.app.ui.components.ProgressMeter
import com.milkmate.app.ui.components.SectionTitle
import com.milkmate.app.ui.components.StatTile
import com.milkmate.app.ui.theme.AccentCyan
import com.milkmate.app.ui.theme.AccentIndigo
import com.milkmate.app.ui.theme.AccentTeal
import com.milkmate.app.ui.theme.AccentViolet
import com.milkmate.app.ui.theme.Danger
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.ui.theme.Success
import com.milkmate.app.ui.theme.Warning
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.Formatters
import com.milkmate.app.util.WhatsAppShare

@Composable
fun DashboardScreen(
    onAddEntry: () -> Unit,
    onViewPayments: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenReminderHistory: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val data = state.data

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item { DashboardHeader(state.greeting, state.userName, state.todayLabel) }

        item {
            Column(Modifier.padding(horizontal = Spacing.md)) {
                Spacer(Modifier.height(Spacing.md))
                PaymentReminderCard(
                    data = data,
                    vendorName = state.defaultVendor?.name ?: data.vendorName,
                    onShare = {
                        val message = viewModel.buildShareMessage(state)
                        if (message != null) {
                            val number = viewModel.preferredNumber(state)
                            WhatsAppShare.launch(context, number, message)
                            viewModel.recordShare(state, number, message)
                        }
                    },
                    onViewDetails = onViewPayments
                )
            }
        }

        item {
            Column(Modifier.padding(horizontal = Spacing.md)) {
                Spacer(Modifier.height(Spacing.lg))
                SectionTitle("Overview", actionText = "Reports", onAction = onOpenAnalytics)
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatTile(
                        label = "Today's Milk",
                        value = "${Formatters.bags(data.todayBags)} bags",
                        icon = Icons.Filled.WaterDrop,
                        accent = AccentCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Today's Expense",
                        value = Formatters.money(data.todayExpense),
                        icon = Icons.Filled.ReceiptLong,
                        accent = AccentViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatTile(
                        label = "Total Bags",
                        value = Formatters.bags(data.totalBags),
                        icon = Icons.Filled.Inventory2,
                        accent = AccentTeal,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "This Month",
                        value = Formatters.money(data.monthlyExpense),
                        icon = Icons.Filled.TrendingUp,
                        accent = AccentIndigo,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatTile(
                        label = "Total Paid",
                        value = Formatters.money(data.totalPaid),
                        icon = Icons.Filled.Savings,
                        accent = Success,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Total Pending",
                        value = Formatters.money(data.totalPending),
                        icon = Icons.Filled.AccountBalanceWallet,
                        accent = Danger,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatTile(
                        label = "Next Due",
                        value = data.nextDueDate?.let { DateUtils.formatShort(it) } ?: "—",
                        icon = Icons.Filled.Schedule,
                        accent = Warning,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Billing Period",
                        value = data.currentPeriod?.let { DateUtils.formatPeriod(it.start, it.end) } ?: "—",
                        icon = Icons.Filled.CalendarMonth,
                        accent = AccentCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = Spacing.md)) {
                Spacer(Modifier.height(Spacing.lg))
                MilkMateCard {
                    Column {
                        SectionTitle("Weekly Expense", actionText = "Details", onAction = onOpenAnalytics)
                        Spacer(Modifier.height(Spacing.md))
                        BarChart(bars = data.weekly)
                    }
                }
                Spacer(Modifier.height(Spacing.sm))
                MilkMateCard {
                    Column {
                        SectionTitle("Monthly Expense", actionText = "Details", onAction = onOpenAnalytics)
                        Spacer(Modifier.height(Spacing.md))
                        BarChart(bars = data.monthly, barColorTop = AccentTeal, barColorBottom = Success, highlightLast = false)
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = Spacing.md)) {
                Spacer(Modifier.height(Spacing.lg))
                SectionTitle(
                    title = "Recent Entries",
                    actionText = "History",
                    onAction = onOpenReminderHistory
                )
                Spacer(Modifier.height(Spacing.sm))
            }
        }

        if (data.recentEntries.isEmpty()) {
            item {
                Column(Modifier.padding(horizontal = Spacing.md)) {
                    MilkMateCard {
                        Text(
                            "No milk entries yet. Tap the + button to record your first delivery.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(data.recentEntries, key = { it.id }) { entry ->
                Column(Modifier.padding(horizontal = Spacing.md)) {
                    EntryRow(entry)
                    Spacer(Modifier.height(Spacing.xs))
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(greeting: String, userName: String, today: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1E2A5A), Color(0xFF121826), MaterialTheme.colorScheme.background)
                )
            )
    ) {
        Column(Modifier.padding(horizontal = Spacing.md, vertical = Spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "$greeting,",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFB9C4E0)
                    )
                    Text(
                        text = userName.ifBlank { "Milk Lover" },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.height(Spacing.xs))
            Text(today, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8FA0C4))
        }
    }
}

@Composable
private fun PaymentReminderCard(
    data: DashboardData,
    vendorName: String,
    onShare: () -> Unit,
    onViewDetails: () -> Unit
) {
    val summary = data.currentPeriodSummary
    val pending = summary?.pending ?: data.totalPending
    val isClear = pending <= 0.001

    val accent = if (isClear) Success else Danger
    MilkMateCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentPadding = PaddingValues(Spacing.md)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    text = if (isClear) "PAYMENT STATUS" else "PAYMENT REMINDER",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                if (summary != null) {
                    val (label, color) = when (summary.status) {
                        PaymentStatus.PAID -> "PAID" to Success
                        PaymentStatus.PARTIAL -> "PARTIAL" to Warning
                        PaymentStatus.UNPAID -> "UNPAID" to Danger
                    }
                    PillTag(label, color)
                }
            }

            Spacer(Modifier.height(Spacing.md))
            if (isClear) {
                Text("All settled", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("No pending milk payment right now.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(
                    text = Formatters.money(pending),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text("Pending • $vendorName", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (summary != null) {
                Spacer(Modifier.height(Spacing.md))
                if (summary.totalAmount > 0) {
                    ProgressMeter(fraction = (summary.paid / summary.totalAmount).toFloat())
                    Spacer(Modifier.height(Spacing.xs))
                }
                Text(
                    text = "Billing Period: ${DateUtils.formatPeriod(summary.period.start, summary.period.end)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                data.nextDueDate?.let {
                    Text(
                        text = "Due on ${DateUtils.formatDisplay(it)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(Spacing.md))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ReminderAction(
                    text = "Share on WhatsApp",
                    icon = Icons.Filled.Share,
                    container = Success,
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                )
                ReminderAction(
                    text = "View Details",
                    icon = Icons.Filled.ReceiptLong,
                    container = MaterialTheme.colorScheme.primary,
                    onClick = onViewDetails,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ReminderAction(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(container)
            .clickable { onClick() }
            .padding(horizontal = Spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(Spacing.xxs))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EntryRow(entry: MilkEntryEntity) {
    MilkMateCard(contentPadding = PaddingValues(Spacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AccentIndigo.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = AccentIndigo, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(Spacing.sm))
            Column(Modifier.weight(1f)) {
                Text(
                    DateUtils.formatDay(entry.date),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "${Formatters.bags(entry.bags)} bags • ${entry.deliveryTime} • ${entry.milkType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Formatters.money(entry.totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "@${Formatters.money(entry.pricePerBag)}/bag",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
