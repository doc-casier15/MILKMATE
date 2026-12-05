package com.milkmate.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.milkmate.app.domain.model.PeriodSummary
import com.milkmate.app.domain.model.BillingPeriod

/**
 * Manual WhatsApp sharing using only public Android intents.
 *
 * MilkMate deliberately does NOT use the WhatsApp Business API, does NOT require
 * registration, and never sends messages in the background. We simply open
 * WhatsApp with a pre-filled message and let the user pick the recipient and
 * press send. A message is never reported as delivered because MilkMate cannot
 * observe that.
 */
object WhatsAppShare {

    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    enum class ShareResult { WHATSAPP_OPENED, CHOOSER_OPENED, NO_APP }

    fun sanitizeNumber(raw: String): String = raw.filter { it.isDigit() }

    fun buildSummaryMessage(
        vendorName: String,
        period: BillingPeriod,
        summary: PeriodSummary,
        dueDateMillis: Long
    ): String {
        val periodLabel = DateUtils.formatPeriod(period.start, period.end)
        val due = DateUtils.formatDisplay(dueDateMillis)
        return buildString {
            appendLine("🥛 MilkMate Payment Summary")
            appendLine()
            appendLine("Vendor: ${vendorName.ifBlank { "Milk Vendor" }}")
            appendLine("Period: $periodLabel")
            appendLine()
            appendLine("Total Milk Bags: ${Formatters.bags(summary.totalBags)}")
            appendLine("Total Amount: ${Formatters.money(summary.totalAmount)}")
            appendLine("Paid Amount: ${Formatters.money(summary.paid)}")
            appendLine("Pending Amount: ${Formatters.money(summary.pending)}")
            appendLine()
            appendLine("Payment Due Date: $due")
            appendLine()
            appendLine("Please complete the payment.")
            appendLine()
            append("— MilkMate")
        }
    }

    fun buildSimpleReminderMessage(
        vendorName: String,
        summary: PeriodSummary,
        dueDateMillis: Long
    ): String = buildSummaryMessage(vendorName, summary.period, summary, dueDateMillis)

    /**
     * Opens WhatsApp with [message] pre-filled. When [number] is blank the user
     * chooses the recipient inside WhatsApp / the Android Sharesheet.
     */
    fun launch(context: Context, number: String, message: String): ShareResult {
        val digits = sanitizeNumber(number)
        if (digits.isNotEmpty()) {
            val uri = Uri.parse("https://wa.me/$digits?text=${Uri.encode(message)}")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                setPackage(WHATSAPP_PACKAGE)
            }
            try {
                context.startActivity(intent)
                return ShareResult.WHATSAPP_OPENED
            } catch (e: ActivityNotFoundException) {
                val business = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    setPackage(WHATSAPP_BUSINESS_PACKAGE)
                }
                try {
                    context.startActivity(business)
                    return ShareResult.WHATSAPP_OPENED
                } catch (ignored: ActivityNotFoundException) {
                    // Fall through to the generic sharesheet below.
                }
            }
        }
        return launchChooser(context, message)
    }

    /** Android Sharesheet - the user may pick WhatsApp, SMS, email, anything. */
    fun launchChooser(context: Context, message: String): ShareResult {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, "Share payment summary").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            ShareResult.CHOOSER_OPENED
        } catch (e: ActivityNotFoundException) {
            ShareResult.NO_APP
        }
    }
}
