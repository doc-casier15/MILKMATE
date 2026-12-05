package com.milkmate.app.util

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.milkmate.app.data.local.entity.MilkEntryEntity
import java.io.ByteArrayOutputStream

/**
 * Renders a clean, printable PDF report using the platform [PdfDocument] API -
 * no third-party library and fully offline.
 */
object PdfBuilder {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val ROW_HEIGHT = 22f

    fun buildReport(
        title: String,
        subtitle: String,
        summaryLines: List<Pair<String, String>>,
        entries: List<MilkEntryEntity>,
        vendorNames: Map<Long, String>
    ): ByteArray {
        val document = PdfDocument()

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F172A"); textSize = 22f; isFakeBoldText = true; isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#64748B"); textSize = 12f; isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#334155"); textSize = 12f; isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#0F172A"); textSize = 12f; isFakeBoldText = true; isAntiAlias = true
        }
        val headPaint = Paint().apply {
            color = Color.parseColor("#0F172A"); textSize = 11f; isFakeBoldText = true; isAntiAlias = true
        }
        val cellPaint = Paint().apply {
            color = Color.parseColor("#334155"); textSize = 10f; isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1"); strokeWidth = 0.8f
        }

        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        var canvas = page.canvas
        var y = MARGIN + 10f
        var pageNumber = 1

        fun drawHeader() {
            canvas.drawText(title, MARGIN, y, titlePaint); y += 20f
            canvas.drawText(subtitle, MARGIN, y, subtitlePaint); y += 22f
            summaryLines.forEach { (label, value) ->
                canvas.drawText(label, MARGIN, y, labelPaint)
                val valueWidth = valuePaint.measureText(value)
                canvas.drawText(value, PAGE_WIDTH - MARGIN - valueWidth, y, valuePaint)
                y += 16f
            }
            y += 10f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint); y += 16f

            // Table header
            canvas.drawText("Date", MARGIN, y, headPaint)
            canvas.drawText("Vendor", MARGIN + 90f, y, headPaint)
            canvas.drawText("Type", MARGIN + 220f, y, headPaint)
            canvas.drawText("Bags", MARGIN + 300f, y, headPaint)
            canvas.drawText("Amount", PAGE_WIDTH - MARGIN - 60f, y, headPaint)
            y += 6f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint); y += 14f
        }

        drawHeader()

        entries.sortedByDescending { it.date }.forEach { entry ->
            if (y > PAGE_HEIGHT - MARGIN - ROW_HEIGHT) {
                document.finishPage(page)
                pageNumber += 1
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN + 10f
                drawHeader()
            }
            canvas.drawText(DateUtils.formatShort(entry.date), MARGIN, y, cellPaint)
            canvas.drawText((vendorNames[entry.vendorId] ?: "—").take(20), MARGIN + 90f, y, cellPaint)
            canvas.drawText(entry.milkType.take(10), MARGIN + 220f, y, cellPaint)
            canvas.drawText(Formatters.bags(entry.bags), MARGIN + 300f, y, cellPaint)
            canvas.drawText(Formatters.money(entry.totalAmount), PAGE_WIDTH - MARGIN - 60f, y, cellPaint)
            y += ROW_HEIGHT
        }

        if (entries.isEmpty()) {
            canvas.drawText("No entries for this period.", MARGIN, y, cellPaint)
        }

        document.finishPage(page)

        val output = ByteArrayOutputStream()
        document.writeTo(output)
        document.close()
        return output.toByteArray()
    }
}
