package com.example.data.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.ExpenseEntity
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale

object CsvExporter {

    fun defaultFileName(todayEpochDay: Long = DateUtils.todayEpochDay()): String {
        return "Expense_Activity_${DateUtils.formatCsvDate(todayEpochDay)}.csv"
    }

    fun buildCsvContent(
        expenses: List<ExpenseEntity>,
        displayCurrency: CurrencyCode
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for clean Excel & Google Sheets compatibility
        sb.appendLine(
            "Date,Time,Merchant,Amount (${displayCurrency.code}),Category,Payment Method,UPI Transaction ID,Description,Status,Receipt Filename"
        )
        expenses.sortedWith(
            compareByDescending<ExpenseEntity> { it.dateEpochDay }
                .thenByDescending { it.timeMinutes }
                .thenByDescending { it.createdAtMillis }
        ).forEach { expense ->
            val converted = displayCurrency.convertFrom(expense.amount, expense.currencyCode)
            val date = DateUtils.formatCsvDate(expense.dateEpochDay)
            val time = escapeCsv(DateUtils.formatTime(expense.timeMinutes))
            val merchant = escapeCsv(expense.displayTitle)
            val formattedAmount = String.format(Locale.US, "%.2f", converted)
            val category = escapeCsv(expense.effectiveCategoryLabel)
            val mode = escapeCsv(expense.paymentMode.displayName)
            val utr = escapeCsv(expense.upiTransactionId)
            val description = escapeCsv(expense.note)
            val status = escapeCsv(expense.status.displayName)
            val receiptFile = escapeCsv(expense.receiptFileName)
            sb.appendLine("$date,$time,$merchant,$formattedAmount,$category,$mode,$utr,$description,$status,$receiptFile")
        }
        return sb.toString()
    }

    fun createShareIntent(
        context: Context,
        expenses: List<ExpenseEntity>,
        displayCurrency: CurrencyCode
    ): Intent {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, defaultFileName())
        file.writeText(buildCsvContent(expenses, displayCurrency), StandardCharsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "SpendSense Expense Activity Export")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Export SpendSense CSV")
    }

    fun writeToUri(
        context: Context,
        uri: Uri,
        expenses: List<ExpenseEntity>,
        displayCurrency: CurrencyCode
    ): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            outputStream.bufferedWriter(StandardCharsets.UTF_8).use { writer ->
                writer.write(buildCsvContent(expenses, displayCurrency))
            }
        } ?: error("Unable to open output stream for selected file")
    }

    private fun escapeCsv(raw: String): String {
        val safe = raw.replace("\r\n", " ").replace('\n', ' ')
        val needsQuotes = safe.contains(',') || safe.contains('"') || safe.contains('\n')
        return if (needsQuotes) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }
}
