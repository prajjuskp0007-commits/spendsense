package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.ExpenseEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.TransactionStatus
import com.example.domain.model.UserProfile
import java.io.File
import java.io.OutputStream
import java.util.Locale

object PdfReportExporter {

    private const val PAGE_WIDTH = 595 // A4 @ 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 34f
    private const val MARGIN_TOP = 36f
    private const val MARGIN_BOTTOM = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2

    fun defaultFileName(todayEpochDay: Long = DateUtils.todayEpochDay()): String {
        return "Expense_Report_${DateUtils.formatCsvDate(todayEpochDay)}.pdf"
    }

    fun writeToUri(
        context: Context,
        uri: Uri,
        expenses: List<ExpenseEntity>,
        userProfile: UserProfile,
        displayCurrency: CurrencyCode,
        isFiltered: Boolean
    ): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            generatePdf(out, expenses, userProfile, displayCurrency, isFiltered)
        } ?: error("Unable to open output stream for PDF report")
    }

    fun createShareIntent(
        context: Context,
        expenses: List<ExpenseEntity>,
        userProfile: UserProfile,
        displayCurrency: CurrencyCode,
        isFiltered: Boolean
    ): Intent {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, defaultFileName())
        file.outputStream().use { out ->
            generatePdf(out, expenses, userProfile, displayCurrency, isFiltered)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "SpendSense Expense Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share SpendSense PDF Report")
    }

    internal data class PdfReportModel(
        val studentName: String,
        val collegeName: String,
        val generatedDateLabel: String,
        val analytics: com.example.domain.analytics.DashboardAnalytics,
        val sortedExpenses: List<ExpenseEntity>,
        val totalPages: Int
    )

    internal fun buildReportModel(
        expenses: List<ExpenseEntity>,
        userProfile: UserProfile,
        displayCurrency: CurrencyCode,
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): PdfReportModel {
        val analytics = AnalyticsCalculator.calculate(
            expenses = expenses,
            currency = displayCurrency,
            todayEpochDay = todayEpochDay,
            microThresholdOverride = userProfile.effectiveMicroThreshold(displayCurrency),
            monthlyAllowanceOverride = userProfile.effectiveMonthlyAllowance(displayCurrency)
        )
        val sortedExpenses = expenses.sortedWith(
            compareByDescending<ExpenseEntity> { it.dateEpochDay }
                .thenByDescending { it.timeMinutes }
                .thenByDescending { it.createdAtMillis }
        )

        val rowHeight = 28f
        val summaryLinesCount = analytics.categoryBreakdown.size.coerceAtLeast(1)
        val page1TableHeaderY = MARGIN_TOP + 28f + 15f + 16f + 18f + 70f + 12f + 20f + (summaryLinesCount * 19f) + 18f + 10f + 20f
        var simPages = 1
        var simY = page1TableHeaderY
        sortedExpenses.forEach { _ ->
            if (simY + rowHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                simPages += 1
                simY = MARGIN_TOP + 22f + 20f
            }
            simY += rowHeight
        }

        return PdfReportModel(
            studentName = userProfile.fullName.ifBlank { "Student User" },
            collegeName = userProfile.collegeName.ifBlank { "Not Specified" },
            generatedDateLabel = "${DateUtils.formatDisplayDate(todayEpochDay)} · ${DateUtils.formatTime(DateUtils.currentTimeMinutes())}",
            analytics = analytics,
            sortedExpenses = sortedExpenses,
            totalPages = simPages
        )
    }

    fun generatePdf(
        outputStream: OutputStream,
        expenses: List<ExpenseEntity>,
        userProfile: UserProfile,
        displayCurrency: CurrencyCode,
        isFiltered: Boolean,
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ) {
        val document = PdfDocument()
        try {
            val model = buildReportModel(
                expenses = expenses,
                userProfile = userProfile,
                displayCurrency = displayCurrency,
                todayEpochDay = todayEpochDay
            )
            val analytics = model.analytics
            val sortedExpenses = model.sortedExpenses
            val rowHeight = 28f
            val totalPages = model.totalPages

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111114")
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E11D48")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111114")
                textSize = 12.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1F2937")
                textSize = 9.5f
            }
            val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111114")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7280")
                textSize = 8.5f
            }
            val headerBgPaint = Paint().apply {
                color = Color.parseColor("#18181C")
            }
            val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val stripePaint = Paint().apply {
                color = Color.parseColor("#F9FAFB")
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#E5E7EB")
                strokeWidth = 0.8f
            }

            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = MARGIN_TOP

            // Header Banner
            canvas.drawText("SpendSense Expense Report", MARGIN_X, y + 16f, titlePaint)
            canvas.drawText(
                if (isFiltered) "FILTERED RECORDS" else "ALL RECORDS",
                PAGE_WIDTH - MARGIN_X - 95f,
                y + 14f,
                accentPaint
            )
            y += 28f

            val studentName = userProfile.fullName.ifBlank { "Student User" }
            val collegeName = userProfile.collegeName.ifBlank { "Not Specified" }
            val generatedDate = "${DateUtils.formatDisplayDate(todayEpochDay)} · ${DateUtils.formatTime(DateUtils.currentTimeMinutes())}"

            canvas.drawText("Student: $studentName", MARGIN_X, y, boldBodyPaint)
            canvas.drawText("College: $collegeName", MARGIN_X + 240f, y, bodyPaint)
            y += 15f
            canvas.drawText("Generated: $generatedDate", MARGIN_X, y, mutedPaint)
            canvas.drawText("Currency: ${displayCurrency.code} (${displayCurrency.symbol})", MARGIN_X + 240f, y, mutedPaint)
            y += 16f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
            y += 18f

            // Summary KPI Box
            val summaryBoxPaint = Paint().apply { color = Color.parseColor("#FDF2F4") }
            canvas.drawRoundRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 52f, 8f, 8f, summaryBoxPaint)
            canvas.drawText("Total Amount Spent (Settled)", MARGIN_X + 12f, y + 18f, mutedPaint)
            canvas.drawText(displayCurrency.format(analytics.totalSpent), MARGIN_X + 12f, y + 38f, titlePaint)

            canvas.drawText("Transactions", MARGIN_X + 225f, y + 18f, mutedPaint)
            canvas.drawText(
                "${expenses.size} total (${analytics.successfulCount} settled)",
                MARGIN_X + 225f,
                y + 37f,
                boldBodyPaint
            )

            val budgetText = analytics.budgetRemaining?.let { rem ->
                if (rem >= 0) "${displayCurrency.format(rem)} left" else "Over by ${displayCurrency.format(-rem)}"
            } ?: "No budget set"
            canvas.drawText("Monthly Budget Remaining", MARGIN_X + 385f, y + 18f, mutedPaint)
            canvas.drawText(budgetText, MARGIN_X + 385f, y + 37f, boldBodyPaint)
            y += 70f

            // Category-wise Expense Summary
            canvas.drawText("Category-Wise Expense Summary", MARGIN_X, y, sectionPaint)
            y += 12f
            canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 20f, headerBgPaint)
            canvas.drawText("Category", MARGIN_X + 8f, y + 13f, headerTextPaint)
            canvas.drawText("Txns", MARGIN_X + 250f, y + 13f, headerTextPaint)
            canvas.drawText("Share", MARGIN_X + 325f, y + 13f, headerTextPaint)
            canvas.drawText("Amount", MARGIN_X + 430f, y + 13f, headerTextPaint)
            y += 20f

            if (analytics.categoryBreakdown.isEmpty()) {
                canvas.drawText("No settled category records in current selection.", MARGIN_X + 8f, y + 14f, mutedPaint)
                y += 22f
            } else {
                analytics.categoryBreakdown.forEachIndexed { idx, cat ->
                    if (idx % 2 == 1) {
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 19f, stripePaint)
                    }
                    canvas.drawText(cat.label.take(30), MARGIN_X + 8f, y + 13f, bodyPaint)
                    canvas.drawText("${cat.count}", MARGIN_X + 250f, y + 13f, bodyPaint)
                    canvas.drawText(String.format(Locale.US, "%.1f%%", cat.sharePercent), MARGIN_X + 325f, y + 13f, bodyPaint)
                    canvas.drawText(displayCurrency.format(cat.amount), MARGIN_X + 430f, y + 13f, boldBodyPaint)
                    y += 19f
                }
            }
            y += 18f

            // Detailed Transactions Table
            canvas.drawText("Detailed Transactions", MARGIN_X, y, sectionPaint)
            y += 10f
            y = drawTransactionTableHeader(canvas, y, headerBgPaint, headerTextPaint)

            if (sortedExpenses.isEmpty()) {
                canvas.drawText("No transactions match the selected export scope.", MARGIN_X + 8f, y + 16f, mutedPaint)
            } else {
                sortedExpenses.forEachIndexed { index, item ->
                    if (y + rowHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                        drawPageFooter(canvas, pageNumber, totalPages, mutedPaint)
                        document.finishPage(page)
                        pageNumber += 1
                        page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        canvas = page.canvas
                        y = MARGIN_TOP
                        canvas.drawText("SpendSense Expense Report (cont.)", MARGIN_X, y + 12f, boldBodyPaint)
                        y += 22f
                        y = drawTransactionTableHeader(canvas, y, headerBgPaint, headerTextPaint)
                    }

                    if (index % 2 == 1) {
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, stripePaint)
                    }

                    val dateStr = DateUtils.formatCsvDate(item.dateEpochDay)
                    val timeStr = DateUtils.formatTime(item.timeMinutes)
                    val merchantStr = item.displayTitle.take(22)
                    val modeStatus = "${item.paymentMode.displayName} · ${item.status.displayName}"
                    val utrStr = item.upiTransactionId.ifBlank { "—" }.take(16)
                    val receiptStr = item.receiptFileName.ifBlank { "None" }.take(16)
                    val converted = displayCurrency.convertFrom(item.amount, item.currencyCode)
                    val amountStr = displayCurrency.format(converted)

                    canvas.drawText(dateStr, MARGIN_X + 6f, y + 12f, bodyPaint)
                    canvas.drawText(timeStr, MARGIN_X + 6f, y + 22f, mutedPaint)

                    canvas.drawText(merchantStr, MARGIN_X + 74f, y + 12f, boldBodyPaint)
                    canvas.drawText(item.effectiveCategoryShortLabel.take(22), MARGIN_X + 74f, y + 22f, mutedPaint)

                    canvas.drawText(modeStatus, MARGIN_X + 195f, y + 12f, bodyPaint)
                    canvas.drawText("ID: $utrStr", MARGIN_X + 195f, y + 22f, mutedPaint)

                    canvas.drawText(receiptStr, MARGIN_X + 335f, y + 12f, bodyPaint)
                    if (item.status == TransactionStatus.FAILED) {
                        canvas.drawText(item.status.displayName, MARGIN_X + 335f, y + 22f, accentPaint)
                    }

                    canvas.drawText(amountStr, MARGIN_X + 455f, y + 14f, boldBodyPaint)
                    canvas.drawLine(MARGIN_X, y + rowHeight, PAGE_WIDTH - MARGIN_X, y + rowHeight, linePaint)
                    y += rowHeight
                }
            }

            drawPageFooter(canvas, pageNumber, totalPages, mutedPaint)
            document.finishPage(page)
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private fun drawTransactionTableHeader(
        canvas: Canvas,
        startY: Float,
        bgPaint: Paint,
        textPaint: Paint
    ): Float {
        canvas.drawRect(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + 20f, bgPaint)
        canvas.drawText("Date / Time", MARGIN_X + 6f, startY + 13f, textPaint)
        canvas.drawText("Merchant / Cat.", MARGIN_X + 74f, startY + 13f, textPaint)
        canvas.drawText("Mode / Txn ID", MARGIN_X + 195f, startY + 13f, textPaint)
        canvas.drawText("Receipt", MARGIN_X + 335f, startY + 13f, textPaint)
        canvas.drawText("Amount", MARGIN_X + 455f, startY + 13f, textPaint)
        return startY + 20f
    }

    private fun drawPageFooter(
        canvas: Canvas,
        pageNumber: Int,
        totalPages: Int,
        mutedPaint: Paint
    ) {
        val footerY = PAGE_HEIGHT - 20f
        canvas.drawText("SpendSense · Student Expense Awareness", MARGIN_X, footerY, mutedPaint)
        canvas.drawText("Page $pageNumber of $totalPages", PAGE_WIDTH - MARGIN_X - 65f, footerY, mutedPaint)
    }
}
