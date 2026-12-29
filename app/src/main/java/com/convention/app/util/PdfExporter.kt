package com.convention.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.convention.app.data.AppCurrency
import com.convention.app.data.OwnerType
import com.convention.app.data.PartyWithTotal
import com.convention.app.data.WorkerWithTotal
import com.convention.app.ui.ReceiptData
import java.io.File
import java.io.FileOutputStream

/**
 * Native A4 PDF generation with [PdfDocument] (no third-party libraries).
 * PDFs are written to `cacheDir/pdfs/` and shared through FileProvider
 * (see AndroidManifest + res/xml/file_paths.xml), or saved by the caller
 * through a CreateDocument contract.
 */
object PdfExporter {

    private const val PAGE_WIDTH = 595   // A4 at 72dpi
    private const val PAGE_HEIGHT = 842

    // ------------------------------------------------------------- public API

    fun receiptPdf(context: Context, data: ReceiptData, currency: AppCurrency): File {
        val fileName = "receipt-${sanitize(data.accountName)}-${System.currentTimeMillis()}.pdf"
        return writePdf(context, fileName) { pages ->
            pages.newPage()
            pages.centeredText("CONVENTION", y = pages.y, size = 24f, bold = true, color = INK, letterSpacing = 4f)
            pages.advance(20f)
            pages.centeredText(
                if (data.ownerType == OwnerType.PARTY) "PARTY RECEIPT" else "WORKER RECEIPT",
                y = pages.y, size = 10f, bold = false, color = FAINT, letterSpacing = 2f
            )
            pages.advance(30f)
            pages.centeredText(data.accountName, y = pages.y, size = 20f, bold = true, color = INK)
            pages.advance(20f)
            pages.centeredText(
                DateFormatting.formatRange(data.dateFrom, data.dateTo),
                y = pages.y, size = 11f, bold = false, color = FAINT
            )
            if (data.ownerType == OwnerType.PARTY && data.memberCount > 0) {
                pages.advance(16f)
                pages.centeredText(
                    if (data.memberCount == 1) "1 member" else "${data.memberCount} members",
                    y = pages.y, size = 11f, bold = false, color = FAINT
                )
            }
            pages.advance(16f)
            pages.dashedDivider(pages.y)
            pages.advance(24f)

            // Chronological: oldest day first.
            val groups = data.items.groupBy { it.dateEpochDay }.entries.sortedBy { it.key }
            if (groups.isEmpty()) {
                pages.centeredText("No costs recorded yet.", y = pages.y, size = 12f, bold = false, color = FAINT)
                pages.advance(20f)
            } else {
                groups.forEach { (day, dayItems) ->
                    pages.ensureSpace(64f)
                    pages.text(
                        DateFormatting.formatGroupDate(day).uppercase(),
                        x = pages.margin, y = pages.y, size = 11f, bold = true, color = INK
                    )
                    pages.textRight(
                        CurrencyFormatter.format(dayItems.sumOf { it.amount }, currency),
                        y = pages.y, size = 11f, bold = true, color = INK
                    )
                    pages.advance(8f)
                    pages.divider(pages.y, LINE)
                    pages.advance(20f)

                    dayItems.forEach { item ->
                        pages.ensureSpace(36f)
                        val detail = if (item.multiplierApplied) {
                            "Unit ${CurrencyFormatter.format(item.unitCost, currency)} × ${item.appliedMultiplier}"
                        } else {
                            "Unit ${CurrencyFormatter.format(item.unitCost, currency)}"
                        }
                        val maxDescriptionWidth = PAGE_WIDTH - pages.margin * 2 - 170f
                        pages.text(
                            pages.ellipsize(item.description, maxDescriptionWidth, 12f, bold = false),
                            x = pages.margin, y = pages.y, size = 12f, bold = false, color = INK
                        )
                        pages.textRight(
                            CurrencyFormatter.format(item.amount, currency),
                            y = pages.y, size = 12f, bold = true, color = INK
                        )
                        pages.advance(13f)
                        pages.text(
                            detail,
                            x = pages.margin, y = pages.y, size = 9f, bold = false, color = FAINT
                        )
                        pages.advance(19f)
                    }
                    pages.advance(8f)
                }
            }

            pages.ensureSpace(110f)
            pages.dashedDivider(pages.y)
            pages.advance(24f)

            if (data.ownerType == OwnerType.WORKER && data.baseMonthlySalary > 0) {
                totalRow(pages, "Base salary", CurrencyFormatter.format(data.baseMonthlySalary, currency), bold = false)
                pages.advance(20f)
                totalRow(pages, "Total consumed", CurrencyFormatter.format(data.total, currency), bold = false)
                pages.advance(20f)
                totalRow(
                    pages, "Remaining net pay",
                    CurrencyFormatter.format(data.baseMonthlySalary - data.total, currency), bold = true
                )
                pages.advance(26f)
                pages.divider(pages.y, LINE)
                pages.advance(28f)
            }

            pages.text("GRAND TOTAL", x = pages.margin, y = pages.y, size = 13f, bold = true, color = INK)
            pages.textRight(
                CurrencyFormatter.format(data.total, currency),
                y = pages.y, size = 20f, bold = true, color = INK
            )
            pages.advance(28f)
            pages.dashedDivider(pages.y)
            pages.advance(22f)
            pages.centeredText(data.footerText, y = pages.y, size = 10f, bold = false, color = FAINT)
            pages.advance(16f)
            pages.centeredText("Thank you", y = pages.y, size = 10f, bold = false, color = FAINT)
        }
    }

