package com.example

import com.example.data.export.CsvExporter
import com.example.data.export.PdfReportExporter
import com.example.data.local.ExpenseEntity
import com.example.data.receipt.ReceiptStorageHelper
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.PaymentMode
import com.example.domain.model.TransactionStatus
import com.example.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpendSenseExportRobolectricTest {

    @Test
    fun `pdf report model computes multi-page pagination student metadata and filenames`() {
        val today = DateUtils.todayEpochDay()
        val expenses = (1..36).map { idx ->
            val cat = ExpenseCategory.entries[idx % ExpenseCategory.entries.size]
            ExpenseEntity(
                id = "exp_$idx",
                amount = 45.0 + idx * 10.0,
                currencyCode = "INR",
                category = cat,
                customCategoryName = if (cat == ExpenseCategory.OTHER_CUSTOM) "Gym Membership" else "",
                paymentMode = if (idx % 2 == 0) PaymentMode.UPI else PaymentMode.CARD,
                dateEpochDay = today - (idx % 10),
                timeMinutes = 600 + (idx * 7),
                merchantName = "Campus Store #$idx",
                upiTransactionId = if (idx % 2 == 0) "UTR9988770$idx" else "",
                status = if (idx == 35) TransactionStatus.FAILED else TransactionStatus.SUCCESS,
                note = "Receipt item #$idx",
                receiptFileName = if (idx % 3 == 0) "bill_$idx.pdf" else ""
            )
        }
        val profile = UserProfile(
            fullName = "Aarav Sharma",
            collegeName = "IIT Delhi",
            monthlyAllowance = 12000.0
        )

        val model = PdfReportExporter.buildReportModel(
            expenses = expenses,
            userProfile = profile,
            displayCurrency = CurrencyCode.INR,
            todayEpochDay = today
        )

        assertEquals("Aarav Sharma", model.studentName)
        assertEquals("IIT Delhi", model.collegeName)
        assertTrue("Expected multi-page pagination for 36 items", model.totalPages >= 2)
        assertEquals(35, model.analytics.successfulCount)
        assertEquals(1, model.analytics.failedCount)
        assertTrue(model.analytics.categoryBreakdown.isNotEmpty())

        val datePart = DateUtils.formatCsvDate(today)
        assertEquals("Expense_Report_$datePart.pdf", PdfReportExporter.defaultFileName(today))
        assertEquals("Expense_Activity_$datePart.csv", CsvExporter.defaultFileName(today))
        assertEquals("512 B", ReceiptStorageHelper.formatFileSize(512L))
        assertEquals("24 KB", ReceiptStorageHelper.formatFileSize(24 * 1024L))
    }
}
