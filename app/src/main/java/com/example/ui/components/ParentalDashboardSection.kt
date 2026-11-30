package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.ParentalAlertCalculator
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ParentLink
import com.example.ui.ParentalControlUiState
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalHighlight
import com.example.ui.theme.CharcoalInput
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBorderStrong
import com.example.ui.theme.CrimsonMutedSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoseVivid
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentDashboardSection(
    state: ParentalControlUiState,
    onLinkAsParent: (String) -> Unit,
    onSelectStudent: (String) -> Unit,
    onUpdateLimits: (
        link: ParentLink,
        monthlyLimit: Double,
        currency: CurrencyCode,
        categoryLimits: Map<String, Double>,
        alertsEnabled: Boolean
    ) -> Unit,
    onUnlink: (studentId: String) -> Unit,
    onClearError: () -> Unit
) {
    var inviteCodeInput by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }

    // Link Student Card
    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (state.linkedStudentsAsParent.isEmpty()) "Link Your Student's Account" else "Link Another Student",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            OutlinedTextField(
                value = inviteCodeInput,
                onValueChange = { raw ->
                    inviteCodeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(8)
                    if (codeError != null) codeError = null
                    onClearError()
                },
                label = { Text("8-Character Student Invitation Code") },
                placeholder = { Text("e.g., X7K9M2PQ") },
                isError = codeError != null,
                supportingText = codeError?.let { err -> { Text(err, color = RoseVivid) } },
                singleLine = true,
                enabled = !state.isBusy,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CharcoalInput,
                    unfocusedContainerColor = CharcoalInput,
                    focusedBorderColor = RoseVivid,
                    unfocusedBorderColor = SubtleBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = RoseVivid
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("parent_invite_code_input")
            )
            Button(
                onClick = {
                    val clean = inviteCodeInput.trim().uppercase()
                    if (clean.length != 8) {
                        codeError = "Enter the 8-character code shown on your student's device."
                        return@Button
                    }
                    onLinkAsParent(clean)
                    inviteCodeInput = ""
                },
                enabled = !state.isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("parent_link_submit_button")
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (state.isBusy) "Linking..." else "Link Student Account")
            }
        }
    }

    if (state.linkedStudentsAsParent.isEmpty()) return

    if (state.linkedStudentsAsParent.size > 1) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.linkedStudentsAsParent.forEach { student ->
                val selected = student.studentId == state.selectedLinkedStudentId
                FilterChip(
                    selected = selected,
                    onClick = { onSelectStudent(student.studentId) },
                    label = { Text(student.studentName.ifBlank { student.studentEmail.ifBlank { "Student" } }) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CharcoalInput,
                        labelColor = TextSecondary,
                        selectedContainerColor = CrimsonMutedSurface,
                        selectedLabelColor = RoseSoft
                    )
                )
            }
        }
    }

    val selectedLink = state.linkedStudentsAsParent.firstOrNull {
        it.studentId == state.selectedLinkedStudentId
    } ?: state.linkedStudentsAsParent.first()

    val limitCurrency = CurrencyCode.fromCode(selectedLink.limitCurrencyCode)
    val liveAlerts = remember(selectedLink, limitCurrency) {
        ParentalAlertCalculator.computeAlertsForLink(selectedLink, limitCurrency)
    }

    // Student Summary KPIs
    ObsidianCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text(
                    text = selectedLink.studentName.ifBlank { "Linked Student" },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                if (selectedLink.studentEmail.isNotBlank()) {
                    Text(
                        text = selectedLink.studentEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ParentKpiTile(
                    label = "Monthly",
                    value = limitCurrency.format(selectedLink.summaryMonthlySpent),
                    modifier = Modifier.weight(1f)
                )
                ParentKpiTile(
                    label = "Today",
                    value = limitCurrency.format(selectedLink.summaryDailySpent),
                    modifier = Modifier.weight(1f)
                )
                ParentKpiTile(
                    label = "Total (${selectedLink.summaryTransactionCount})",
                    value = limitCurrency.format(selectedLink.summaryTotalSpent),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (liveAlerts.isNotEmpty()) {
        ParentalAlertsCard(alerts = liveAlerts)
    }

    // Category-Wise Spending Breakdown
    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Category-Wise Spending Summary",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            if (selectedLink.summaryCategoryTotals.isEmpty()) {
                Text(
                    text = "Student has ₹0 logged across categories so far.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                selectedLink.summaryCategoryTotals.entries
                    .sortedByDescending { it.value }
                    .forEach { (catName, spent) ->
                        val catLimit = selectedLink.categoryLimits[catName] ?: 0.0
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = catName, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text(
                                    text = if (catLimit > 0.0) {
                                        "${limitCurrency.format(spent)} / ${limitCurrency.format(catLimit)}"
                                    } else {
                                        limitCurrency.format(spent)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (catLimit > 0.0 && spent >= catLimit) RoseVivid else TextSecondary
                                )
                            }
                            if (catLimit > 0.0) {
                                LinearProgressIndicator(
                                    progress = { (spent / catLimit).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (spent >= catLimit) RoseVivid else RoseSoft,
                                    trackColor = CharcoalHighlight
                                )
                            }
                        }
                    }
            }
        }
    }

    // Parent Limits Editor
    ParentLimitsEditorCard(
        link = selectedLink,
        isBusy = state.isBusy,
        onSave = { monthly, currency, catLimits, alertsOn ->
            onUpdateLimits(selectedLink, monthly, currency, catLimits, alertsOn)
        }
    )

    // Individual Transaction Details (Privacy-Gated by Student)
    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Individual Transaction Details",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            if (!selectedLink.allowTransactionDetails) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CharcoalHighlight)
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Transaction details hidden by student. Only spending totals and category summaries are visible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            } else if (state.sharedStudentExpenses.isEmpty()) {
                Text(
                    text = "No individual transactions recorded by student yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                state.sharedStudentExpenses.take(25).forEachIndexed { idx, item ->
                    val itemCurr = CurrencyCode.fromCode(item.currencyCode)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${DateUtils.formatRelativeDate(item.dateEpochDay)} · ${item.effectiveCategoryLabel} · ${item.paymentMode.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = itemCurr.format(item.amount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    if (idx < state.sharedStudentExpenses.take(25).lastIndex) {
                        HorizontalDivider(color = SubtleBorder)
                    }
                }
            }
        }
    }

    var confirmUnlink by remember(selectedLink.studentId) { mutableStateOf(false) }
    OutlinedButton(
        onClick = { confirmUnlink = true },
        enabled = !state.isBusy,
        border = BorderStroke(1.dp, CrimsonBorderStrong),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("parent_unlink_student_button")
    ) {
        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Unlink Student")
    }

    if (confirmUnlink) {
        AlertDialog(
            onDismissRequest = { confirmUnlink = false },
            containerColor = CharcoalElevated,
            title = { Text("Unlink Student?", color = TextPrimary) },
            text = {
                Text(
                    "Remove parental link with ${selectedLink.studentName.ifBlank { "this student" }} and clear active limits?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmUnlink = false
                        onUnlink(selectedLink.studentId)
                    }
                ) {
                    Text("Unlink", color = RoseVivid, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnlink = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ParentKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CharcoalHighlight)
            .border(1.dp, CrimsonBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ParentLimitsEditorCard(
    link: ParentLink,
    isBusy: Boolean,
    onSave: (Double, CurrencyCode, Map<String, Double>, Boolean) -> Unit
) {
    var selectedCurrency by remember(link.studentId, link.limitCurrencyCode) {
        mutableStateOf(CurrencyCode.fromCode(link.limitCurrencyCode))
    }
    var monthlyLimitText by remember(link.studentId, link.monthlyLimit) {
        mutableStateOf(if (link.monthlyLimit > 0.0) link.monthlyLimit.roundToInt().toString() else "")
    }
    var alertsEnabled by remember(link.studentId, link.alertsEnabled) {
        mutableStateOf(link.alertsEnabled)
    }
    val categoryNames = remember(link.categoryLimits, link.summaryCategoryTotals) {
        val standard = ExpenseCategory.entries
            .filter { it != ExpenseCategory.OTHER_CUSTOM }
            .map { it.displayName }
        (standard + link.summaryCategoryTotals.keys + link.categoryLimits.keys)
            .distinctBy { it.lowercase() }
    }
    val categoryLimitInputs = remember(link.studentId, link.categoryLimits) {
        mutableStateMapOf<String, String>().apply {
            categoryNames.forEach { cat ->
                val existing = link.categoryLimits[cat]
                put(cat, if (existing != null && existing > 0.0) existing.roundToInt().toString() else "")
            }
        }
    }
    LaunchedEffect(categoryNames) {
        categoryNames.forEach { cat ->
            if (!categoryLimitInputs.containsKey(cat)) {
                categoryLimitInputs[cat] = ""
            }
        }
    }

    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Set Spending Limits & Alerts",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CurrencyCode.entries.forEach { option ->
                    val selected = option == selectedCurrency
                    Surface(
                        onClick = { selectedCurrency = option },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) CrimsonMutedSurface else CharcoalInput,
                        border = BorderStroke(1.dp, if (selected) RoseVivid else SubtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${option.symbol} ${option.code}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = monthlyLimitText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    if (clean.count { it == '.' } <= 1) monthlyLimitText = clean
                },
                label = { Text("Monthly Spending Limit (${selectedCurrency.code})") },
                placeholder = { Text("e.g., 10000 (blank = no limit)") },
                prefix = { Text("${selectedCurrency.symbol} ", color = RoseVivid, fontWeight = FontWeight.Bold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CharcoalInput,
                    unfocusedContainerColor = CharcoalInput,
                    focusedBorderColor = RoseVivid,
                    unfocusedBorderColor = SubtleBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("parent_monthly_limit_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Budget Threshold Alerts", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Notify at 50%, 80%, and 100% of limits", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                Switch(
                    checked = alertsEnabled,
                    onCheckedChange = { alertsEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CrimsonPrimary,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = CharcoalHighlight
                    ),
                    modifier = Modifier.testTag("parent_alerts_switch")
                )
            }

            Text(
                text = "CATEGORY-WISE LIMITS (OPTIONAL)",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )

            categoryNames.forEach { catName ->
                OutlinedTextField(
                    value = categoryLimitInputs[catName].orEmpty(),
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1) {
                            categoryLimitInputs[catName] = clean
                        }
                    },
                    label = { Text(catName) },
                    placeholder = { Text("No limit") },
                    prefix = { Text("${selectedCurrency.symbol} ", color = RoseSoft) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CharcoalInput,
                        unfocusedContainerColor = CharcoalInput,
                        focusedBorderColor = RoseVivid,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    val monthly = monthlyLimitText.trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
                    val catLimits = categoryLimitInputs.entries
                        .mapNotNull { (k, v) ->
                            val parsed = v.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
                            if (parsed != null) k to parsed else null
                        }
                        .toMap()
                    onSave(monthly, selectedCurrency, catLimits, alertsEnabled)
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("parent_save_limits_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isBusy) "Saving..." else "Save Parental Limits")
            }
        }
    }
}
