package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.CurrencyCode
import com.example.domain.model.QuickPreset
import com.example.domain.model.StudentQuickPresets
import com.example.ui.SpendSenseUiState
import com.example.ui.components.ObsidianCard
import com.example.ui.components.TransactionFormContent
import com.example.ui.components.TransactionFormSubmission
import com.example.ui.theme.CharcoalHighlight
import com.example.ui.theme.CrimsonBorderStrong
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoseVivid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogExpenseScreen(
    uiState: SpendSenseUiState,
    onSubmitTransaction: (TransactionFormSubmission, onComplete: (Boolean) -> Unit) -> Unit,
    onClearFormError: () -> Unit,
    onQuickPresetTap: (QuickPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.currency

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "Log Expense",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Record UPI debits, upload payment screenshots or bills, or tap a preset.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // One-tap Quick Presets
            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                highlighted = true
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = RoseVivid,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "One-Tap Student Presets",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudentQuickPresets.defaults.forEach { preset ->
                            val converted = currency.convertFrom(preset.defaultAmountInr, CurrencyCode.INR.code)
                            val cleanDisplay = if (currency == CurrencyCode.INR) {
                                currency.format(converted.roundToInt().toDouble().coerceAtLeast(1.0))
                            } else {
                                currency.format(((converted * 2.0).roundToInt() / 2.0).coerceAtLeast(0.5))
                            }
                            Surface(
                                onClick = { onQuickPresetTap(preset) },
                                shape = RoundedCornerShape(12.dp),
                                color = CharcoalHighlight,
                                border = BorderStroke(1.dp, CrimsonBorderStrong),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("preset_chip_${preset.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = preset.category.icon,
                                        contentDescription = null,
                                        tint = preset.category.accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${preset.label} · $cleanDisplay",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Full UPI / Expense Recording Card
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                TransactionFormContent(
                    currency = currency,
                    existingExpenses = uiState.allExpenses,
                    customCategories = uiState.customCategories,
                    isSaving = uiState.isSavingExpense,
                    serverError = uiState.expenseFormError,
                    onClearServerError = onClearFormError,
                    submitLabel = "Record Expense",
                    resetOnSuccess = true,
                    onSubmit = onSubmitTransaction
                )
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF08080A)
@Composable
private fun LogExpenseScreenPreview() {
    com.example.ui.theme.SpendSenseTheme {
        LogExpenseScreen(
            uiState = SpendSenseUiState(isLoading = false, currency = CurrencyCode.INR),
            onSubmitTransaction = { _, cb -> cb(true) },
            onClearFormError = {},
            onQuickPresetTap = {}
        )
    }
}
