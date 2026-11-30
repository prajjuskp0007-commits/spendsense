package com.example.domain.analytics

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.PaymentMode

data class DailySpendPoint(
    val epochDay: Long,
    val label: String,
    val amount: Double
)

data class WeeklySpendPoint(
    val label: String,
    val amount: Double,
    val count: Int
)

data class CategoryBreakdownItem(
    val category: ExpenseCategory,
    val amount: Double,
    val count: Int,
    val sharePercent: Double,
    val label: String = category.displayName,
    val shortLabel: String = category.shortName,
    val accentColor: Color = category.accentColor,
    val icon: ImageVector = category.icon,
    val isCustom: Boolean = false
)

data class PaymentModeSplitItem(
    val mode: PaymentMode,
    val amount: Double,
    val count: Int,
    val sharePercent: Double
)

data class WeekdayWeekendSplit(
    val weekdayTotal: Double,
    val weekdayDailyAvg: Double,
    val weekdayCount: Int,
    val weekendTotal: Double,
    val weekendDailyAvg: Double,
    val weekendCount: Int,
    val weekendSharePercent: Double
)

data class SpendingInsight(
    val id: String,
    val title: String,
    val message: String,
    val badgeText: String,
    val isHighlighted: Boolean = false
)

data class DashboardAnalytics(
    val totalSpent: Double,
    val todaySpent: Double,
    val todayCount: Int,
    val monthlySpent: Double,
    val recent30DaysTotal: Double,
    val recent7DaysTotal: Double,
    val prior7DaysTotal: Double,
    val periodDeltaPercent: Double?,
    val dailyAverage: Double,
    val activeDaySpan: Int,
    val microThresholdUsed: Double,
    val microSpendCount: Int,
    val microSpendTotal: Double,
    val microSpendSharePercent: Double,
    val upiMicroSpendCount: Int,
    val upiMicroSpendTotal: Double,
    val monthlyAllowance: Double?,
    val budgetRemaining: Double?,
    val allowanceUsedPercent: Double?,
    val topCategory: CategoryBreakdownItem?,
    val dailyTrend: List<DailySpendPoint>,
    val weeklyTrend: List<WeeklySpendPoint>,
    val categoryBreakdown: List<CategoryBreakdownItem>,
    val paymentModeSplit: List<PaymentModeSplitItem>,
    val weekdayWeekendSplit: WeekdayWeekendSplit,
    val insights: List<SpendingInsight>,
    val totalCount: Int,
    val successfulCount: Int,
    val pendingCount: Int,
    val failedCount: Int
) {
    companion object {
        val Empty = DashboardAnalytics(
            totalSpent = 0.0,
            todaySpent = 0.0,
            todayCount = 0,
            monthlySpent = 0.0,
            recent30DaysTotal = 0.0,
            recent7DaysTotal = 0.0,
            prior7DaysTotal = 0.0,
            periodDeltaPercent = null,
            dailyAverage = 0.0,
            activeDaySpan = 0,
            microThresholdUsed = 200.0,
            microSpendCount = 0,
            microSpendTotal = 0.0,
            microSpendSharePercent = 0.0,
            upiMicroSpendCount = 0,
            upiMicroSpendTotal = 0.0,
            monthlyAllowance = null,
            budgetRemaining = null,
            allowanceUsedPercent = null,
            topCategory = null,
            dailyTrend = emptyList(),
            weeklyTrend = emptyList(),
            categoryBreakdown = emptyList(),
            paymentModeSplit = emptyList(),
            weekdayWeekendSplit = WeekdayWeekendSplit(0.0, 0.0, 0, 0.0, 0.0, 0, 0.0),
            insights = emptyList(),
            totalCount = 0,
            successfulCount = 0,
            pendingCount = 0,
            failedCount = 0
        )
    }
}
