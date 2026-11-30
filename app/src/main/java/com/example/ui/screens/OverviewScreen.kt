package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.domain.analytics.SpendingInsight
import com.example.domain.model.AlertThresholdLevel
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.TransactionStatus
import com.example.ui.SpendSenseUiState
import com.example.ui.components.CategoryBreakdownChart
import com.example.ui.components.EmptyExpensesState
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SpendSenseHeader
import com.example.ui.components.SpendingTrendChart
import com.example.ui.components.WeeklySpendingChart
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.CharcoalHighlight
import com.example.ui.theme.CrimsonBorderStrong
import com.example.ui.theme.CrimsonMutedSurface
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoseVivid
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun OverviewScreen(
    uiState: SpendSenseUiState,
    onSelectCurrency: (CurrencyCode) -> Unit,
    onOpenDataSheet: () -> Unit,
    onNavigateToLog: () -> Unit,
    onNavigateToActivity: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onOpenParentalControl: () -> Unit = onNavigateToProfile,
    onSelectTransaction: (ExpenseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val analytics = uiState.analytics
    val currency = uiState.currency
    val parental = uiState.parentalControl
    val parentalBadge = when {
        parental.studentLink != null -> if (parental.studentAlerts.isNotEmpty()) {
            "Parent Linked · ${parental.studentAlerts.size} Alert" + if (parental.studentAlerts.size > 1) "s" else ""
        } else {
            "Parent Linked"
        }
        parental.linkedStudentsAsParent.isNotEmpty() -> "Parent Mode (${parental.linkedStudentsAsParent.size})"
        else -> null
    }
    val recentTransactions = uiState.allExpenses
        .sortedWith(
            compareByDescending<ExpenseEntity> { it.dateEpochDay }
                .thenByDescending { it.timeMinutes }
                .thenByDescending { it.createdAtMillis }
        )
        .take(4)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SpendSenseHeader(
                    userProfile = uiState.userProfile,
                    currency = currency,
                    parentalBadgeLabel = parentalBadge,
                    onSelectCurrency = onSelectCurrency,
                    onOpenDataSheet = onOpenDataSheet,
                    onNavigateToProfile = onNavigateToProfile,
                    onOpenParentalControl = onOpenParentalControl
                )
            }

            if (parental.studentAlerts.isNotEmpty()) {
                item {
                    val topAlert = parental.studentAlerts.first()
                    val isSevere = topAlert.thresholdLevel == AlertThresholdLevel.HUNDRED_PERCENT
                    Surface(
                        onClick = onOpenParentalControl,
                        color = if (isSevere) CrimsonMutedSurface else AmberSurface,
                        border = BorderStroke(1.dp, if (isSevere) RoseVivid else AmberCaution),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overview_parental_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (isSevere) RoseVivid else AmberCaution,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Parental Limit Alert · ${topAlert.scopeLabel} (${topAlert.thresholdLevel.label})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = topAlert.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.allExpenses.isEmpty() && uiState.isLoading) {
                item {
                    ObsidianCard(
                        modifier = Modifier.fillMaxWidth(),
                        highlighted = true
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = RoseVivid,
                                strokeWidth = 2.5.dp
                            )
                            Column {
                                Text(
                                    text = "Syncing SpendSense Cloud",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Loading your student profile and expense history...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                val allowance = analytics.monthlyAllowance
                val allowancePct = analytics.allowanceUsedPercent
                if (allowance != null && allowancePct != null) {
                    item {
                        AllowanceAwarenessCard(
                            spentMonth = analytics.monthlySpent,
                            allowance = allowance,
                            usedPercent = allowancePct,
                            currency = currency,
                            onEditAllowance = onNavigateToProfile
                        )
                    }
                }

                // Primary KPI Grid: Total, Today, Monthly, Budget Remaining / Daily Average
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TotalSpentKpiCard(
                                totalFormatted = currency.format(analytics.totalSpent),
                                totalCount = analytics.successfulCount,
                                periodDeltaPercent = analytics.periodDeltaPercent,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_total_spent")
                            )

                            SimpleKpiCard(
                                label = "Today's Spending",
                                value = currency.format(analytics.todaySpent),
                                subtitle = "${analytics.todayCount} settled today",
                                icon = Icons.Rounded.Today,
                                iconTint = RoseVivid,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_today_spending")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SimpleKpiCard(
                                label = "Monthly Spending",
                                value = currency.format(analytics.monthlySpent),
                                subtitle = "This calendar month",
                                icon = Icons.Rounded.CalendarMonth,
                                iconTint = RoseSoft,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_monthly_spending")
                            )

                            val budgetRemaining = analytics.budgetRemaining
                            if (budgetRemaining != null) {
                                SimpleKpiCard(
                                    label = "Budget Remaining",
                                    value = if (budgetRemaining >= 0.0) {
                                        currency.format(budgetRemaining)
                                    } else {
                                        "-${currency.format(abs(budgetRemaining))}"
                                    },
                                    subtitle = if (budgetRemaining >= 0.0) {
                                        "Of ${currency.format(analytics.monthlyAllowance ?: 0.0)} limit"
                                    } else {
                                        "Over monthly budget"
                                    },
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    iconTint = if (budgetRemaining >= 0.0) EmeraldPositive else RoseVivid,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onNavigateToProfile)
                                        .testTag("kpi_budget_remaining")
                                )
                            } else {
                                SimpleKpiCard(
                                    label = "Budget Remaining",
                                    value = "Set Budget",
                                    subtitle = "Tap Profile to configure",
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    iconTint = TextSecondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onNavigateToProfile)
                                        .testTag("kpi_budget_remaining")
                                )
                            }
                        }

                        // Secondary Awareness KPI Row: Daily Avg, Micro-Spends, Top Category
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SimpleKpiCard(
                                label = "Daily Avg",
                                value = currency.formatCompact(analytics.dailyAverage),
                                subtitle = "${analytics.activeDaySpan}d window",
                                icon = Icons.Rounded.CalendarToday,
                                iconTint = RoseSoft,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_daily_average")
                            )

                            SimpleKpiCard(
                                label = "Micro-Spends",
                                value = "${analytics.microSpendSharePercent.roundToInt()}%",
                                subtitle = "${analytics.microSpendCount} < ${currency.formatCompact(analytics.microThresholdUsed)}",
                                icon = Icons.Rounded.Bolt,
                                iconTint = RoseVivid,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_micro_spends")
                            )

                            val topCat = analytics.topCategory
                            SimpleKpiCard(
                                label = "Top Category",
                                value = topCat?.shortLabel ?: "—",
                                subtitle = if (topCat != null) "${topCat.sharePercent.roundToInt()}% share" else "No entries",
                                icon = topCat?.icon ?: Icons.Rounded.Category,
                                iconTint = topCat?.accentColor ?: TextSecondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_top_category")
                            )
                        }
                    }
                }

                if (uiState.allExpenses.isEmpty()) {
                    item {
                        EmptyExpensesState(
                            onLogFirst = onNavigateToLog
                        )
                    }

                    item {
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "14-Day Spending Trend",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Zero spending recorded yet. Your daily spending curve will appear as you log real expenses.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }

                    item {
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Category Breakdown",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "0% across categories until your first expense is recorded.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                } else {
                    // Daily Spending Trend Chart
                    item {
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            SpendingTrendChart(
                                points = analytics.dailyTrend,
                                currency = currency
                            )
                        }
                    }

                    // Weekly Spending Chart
                    item {
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            WeeklySpendingChart(
                                points = analytics.weeklyTrend,
                                currency = currency
                            )
                        }
                    }

                    // Category Breakdown Chart
                    item {
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            CategoryBreakdownChart(
                                items = analytics.categoryBreakdown,
                                totalSpent = analytics.totalSpent,
                                currency = currency
                            )
                        }
                    }

                    // Recent Transactions Section
                    item {
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recent Transactions",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    TextButton(onClick = onNavigateToActivity) {
                                        Text("View All", color = RoseSoft)
                                    }
                                }

                                recentTransactions.forEachIndexed { idx, expense ->
                                    val converted = currency.convertFrom(expense.amount, expense.currencyCode)
                                    val catColor = if (expense.category == ExpenseCategory.OTHER_CUSTOM &&
                                        expense.customCategoryName.isNotBlank()
                                    ) {
                                        ExpenseCategory.customAccentColor(expense.customCategoryName)
                                    } else {
                                        expense.category.accentColor
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSelectTransaction(expense) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(catColor.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = expense.category.icon,
                                                contentDescription = null,
                                                tint = catColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = expense.displayTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "${DateUtils.formatRelativeDate(expense.dateEpochDay)} · ${expense.effectiveCategoryShortLabel}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextMuted
                                                )
                                                Text(
                                                    text = expense.paymentMode.displayName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RoseSoft
                                                )
                                                if (expense.hasReceipt) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                                        contentDescription = "Receipt attached",
                                                        tint = RoseSoft,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = currency.format(converted),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (expense.status == TransactionStatus.FAILED) TextMuted else TextPrimary
                                            )
                                            if (expense.status != TransactionStatus.SUCCESS) {
                                                Text(
                                                    text = expense.status.displayName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (expense.status == TransactionStatus.PENDING) AmberCaution else RoseVivid
                                                )
                                            }
                                        }
                                    }
                                    if (idx < recentTransactions.lastIndex) {
                                        HorizontalDivider(color = SubtleBorder)
                                    }
                                }
                            }
                        }
                    }

                    // Smart Spending Insights & Alerts
                    if (analytics.insights.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = RoseVivid,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Spending Alerts & Insights",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }

                                analytics.insights.forEach { insight ->
                                    InsightCard(insight = insight)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllowanceAwarenessCard(
    spentMonth: Double,
    allowance: Double,
    usedPercent: Double,
    currency: CurrencyCode,
    onEditAllowance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pctInt = usedPercent.roundToInt()
    val remaining = allowance - spentMonth
    val barColor = when {
        usedPercent >= 95.0 -> RoseVivid
        usedPercent >= 75.0 -> AmberCaution
        else -> EmeraldPositive
    }
    val animatedProgress by animateFloatAsState(
        targetValue = (usedPercent / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "allowance_progress"
    )

    ObsidianCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEditAllowance)
            .testTag("kpi_allowance_awareness"),
        highlighted = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = barColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Monthly Budget Awareness",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                Text(
                    text = "$pctInt% used",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
            }

            Text(
                text = "You've used $pctInt% of your ${currency.format(allowance)} monthly allowance",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = barColor,
                trackColor = CharcoalHighlight
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Month spend: ${currency.format(spentMonth)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = if (remaining >= 0.0) {
                        "${currency.format(remaining)} remaining"
                    } else {
                        "${currency.format(abs(remaining))} above reference"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (remaining >= 0.0) TextSecondary else RoseSoft
                )
            }
        }
    }
}

