package com.example.domain.model

data class ParentInvite(
    val inviteCode: String,
    val studentId: String,
    val studentName: String,
    val studentEmail: String,
    val createdAtMillis: Long,
    val expiresAtMillis: Long,
    val used: Boolean,
    val usedByParentId: String
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean = nowMillis >= expiresAtMillis
}

enum class AlertThresholdLevel(val percent: Int, val label: String) {
    FIFTY_PERCENT(50, "50%"),
    EIGHTY_PERCENT(80, "80%"),
    HUNDRED_PERCENT(100, "100%")
}

data class BudgetThresholdAlert(
    val id: String,
    val scopeLabel: String,
    val thresholdLevel: AlertThresholdLevel,
    val usedPercent: Double,
    val spentAmount: Double,
    val limitAmount: Double,
    val currencyCode: String,
    val message: String
)

data class ParentLink(
    val studentId: String,
    val studentName: String,
    val studentEmail: String,
    val parentUid: String,
    val parentName: String,
    val parentEmail: String,
    val inviteCode: String,
    val status: String = "ACTIVE",
    val allowTransactionDetails: Boolean = false,
    val alertsEnabled: Boolean = true,
    val monthlyLimit: Double = 0.0,
    val limitCurrencyCode: String = CurrencyCode.INR.code,
    val categoryLimits: Map<String, Double> = emptyMap(),
    val summaryTotalSpent: Double = 0.0,
    val summaryDailySpent: Double = 0.0,
    val summaryMonthlySpent: Double = 0.0,
    val summaryTransactionCount: Int = 0,
    val summaryCategoryTotals: Map<String, Double> = emptyMap(),
    val summaryUpdatedAtMillis: Long = 0L,
    val activeAlerts: List<String> = emptyList()
)

data class SharedExpense(
    val id: String,
    val studentId: String,
    val parentUid: String,
    val amount: Double,
    val currencyCode: String,
    val category: ExpenseCategory,
    val customCategoryName: String = "",
    val paymentMode: PaymentMode,
    val dateEpochDay: Long,
    val timeMinutes: Int,
    val merchantName: String,
    val status: TransactionStatus,
    val note: String,
    val createdAtMillis: Long
) {
    val effectiveCategoryLabel: String
        get() = if (category == ExpenseCategory.OTHER_CUSTOM && customCategoryName.isNotBlank()) {
            customCategoryName.trim()
        } else {
            category.displayName
        }

    val displayTitle: String
        get() = merchantName.trim().ifBlank {
            note.trim().ifBlank { effectiveCategoryLabel }
        }
}
