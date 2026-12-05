package com.milkmate.app.util

import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.data.local.entity.PaymentEntity

/**
 * Builds CSV text. The output is RFC-4180 compatible and opens directly in
 * Excel / Google Sheets (the "Excel-compatible CSV" export).
 */
object CsvBuilder {

    private const val SEP = ","

    private fun escape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    fun entriesCsv(entries: List<MilkEntryEntity>, vendorNames: Map<Long, String>): String {
        val sb = StringBuilder()
        sb.appendLine(
            listOf("Date", "Vendor", "Milk Type", "Delivery", "Bags", "Price Per Bag", "Total Amount", "Notes")
                .joinToString(SEP)
        )
        entries.sortedBy { it.date }.forEach { e ->
            sb.appendLine(
                listOf(
                    escape(DateUtils.formatDisplay(e.date)),
                    escape(vendorNames[e.vendorId] ?: "—"),
                    escape(e.milkType),
                    escape(e.deliveryTime),
                    escape(Formatters.bags(e.bags)),
                    escape(Formatters.moneyNoSymbol(e.pricePerBag)),
                    escape(Formatters.moneyNoSymbol(e.totalAmount)),
                    escape(e.notes)
                ).joinToString(SEP)
            )
        }
        val total = entries.sumOf { it.totalAmount }
        val bags = entries.sumOf { it.bags }
        sb.appendLine()
        sb.appendLine(listOf("TOTAL", "", "", "", Formatters.bags(bags), "", Formatters.moneyNoSymbol(total), "").joinToString(SEP))
        return sb.toString()
    }

    fun paymentsCsv(payments: List<PaymentEntity>, vendorNames: Map<Long, String>): String {
        val sb = StringBuilder()
        sb.appendLine(
            listOf("Payment Date", "Vendor", "Amount", "Method", "Billing Period", "Reference", "Notes")
                .joinToString(SEP)
        )
        payments.sortedBy { it.paymentDate }.forEach { p ->
            sb.appendLine(
                listOf(
                    escape(DateUtils.formatDisplay(p.paymentDate)),
                    escape(vendorNames[p.vendorId] ?: "—"),
                    escape(Formatters.moneyNoSymbol(p.amount)),
                    escape(p.method),
                    escape(DateUtils.formatPeriod(p.billingStart, p.billingEnd)),
                    escape(p.reference),
                    escape(p.notes)
                ).joinToString(SEP)
            )
        }
        sb.appendLine()
        sb.appendLine(listOf("TOTAL PAID", "", Formatters.moneyNoSymbol(payments.sumOf { it.amount }), "", "", "", "").joinToString(SEP))
        return sb.toString()
    }
}
