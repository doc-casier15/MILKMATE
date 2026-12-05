package com.milkmate.app.domain

import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.data.local.entity.PaymentEntity
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.domain.model.BillingPeriod
import com.milkmate.app.domain.model.ChartBar
import com.milkmate.app.domain.model.DashboardData
import com.milkmate.app.domain.model.PeriodSummary
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.toLocalDate
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Pure functions that turn lists of entities into the aggregates the UI needs.
 * Because the data set of a personal milk account is small, computing in memory
 * from the already-observed flows keeps the code simple and always consistent.
 */
object BillingComputer {

    fun summarize(
        vendorId: Long?,
        period: BillingPeriod,
        entries: List<MilkEntryEntity>,
        payments: List<PaymentEntity>
    ): PeriodSummary {
        val periodEntries = entries.filter {
            (vendorId == null || it.vendorId == vendorId) && period.contains(it.date)
        }
        val totalAmount = periodEntries.sumOf { it.totalAmount }
        val totalBags = periodEntries.sumOf { it.bags }
        val paid = payments.filter {
            (vendorId == null || it.vendorId == vendorId) &&
                it.billingStart == period.start && it.billingEnd == period.end
        }.sumOf { it.amount }
        return PeriodSummary(
            period = period,
            totalAmount = totalAmount,
            totalBags = totalBags,
            paid = paid,
            entryCount = periodEntries.size
        )
    }

    fun dashboard(
        entries: List<MilkEntryEntity>,
        payments: List<PaymentEntity>,
        vendors: List<VendorEntity>,
        fallbackCycleDays: Int,
        fallbackBillingStart: Long
    ): DashboardData {
        val today = DateUtils.todayStart()
        val monthStart = DateUtils.startOfMonth()
        val monthEnd = DateUtils.endOfMonth()

        val todayEntries = entries.filter { it.date == today }
        val totalBags = entries.sumOf { it.bags }
        val totalAmountAll = entries.sumOf { it.totalAmount }
        val monthlyExpense = entries.filter { it.date in monthStart until monthEnd }.sumOf { it.totalAmount }
        val totalPaid = payments.sumOf { it.amount }

        val vendor = vendors.firstOrNull { it.isDefault } ?: vendors.firstOrNull()

        val cycleDays = vendor?.paymentCycleDays ?: fallbackCycleDays
        val anchor = vendor?.billingStartDate?.takeIf { it > 0 }
            ?: fallbackBillingStart.takeIf { it > 0 }
            ?: today

        val period = BillingCalculator.currentPeriod(anchor, cycleDays)
        val summary = summarize(vendor?.id, period, entries, payments)

        val totalPending = if (vendor != null) {
            summary.pending
        } else {
            (totalAmountAll - totalPaid).coerceAtLeast(0.0)
        }

        return DashboardData(
            todayBags = todayEntries.sumOf { it.bags },
            todayExpense = todayEntries.sumOf { it.totalAmount },
            totalBags = totalBags,
            monthlyExpense = monthlyExpense,
            totalPaid = totalPaid,
            totalPending = totalPending,
            nextDueDate = period.end,
            currentPeriod = period,
            currentPeriodSummary = summary,
            vendorName = vendor?.name ?: "All Vendors",
            recentEntries = entries.take(5),
            weekly = weeklyChart(entries),
            monthly = monthlyChart(entries)
        )
    }

    fun weeklyChart(entries: List<MilkEntryEntity>): List<ChartBar> {
        val days = DateUtils.lastNDays(7)
        return days.map { day ->
            val label = day.toLocalDateSafe().dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(1)
            ChartBar(label, entries.filter { it.date == day }.sumOf { it.totalAmount })
        }
    }

    fun monthlyChart(entries: List<MilkEntryEntity>, months: Int = 6): List<ChartBar> {
        val today = LocalDate.now()
        return (months - 1 downTo 0).map { offset ->
            val ym = YearMonth.from(today.minusMonths(offset.toLong()))
            val start = DateUtils.monthStartOf(ym)
            val end = DateUtils.monthEndOf(ym)
            val label = ym.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            ChartBar(label, entries.filter { it.date in start until end }.sumOf { it.totalAmount })
        }
    }
}

private fun Long.toLocalDateSafe(): LocalDate = this.toLocalDate()
