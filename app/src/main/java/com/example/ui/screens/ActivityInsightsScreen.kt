package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExpenseEntity
import com.example.data.local.ReceiptEntity
import com.example.data.receipt.ReceiptStorageHelper
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.PaymentMode
import com.example.domain.model.TransactionStatus
import com.example.ui.DateFilterPreset
import com.example.ui.SpendSenseUiState
import com.example.ui.components.EmptyExpensesState
import com.example.ui.components.ObsidianCard
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalHighlight
import com.example.ui.theme.CharcoalInput
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBorderStrong
import com.example.ui.theme.CrimsonMutedSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoseVivid
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ActivityInsightsScreen(
    uiState: SpendSenseUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategoryFilter: (ExpenseCategory?) -> Unit,
    onSelectCustomCategoryFilter: (String?) -> Unit = {},
    onSelectPaymentModeFilter: (PaymentMode?) -> Unit,
    onSelectStatusFilter: (TransactionStatus?) -> Unit,
    onSelectDateFilter: (DateFilterPreset, Long?) -> Unit,
    onToggleSortOrder: () -> Unit,
    onClearFilters: () -> Unit,
    onSelectExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onOpenUploadReceipt: () -> Unit,
    onViewReceipt: (ReceiptEntity) -> Unit,
    onDownloadReceipt: (ReceiptEntity) -> Unit,
    onOpenExportCsv: () -> Unit,
    onOpenExportPdf: () -> Unit,
    onOpenDataSheet: () -> Unit,
    onNavigateToLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.currency
    val analytics = uiState.analytics
    val filter = uiState.filterState
    val receiptsById = remember(uiState.receipts) { uiState.receipts.associateBy { it.id } }
    val receiptsByExpenseId = remember(uiState.receipts) {
        uiState.receipts.filter { it.expenseId.isNotBlank() }.associateBy { it.expenseId }
    }

    var expensePendingDelete by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showFilterDatePicker by remember { mutableStateOf(false) }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Activity & Insights",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${uiState.filteredExpenses.size} of ${uiState.allExpenses.size} transactions · ${uiState.receipts.size} receipts",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onOpenDataSheet,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CharcoalElevated)
                            .border(1.dp, CrimsonBorder, RoundedCornerShape(12.dp))
                            .testTag("activity_export_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = stringResource(R.string.cd_data_menu),
                            tint = RoseSoft
                        )
                    }
                }
            }

            // Functional Activity Action Buttons: + Add Expense, Upload Receipt, Download CSV, Download PDF Report
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onNavigateToLog,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("activity_add_expense_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Add Expense")
                    }

                    ActionPillButton(
                        label = "Upload Receipt",
                        icon = Icons.Rounded.UploadFile,
                        onClick = onOpenUploadReceipt,
                        testTag = "activity_upload_receipt_button"
                    )

                    ActionPillButton(
                        label = "Download CSV",
                        icon = Icons.Rounded.TableChart,
                        enabled = uiState.allExpenses.isNotEmpty(),
                        onClick = onOpenExportCsv,
                        testTag = "activity_download_csv_button"
                    )

                    ActionPillButton(
                        label = "Download PDF Report",
                        icon = Icons.Rounded.PictureAsPdf,
                        enabled = uiState.allExpenses.isNotEmpty(),
                        onClick = onOpenExportPdf,
                        testTag = "activity_download_pdf_button"
                    )
                }
            }

            if (uiState.allExpenses.isEmpty() && !uiState.isLoading) {
                item {
                    EmptyExpensesState(
                        onLogFirst = onNavigateToLog,
                        onUploadReceipt = onOpenUploadReceipt
                    )
                }
            } else if (uiState.allExpenses.isNotEmpty()) {
                // Micro-Spending Habit Card
                item {
                    ObsidianCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("highlighted_micro_habit_card"),
                        highlighted = true
                    ) {
                        val threshold = currency.format(analytics.microThresholdUsed)
                        val monthlyProjection = if (analytics.activeDaySpan > 0) {
                            (analytics.microSpendTotal / analytics.activeDaySpan) * 30.0
                        } else {
                            0.0
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(CrimsonPrimary.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = RoseVivid,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Micro-Spending Habit",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = "${analytics.microSpendSharePercent.roundToInt()}% share",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoseVivid
                                )
                            }

                            Text(
                                text = "${analytics.microSpendCount} purchases under $threshold add up to ${currency.format(analytics.microSpendTotal)} (${analytics.upiMicroSpendCount} via UPI).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CrimsonMutedSurface)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "30-day micro-spend pace",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoseSoft
                                )
                                Text(
                                    text = "~${currency.format(monthlyProjection)}/mo",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                // Weekday vs. Weekend Breakdown Card
                item {
                    val split = analytics.weekdayWeekendSplit
                    ObsidianCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weekday_weekend_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Weekend,
                                    contentDescription = null,
                                    tint = RoseSoft,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Weekday vs. Weekend Rhythm",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SplitMetricBox(
                                    title = "Weekdays (Mon–Fri)",
                                    dailyAvg = "${currency.format(split.weekdayDailyAvg)}/day",
                                    totalInfo = "${currency.format(split.weekdayTotal)} · ${split.weekdayCount} txns",
                                    accentColor = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                SplitMetricBox(
                                    title = "Weekends (Sat–Sun)",
                                    dailyAvg = "${currency.format(split.weekendDailyAvg)}/day",
                                    totalInfo = "${currency.format(split.weekendTotal)} · ${split.weekendCount} txns",
                                    accentColor = RoseVivid,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val weekendFraction = (split.weekendSharePercent / 100.0).toFloat().coerceIn(0f, 1f)
                            val weekdayFraction = (1f - weekendFraction).coerceIn(0f, 1f)
                            if (split.weekdayTotal + split.weekendTotal > 0.0) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CharcoalHighlight)
                                ) {
                                    if (weekdayFraction > 0.01f) {
                                        Box(
                                            modifier = Modifier
                                                .weight(weekdayFraction)
                                                .height(8.dp)
                                                .background(TextMuted)
                                        )
                                    }
                                    if (weekendFraction > 0.01f) {
                                        Box(
                                            modifier = Modifier
                                                .weight(weekendFraction)
                                                .height(8.dp)
                                                .background(RoseVivid)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Search, Sort, Date, Status, Mode, & Category Filters
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = filter.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = "Search merchant, UPI ID, note, receipt, category...",
                                    color = TextMuted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                            },
                            trailingIcon = {
                                if (filter.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CharcoalInput,
                                unfocusedContainerColor = CharcoalInput,
                                focusedBorderColor = RoseVivid,
                                unfocusedBorderColor = CrimsonBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = RoseVivid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("activity_search_input")
                        )

                        // Row 1: Sort + Date Filters + Reset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (filter.hasActiveFilters) {
                                FilterChip(
                                    selected = false,
                                    onClick = onClearFilters,
                                    label = { Text("Reset") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = CrimsonMutedSurface,
                                        labelColor = RoseSoft,
                                        iconColor = RoseSoft
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = false,
                                        borderColor = CrimsonBorderStrong
                                    ),
                                    modifier = Modifier.testTag("clear_filters_chip")
                                )
                            }

                            FilterChip(
                                selected = true,
                                onClick = onToggleSortOrder,
                                label = { Text(filter.sortOrder.label) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                colors = activityChipColors(),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = true,
                                    borderColor = CrimsonBorder,
                                    selectedBorderColor = CrimsonBorderStrong
                                ),
                                modifier = Modifier.testTag("sort_order_chip")
                            )

                            DateFilterPreset.entries.forEach { preset ->
                                val selected = filter.dateFilter == preset
                                val label = if (preset == DateFilterPreset.CUSTOM && selected && filter.customDateEpochDay != null) {
                                    DateUtils.formatDisplayDate(filter.customDateEpochDay)
                                } else {
                                    preset.label
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (preset == DateFilterPreset.CUSTOM) {
                                            showFilterDatePicker = true
                                        } else {
                                            onSelectDateFilter(preset, null)
                                        }
                                    },
                                    label = { Text(label) },
                                    colors = activityChipColors(),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = SubtleBorder,
                                        selectedBorderColor = RoseVivid
                                    ),
                                    modifier = Modifier.testTag("filter_date_${preset.name}")
                                )
                            }
                        }

                        // Row 2: Payment Mode, Status, and Category Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PaymentMode.entries.forEach { mode ->
                                val selected = filter.selectedPaymentMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectPaymentModeFilter(mode) },
                                    label = { Text(mode.displayName) },
                                    colors = activityChipColors(),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = SubtleBorder,
                                        selectedBorderColor = RoseVivid
                                    ),
                                    modifier = Modifier.testTag("filter_mode_${mode.name}")
                                )
                            }

                            TransactionStatus.entries.forEach { status ->
                                val selected = filter.selectedStatus == status
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectStatusFilter(status) },
                                    label = { Text(status.displayName) },
                                    colors = activityChipColors(),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = SubtleBorder,
                                        selectedBorderColor = RoseVivid
                                    ),
                                    modifier = Modifier.testTag("filter_status_${status.name}")
                                )
                            }

                            ExpenseCategory.entries.forEach { category ->
                                val selected = filter.selectedCustomCategory == null && filter.selectedCategory == category
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectCategoryFilter(category) },
                                    label = { Text(category.shortName) },
                                    colors = activityChipColors(),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = SubtleBorder,
                                        selectedBorderColor = RoseVivid
                                    ),
                                    modifier = Modifier.testTag("filter_category_${category.name}")
                                )
                            }

                            uiState.customCategories.forEach { customLabel ->
                                val selected = filter.selectedCustomCategory.equals(customLabel, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectCustomCategoryFilter(customLabel) },
                                    label = { Text(customLabel) },
                                    colors = activityChipColors(),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = SubtleBorder,
                                        selectedBorderColor = RoseVivid
                                    ),
                                    modifier = Modifier.testTag("filter_custom_cat_${customLabel.lowercase().replace(" ", "_")}")
                                )
                            }
                        }
                    }
                }

                if (uiState.filteredExpenses.isEmpty()) {
                    item {
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No matching transactions",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Try clearing your search keyword or active filter chips.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                OutlinedButton(
                                    onClick = onClearFilters,
                                    border = BorderStroke(1.dp, CrimsonBorderStrong),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft)
                                ) {
                                    Text("Clear Filters")
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.filteredExpenses,
                        key = { it.id }
                    ) { expense ->
                        val linkedReceipt = receiptsById[expense.receiptId] ?: receiptsByExpenseId[expense.id]
                        ExpenseTransactionRow(
                            expense = expense,
                            linkedReceipt = linkedReceipt,
                            currency = currency,
                            microThreshold = analytics.microThresholdUsed,
                            onSelect = { onSelectExpense(expense) },
                            onViewReceipt = { receipt -> onViewReceipt(receipt) },
                            onRequestDelete = { expensePendingDelete = expense }
                        )
                    }
                }
            }

            // Stored Receipts & Bills Vault
            if (uiState.receipts.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Uploaded Bills & Receipts (${uiState.receipts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                items(
                    items = uiState.receipts,
                    key = { "vault_${it.id}" }
                ) { receipt ->
                    ReceiptVaultRow(
                        receipt = receipt,
                        currency = currency,
                        onView = { onViewReceipt(receipt) },
                        onDownload = { onDownloadReceipt(receipt) }
                    )
                }
            }
        }
    }

    expensePendingDelete?.let { target ->
        val converted = currency.convertFrom(target.amount, target.currencyCode)
        AlertDialog(
            onDismissRequest = { expensePendingDelete = null },
            containerColor = CharcoalElevated,
            title = { Text("Delete Transaction?", color = TextPrimary) },
            text = {
                Text(
                    "Remove \"${target.displayTitle}\" (${currency.format(converted)}) from your expenses?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        expensePendingDelete = null
                        onDeleteExpense(target)
                    }
                ) {
                    Text("Delete", color = RoseVivid, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { expensePendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showFilterDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localEpochDayToUtcMillis(
                filter.customDateEpochDay ?: DateUtils.todayEpochDay()
            )
        )
        DatePickerDialog(
            onDismissRequest = { showFilterDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onSelectDateFilter(DateFilterPreset.CUSTOM, DateUtils.utcMillisToLocalEpochDay(millis))
                        }
                        showFilterDatePicker = false
                    }
                ) {
                    Text("Apply", color = RoseVivid)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFilterDatePicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = CharcoalCard)
        ) {
            DatePicker(
                state = pickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = CharcoalCard,
                    titleContentColor = TextPrimary,
                    headlineContentColor = TextPrimary,
                    weekdayContentColor = TextSecondary,
                    subheadContentColor = TextSecondary,
                    dayContentColor = TextPrimary,
                    selectedDayContainerColor = CrimsonPrimary,
                    selectedDayContentColor = Color.White,
                    todayContentColor = RoseVivid,
                    todayDateBorderColor = RoseVivid
                )
            )
        }
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        border = BorderStroke(1.dp, if (enabled) CrimsonBorderStrong else SubtleBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CharcoalElevated,
            contentColor = TextPrimary,
            disabledContentColor = TextMuted
        ),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = if (enabled) RoseSoft else TextMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun activityChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = CharcoalInput,
    labelColor = TextSecondary,
    iconColor = RoseSoft,
    selectedContainerColor = CrimsonMutedSurface,
    selectedLabelColor = RoseSoft
)

