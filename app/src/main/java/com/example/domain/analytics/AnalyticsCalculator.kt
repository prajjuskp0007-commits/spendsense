package com.example.domain.analytics

import com.example.data.local.ExpenseEntity
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.PaymentMode
import com.example.domain.model.TransactionStatus
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object AnalyticsCalculator {

    fun calculate(
        expenses: List<ExpenseEntity>,
        currency: CurrencyCode,
        todayEpochDay: Long = DateUtils.todayEpochDay(),
        microThresholdOverride: Double? = null,
        monthlyAllowanceOverride: Double? = null
    ): DashboardAnalytics {
        val microThreshold = (microThresholdOverride?.takeIf { it > 0.0 }) ?: currency.microThreshold
        val monthlyAllowance = monthlyAllowanceOverride?.takeIf { it > 0.0 }

        if (expenses.isEmpty()) {
            return DashboardAnalytics.Empty.copy(
                microThresholdUsed = microThreshold,
                monthlyAllowance = monthlyAllowance,
                budgetRemaining = monthlyAllowance,
                allowanceUsedPercent = if (monthlyAllowance != null) 0.0 else null
            )
        }

        val successfulExpenses = expenses.filter { it.status == TransactionStatus.SUCCESS }
        val pendingCount = expenses.count { it.status == TransactionStatus.PENDING }
        val failedCount = expenses.count { it.status == TransactionStatus.FAILED }

        val converted = successfulExpenses.map { entity ->
            entity to currency.convertFrom(entity.amount, entity.currencyCode)
        }

        val totalSpent = converted.sumOf { it.second }
        val todayEntries = converted.filter { it.first.dateEpochDay == todayEpochDay }
        val todaySpent = todayEntries.sumOf { it.second }
        val todayCount = todayEntries.size

        val monthStartDay = DateUtils.monthStartEpochDay(todayEpochDay)
        val monthlySpent = converted
            .filter { it.first.dateEpochDay in monthStartDay..todayEpochDay }
            .sumOf { it.second }

        val minDay = successfulExpenses.minOfOrNull { it.dateEpochDay } ?: todayEpochDay
        val maxDay = max(todayEpochDay, successfulExpenses.maxOfOrNull { it.dateEpochDay } ?: todayEpochDay)
        val activeDaySpan = if (successfulExpenses.isEmpty()) 0 else max(1, (maxDay - minDay + 1).toInt().coerceAtMost(30))
        val dailyAverage = if (activeDaySpan > 0) totalSpent / activeDaySpan else 0.0

        val recent30Start = todayEpochDay - 29
        val recent30DaysTotal = converted
            .filter { it.first.dateEpochDay in recent30Start..todayEpochDay }
            .sumOf { it.second }

        val allowanceUsedPercent = if (monthlyAllowance != null && monthlyAllowance > 0.0) {
            (monthlySpent / monthlyAllowance) * 100.0
        } else {
            null
        }
        val budgetRemaining = monthlyAllowance?.let { it - monthlySpent }

        // Period comparison: Last 7 days vs Prior 7 days
        val recent7Start = todayEpochDay - 6
        val prior7Start = todayEpochDay - 13
        val recent7Total = converted
            .filter { it.first.dateEpochDay in recent7Start..todayEpochDay }
            .sumOf { it.second }
        val prior7Total = converted
            .filter { it.first.dateEpochDay in prior7Start until recent7Start }
            .sumOf { it.second }

        val periodDeltaPercent = if (prior7Total > 0.01) {
            ((recent7Total - prior7Total) / prior7Total) * 100.0
        } else {
            null
        }

        // Micro-spends (< configured threshold)
        val microEntries = converted.filter { it.second > 0.0 && it.second < microThreshold }
        val microTotal = microEntries.sumOf { it.second }
        val microSharePercent = if (totalSpent > 0.0) (microTotal / totalSpent) * 100.0 else 0.0

        val upiMicroEntries = microEntries.filter { it.first.paymentMode == PaymentMode.UPI }
        val upiMicroTotal = upiMicroEntries.sumOf { it.second }

        // Category breakdown (groups distinct custom categories individually)
        val groupedByCategoryKey = converted.groupBy { (entity, _) ->
            if (entity.category == ExpenseCategory.OTHER_CUSTOM && entity.customCategoryName.isNotBlank()) {
                "CUSTOM:${entity.customCategoryName.trim().lowercase()}"
            } else {
                entity.category.name
            }
        }
        val categoryBreakdown = groupedByCategoryKey.values.mapNotNull { items ->
            if (items.isEmpty()) {
                null
            } else {
                val sample = items.first().first
                val isCustom = sample.category == ExpenseCategory.OTHER_CUSTOM && sample.customCategoryName.isNotBlank()
                val label = sample.effectiveCategoryLabel
                val shortLabel = sample.effectiveCategoryShortLabel
                val accentColor = if (isCustom) {
                    ExpenseCategory.customAccentColor(label)
                } else {
                    sample.category.accentColor
                }
                val sum = items.sumOf { it.second }
                CategoryBreakdownItem(
                    category = sample.category,
                    amount = sum,
                    count = items.size,
                    sharePercent = if (totalSpent > 0.0) (sum / totalSpent) * 100.0 else 0.0,
                    label = label,
                    shortLabel = shortLabel,
                    accentColor = accentColor,
                    icon = sample.category.icon,
                    isCustom = isCustom
                )
            }
        }.sortedByDescending { it.amount }

        val topCategory = categoryBreakdown.firstOrNull()

        // Daily trend (last 14 days ending today)
        val trendStart = todayEpochDay - 13
        val daySums = converted
            .filter { it.first.dateEpochDay in trendStart..todayEpochDay }
            .groupBy { it.first.dateEpochDay }
            .mapValues { (_, list) -> list.sumOf { it.second } }

        val dailyTrend = if (converted.isEmpty()) {
            emptyList()
        } else {
            (trendStart..todayEpochDay).map { day ->
                DailySpendPoint(
                    epochDay = day,
                    label = DateUtils.formatShortDayLabel(day),
                    amount = daySums[day] ?: 0.0
                )
            }
        }

        // Weekly trend (4 rolling 7-day buckets ending today)
        val weeklyTrend = if (converted.isEmpty()) {
            emptyList()
        } else {
            (3 downTo 0).map { weekOffset ->
                val endDay = todayEpochDay - (weekOffset * 7L)
                val startDay = endDay - 6L
                val bucketItems = converted.filter { it.first.dateEpochDay in startDay..endDay }
                val label = when (weekOffset) {
                    0 -> "This Wk"
                    1 -> "Last Wk"
                    else -> "${weekOffset}w ago"
                }
                WeeklySpendPoint(
                    label = label,
                    amount = bucketItems.sumOf { it.second },
                    count = bucketItems.size
                )
            }
        }

        // Payment mode breakdown
        val paymentModeSplit = PaymentMode.entries.map { mode ->
            val items = converted.filter { it.first.paymentMode == mode }
            val sum = items.sumOf { it.second }
            PaymentModeSplitItem(
                mode = mode,
                amount = sum,
                count = items.size,
                sharePercent = if (totalSpent > 0.0) (sum / totalSpent) * 100.0 else 0.0
            )
        }.sortedByDescending { it.amount }

        // Weekday vs Weekend breakdown
        val weekdayItems = converted.filter { !DateUtils.isWeekend(it.first.dateEpochDay) }
        val weekendItems = converted.filter { DateUtils.isWeekend(it.first.dateEpochDay) }
        val weekdayTotal = weekdayItems.sumOf { it.second }
        val weekendTotal = weekendItems.sumOf { it.second }

        val distinctWeekdays = weekdayItems.map { it.first.dateEpochDay }.distinct().size.coerceAtLeast(1)
        val distinctWeekendDays = weekendItems.map { it.first.dateEpochDay }.distinct().size.coerceAtLeast(1)

        val weekdayAvg = if (weekdayItems.isEmpty()) 0.0 else weekdayTotal / distinctWeekdays
        val weekendAvg = if (weekendItems.isEmpty()) 0.0 else weekendTotal / distinctWeekendDays
        val weekendShare = if (totalSpent > 0.0) (weekendTotal / totalSpent) * 100.0 else 0.0

        val weekdayWeekendSplit = WeekdayWeekendSplit(
            weekdayTotal = weekdayTotal,
            weekdayDailyAvg = weekdayAvg,
            weekdayCount = weekdayItems.size,
            weekendTotal = weekendTotal,
            weekendDailyAvg = weekendAvg,
            weekendCount = weekendItems.size,
            weekendSharePercent = weekendShare
        )

        val insights = buildInsights(
            currency = currency,
            totalSpent = totalSpent,
            todaySpent = todaySpent,
            todayCount = todayCount,
            monthlySpent = monthlySpent,
            totalCount = converted.size,
            microThreshold = microThreshold,
            microCount = microEntries.size,
            microTotal = microTotal,
            microSharePercent = microSharePercent,
            upiMicroCount = upiMicroEntries.size,
            upiMicroTotal = upiMicroTotal,
            monthlyAllowance = monthlyAllowance,
            allowanceUsedPercent = allowanceUsedPercent,
            topCategory = topCategory,
            split = weekdayWeekendSplit,
            periodDeltaPercent = periodDeltaPercent,
            paymentSplit = paymentModeSplit,
            pendingCount = pendingCount,
            failedCount = failedCount
        )

        return DashboardAnalytics(
            totalSpent = totalSpent,
            todaySpent = todaySpent,
            todayCount = todayCount,
            monthlySpent = monthlySpent,
            recent30DaysTotal = recent30DaysTotal,
            recent7DaysTotal = recent7Total,
            prior7DaysTotal = prior7Total,
            periodDeltaPercent = periodDeltaPercent,
            dailyAverage = dailyAverage,
            activeDaySpan = activeDaySpan,
            microThresholdUsed = microThreshold,
            microSpendCount = microEntries.size,
            microSpendTotal = microTotal,
            microSpendSharePercent = microSharePercent,
            upiMicroSpendCount = upiMicroEntries.size,
            upiMicroSpendTotal = upiMicroTotal,
            monthlyAllowance = monthlyAllowance,
            budgetRemaining = budgetRemaining,
            allowanceUsedPercent = allowanceUsedPercent,
            topCategory = topCategory,
            dailyTrend = dailyTrend,
            weeklyTrend = weeklyTrend,
            categoryBreakdown = categoryBreakdown,
            paymentModeSplit = paymentModeSplit,
            weekdayWeekendSplit = weekdayWeekendSplit,
            insights = insights,
            totalCount = expenses.size,
            successfulCount = successfulExpenses.size,
            pendingCount = pendingCount,
            failedCount = failedCount
        )
    }

    private fun buildInsights(
        currency: CurrencyCode,
        totalSpent: Double,
        todaySpent: Double,
        todayCount: Int,
        monthlySpent: Double,
        totalCount: Int,
        microThreshold: Double,
        microCount: Int,
        microTotal: Double,
        microSharePercent: Double,
        upiMicroCount: Int,
        upiMicroTotal: Double,
        monthlyAllowance: Double?,
        allowanceUsedPercent: Double?,
        topCategory: CategoryBreakdownItem?,
        split: WeekdayWeekendSplit,
        periodDeltaPercent: Double?,
        paymentSplit: List<PaymentModeSplitItem>,
        pendingCount: Int,
        failedCount: Int
    ): List<SpendingInsight> {
        val list = mutableListOf<SpendingInsight>()
        val thresholdText = currency.format(microThreshold)

        // 0. Monthly Allowance Awareness / Spending Alert
        if (monthlyAllowance != null && allowanceUsedPercent != null) {
            val pct = allowanceUsedPercent.roundToInt()
            val remaining = monthlyAllowance - monthlySpent
            val message = if (remaining >= 0.0) {
                "You've used $pct% (${currency.format(monthlySpent)}) of your ${currency.format(monthlyAllowance)} monthly allowance, leaving ${currency.format(remaining)}."
            } else {
                "Alert: Monthly spend is ${currency.format(abs(remaining))} above your ${currency.format(monthlyAllowance)} monthly allowance ($pct%)."
            }
            val badge = when {
                pct >= 100 -> "Budget Alert"
                pct >= 80 -> "$pct% Alert"
                else -> "$pct% Used"
            }
            list += SpendingInsight(
                id = "allowance_awareness",
                title = if (pct >= 80) "Monthly budget alert" else "Monthly allowance awareness",
                message = message,
                badgeText = badge,
                isHighlighted = true
            )
        }

        // 0b. Pending / Failed UPI alert if present
        if (failedCount > 0 || pendingCount > 0) {
            val parts = buildList {
                if (pendingCount > 0) add("$pendingCount pending")
                if (failedCount > 0) add("$failedCount failed")
            }
            list += SpendingInsight(
                id = "status_alert",
                title = "Non-settled transactions excluded from spend",
                message = "${parts.joinToString(" and ")} transaction(s) recorded in Activity and excluded from debited spend totals.",
                badgeText = "Status Alert"
            )
        }

        // 1. Micro-spend / UPI snack leak observation
        if (upiMicroCount >= 3) {
            val pct = if (totalSpent > 0) ((upiMicroTotal / totalSpent) * 100).roundToInt() else 0
            list += SpendingInsight(
                id = "upi_micro",
                title = "Small UPI spends add up quietly",
                message = "$upiMicroCount quick UPI payments under $thresholdText totaled ${currency.format(upiMicroTotal)} ($pct% of your spend).",
                badgeText = "Micro-Leaks",
                isHighlighted = list.isEmpty()
            )
        } else if (microCount > 0) {
            list += SpendingInsight(
                id = "micro_share",
                title = "Micro-spend footprint",
                message = "$microCount purchases under $thresholdText make up ${microSharePercent.roundToInt()}% (${currency.format(microTotal)}) of your total.",
                badgeText = "Micro-Spends",
                isHighlighted = list.isEmpty()
            )
        }

        // 2. Today's spending pulse
        if (todayCount > 0 && todaySpent > 0.0) {
            list += SpendingInsight(
                id = "today_pulse",
                title = "Today's spending activity",
                message = "$todayCount settled payment(s) today totaling ${currency.format(todaySpent)}.",
                badgeText = "Today"
            )
        }

        // 3. Weekend vs Weekday observation
        if (split.weekendCount > 0 && split.weekdayCount > 0) {
            val ratio = if (split.weekdayDailyAvg > 0.0) split.weekendDailyAvg / split.weekdayDailyAvg else 0.0
            val message = when {
                ratio >= 1.35 -> "Weekend days average ${currency.format(split.weekendDailyAvg)}/day vs ${currency.format(split.weekdayDailyAvg)}/day on weekdays (${String.format(java.util.Locale.US, "%.1f", ratio)}x higher)."
                ratio <= 0.75 -> "Your weekdays carry more spend (${currency.format(split.weekdayDailyAvg)}/day) than weekends (${currency.format(split.weekendDailyAvg)}/day)."
                else -> "Your daily spend stays steady across weekdays (${currency.format(split.weekdayDailyAvg)}/day) and weekends (${currency.format(split.weekendDailyAvg)}/day)."
            }
            list += SpendingInsight(
                id = "weekend_split",
                title = "Weekday vs. weekend rhythm",
                message = message,
                badgeText = "Rhythm"
            )
        }

        // 4. Dominant category observation
        if (topCategory != null) {
            list += SpendingInsight(
                id = "top_cat",
                title = "${topCategory.label} leads spending",
                message = "${topCategory.sharePercent.roundToInt()}% of your spend (${currency.format(topCategory.amount)}) went to ${topCategory.label} across ${topCategory.count} entries.",
                badgeText = "Top Driver"
            )
        }

        // 5. Period trend or Payment habit
        if (periodDeltaPercent != null && abs(periodDeltaPercent) >= 3.0) {
            val direction = if (periodDeltaPercent > 0) "up" else "down"
            list += SpendingInsight(
                id = "week_delta",
                title = "7-day pace shift",
                message = "Spending over the last 7 days is $direction ${abs(periodDeltaPercent).roundToInt()}% compared to the prior 7-day window.",
                badgeText = "7D Pace"
            )
        } else {
            val topMode = paymentSplit.firstOrNull { it.count > 0 }
            if (topMode != null && totalCount > 0) {
                val countShare = ((topMode.count.toDouble() / totalCount) * 100).roundToInt()
                list += SpendingInsight(
                    id = "mode_habit",
                    title = "${topMode.mode.displayName} is your go-to rail",
                    message = "$countShare% of your logged transactions (${topMode.count} of $totalCount) were paid via ${topMode.mode.displayName}.",
                    badgeText = "Payment Mode"
                )
            }
        }

        return list
    }
}
