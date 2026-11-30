package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AvatarAccentColor
import com.example.domain.model.CurrencyCode
import com.example.domain.model.LivingArrangement
import com.example.domain.model.UserProfile
import com.example.ui.SpendSenseUiState
import com.example.ui.components.ObsidianCard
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    uiState: SpendSenseUiState,
    onSaveProfile: (
        fullName: String,
        collegeName: String,
        livingArrangement: LivingArrangement,
        monthlyAllowance: Double?,
        microSpendThreshold: Double?,
        preferredCurrency: CurrencyCode,
        avatarAccent: AvatarAccentColor
    ) -> Unit,
    onClearProfileError: () -> Unit,
    onResetProfile: () -> Unit,
    onOpenParentalControl: () -> Unit,
    onOpenDataSheet: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = uiState.userProfile
    val activeCurrency = uiState.currency
    val focusManager = LocalFocusManager.current

    var fullName by rememberSaveable { mutableStateOf(profile.fullName) }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var collegeName by rememberSaveable { mutableStateOf(profile.collegeName) }
    var livingArrangement by rememberSaveable { mutableStateOf(profile.livingArrangement) }
    var preferredCurrency by rememberSaveable { mutableStateOf(activeCurrency) }
    var avatarAccent by rememberSaveable { mutableStateOf(profile.avatarAccent) }
    var allowanceText by rememberSaveable {
        mutableStateOf(formatEditableNumber(profile.effectiveMonthlyAllowance(activeCurrency)))
    }
    var thresholdText by rememberSaveable {
        mutableStateOf(formatEditableNumber(profile.effectiveMicroThreshold(activeCurrency)))
    }
    var confirmReset by remember { mutableStateOf(false) }

    LaunchedEffect(profile, activeCurrency) {
        fullName = profile.fullName
        collegeName = profile.collegeName
        livingArrangement = profile.livingArrangement
        preferredCurrency = activeCurrency
        avatarAccent = profile.avatarAccent
        allowanceText = formatEditableNumber(profile.effectiveMonthlyAllowance(activeCurrency))
        thresholdText = formatEditableNumber(profile.effectiveMicroThreshold(activeCurrency))
        nameError = null
    }

    val previewProfile = UserProfile(
        fullName = fullName,
        collegeName = collegeName,
        livingArrangement = livingArrangement,
        avatarAccent = avatarAccent
    )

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
            // Header with Cloud Synced Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Student Profile",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Customize your details, allowance reference & micro-spend alert.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val isSynced = uiState.isFirebaseReady && uiState.cloudSyncActive
                val badgeLabel = when {
                    !uiState.isFirebaseReady -> "Firebase Offline"
                    !uiState.cloudSyncActive -> "Sync Issue"
                    else -> "Cloud Synced"
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSynced) EmeraldSurface else CrimsonMutedSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isSynced) EmeraldPositive.copy(alpha = 0.5f) else CrimsonBorderStrong
                    ),
                    modifier = Modifier.testTag("cloud_sync_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isSynced) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (isSynced) EmeraldPositive else RoseVivid,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSynced) EmeraldPositive else RoseSoft
                        )
                    }
                }
            }

            // Live Avatar Preview Card
            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                highlighted = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(avatarAccent.color.copy(alpha = 0.22f))
                            .border(2.dp, avatarAccent.color, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = previewProfile.initials,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fullName.trim().ifBlank { "Student Profile" },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (collegeName.trim().isNotBlank()) {
                            Text(
                                text = collegeName.trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!uiState.userEmail.isNullOrBlank()) {
                            Text(
                                text = uiState.userEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(CrimsonMutedSurface)
                                .border(1.dp, CrimsonBorderStrong, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = livingArrangement.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = RoseSoft
                            )
                        }
                    }
                }
            }

            // Editable Details Form
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Full Name
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "FULL NAME",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                if (nameError != null) nameError = null
                                if (uiState.profileSaveError != null) onClearProfileError()
                            },
                            placeholder = { Text("e.g., Aarav Sharma", color = TextMuted) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                            },
                            isError = nameError != null,
                            supportingText = nameError?.let { err -> { Text(err, color = RoseVivid) } },
                            singleLine = true,
                            enabled = !uiState.isSavingProfile,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = profileFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )
                    }

                    // College / University Name
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "COLLEGE / UNIVERSITY (OPTIONAL)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        OutlinedTextField(
                            value = collegeName,
                            onValueChange = {
                                collegeName = it
                                if (uiState.profileSaveError != null) onClearProfileError()
                            },
                            placeholder = { Text("e.g., IIT Delhi, Christ University", color = TextMuted) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                            },
                            singleLine = true,
                            enabled = !uiState.isSavingProfile,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = profileFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_college_input")
                        )
                    }

                    // Living Arrangement / Student Type
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "LIVING ARRANGEMENT / STUDENT TYPE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LivingArrangement.entries.forEach { option ->
                                val selected = option == livingArrangement
                                Surface(
                                    onClick = { if (!uiState.isSavingProfile) livingArrangement = option },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) CrimsonMutedSurface else CharcoalInput,
                                    border = BorderStroke(1.dp, if (selected) RoseVivid else SubtleBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("profile_arrangement_${option.name}")
                                ) {
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) TextPrimary else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Preferred Currency
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "PREFERRED CURRENCY",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CurrencyCode.entries.forEach { option ->
                                val selected = option == preferredCurrency
                                Surface(
                                    onClick = {
                                        if (!uiState.isSavingProfile && option != preferredCurrency) {
                                            val oldCurrency = preferredCurrency
                                            allowanceText.trim().toDoubleOrNull()?.let { valInOld ->
                                                allowanceText = formatEditableNumber(
                                                    option.convertFrom(valInOld, oldCurrency.code)
                                                )
                                            }
                                            thresholdText.trim().toDoubleOrNull()?.let { valInOld ->
                                                thresholdText = formatEditableNumber(
                                                    option.convertFrom(valInOld, oldCurrency.code)
                                                )
                                            }
                                            preferredCurrency = option
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) CrimsonMutedSurface else CharcoalInput,
                                    border = BorderStroke(1.dp, if (selected) RoseVivid else SubtleBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("profile_currency_${option.code}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${option.symbol} ${option.code}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) TextPrimary else TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Monthly Pocket Money / Allowance Reference
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "MONTHLY ALLOWANCE REFERENCE (OPTIONAL · ${preferredCurrency.code})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        OutlinedTextField(
                            value = allowanceText,
                            onValueChange = { input ->
                                val sanitized = input.filter { it.isDigit() || it == '.' }
                                if (sanitized.count { it == '.' } <= 1) allowanceText = sanitized
                            },
                            placeholder = { Text("e.g., 10000", color = TextMuted) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                            },
                            prefix = {
                                Text(
                                    text = "${preferredCurrency.symbol} ",
                                    color = RoseVivid,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            supportingText = {
                                Text(
                                    text = "Passive awareness indicator only — never blocks logging.",
                                    color = TextMuted
                                )
                            },
                            singleLine = true,
                            enabled = !uiState.isSavingProfile,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = profileFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_allowance_input")
                        )
                    }

                    // Micro-Spend Alert Threshold
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "MICRO-SPEND THRESHOLD (${preferredCurrency.code})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        OutlinedTextField(
                            value = thresholdText,
                            onValueChange = { input ->
                                val sanitized = input.filter { it.isDigit() || it == '.' }
                                if (sanitized.count { it == '.' } <= 1) thresholdText = sanitized
                            },
                            placeholder = {
                                Text(
                                    text = preferredCurrency.microThreshold.toInt().toString(),
                                    color = TextMuted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = RoseVivid
                                )
                            },
                            prefix = {
                                Text(
                                    text = "${preferredCurrency.symbol} ",
                                    color = RoseVivid,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            supportingText = {
                                Text(
                                    text = "Transactions below this amount are flagged as small frequent spends.",
                                    color = TextMuted
                                )
                            },
                            singleLine = true,
                            enabled = !uiState.isSavingProfile,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = profileFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_threshold_input")
                        )
                    }

                    // Avatar Accent Color
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "AVATAR BADGE ACCENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AvatarAccentColor.entries.forEach { accent ->
                                val selected = accent == avatarAccent
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accent.color.copy(alpha = if (selected) 0.35f else 0.2f))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) TextPrimary else accent.color.copy(alpha = 0.6f),
                                            shape = CircleShape
                                        )
                                        .clickable(enabled = !uiState.isSavingProfile) { avatarAccent = accent }
                                        .testTag("avatar_accent_${accent.name}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(accent.color),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = accent.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.profileSaveError != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrimsonMutedSurface,
                            border = BorderStroke(1.dp, CrimsonBorderStrong),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = RoseVivid,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = uiState.profileSaveError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            val trimmedName = fullName.trim()
                            if (trimmedName.isEmpty()) {
                                nameError = "Please enter your full name."
                                return@Button
                            }
                            val parsedAllowance = allowanceText.trim().toDoubleOrNull()?.takeIf { it >= 0.0 } ?: 0.0
                            val defaultThreshold = if (preferredCurrency == CurrencyCode.INR) 200.0 else preferredCurrency.microThreshold
                            val parsedThreshold = thresholdText.trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: defaultThreshold
                            onSaveProfile(
                                trimmedName,
                                collegeName,
                                livingArrangement,
                                parsedAllowance,
                                parsedThreshold,
                                preferredCurrency,
                                avatarAccent
                            )
                        },
                        enabled = !uiState.isSavingProfile,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonPrimary,
                            contentColor = Color.White,
                            disabledContainerColor = CharcoalElevated,
                            disabledContentColor = TextMuted
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("profile_save_button")
                    ) {
                        if (uiState.isSavingProfile) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Saving to Cloud...",
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Save Profile",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Parental Control Card
            val parentalState = uiState.parentalControl
            val studentLink = parentalState.studentLink
            val linkedCount = parentalState.linkedStudentsAsParent.size
            val parentalStatusText = when {
                studentLink != null -> {
                    val parentLabel = studentLink.parentName.ifBlank { "Parent" }
                    val alertCount = parentalState.studentAlerts.size
                    if (alertCount > 0) {
                        "Monitored by $parentLabel · $alertCount active threshold alert" + if (alertCount > 1) "s" else ""
                    } else {
                        "Monitored by $parentLabel · Totals & category breakdown visible"
                    }
                }
                linkedCount > 0 -> "Parent Mode · Monitoring $linkedCount linked student" + if (linkedCount > 1) "s" else ""
                else -> "Not Linked · Generate an invite code or enter a student's code to link."
            }
            val isParentalActive = studentLink != null || linkedCount > 0
            ObsidianCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_parental_control_card"),
                highlighted = isParentalActive
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isParentalActive) CrimsonMutedSurface else CharcoalElevated)
                            .border(
                                1.dp,
                                if (isParentalActive) CrimsonBorderStrong else SubtleBorder,
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FamilyRestroom,
                            contentDescription = null,
                            tint = if (isParentalActive) RoseVivid else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Parental Control",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = parentalStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (parentalState.studentAlerts.isNotEmpty()) RoseSoft else TextSecondary
                        )
                    }
                    Button(
                        onClick = onOpenParentalControl,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_parental_control_button")
                    ) {
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Export & Data Management Card
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Export & Data",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Export your expenses to CSV or clear stored transactions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        onClick = onOpenDataSheet,
                        shape = RoundedCornerShape(12.dp),
                        color = CharcoalHighlight,
                        border = BorderStroke(1.dp, CrimsonBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_data_management_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = RoseSoft,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "CSV & Data",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Reset Profile & Sign Out
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        if (!confirmReset) {
                            confirmReset = true
                        } else {
                            confirmReset = false
                            onResetProfile()
                        }
                    },
                    border = BorderStroke(1.dp, if (confirmReset) RoseVivid else CrimsonBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (confirmReset) CrimsonMutedSurface else Color.Transparent,
                        contentColor = RoseSoft
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (confirmReset) "Tap Again to Reset Profile" else "Reset Student Profile",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, SubtleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun profileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CharcoalInput,
    unfocusedContainerColor = CharcoalInput,
    errorContainerColor = CharcoalInput,
    focusedBorderColor = RoseVivid,
    unfocusedBorderColor = SubtleBorder,
    errorBorderColor = RoseVivid,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = RoseVivid
)

private fun formatEditableNumber(value: Double?): String {
    if (value == null || value <= 0.0) return ""
    val rounded = value.roundToInt().toDouble()
    return if (kotlin.math.abs(value - rounded) < 0.01) {
        rounded.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", value)
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF08080A)
@Composable
private fun ProfileScreenPreview() {
    com.example.ui.theme.SpendSenseTheme {
        ProfileScreen(
            uiState = SpendSenseUiState(
                isLoading = false,
                isFirebaseReady = true,
                cloudSyncActive = true,
                userEmail = "aarav@university.edu",
                currency = CurrencyCode.INR,
                userProfile = UserProfile(
                    fullName = "Aarav Sharma",
                    collegeName = "IIT Delhi",
                    livingArrangement = LivingArrangement.HOSTEL_STUDENT,
                    monthlyAllowance = 10000.0,
                    microSpendThreshold = 200.0,
                    hasCompletedOnboarding = true
                )
            ),
            onSaveProfile = { _, _, _, _, _, _, _ -> },
            onClearProfileError = {},
            onResetProfile = {},
            onOpenParentalControl = {},
            onOpenDataSheet = {},
            onSignOut = {}
        )
    }
}
