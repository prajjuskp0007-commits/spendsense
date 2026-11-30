package com.example.domain.analytics

import com.example.domain.model.AlertThresholdLevel
import com.example.domain.model.BudgetThresholdAlert
import com.example.domain.model.CurrencyCode
import com.example.domain.model.ParentLink
import kotlin.math.roundToInt

object ParentalAlertCalculator {

    fun computeAlerts(
        monthlySpent: Double,
        categoryTotals: Map<String, Double>,
        monthlyLimit: Double,
        categoryLimits: Map<String, Double>,
        currency: CurrencyCode,
        alertsEnabled: Boolean
    ): List<BudgetThresholdAlert> {
        if (!alertsEnabled) return emptyList()
        val alerts = mutableListOf<BudgetThresholdAlert>()

        if (monthlyLimit > 0.0) {
            val pct = (monthlySpent / monthlyLimit) * 100.0
            resolveThreshold(pct)?.let { level ->
                val pctInt = pct.roundToInt()
                val msg = if (level == AlertThresholdLevel.HUNDRED_PERCENT) {
                    "Monthly spending reached ${currency.format(monthlySpent)} ($pctInt% of ${currency.format(monthlyLimit)} limit)."
                } else {
                    "Monthly spending hit $pctInt% (${currency.format(monthlySpent)} of ${currency.format(monthlyLimit)} limit)."
                }
                alerts += BudgetThresholdAlert(
                    id = "monthly_${level.percent}",
                    scopeLabel = "Monthly Limit",
                    thresholdLevel = level,
                    usedPercent = pct,
                    spentAmount = monthlySpent,
                    limitAmount = monthlyLimit,
                    currencyCode = currency.code,
                    message = msg
                )
            }
        }

        categoryLimits.entries
            .filter { it.value > 0.0 }
            .sortedBy { it.key.lowercase() }
            .forEach { (categoryLabel, limit) ->
                val spent = categoryTotals.entries.firstOrNull {
                    it.key.equals(categoryLabel, ignoreCase = true)
                }?.value ?: 0.0
                val pct = (spent / limit) * 100.0
                resolveThreshold(pct)?.let { level ->
                    val pctInt = pct.roundToInt()
                    val msg = if (level == AlertThresholdLevel.HUNDRED_PERCENT) {
                        "$categoryLabel spending reached ${currency.format(spent)} ($pctInt% of ${currency.format(limit)} limit)."
                    } else {
                        "$categoryLabel spending hit $pctInt% (${currency.format(spent)} of ${currency.format(limit)} limit)."
                    }
                    alerts += BudgetThresholdAlert(
                        id = "cat_${categoryLabel.lowercase()}_${level.percent}",
                        scopeLabel = categoryLabel,
                        thresholdLevel = level,
                        usedPercent = pct,
                        spentAmount = spent,
                        limitAmount = limit,
                        currencyCode = currency.code,
                        message = msg
                    )
                }
            }

        return alerts.sortedWith(
            compareByDescending<BudgetThresholdAlert> { it.thresholdLevel.percent }
                .thenByDescending { it.usedPercent }
        )
    }

    fun computeAlertsForLink(
        link: ParentLink,
        displayCurrency: CurrencyCode = CurrencyCode.fromCode(link.limitCurrencyCode)
    ): List<BudgetThresholdAlert> {
        val convertedMonthlyLimit = displayCurrency.convertFrom(link.monthlyLimit, link.limitCurrencyCode)
        val convertedCategoryLimits = link.categoryLimits.mapValues { (_, amt) ->
            displayCurrency.convertFrom(amt, link.limitCurrencyCode)
        }
        val convertedMonthlySpent = displayCurrency.convertFrom(link.summaryMonthlySpent, link.limitCurrencyCode)
        val convertedCategoryTotals = link.summaryCategoryTotals.mapValues { (_, amt) ->
            displayCurrency.convertFrom(amt, link.limitCurrencyCode)
        }
        return computeAlerts(
            monthlySpent = convertedMonthlySpent,
            categoryTotals = convertedCategoryTotals,
            monthlyLimit = convertedMonthlyLimit,
            categoryLimits = convertedCategoryLimits,
            currency = displayCurrency,
            alertsEnabled = link.alertsEnabled
        )
    }

    private fun resolveThreshold(usedPercent: Double): AlertThresholdLevel? {
        return when {
            usedPercent >= 100.0 -> AlertThresholdLevel.HUNDRED_PERCENT
            usedPercent >= 80.0 -> AlertThresholdLevel.EIGHTY_PERCENT
            usedPercent >= 50.0 -> AlertThresholdLevel.FIFTY_PERCENT
            else -> null
        }
    }
}