    fun conventionMasterPdf(context: Context, parties: List<PartyWithTotal>, currency: AppCurrency): File {
        val totalCost = parties.sumOf { it.totalCost }
        val totalMembers = parties.sumOf { it.party.memberCount }
        val fileName = "convention-master-${System.currentTimeMillis()}.pdf"
        return writePdf(context, fileName) { pages ->
            masterHeader(pages, "MASTER SUMMARY", "CONVENTION · ALL ACTIVE PARTIES")

            summaryRow(pages, "Active parties", parties.size.toString())
            pages.advance(20f)
            summaryRow(pages, "Total members", totalMembers.toString())
            pages.advance(28f)
            pages.text("COMBINED TOTAL", x = pages.margin, y = pages.y, size = 13f, bold = true, color = INK)
            pages.textRight(CurrencyFormatter.format(totalCost, currency), y = pages.y, size = 20f, bold = true, color = INK)
            pages.advance(30f)

            // Table: # | Party | Members | Total cost
            val membersRightX = 440f
            val totalRightX = PAGE_WIDTH - pages.margin
            tableHeaderRow(pages, listOf("#", "PARTY", "MEMBERS", "TOTAL COST"))
            pages.advance(8f)
            pages.divider(pages.y, INK, thickness = 1.4f)
            pages.advance(22f)

            val nameMaxWidth = membersRightX - pages.margin - 130f
            parties.forEachIndexed { index, item ->
                pages.ensureSpace(30f)
                pages.text("${index + 1}", x = pages.margin, y = pages.y, size = 12f, bold = false, color = INK)
                pages.text(
                    pages.ellipsize(item.party.name, nameMaxWidth, 12f, bold = false),
                    x = pages.margin + 34f, y = pages.y, size = 12f, bold = false, color = INK
                )
                pages.textAtRight(item.party.memberCount.toString(), rightX = membersRightX, y = pages.y, size = 12f, bold = false, color = INK)
                pages.textAtRight(
                    CurrencyFormatter.format(item.totalCost, currency),
                    rightX = totalRightX, y = pages.y, size = 12f, bold = true, color = INK
                )
                pages.advance(20f)
                pages.divider(pages.y, LINE)
                pages.advance(10f)
            }

            pages.ensureSpace(60f)
            pages.advance(8f)
            pages.text("COMBINED TOTAL", x = pages.margin, y = pages.y, size = 12f, bold = true, color = INK)
            pages.textAtRight(
                CurrencyFormatter.format(totalCost, currency),
                rightX = totalRightX, y = pages.y, size = 14f, bold = true, color = INK
            )
            pages.advance(30f)
            pages.centeredText(
                "Generated ${DateFormatting.formatDateTime(System.currentTimeMillis())}",
                y = pages.y, size = 10f, bold = false, color = FAINT
            )
        }
    }