@Composable
private fun SplitMetricBox(
    title: String,
    dailyAvg: String,
    totalInfo: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CharcoalHighlight)
            .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = dailyAvg,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (accentColor == RoseVivid) RoseVivid else TextPrimary
        )
        Text(
            text = totalInfo,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExpenseTransactionRow(
    expense: ExpenseEntity,
    linkedReceipt: ReceiptEntity?,
    currency: CurrencyCode,
    microThreshold: Double,
    onSelect: () -> Unit,
    onViewReceipt: (ReceiptEntity) -> Unit,
    onRequestDelete: () -> Unit
) {
    val convertedAmount = currency.convertFrom(expense.amount, expense.currencyCode)
    val isMicro = expense.status == TransactionStatus.SUCCESS && convertedAmount > 0.0 && convertedAmount < microThreshold
    val statusColor = when (expense.status) {
        TransactionStatus.SUCCESS -> EmeraldPositive
        TransactionStatus.PENDING -> AmberCaution
        TransactionStatus.FAILED -> RoseVivid
    }
    val statusBg = when (expense.status) {
        TransactionStatus.SUCCESS -> EmeraldSurface
        TransactionStatus.PENDING -> AmberSurface
        TransactionStatus.FAILED -> CrimsonMutedSurface
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            value == SwipeToDismissBoxValue.EndToStart
        }
    )

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onRequestDelete()
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CrimsonPrimary)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_expense),
                    tint = Color.White
                )
            }
        }
    ) {
        ObsidianCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect)
                .testTag("expense_row_${expense.id}"),
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val categoryAccent = if (expense.category == ExpenseCategory.OTHER_CUSTOM &&
                    expense.customCategoryName.isNotBlank()
                ) {
                    ExpenseCategory.customAccentColor(expense.customCategoryName)
                } else {
                    expense.category.accentColor
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(categoryAccent.copy(alpha = 0.16f))
                        .border(
                            1.dp,
                            categoryAccent.copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = expense.category.icon,
                        contentDescription = null,
                        tint = categoryAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = expense.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "${DateUtils.formatRelativeDate(expense.dateEpochDay)} · ${DateUtils.formatTime(expense.timeMinutes)} · ${expense.effectiveCategoryShortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MetaBadge(
                            text = expense.paymentMode.displayName,
                            textColor = RoseSoft,
                            bgColor = CrimsonMutedSurface
                        )
                        MetaBadge(
                            text = expense.status.displayName,
                            textColor = statusColor,
                            bgColor = statusBg
                        )
                        if (expense.upiTransactionId.isNotBlank()) {
                            MetaBadge(
                                text = "ID: ${expense.upiTransactionId.take(14)}",
                                textColor = TextSecondary,
                                bgColor = CharcoalHighlight
                            )
                        }
                        if (isMicro) {
                            MetaBadge(
                                text = "Micro",
                                textColor = RoseSoft,
                                bgColor = CrimsonMutedSurface
                            )
                        }
                        if (linkedReceipt != null) {
                            Surface(
                                onClick = { onViewReceipt(linkedReceipt) },
                                shape = RoundedCornerShape(4.dp),
                                color = CharcoalHighlight,
                                border = BorderStroke(1.dp, CrimsonBorderStrong)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                        contentDescription = "View receipt",
                                        tint = RoseSoft,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Receipt",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoseSoft
                                    )
                                }
                            }
                        } else if (expense.hasReceipt) {
                            MetaBadge(
                                text = expense.receiptFileName.ifBlank { "Receipt" }.take(14),
                                textColor = RoseSoft,
                                bgColor = CharcoalHighlight
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = currency.format(convertedAmount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (expense.status == TransactionStatus.FAILED) TextMuted else TextPrimary
                )

                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_expense_${expense.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_expense),
                        tint = TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiptVaultRow(
    receipt: ReceiptEntity,
    currency: CurrencyCode,
    onView: () -> Unit,
    onDownload: () -> Unit
) {
    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onView)
            .testTag("receipt_vault_row_${receipt.id}"),
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CrimsonMutedSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (receipt.isPdf) Icons.Rounded.PictureAsPdf else Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = RoseVivid,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = receipt.merchantName.ifBlank { receipt.fileName },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val amtStr = if (receipt.amount > 0.0) {
                    " · ${currency.format(currency.convertFrom(receipt.amount, receipt.currencyCode))}"
                } else {
                    ""
                }
                Text(
                    text = "${receipt.fileExtension.uppercase()} · ${ReceiptStorageHelper.formatFileSize(receipt.sizeBytes)}$amtStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDownload,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Download receipt",
                    tint = RoseSoft,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun MetaBadge(
    text: String,
    textColor: Color,
    bgColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF08080A)
@Composable
private fun ActivityInsightsScreenPreview() {
    com.example.ui.theme.SpendSenseTheme {
        ActivityInsightsScreen(
            uiState = SpendSenseUiState(
                isLoading = false,
                currency = CurrencyCode.INR,
                allExpenses = emptyList(),
                filteredExpenses = emptyList()
            ),
            onSearchQueryChange = {},
            onSelectCategoryFilter = {},
            onSelectCustomCategoryFilter = {},
            onSelectPaymentModeFilter = {},
            onSelectStatusFilter = {},
            onSelectDateFilter = { _, _ -> },
            onToggleSortOrder = {},
            onClearFilters = {},
            onSelectExpense = {},
            onDeleteExpense = {},
            onOpenUploadReceipt = {},
            onViewReceipt = {},
            onDownloadReceipt = {},
            onOpenExportCsv = {},
            onOpenExportPdf = {},
            onOpenDataSheet = {},
            onNavigateToLog = {}
        )
    }
}
