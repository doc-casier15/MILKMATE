package com.milkmate.app.ui.analytics

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmate.app.ui.components.BarChart
import com.milkmate.app.ui.components.HorizontalBar
import com.milkmate.app.ui.components.InfoRow
import com.milkmate.app.ui.components.MilkMateCard
import com.milkmate.app.ui.components.PrimaryButton
import com.milkmate.app.ui.components.SectionTitle
import com.milkmate.app.ui.components.SegmentedSelector
import com.milkmate.app.ui.theme.AccentCyan
import com.milkmate.app.ui.theme.AccentIndigo
import com.milkmate.app.ui.theme.AccentTeal
import com.milkmate.app.ui.theme.Danger
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.ui.theme.Success
import com.milkmate.app.util.Formatters

@Composable
fun AnalyticsScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let {
            viewModel.exportCsv(it) { count ->
                Toast.makeText(context, "Exported $count entries to CSV", Toast.LENGTH_LONG).show()
            }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let {
            viewModel.exportPdf(it) { count ->
                Toast.makeText(context, "Exported $count entries to PDF", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Analytics & Reports", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
        ) {
            item {
                SegmentedSelector(
                    options = ReportRange.entries.toList(),
                    selected = ui.range,
                    label = { it.label },
                    onSelect = { viewModel.setRange(it) }
                )
                Spacer(Modifier.height(Spacing.md))
            }

            item {
                MilkMateCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Column {
                        Text(ui.periodLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            Formatters.money(ui.totalAmount),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text("Total milk expense", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                        Spacer(Modifier.height(Spacing.sm))
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                            MiniMetric("Bags", Formatters.bags(ui.totalBags))
                            MiniMetric("Entries", ui.entryCount.toString())
                            MiniMetric("Avg / day", Formatters.money(ui.averageDaily))
                        }
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            if (ui.chart.isNotEmpty()) {
                item {
                    MilkMateCard {
                        Column {
                            SectionTitle("Expense Trend")
                            Spacer(Modifier.height(Spacing.md))
                            BarChart(bars = ui.chart, barColorTop = AccentTeal, barColorBottom = AccentCyan, highlightLast = false)
                        }
                    }
                    Spacer(Modifier.height(Spacing.md))
                }
            }

            item {
                MilkMateCard {
                    Column {
                        SectionTitle("Summary")
                        Spacer(Modifier.height(Spacing.xs))
                        InfoRow("Total Paid", Formatters.money(ui.totalPaid), valueColor = Success)
                        InfoRow("Total Pending", Formatters.money(ui.totalPending), valueColor = if (ui.totalPending > 0) Danger else Success)
                        InfoRow("Total Bags", Formatters.bags(ui.totalBags))
                        InfoRow("Average Daily", Formatters.money(ui.averageDaily), emphasize = true)
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }

            if (ui.vendorSlices.isNotEmpty()) {
                item {
                    SectionTitle("Vendor-wise Reports")
                    Spacer(Modifier.height(Spacing.sm))
                }
                val maxAmount = (ui.vendorSlices.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0)
                items(ui.vendorSlices) { slice ->
                    MilkMateCard {
                        Column {
                            HorizontalBar(
                                label = slice.name,
                                value = Formatters.money(slice.amount),
                                fraction = (slice.amount / maxAmount).toFloat(),
                                color = AccentIndigo
                            )
                            Text(
                                "${Formatters.bags(slice.bags)} bags total",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(Spacing.xs))
                }
                item { Spacer(Modifier.height(Spacing.md)) }
            }

            item {
                SectionTitle("Export")
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    PrimaryButton(
                        text = "CSV",
                        icon = Icons.Filled.Description,
                        onClick = { csvLauncher.launch("milkmate-entries.csv") },
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryButton(
                        text = "PDF",
                        icon = Icons.Filled.PictureAsPdf,
                        onClick = { pdfLauncher.launch("milkmate-report.pdf") },
                        container = AccentIndigo,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(Spacing.xxl))
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
