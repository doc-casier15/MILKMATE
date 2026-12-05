package com.milkmate.app.domain.model

/** Milk types offered across the app. */
enum class MilkType(val label: String) {
    COW("Cow"),
    BUFFALO("Buffalo"),
    OTHER("Other");

    companion object {
        fun from(label: String): MilkType =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: COW
    }
}

enum class DeliveryTime(val label: String) {
    MORNING("Morning"),
    EVENING("Evening");

    companion object {
        fun from(label: String): DeliveryTime =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: MORNING
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK("Bank Transfer"),
    CHEQUE("Cheque"),
    OTHER("Other");

    companion object {
        fun from(label: String): PaymentMethod =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: CASH
    }
}

enum class PaymentStatus { PAID, PARTIAL, UNPAID }

/** A billing window: inclusive [start], exclusive [end] (start-of-day millis). */
data class BillingPeriod(val start: Long, val end: Long) {
    val endInclusive: Long get() = end - 1
    fun contains(millis: Long): Boolean = millis in start until end
}

/** Aggregated figures for one billing period (or the whole account). */
data class PeriodSummary(
    val period: BillingPeriod,
    val totalAmount: Double,
    val totalBags: Double,
    val paid: Double,
    val entryCount: Int
) {
    val pending: Double get() = (totalAmount - paid).coerceAtLeast(0.0)
    val status: PaymentStatus
        get() = when {
            pending <= 0.0 -> PaymentStatus.PAID
            paid > 0.0 -> PaymentStatus.PARTIAL
            else -> PaymentStatus.UNPAID
        }
}

/** One bar in a chart. */
data class ChartBar(val label: String, val value: Double)

/** Everything the dashboard needs, computed in one pass. */
data class DashboardData(
    val todayBags: Double = 0.0,
    val todayExpense: Double = 0.0,
    val totalBags: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalPending: Double = 0.0,
    val nextDueDate: Long? = null,
    val currentPeriod: BillingPeriod? = null,
    val currentPeriodSummary: PeriodSummary? = null,
    val vendorName: String = "",
    val recentEntries: List<com.milkmate.app.data.local.entity.MilkEntryEntity> = emptyList(),
    val weekly: List<ChartBar> = emptyList(),
    val monthly: List<ChartBar> = emptyList()
)