    fun workersMasterPdf(context: Context, workers: List<WorkerWithTotal>, currency: AppCurrency): File {
        val totalDeductions = workers.sumOf { it.totalCost }
        val withSalary = workers.count { it.worker.baseMonthlySalary > 0 }
        val totalNetPay = workers.filter { it.worker.baseMonthlySalary > 0 }
            .sumOf { it.worker.baseMonthlySalary - it.totalCost }
        val fileName = "workers-master-${System.currentTimeMillis()}.pdf"
        return writePdf(context, fileName) { pages ->
            masterHeader(pages, "MASTER SUMMARY", "WORKERS · ALL WORKERS")

            summaryRow(pages, "Workers", workers.size.toString())
            pages.advance(20f)
            summaryRow(pages, "With base salary", withSalary.toString())
            pages.advance(28f)
            pages.text("TOTAL DEDUCTIONS", x = pages.margin, y = pages.y, size = 13f, bold = true, color = INK)
            pages.textRight(
                CurrencyFormatter.format(totalDeductions, currency),
                y = pages.y, size = 20f, bold = true, color = INK
            )
            pages.advance(30f)

            // Table: # | Worker | Base salary | Consumed | Net pay
            val baseRightX = 345f
            val consumedRightX = 455f
            val netRightX = PAGE_WIDTH - pages.margin
            pages.text("#", x = pages.margin, y = pages.y, size = 10f, bold = true, color = FAINT)
            pages.text("WORKER", x = pages.margin + 34f, y = pages.y, size = 10f, bold = true, color = FAINT)
            pages.textAtRight("BASE SALARY", rightX = baseRightX, y = pages.y, size = 10f, bold = true, color = FAINT)
            pages.textAtRight("CONSUMED", rightX = consumedRightX, y = pages.y, size = 10f, bold = true, color = FAINT)
            pages.textAtRight("NET PAY", rightX = netRightX, y = pages.y, size = 10f, bold = true, color = FAINT)
            pages.advance(8f)
            pages.divider(pages.y, INK, thickness = 1.4f)
            pages.advance(22f)

            val nameMaxWidth = baseRightX - pages.margin - 90f
            workers.forEachIndexed { index, item ->
                val worker = item.worker
                val hasBase = worker.baseMonthlySalary > 0
                val netPay = worker.baseMonthlySalary - item.totalCost
                pages.ensureSpace(30f)
                pages.text("${index + 1}", x = pages.margin, y = pages.y, size = 12f, bold = false, color = INK)
                pages.text(
                    pages.ellipsize(worker.name, nameMaxWidth, 12f, bold = false),
                    x = pages.margin + 34f, y = pages.y, size = 12f, bold = false, color = INK
                )
                pages.textAtRight(
                    if (hasBase) CurrencyFormatter.format(worker.baseMonthlySalary, currency) else "—",
                    rightX = baseRightX, y = pages.y, size = 12f, bold = false, color = INK
                )
                pages.textAtRight(
                    CurrencyFormatter.format(item.totalCost, currency),
                    rightX = consumedRightX, y = pages.y, size = 12f, bold = false, color = INK
                )
                pages.textAtRight(
                    if (hasBase) CurrencyFormatter.format(netPay, currency) else "—",
                    rightX = netRightX, y = pages.y, size = 12f, bold = true, color = INK
                )
                pages.advance(20f)
                pages.divider(pages.y, LINE)
                pages.advance(10f)
            }

            pages.ensureSpace(60f)
            pages.advance(8f)
            pages.text("TOTALS", x = pages.margin, y = pages.y, size = 12f, bold = true, color = INK)
            pages.textAtRight(
                CurrencyFormatter.format(totalDeductions, currency),
                rightX = consumedRightX, y = pages.y, size = 13f, bold = true, color = INK
            )
            pages.textAtRight(
                CurrencyFormatter.format(totalNetPay, currency),
                rightX = netRightX, y = pages.y, size = 13f, bold = true, color = INK
            )
            pages.advance(30f)
            pages.centeredText(
                "Generated ${DateFormatting.formatDateTime(System.currentTimeMillis())}",
                y = pages.y, size = 10f, bold = false, color = FAINT
            )
        }
    }

    /** Shares a generated PDF via FileProvider with the system share sheet. */
    fun sharePdf(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    // ------------------------------------------------------------------ helpers

    private fun writePdf(context: Context, fileName: String, block: (PdfPages) -> Unit): File {
        val dir = File(context.cacheDir, "pdfs")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, fileName)
        val pages = PdfPages(PAGE_WIDTH, PAGE_HEIGHT)
        try {
            block(pages)
            pages.finish(file)
        } catch (error: Throwable) {
            runCatching { pages.abandon() }
            throw error
        }
        return file
    }

    private fun sanitize(raw: String): String =
        raw.trim().replace(Regex("[^A-Za-z0-9_-]+"), "_").ifBlank { "account" }

    private fun masterHeader(pages: PdfPages, title: String, subtitle: String) {
        pages.newPage()
        pages.centeredText("CONVENTION", y = pages.y, size = 24f, bold = true, color = INK, letterSpacing = 4f)
        pages.advance(20f)
        pages.centeredText(title, y = pages.y, size = 13f, bold = true, color = INK, letterSpacing = 2f)
        pages.advance(18f)
        pages.centeredText(subtitle, y = pages.y, size = 10f, bold = false, color = FAINT, letterSpacing = 1.5f)
        pages.advance(18f)
        pages.dashedDivider(pages.y)
        pages.advance(28f)
    }

    private fun summaryRow(pages: PdfPages, label: String, value: String) {
        pages.text(label, x = pages.margin, y = pages.y, size = 12f, bold = false, color = FAINT)
        pages.textRight(value, y = pages.y, size = 12f, bold = true, color = INK)
    }