@Composable
private fun TotalSpentKpiCard(
    totalFormatted: String,
    totalCount: Int,
    periodDeltaPercent: Double?,
    modifier: Modifier = Modifier
) {
    ObsidianCard(
        modifier = modifier,
        highlighted = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Spent",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = "$totalCount txns",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Text(
                text = totalFormatted,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (periodDeltaPercent != null) {
                val isUp = periodDeltaPercent > 0.0
                val badgeBg = if (isUp) CrimsonMutedSurface else EmeraldSurface
                val badgeTint = if (isUp) RoseVivid else EmeraldPositive
                val sign = if (isUp) "+" else "-"
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$sign${abs(periodDeltaPercent).roundToInt()}% vs prior 7d",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = "Settled expenses total",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SimpleKpiCard(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    ObsidianCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(CharcoalHighlight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InsightCard(
    insight: SpendingInsight,
    modifier: Modifier = Modifier
) {
    ObsidianCard(
        modifier = modifier.fillMaxWidth(),
        highlighted = insight.isHighlighted,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (insight.isHighlighted) CrimsonMutedSurface else CharcoalHighlight)
                        .border(
                            1.dp,
                            if (insight.isHighlighted) CrimsonBorderStrong else Color.Transparent,
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = insight.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (insight.isHighlighted) RoseSoft else TextSecondary
                    )
                }
            }
            Text(
                text = insight.message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF08080A)
@Composable
private fun OverviewScreenPreview() {
    val analytics = com.example.domain.analytics.AnalyticsCalculator.calculate(
        expenses = emptyList(),
        currency = CurrencyCode.INR,
        monthlyAllowanceOverride = 10000.0
    )
    com.example.ui.theme.SpendSenseTheme {
        OverviewScreen(
            uiState = SpendSenseUiState(
                isLoading = false,
                currency = CurrencyCode.INR,
                userProfile = com.example.domain.model.UserProfile(
                    fullName = "Aarav Sharma",
                    collegeName = "IIT Delhi",
                    monthlyAllowance = 10000.0,
                    hasCompletedOnboarding = true
                ),
                allExpenses = emptyList(),
                filteredExpenses = emptyList(),
                analytics = analytics
            ),
            onSelectCurrency = {},
            onOpenDataSheet = {},
            onNavigateToLog = {},
            onNavigateToActivity = {},
            onNavigateToProfile = {},
            onSelectTransaction = {}
        )
    }
}
