package com.example

import com.example.data.export.CsvExporter
import com.example.data.local.ExpenseEntity
import com.example.data.receipt.ReceiptTextParser
import com.example.data.remote.FirestorePayloads
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.ParentalAlertCalculator
import com.example.domain.model.AlertThresholdLevel
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.PaymentMode
import com.example.domain.model.TransactionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpendSenseAnalyticsTest {

    @Test
    fun `empty expenses returns zero spending and full monthly budget remaining`() {
        val result = AnalyticsCalculator.calculate(
            expenses = emptyList(),
            currency = CurrencyCode.INR,
            monthlyAllowanceOverride = 10000.0
        )
        assertEquals(0.0, result.totalSpent, 0.001)
        assertEquals(0.0, result.todaySpent, 0.001)
        assertEquals(0.0, result.monthlySpent, 0.001)
        assertEquals(0.0, result.dailyAverage, 0.001)
        assertEquals(0, result.totalCount)
        assertEquals(0, result.microSpendCount)
        assertEquals(0.0, result.allowanceUsedPercent ?: -1.0, 0.001)
        assertEquals(10000.0, result.budgetRemaining ?: -1.0, 0.001)
        assertTrue(result.dailyTrend.isEmpty())
        assertTrue(result.weeklyTrend.isEmpty())
        assertTrue(result.insights.isEmpty())
    }

    @Test
    fun `custom categories under OTHER_CUSTOM group individually in analytics and csv`() {
        val today = DateUtils.todayEpochDay()
        val entries = listOf(
            ExpenseEntity(
                id = "c1",
                amount = 1200.0,
                currencyCode = "INR",
                category = ExpenseCategory.OTHER_CUSTOM,
                customCategoryName = "Gym",
                paymentMode = PaymentMode.UPI,
                dateEpochDay = today,
                merchantName = "FitCampus",
                status = TransactionStatus.SUCCESS
            ),
            ExpenseEntity(
                id = "c2",
                amount = 350.0,
                currencyCode = "INR",
                category = ExpenseCategory.OTHER_CUSTOM,
                customCategoryName = "Laundry",
                paymentMode = PaymentMode.CASH,
                dateEpochDay = today,
                merchantName = "Hostel Wash",
                status = TransactionStatus.SUCCESS
            ),
            ExpenseEntity(
                id = "c3",
                amount = 450.0,
                currencyCode = "INR",
                category = ExpenseCategory.FOOD_SNACKS,
                paymentMode = PaymentMode.UPI,
                dateEpochDay = today,
                merchantName = "Canteen",
                status = TransactionStatus.SUCCESS
            )
        )
        val analytics = AnalyticsCalculator.calculate(entries, CurrencyCode.INR, today)
        assertEquals(2000.0, analytics.totalSpent, 0.01)
        assertEquals(3, analytics.categoryBreakdown.size)
        val labels = analytics.categoryBreakdown.map { it.label }
        assertTrue(labels.contains("Gym"))
        assertTrue(labels.contains("Laundry"))
        assertTrue(labels.contains("Food & Snacks"))
        assertEquals("Gym", analytics.topCategory?.label)

        val csv = CsvExporter.buildCsvContent(entries, CurrencyCode.INR)
        assertTrue(csv.contains(",Gym,"))
        assertTrue(csv.contains(",Laundry,"))
    }

    @Test
    fun `micro spends currency conversion and pending or failed exclusions calculate accurately`() {
        val today = DateUtils.todayEpochDay()
        val entries = listOf(
            ExpenseEntity(
                id = "1",
                amount = 84.0,
                currencyCode = "INR",
                category = ExpenseCategory.FOOD_SNACKS,
                paymentMode = PaymentMode.UPI,
                dateEpochDay = today,
                merchantName = "Campus Chai",
                upiTransactionId = "UTR12345678",
                status = TransactionStatus.SUCCESS,
                note = "Chai"
            ),
            ExpenseEntity(
                id = "2",
                amount = 840.0,
                currencyCode = "INR",
                category = ExpenseCategory.ACADEMICS_BOOKS,
                paymentMode = PaymentMode.CARD,
                dateEpochDay = today - 1,
                merchantName = "Bookstore",
                status = TransactionStatus.SUCCESS,
                note = "Textbook"
            ),
            ExpenseEntity(
                id = "3",
                amount = 500.0,
                currencyCode = "INR",
                category = ExpenseCategory.MISC,
                paymentMode = PaymentMode.UPI,
                dateEpochDay = today,
                merchantName = "Pending Transfer",
                status = TransactionStatus.PENDING
            ),
            ExpenseEntity(
                id = "4",
                amount = 1200.0,
                currencyCode = "INR",
                category = ExpenseCategory.ENTERTAINMENT,
                paymentMode = PaymentMode.UPI,
                dateEpochDay = today,
                merchantName = "Failed Order",
                status = TransactionStatus.FAILED
            )
        )

        val inrAnalytics = AnalyticsCalculator.calculate(entries, CurrencyCode.INR, today)
        assertEquals(924.0, inrAnalytics.totalSpent, 0.01)
        assertEquals(84.0, inrAnalytics.todaySpent, 0.01)
        assertEquals(1, inrAnalytics.todayCount)
        assertEquals(2, inrAnalytics.successfulCount)
        assertEquals(1, inrAnalytics.pendingCount)
        assertEquals(1, inrAnalytics.failedCount)
        assertEquals(1, inrAnalytics.microSpendCount)
        assertEquals(84.0, inrAnalytics.microSpendTotal, 0.01)
        assertTrue(inrAnalytics.insights.any { it.id == "status_alert" })

        val usdAnalytics = AnalyticsCalculator.calculate(entries, CurrencyCode.USD, today)
        assertEquals(11.0, usdAnalytics.totalSpent, 0.01)
        assertEquals(1, usdAnalytics.microSpendCount)
    }

    @Test
    fun `csv export includes UTF8 BOM full columns escapes commas and preserves UTR and receipt`() {
        val today = DateUtils.todayEpochDay()
        val items = listOf(
            ExpenseEntity(
                id = "1",
                amount = 120.0,
                currencyCode = "INR",
                category = ExpenseCategory.FOOD_SNACKS,
                paymentMode = PaymentMode.UPI,
                dateEpochDay = today,
                timeMinutes = 875,
                merchantName = "Campus Canteen",
                upiTransactionId = "432198765432",
                status = TransactionStatus.SUCCESS,
                note = "Chai, samosa & coffee",
                receiptFileName = "canteen_bill.pdf"
            )
        )
        val csv = CsvExporter.buildCsvContent(items, CurrencyCode.INR)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(
            csv.contains("Date,Time,Merchant,Amount (INR),Category,Payment Method,UPI Transaction ID,Description,Status,Receipt Filename")
        )
        assertTrue(csv.contains("Campus Canteen"))
        assertTrue(csv.contains("432198765432"))
        assertTrue(csv.contains("canteen_bill.pdf"))
        assertTrue(csv.contains("Success"))
        assertTrue(csv.contains("\"Chai, samosa & coffee\""))
    }

    @Test
    fun `user profile initials and allowance awareness with budget remaining calculate accurately`() {
        val profile = com.example.domain.model.UserProfile(
            fullName = "Aarav Sharma",
            collegeName = "IIT Delhi",
            livingArrangement = com.example.domain.model.LivingArrangement.HOSTEL_STUDENT,
            monthlyAllowance = 1000.0,
            allowanceCurrencyCode = "INR",
            microSpendThreshold = 150.0,
            thresholdCurrencyCode = "INR"
        )
        assertEquals("AS", profile.initials)
        assertEquals("Aarav", profile.firstName)

        val today = DateUtils.todayEpochDay()
        val entries = listOf(
            ExpenseEntity(
                id = "1",
                amount = 140.0,
                currencyCode = "INR",
                category = ExpenseCategory.FOOD_SNACKS,
                paymentMode = PaymentMode.UPI,
                dateEpochDay = today,
                note = "Coffee"
            ),
            ExpenseEntity(
                id = "2",
                amount = 500.0,
                currencyCode = "INR",
                category = ExpenseCategory.ACADEMICS_BOOKS,
                paymentMode = PaymentMode.CARD,
                dateEpochDay = today,
                note = "Books"
            )
        )

        val analytics = AnalyticsCalculator.calculate(
            expenses = entries,
            currency = CurrencyCode.INR,
            todayEpochDay = today,
            microThresholdOverride = profile.effectiveMicroThreshold(CurrencyCode.INR),
            monthlyAllowanceOverride = profile.effectiveMonthlyAllowance(CurrencyCode.INR)
        )

        assertEquals(150.0, analytics.microThresholdUsed, 0.01)
        assertEquals(1, analytics.microSpendCount)
        assertEquals(64.0, analytics.allowanceUsedPercent ?: 0.0, 0.01)
        assertEquals(360.0, analytics.budgetRemaining ?: 0.0, 0.01)
        assertTrue(analytics.insights.any { it.id == "allowance_awareness" })
    }

    @Test
    fun `ocr parser extracts UPI receipt fields and flags uncertainty on sparse text`() {
        val fullSample = """
            Payment Successful
            Paid to: Hostel Night Canteen
            Amount: ₹145.50
            UPI Transaction ID: 432918442190
            15 Nov 2026, 09:45 PM
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(fullSample)
        assertFalse(parsed.isUncertain)
        assertEquals(145.50, parsed.amount ?: 0.0, 0.01)
        assertEquals("Hostel Night Canteen", parsed.merchantName)
        assertEquals("432918442190", parsed.upiTransactionId)
        assertEquals(21 * 60 + 45, parsed.timeMinutes)

        val sparseSample = "Payment Successful\nThank you"
        val uncertain = ReceiptTextParser.parse(sparseSample)
        assertTrue(uncertain.isUncertain)
        assertTrue(uncertain.confidenceMessage.contains("review", ignoreCase = true))
    }

    @Test
    fun `upi transaction id normalization collapses whitespace and uppercases`() {
        assertEquals("432918442190", FirestorePayloads.normalizeUpiTransactionId("  4329 1844 2190 "))
        assertEquals("UTR99887766", FirestorePayloads.normalizeUpiTransactionId("utr99887766"))
    }

    @Test
    fun `firestore dto conversion handles valid values and malformed enum fallbacks`() {
        val dtoProfile = com.example.data.remote.FirestoreUserProfile(
            id = "uid_123",
            userId = "uid_123",
            fullName = "Riya Verma",
            collegeName = "NIT Trichy",
            livingArrangement = "PG_SHARED_FLAT",
            monthlyAllowance = 12000.0,
            allowanceCurrencyCode = "INR",
            microSpendThreshold = 250.0,
            thresholdCurrencyCode = "INR",
            preferredCurrency = "USD",
            avatarAccent = "UNKNOWN_ACCENT",
            onboardingCompleted = true
        )
        val domainProfile = dtoProfile.toDomainProfile()
        assertEquals("Riya Verma", domainProfile.fullName)
        assertEquals(com.example.domain.model.LivingArrangement.PG_SHARED_FLAT, domainProfile.livingArrangement)
        assertEquals(com.example.domain.model.AvatarAccentColor.CRIMSON, domainProfile.avatarAccent)
        assertEquals(CurrencyCode.USD, dtoProfile.resolveCurrency())
        assertTrue(domainProfile.hasCompletedOnboarding)

        val dtoExpense = com.example.data.remote.FirestoreExpense(
            id = "exp_abc",
            userId = "uid_123",
            amount = 95.0,
            currencyCode = "UNKNOWN",
            category = "UNKNOWN_CAT",
            paymentMode = "UNKNOWN_MODE",
            dateEpochDay = 20000L,
            timeMinutes = 930,
            merchantName = "Stationery Hub",
            upiTransactionId = "UTR00112233",
            status = "UNKNOWN_STATUS",
            note = "Canteen tea",
            receiptId = "rec_1",
            receiptFileName = "bill.jpg",
            createdAtMillis = 1700000000L,
            sampleEntry = false
        )
        val entity = dtoExpense.toExpenseEntity()
        assertEquals("exp_abc", entity.id)
        assertEquals("INR", entity.currencyCode)
        assertEquals(ExpenseCategory.MISC, entity.category)
        assertEquals(PaymentMode.UPI, entity.paymentMode)
        assertEquals(TransactionStatus.SUCCESS, entity.status)
        assertEquals("Stationery Hub", entity.merchantName)
        assertEquals("UTR00112233", entity.upiTransactionId)
        assertEquals("rec_1", entity.receiptId)
        assertEquals("bill.jpg", entity.receiptFileName)

        val customDto = com.example.data.remote.FirestoreExpense(
            id = "exp_custom",
            userId = "uid_123",
            amount = 750.0,
            currencyCode = "INR",
            category = ExpenseCategory.OTHER_CUSTOM.name,
            customCategoryName = "Gym Membership",
            paymentMode = PaymentMode.UPI.name,
            dateEpochDay = 20000L
        ).toExpenseEntity()
        assertEquals(ExpenseCategory.OTHER_CUSTOM, customDto.category)
        assertEquals("Gym Membership", customDto.effectiveCategoryLabel)
    }

    @Test
    fun `parental threshold alerts trigger at 50 80 and 100 percent and respect toggle`() {
        val alerts = ParentalAlertCalculator.computeAlerts(
            monthlySpent = 8500.0,
            categoryTotals = mapOf(
                "Food & Snacks" to 1500.0, // 50% of 3000
                "Gym" to 2200.0,           // 110% of 2000
                "Transport" to 400.0       // 40% of 1000 -> no alert
            ),
            monthlyLimit = 10000.0, // 85% -> 80% threshold
            categoryLimits = mapOf(
                "Food & Snacks" to 3000.0,
                "Gym" to 2000.0,
                "Transport" to 1000.0
            ),
            currency = CurrencyCode.INR,
            alertsEnabled = true
        )

        assertEquals(3, alerts.size)
        val monthlyAlert = alerts.first { it.scopeLabel == "Monthly Limit" }
        assertEquals(AlertThresholdLevel.EIGHTY_PERCENT, monthlyAlert.thresholdLevel)

        val gymAlert = alerts.first { it.scopeLabel == "Gym" }
        assertEquals(AlertThresholdLevel.HUNDRED_PERCENT, gymAlert.thresholdLevel)

        val foodAlert = alerts.first { it.scopeLabel == "Food & Snacks" }
        assertEquals(AlertThresholdLevel.FIFTY_PERCENT, foodAlert.thresholdLevel)

        val disabled = ParentalAlertCalculator.computeAlerts(
            monthlySpent = 12000.0,
            categoryTotals = mapOf("Gym" to 2500.0),
            monthlyLimit = 10000.0,
            categoryLimits = mapOf("Gym" to 2000.0),
            currency = CurrencyCode.INR,
            alertsEnabled = false
        )
        assertTrue(disabled.isEmpty())
    }
}
