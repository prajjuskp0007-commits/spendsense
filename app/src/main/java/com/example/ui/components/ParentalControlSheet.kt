package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlertThresholdLevel
import com.example.domain.model.BudgetThresholdAlert
import com.example.domain.model.CurrencyCode
import com.example.domain.model.ParentLink
import com.example.ui.ParentalControlUiState
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalHighlight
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
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentalControlSheet(
    state: ParentalControlUiState,
    userCurrency: CurrencyCode,
    onGenerateInvite: () -> Unit,
    onRevokeInvite: (String) -> Unit,
    onLinkAsParent: (String) -> Unit,
    onSelectStudent: (String) -> Unit,
    onUpdateLimits: (
        link: ParentLink,
        monthlyLimit: Double,
        currency: CurrencyCode,
        categoryLimits: Map<String, Double>,
        alertsEnabled: Boolean
    ) -> Unit,
    onToggleTransactionDetails: (Boolean) -> Unit,
    onUnlink: (studentId: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialTab = remember(state.studentLink?.studentId, state.linkedStudentsAsParent.size) {
        if (state.linkedStudentsAsParent.isNotEmpty() && state.studentLink == null) 1 else 0
    }
    var selectedTab by remember { mutableIntStateOf(initialTab) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CharcoalCard,
        contentColor = TextPrimary
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CrimsonMutedSurface)
                            .border(1.dp, CrimsonBorderStrong, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FamilyRestroom,
                            contentDescription = null,
                            tint = RoseVivid,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Parental Control",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Authorize a parent to set limits, track summaries, and receive threshold alerts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // Mode Switcher: Student Controls vs Parent Dashboard
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val studentSelected = selectedTab == 0
                    val parentSelected = selectedTab == 1
                    RoleTabButton(
                        title = "Student Controls",
                        selected = studentSelected,
                        onClick = {
                            onClearError()
                            selectedTab = 0
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parental_tab_student")
                    )
                    RoleTabButton(
                        title = if (state.linkedStudentsAsParent.isNotEmpty()) {
                            "Parent (${state.linkedStudentsAsParent.size})"
                        } else {
                            "Parent Dashboard"
                        },
                        selected = parentSelected,
                        onClick = {
                            onClearError()
                            selectedTab = 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parental_tab_parent")
                    )
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = CrimsonMutedSurface,
                        border = BorderStroke(1.dp, RoseVivid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RoseVivid, modifier = Modifier.size(18.dp))
                            Text(text = state.errorMessage, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }

                if (selectedTab == 0) {
                    StudentParentalSection(
                        state = state,
                        userCurrency = userCurrency,
                        onGenerateInvite = onGenerateInvite,
                        onRevokeInvite = onRevokeInvite,
                        onToggleTransactionDetails = onToggleTransactionDetails,
                        onUnlink = onUnlink,
                        onShowMessage = onShowMessage
                    )
                } else {
                    ParentDashboardSection(
                        state = state,
                        onLinkAsParent = onLinkAsParent,
                        onSelectStudent = onSelectStudent,
                        onUpdateLimits = onUpdateLimits,
                        onUnlink = onUnlink,
                        onClearError = onClearError
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) CrimsonMutedSurface else CharcoalElevated,
        border = BorderStroke(1.dp, if (selected) RoseVivid else SubtleBorder),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary
            )
        }
    }
}

@Composable
private fun StudentParentalSection(
    state: ParentalControlUiState,
    userCurrency: CurrencyCode,
    onGenerateInvite: () -> Unit,
    onRevokeInvite: (String) -> Unit,
    onToggleTransactionDetails: (Boolean) -> Unit,
    onUnlink: (studentId: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var confirmUnlink by remember { mutableStateOf(false) }
    val link = state.studentLink
    val invite = state.studentInvite

    if (link == null) {
        ObsidianCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = RoseVivid, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Link a Parent Account",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Text(
                    text = "Generate a single-use 8-character invitation code. Your parent enters this code inside their SpendSense Parent Dashboard after signing in with Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                if (invite != null && !invite.isExpired()) {
                    val expiryText = remember(invite.expiresAtMillis) {
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                            .format(Date(invite.expiresAtMillis))
                    }
                    Surface(
                        color = CharcoalHighlight,
                        border = BorderStroke(1.dp, CrimsonBorderStrong),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ACTIVE INVITATION CODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoseSoft
                            )
                            Text(
                                text = invite.inviteCode,
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.testTag("student_invite_code_text")
                            )
                            Text(
                                text = "Single-use · Expires $expiryText",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                    as? android.content.ClipboardManager
                                clipboard?.setPrimaryClip(
                                    android.content.ClipData.newPlainText("SpendSense Invite Code", invite.inviteCode)
                                )
                                onShowMessage("Copied invite code ${invite.inviteCode}")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Code")
                        }
                        OutlinedButton(
                            onClick = { onRevokeInvite(invite.inviteCode) },
                            enabled = !state.isBusy,
                            border = BorderStroke(1.dp, CrimsonBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("revoke_parent_invite_button")
                        ) {
                            Text("Revoke Code")
                        }
                    }
                } else {
                    Button(
                        onClick = onGenerateInvite,
                        enabled = !state.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_parent_invite_button")
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.isBusy) "Generating..." else "Generate Invitation Code")
                    }
                }
            }
        }
    } else {
        ObsidianCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldPositive, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Linked Parent Account",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Text(
                    text = link.parentName.ifBlank { "Parent" } +
                        if (link.parentEmail.isNotBlank()) " · ${link.parentEmail}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                val limitCurrency = CurrencyCode.fromCode(link.limitCurrencyCode)
                if (link.monthlyLimit > 0.0) {
                    val displayLimit = userCurrency.convertFrom(link.monthlyLimit, limitCurrency.code)
                    Text(
                        text = "Monthly Spending Limit: ${userCurrency.format(displayLimit)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = RoseSoft
                    )
                } else {
                    Text(
                        text = "No monthly spending limit configured yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                if (link.categoryLimits.isNotEmpty()) {
                    HorizontalDivider(color = SubtleBorder)
                    Text(
                        text = "CATEGORY LIMITS",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    link.categoryLimits.entries.sortedBy { it.key }.forEach { (cat, amt) ->
                        val displayAmt = userCurrency.convertFrom(amt, limitCurrency.code)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = cat, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(text = userCurrency.format(displayAmt), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }

        if (state.studentAlerts.isNotEmpty()) {
            ParentalAlertsCard(alerts = state.studentAlerts)
        }

        // Student Privacy Toggle: Share Transaction Details
        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Share Transaction Details",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "When off, your parent only sees totals and category breakdown — never individual merchants or notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = link.allowTransactionDetails,
                    onCheckedChange = { if (!state.isBusy) onToggleTransactionDetails(it) },
                    enabled = !state.isBusy,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CrimsonPrimary,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = CharcoalHighlight
                    ),
                    modifier = Modifier.testTag("student_share_details_switch")
                )
            }
        }

        OutlinedButton(
            onClick = { confirmUnlink = true },
            enabled = !state.isBusy,
            border = BorderStroke(1.dp, CrimsonBorderStrong),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("student_unlink_parent_button")
        ) {
            Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Unlink Parent Account")
        }

        if (confirmUnlink) {
            AlertDialog(
                onDismissRequest = { confirmUnlink = false },
                containerColor = CharcoalElevated,
                title = { Text("Unlink Parent Account?", color = TextPrimary) },
                text = {
                    Text(
                        "This immediately revokes ${link.parentName.ifBlank { "your parent" }}'s access to your spending summaries and removes parental limits.",
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmUnlink = false
                            onUnlink(link.studentId)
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
}

@Composable
internal fun ParentalAlertsCard(
    alerts: List<BudgetThresholdAlert>,
    modifier: Modifier = Modifier
) {
    ObsidianCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = RoseVivid, modifier = Modifier.size(18.dp))
                Text(
                    text = "Threshold Alerts (50% / 80% / 100%)",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
            }
            alerts.forEach { alert ->
                val isCritical = alert.thresholdLevel == AlertThresholdLevel.HUNDRED_PERCENT
                val tint = if (isCritical) RoseVivid else AmberCaution
                val bg = if (isCritical) CrimsonMutedSurface else AmberSurface
                Surface(
                    color = bg,
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${alert.scopeLabel} · ${alert.thresholdLevel.label} Threshold",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tint
                            )
                            Text(
                                text = "${alert.usedPercent.roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = alert.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        LinearProgressIndicator(
                            progress = { (alert.usedPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = tint,
                            trackColor = CharcoalHighlight
                        )
                    }
                }
            }
        }
    }
}