    private fun totalRow(pages: PdfPages, label: String, value: String, bold: Boolean) {
        pages.text(
            label, x = pages.margin, y = pages.y, size = 12f, bold = bold,
            color = if (bold) INK else FAINT
        )
        pages.textRight(value, y = pages.y, size = 12f, bold = bold, color = INK)
    }

    private fun tableHeaderRow(pages: PdfPages, labels: List<String>) {
        pages.text(labels[0], x = pages.margin, y = pages.y, size = 10f, bold = true, color = FAINT)
        pages.text(labels[1], x = pages.margin + 34f, y = pages.y, size = 10f, bold = true, color = FAINT)
        pages.textAtRight(labels[2], rightX = 440f, y = pages.y, size = 10f, bold = true, color = FAINT)
        pages.textAtRight(
            labels[3], rightX = PAGE_WIDTH - pages.margin,
            y = pages.y, size = 10f, bold = true, color = FAINT
        )
    }

    private val INK = Color.rgb(20, 24, 31)
    private val FAINT = Color.rgb(107, 114, 128)
    private val LINE = Color.rgb(216, 210, 196)
}

/** Minimal paginated A4 canvas with a running cursor and page footers. */
private class PdfPages(
    private val pageWidth: Int,
    private val pageHeight: Int
) {
    val margin = 42f

    private val document = PdfDocument()
    private var page: PdfDocument.Page? = null
    private var canvas: Canvas? = null
    private var pageNumber = 0

    var y: Float = 56f
        private set

    fun newPage() {
        page?.let { finished ->
            drawFooter()
            document.finishPage(finished)
        }
        pageNumber++
        val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        page = document.startPage(info)
        canvas = page?.canvas
        y = 56f
    }

    fun finish(file: File) {
        page?.let { finished ->
            drawFooter()
            document.finishPage(finished)
            page = null
            canvas = null
        }
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
    }

    fun abandon() {
        runCatching { document.close() }
    }

    fun advance(amount: Float) {
        y += amount
    }

    fun ensureSpace(needed: Float) {
        if (y + needed > pageHeight - 56f) newPage()
    }

    fun text(value: String, x: Float, y: Float, size: Float, bold: Boolean, color: Int) {
        val paint = paint(size, bold, color, Paint.Align.LEFT)
        canvas?.drawText(value, x, y, paint)
    }

    fun textRight(value: String, y: Float, size: Float, bold: Boolean, color: Int) {
        textAtRight(value, rightX = pageWidth - margin, y = y, size = size, bold = bold, color = color)
    }

    fun textAtRight(value: String, rightX: Float, y: Float, size: Float, bold: Boolean, color: Int) {
        val paint = paint(size, bold, color, Paint.Align.RIGHT)
        canvas?.drawText(value, rightX, y, paint)
    }

    fun centeredText(value: String, y: Float, size: Float, bold: Boolean, color: Int, letterSpacing: Float = 0f) {
        val paint = paint(size, bold, color, Paint.Align.CENTER)
        if (letterSpacing != 0f) paint.letterSpacing = letterSpacing
        canvas?.drawText(value, pageWidth / 2f, y, paint)
    }

    fun divider(atY: Float, color: Int, thickness: Float = 1f) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = thickness
        }
        canvas?.drawLine(margin, atY, pageWidth - margin, atY, paint)
    }

    fun dashedDivider(atY: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LINE
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        var x = margin
        val endX = pageWidth - margin
        while (x < endX) {
            val segmentEnd = minOf(x + 10f, endX)
            canvas?.drawLine(x, atY, segmentEnd, atY, paint)
            x = segmentEnd + 6f
        }
    }

    fun ellipsize(value: String, maxWidth: Float, size: Float, bold: Boolean): String {
        val paint = paint(size, bold, INK, Paint.Align.LEFT)
        if (paint.measureText(value) <= maxWidth) return value
        var result = value
        while (result.isNotEmpty() && paint.measureText("$result…") > maxWidth) {
            result = result.dropLast(1)
        }
        return "$result…"
    }

    private fun drawFooter() {
        val paint = paint(9f, bold = false, color = FAINT, align = Paint.Align.CENTER)
        canvas?.drawText("Convention · Page $pageNumber", pageWidth / 2f, pageHeight - 26f, paint)
    }

    private fun paint(size: Float, bold: Boolean, color: Int, align: Paint.Align): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            this.color = color
            textAlign = align
        }

    // Match the outer object's palette without a forward reference cycle.
    private val INK = Color.rgb(20, 24, 31)
    private val FAINT = Color.rgb(107, 114, 128)
    private val LINE = Color.rgb(216, 210, 196)
}
