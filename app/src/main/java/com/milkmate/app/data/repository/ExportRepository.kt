package com.milkmate.app.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.milkmate.app.data.backup.BackupData
import com.milkmate.app.data.backup.JsonBackup
import com.milkmate.app.data.local.MilkMateDatabase
import com.milkmate.app.domain.BillingCalculator
import com.milkmate.app.domain.BillingComputer
import com.milkmate.app.util.CsvBuilder
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.PdfBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class RestoreResult(
    val vendors: Int,
    val entries: Int,
    val payments: Int,
    val reminders: Int,
    val recipients: Int,
    val shares: Int
)

/** Result counts for a completed backup. */
data class BackupResult(
    val vendors: Int,
    val entries: Int,
    val payments: Int,
    val reminders: Int,
    val recipients: Int,
    val shares: Int
)

/**
 * Handles Storage Access Framework read/write for JSON backup, CSV export and
 * PDF reports. Everything happens on device; nothing is uploaded anywhere.
 */
@Singleton
class ExportRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MilkMateDatabase,
    private val milkRepository: MilkRepository,
    private val vendorRepository: VendorRepository,
    private val paymentRepository: PaymentRepository,
    private val reminderRepository: ReminderRepository,
    private val shareRepository: ShareRepository
) {

    private suspend fun vendorNames(): Map<Long, String> =
        vendorRepository.getAllOnce().associate { it.id to it.name }

    // ---- CSV ----------------------------------------------------------------------

    suspend fun exportEntriesCsv(uri: Uri): Int = withContext(Dispatchers.IO) {
        val entries = milkRepository.getAllOnce()
        val csv = CsvBuilder.entriesCsv(entries, vendorNames())
        writeText(uri, csv)
        entries.size
    }

    suspend fun exportPaymentsCsv(uri: Uri): Int = withContext(Dispatchers.IO) {
        val payments = paymentRepository.getAllOnce()
        val csv = CsvBuilder.paymentsCsv(payments, vendorNames())
        writeText(uri, csv)
        payments.size
    }

    // ---- PDF ----------------------------------------------------------------------

    suspend fun exportPdf(uri: Uri): Int = withContext(Dispatchers.IO) {
        val entries = milkRepository.getAllOnce()
        val payments = paymentRepository.getAllOnce()
        val names = vendorNames()
        val vendor = vendorRepository.getDefault() ?: vendorRepository.getAllOnce().firstOrNull()
        val period = vendor?.let {
            BillingCalculator.currentPeriod(it.billingStartDate, it.paymentCycleDays)
        }
        val summary = period?.let {
            BillingComputer.summarize(vendor?.id, it, entries, payments)
        }
        val summaryLines = listOf(
            "Generated" to DateUtils.formatDisplay(System.currentTimeMillis()),
            "Vendor" to (vendor?.name ?: "All Vendors"),
            "Billing Period" to (period?.let { DateUtils.formatPeriod(it.start, it.end) } ?: "—"),
            "Total Bags" to (summary?.let { com.milkmate.app.util.Formatters.bags(it.totalBags) } ?: "0"),
            "Total Amount" to (summary?.let { com.milkmate.app.util.Formatters.money(it.totalAmount) } ?: "₹0"),
            "Paid Amount" to (summary?.let { com.milkmate.app.util.Formatters.money(it.paid) } ?: "₹0"),
            "Pending Amount" to (summary?.let { com.milkmate.app.util.Formatters.money(it.pending) } ?: "₹0")
        )
        val bytes = PdfBuilder.buildReport(
            title = "MilkMate Report",
            subtitle = "Milk expense & payment summary",
            summaryLines = summaryLines,
            entries = entries,
            vendorNames = names
        )
        writeBytes(uri, bytes)
        entries.size
    }

    // ---- JSON backup --------------------------------------------------------------

    suspend fun exportBackup(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        val vendors = vendorRepository.getAllOnce()
        val entries = milkRepository.getAllOnce()
        val payments = paymentRepository.getAllOnce()
        val reminders = reminderRepository.getAllOnce()
        val recipients = shareRepository.getRecipientsOnce()
        val shares = shareRepository.getSharesOnce()
        val noMilkDays = milkRepository.getAllNoMilkDays()

        val data = BackupData(
            version = JsonBackup.VERSION,
            exportedAt = System.currentTimeMillis(),
            vendors = vendors,
            entries = entries,
            payments = payments,
            reminders = reminders,
            recipients = recipients,
            shares = shares,
            rateHistory = emptyList(),
            noMilkDays = noMilkDays
        )
        writeText(uri, JsonBackup.toJson(data))
        BackupResult(vendors.size, entries.size, payments.size, reminders.size, recipients.size, shares.size)
    }

    suspend fun importBackup(uri: Uri): RestoreResult = withContext(Dispatchers.IO) {
        val json = readText(uri)
        val data = JsonBackup.parse(json)
        database.withTransaction {
            vendorRepository.clear()
            milkRepository.clearEntries()
            paymentRepository.clear()
            reminderRepository.clear()
            shareRepository.clearRecipients()
            shareRepository.clearShares()
            milkRepository.clearNoMilkDays()

            vendorRepository.restore(data.vendors)
            data.entries.forEach { milkRepository.restoreEntries(listOf(it)) }
            paymentRepository.restore(data.payments)
            reminderRepository.restore(data.reminders)
            shareRepository.restoreRecipients(data.recipients)
            shareRepository.restoreShares(data.shares)
            milkRepository.restoreNoMilkDays(data.noMilkDays)
        }
        RestoreResult(
            vendors = data.vendors.size,
            entries = data.entries.size,
            payments = data.payments.size,
            reminders = data.reminders.size,
            recipients = data.recipients.size,
            shares = data.shares.size
        )
    }

    // ---- Low level ----------------------------------------------------------------

    private fun writeText(uri: Uri, text: String) {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(text.toByteArray(Charsets.UTF_8))
            stream.flush()
        } ?: error("Unable to open output stream")
    }

    private fun writeBytes(uri: Uri, bytes: ByteArray) {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(bytes)
            stream.flush()
        } ?: error("Unable to open output stream")
    }

    private fun readText(uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Unable to open input stream")
    }

    fun suggestedBackupName(): String = "milkmate-backup-${LocalDate.now()}.json"

    fun suggestedCsvName(): String = "milkmate-entries-${LocalDate.now()}.csv"

    fun suggestedPaymentCsvName(): String = "milkmate-payments-${LocalDate.now()}.csv"

    fun suggestedPdfName(): String = "milkmate-report-${LocalDate.now()}.pdf"
}
