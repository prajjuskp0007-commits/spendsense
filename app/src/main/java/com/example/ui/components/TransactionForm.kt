package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExpenseEntity
import com.example.data.receipt.OcrExtractionResult
import com.example.data.receipt.PickedReceiptFile
import com.example.data.receipt.ReceiptOcrExtractor
import com.example.data.receipt.ReceiptStorageHelper
import com.example.data.remote.FirestorePayloads
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.PaymentMode
import com.example.domain.model.TransactionStatus
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalInput
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBorderStrong
import com.example.ui.theme.CrimsonMutedSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoseVivid
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class TransactionFormSubmission(
    val amount: Double,
    val category: ExpenseCategory,
    val customCategoryName: String,
    val paymentMode: PaymentMode,
    val dateEpochDay: Long,
    val timeMinutes: Int,
    val merchantName: String,
    val upiTransactionId: String,
    val status: TransactionStatus,
    val note: String,
    val pickedReceipt: PickedReceiptFile?,
    val ocrExtracted: Boolean,
    val removeExistingReceipt: Boolean
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormContent(
    currency: CurrencyCode,
    existingExpenses: List<ExpenseEntity>,
    customCategories: List<String> = emptyList(),
    isSaving: Boolean,
    serverError: String?,
    onClearServerError: () -> Unit,
    initialExpense: ExpenseEntity? = null,
    submitLabel: String = "Record Expense",
    resetOnSuccess: Boolean = true,
    onSubmit: (TransactionFormSubmission, onComplete: (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val isEditMode = initialExpense != null

    val initialDisplayAmount = remember(initialExpense?.id, currency) {
        initialExpense?.let {
            val converted = currency.convertFrom(it.amount, it.currencyCode)
            String.format(Locale.US, "%.2f", converted)
        }.orEmpty()
    }

    var amountText by rememberSaveable(initialExpense?.id) { mutableStateOf(initialDisplayAmount) }
    var merchantText by rememberSaveable(initialExpense?.id) { mutableStateOf(initialExpense?.merchantName.orEmpty()) }
    var selectedCategory by rememberSaveable(initialExpense?.id) {
        mutableStateOf(initialExpense?.category ?: ExpenseCategory.FOOD_SNACKS)
    }
    var customCategoryText by rememberSaveable(initialExpense?.id) {
        mutableStateOf(initialExpense?.customCategoryName.orEmpty())
    }
    var selectedPaymentMode by rememberSaveable(initialExpense?.id) {
        mutableStateOf(initialExpense?.paymentMode ?: PaymentMode.UPI)
    }
    var upiIdText by rememberSaveable(initialExpense?.id) { mutableStateOf(initialExpense?.upiTransactionId.orEmpty()) }
    var selectedStatus by rememberSaveable(initialExpense?.id) {
        mutableStateOf(initialExpense?.status ?: TransactionStatus.SUCCESS)
    }
    var selectedDateEpochDay by rememberSaveable(initialExpense?.id) {
        mutableLongStateOf(initialExpense?.dateEpochDay ?: DateUtils.todayEpochDay())
    }
    var selectedTimeMinutes by rememberSaveable(initialExpense?.id) {
        mutableIntStateOf(initialExpense?.timeMinutes ?: DateUtils.currentTimeMinutes())
    }
    var noteText by rememberSaveable(initialExpense?.id) { mutableStateOf(initialExpense?.note.orEmpty()) }

    var pickedReceipt by remember(initialExpense?.id) { mutableStateOf<PickedReceiptFile?>(null) }
    var removeExistingReceipt by remember(initialExpense?.id) { mutableStateOf(false) }
    var ocrResult by remember(initialExpense?.id) { mutableStateOf<OcrExtractionResult?>(null) }
    var isScanningOcr by remember { mutableStateOf(false) }

    var amountError by remember { mutableStateOf<String?>(null) }
    var merchantError by remember { mutableStateOf<String?>(null) }
    var customCategoryError by remember { mutableStateOf<String?>(null) }
    var utrError by remember { mutableStateOf<String?>(null) }
    var receiptError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    fun handlePickedUri(uri: android.net.Uri) {
        scope.launch {
            receiptError = null
            ocrResult = null
            val res = withContext(Dispatchers.IO) {
                ReceiptStorageHelper.readPickedReceipt(context, uri)
            }
            res
                .onSuccess { picked ->
                    pickedReceipt = picked
                    removeExistingReceipt = false
                }
                .onFailure { err ->
                    receiptError = err.localizedMessage ?: err.message ?: "Unable to attach receipt."
                }
        }
    }

    fun runOcrAutoFill() {
        val receipt = pickedReceipt ?: return
        scope.launch {
            isScanningOcr = true
            receiptError = null
            val res = withContext(Dispatchers.IO) {
                ReceiptOcrExtractor.extractFromBytes(context, receipt.bytes, receipt.isPdf)
            }
            isScanningOcr = false
            res
                .onSuccess { extracted ->
                    ocrResult = extracted
                    extracted.amount?.let { amt ->
                        amountText = String.format(Locale.US, "%.2f", amt)
                        amountError = null
                    }
                    extracted.merchantName?.let { merch ->
                        merchantText = merch
                        merchantError = null
                    }
                    extracted.upiTransactionId?.let { utr ->
                        upiIdText = utr
                        utrError = null
                    }
                    extracted.dateEpochDay?.let { epoch ->
                        selectedDateEpochDay = epoch
                    }
                    extracted.timeMinutes?.let { mins ->
                        selectedTimeMinutes = mins
                    }
                }
                .onFailure { err ->
                    ocrResult = OcrExtractionResult(
                        rawText = "",
                        isUncertain = true,
                        confidenceMessage = err.localizedMessage ?: "OCR could not extract details reliably."
                    )
                }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) handlePickedUri(uri)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) handlePickedUri(uri)
    }

    fun submitForm() {
        onClearServerError()
        val parsedAmount = amountText.trim().replace(",", "").toDoubleOrNull()
        var valid = true
        if (parsedAmount == null || !parsedAmount.isFinite() || parsedAmount <= 0.0) {
            amountError = "Enter a valid amount greater than 0"
            valid = false
        } else if (parsedAmount > 100_000_000.0) {
            amountError = "Amount must be 100,000,000 or less"
            valid = false
        } else {
            amountError = null
        }

        val cleanedMerchant = merchantText.trim()
        if (cleanedMerchant.isEmpty() && selectedPaymentMode == PaymentMode.UPI) {
            merchantError = "Enter merchant or receiver name for UPI payment"
            valid = false
        } else {
            merchantError = null
        }

        val normalizedUtr = FirestorePayloads.normalizeUpiTransactionId(upiIdText)
        if (normalizedUtr.isNotEmpty() && normalizedUtr.length < 6) {
            utrError = "UPI Transaction ID / UTR must be at least 6 characters"
            valid = false
        } else if (normalizedUtr.isNotEmpty() && existingExpenses.any {
                it.id != initialExpense?.id && it.upiTransactionId.equals(normalizedUtr, ignoreCase = true)
            }
        ) {
            utrError = "Duplicate UPI Transaction ID ($normalizedUtr) already recorded"
            valid = false
        } else {
            utrError = null
        }

        val cleanedCustomCategory = FirestorePayloads.normalizeCustomCategoryName(
            selectedCategory,
            customCategoryText
        )
        if (selectedCategory == ExpenseCategory.OTHER_CUSTOM && cleanedCustomCategory.isEmpty()) {
            customCategoryError = "Enter your expense category"
            valid = false
        } else {
            customCategoryError = null
        }

        if (!valid || parsedAmount == null) return

        focusManager.clearFocus()
        onSubmit(
            TransactionFormSubmission(
                amount = parsedAmount,
                category = selectedCategory,
                customCategoryName = cleanedCustomCategory,
                paymentMode = selectedPaymentMode,
                dateEpochDay = selectedDateEpochDay,
                timeMinutes = selectedTimeMinutes,
                merchantName = cleanedMerchant,
                upiTransactionId = normalizedUtr,
                status = selectedStatus,
                note = noteText.trim(),
                pickedReceipt = pickedReceipt,
                ocrExtracted = ocrResult != null,
                removeExistingReceipt = removeExistingReceipt
            )
        ) { success ->
            if (success && resetOnSuccess && !isEditMode) {
                amountText = ""
                merchantText = ""
                customCategoryText = ""
                customCategoryError = null
                upiIdText = ""
                noteText = ""
                pickedReceipt = null
                ocrResult = null
                selectedStatus = TransactionStatus.SUCCESS
                selectedDateEpochDay = DateUtils.todayEpochDay()
                selectedTimeMinutes = DateUtils.currentTimeMinutes()
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!serverError.isNullOrBlank()) {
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
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = RoseVivid,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = serverError,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }

        // Amount Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "AMOUNT DEBITED (${currency.code})",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val sanitized = input.filter { it.isDigit() || it == '.' }
                    if (sanitized.count { it == '.' } <= 1) {
                        amountText = sanitized
                        if (amountError != null) amountError = null
                    }
                },
                placeholder = {
                    Text(
                        text = "0.00",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextMuted
                    )
                },
                prefix = {
                    Text(
                        text = "${currency.symbol} ",
                        style = MaterialTheme.typography.headlineMedium,
                        color = RoseVivid
                    )
                },
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                ),
                isError = amountError != null,
                supportingText = amountError?.let { err -> { Text(text = err, color = RoseVivid) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                colors = formFieldColors(isError = amountError != null),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )
        }

        // Merchant / Receiver Name
        OutlinedTextField(
            value = merchantText,
            onValueChange = {
                merchantText = it
                if (merchantError != null) merchantError = null
            },
            label = { Text("Merchant / Receiver Name") },
            placeholder = { Text("e.g., Campus Canteen, Zomato, Metro") },
            leadingIcon = {
                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = TextSecondary)
            },
            isError = merchantError != null,
            supportingText = merchantError?.let { err -> { Text(text = err, color = RoseVivid) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(12.dp),
            colors = formFieldColors(isError = merchantError != null),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_merchant_input")
        )

        // Payment Method Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PAYMENT METHOD",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMode.entries.forEach { mode ->
                    val selected = mode == selectedPaymentMode
                    Surface(
                        onClick = { selectedPaymentMode = mode },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CrimsonMutedSurface else CharcoalInput,
                        border = BorderStroke(1.dp, if (selected) RoseVivid else SubtleBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("payment_mode_${mode.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = mode.icon,
                                contentDescription = null,
                                tint = if (selected) RoseVivid else TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // UPI Transaction ID / UTR
        OutlinedTextField(
            value = upiIdText,
            onValueChange = {
                upiIdText = it.uppercase()
                if (utrError != null) utrError = null
                onClearServerError()
            },
            label = {
                Text(
                    if (selectedPaymentMode == PaymentMode.UPI) {
                        "UPI Transaction ID / UTR (Duplicate-checked)"
                    } else {
                        "Transaction Reference ID (Optional)"
                    }
                )
            },
            placeholder = { Text("e.g., 432918442190 or UPI Ref") },
            leadingIcon = {
                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = RoseSoft)
            },
            isError = utrError != null,
            supportingText = utrError?.let { err -> { Text(text = err, color = RoseVivid) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(12.dp),
            colors = formFieldColors(isError = utrError != null),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_upi_id_input")
        )

        // Transaction Status Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "TRANSACTION STATUS",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionStatus.entries.forEach { status ->
                    val selected = status == selectedStatus
                    val statusTint = when (status) {
                        TransactionStatus.SUCCESS -> EmeraldPositive
                        TransactionStatus.PENDING -> AmberCaution
                        TransactionStatus.FAILED -> RoseVivid
                    }
                    val statusBg = when {
                        !selected -> CharcoalInput
                        status == TransactionStatus.SUCCESS -> EmeraldSurface
                        status == TransactionStatus.PENDING -> AmberSurface
                        else -> CrimsonMutedSurface
                    }
                    Surface(
                        onClick = { selectedStatus = status },
                        shape = RoundedCornerShape(12.dp),
                        color = statusBg,
                        border = BorderStroke(1.dp, if (selected) statusTint else SubtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("status_chip_${status.name}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = status.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) statusTint else TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Date & Time Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1.15f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = "DATE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CharcoalInput)
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 12.dp)
                        .testTag("expense_date_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = stringResource(R.string.cd_pick_date),
                        tint = RoseSoft,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = DateUtils.formatRelativeDate(selectedDateEpochDay),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier.weight(0.85f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = "TIME", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CharcoalInput)
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                        .clickable { showTimePicker = true }
                        .padding(horizontal = 12.dp)
                        .testTag("expense_time_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = "Select time",
                        tint = RoseSoft,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = DateUtils.formatTime(selectedTimeMinutes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        // Category Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "EXPENSE CATEGORY",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpenseCategory.entries.forEach { category ->
                    val selected = category == selectedCategory
                    Surface(
                        onClick = {
                            selectedCategory = category
                            if (category != ExpenseCategory.OTHER_CUSTOM) {
                                customCategoryError = null
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CrimsonMutedSurface else CharcoalInput,
                        border = BorderStroke(1.dp, if (selected) RoseVivid else SubtleBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("category_chip_${category.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = if (selected) RoseVivid else category.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = category.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }

            if (selectedCategory == ExpenseCategory.OTHER_CUSTOM) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = customCategoryText,
                    onValueChange = {
                        customCategoryText = it.take(40)
                        if (customCategoryError != null) customCategoryError = null
                        onClearServerError()
                    },
                    label = { Text("Enter your expense category") },
                    placeholder = { Text("e.g., Mobile Recharge, College Fees, Stationery") },
                    isError = customCategoryError != null,
                    supportingText = customCategoryError?.let { err -> { Text(text = err, color = RoseVivid) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = formFieldColors(isError = customCategoryError != null),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_custom_category_input")
                )

                val chipOptions = remember(customCategories) {
                    (customCategories + ExpenseCategory.suggestedCustomLabels)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinctBy { it.lowercase() }
                }
                Text(
                    text = if (customCategories.isNotEmpty()) {
                        "YOUR CUSTOM & SUGGESTED CATEGORIES"
                    } else {
                        "SUGGESTED CUSTOM CATEGORIES"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chipOptions.forEach { label ->
                        val chipSelected = customCategoryText.trim().equals(label, ignoreCase = true)
                        val accent = ExpenseCategory.customAccentColor(label)
                        Surface(
                            onClick = {
                                customCategoryText = label
                                customCategoryError = null
                            },
                            shape = RoundedCornerShape(50),
                            color = if (chipSelected) CrimsonMutedSurface else CharcoalElevated,
                            border = BorderStroke(1.dp, if (chipSelected) RoseVivid else accent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("custom_cat_chip_${label.lowercase().replace(" ", "_")}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (chipSelected) TextPrimary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Payment Note / Description
        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Payment Note / Description (Optional)") },
            placeholder = { Text("e.g., Campus coffee, hostel mess, lab printouts...") },
            leadingIcon = {
                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = TextSecondary)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submitForm() }),
            shape = RoundedCornerShape(12.dp),
            colors = formFieldColors(isError = false),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_note_input")
        )

        // UPI Screenshot / Bill Receipt Attachment
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PAYMENT SCREENSHOT OR BILL RECEIPT (OPTIONAL)",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, CrimsonBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("form_upload_screenshot_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("UPI Screenshot", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = {
                        documentPickerLauncher.launch(
                            arrayOf("image/jpeg", "image/png", "application/pdf")
                        )
                    },
                    border = BorderStroke(1.dp, CrimsonBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("form_upload_bill_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bill / PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            receiptError?.let { err ->
                Text(text = err, style = MaterialTheme.typography.bodySmall, color = RoseVivid)
            }

            if (pickedReceipt != null) {
                val attached = pickedReceipt!!
                Surface(
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, CrimsonBorderStrong),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReceiptBitmapPreview(
                            bytes = attached.bytes,
                            isPdf = attached.isPdf,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 180.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attached.fileName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${attached.fileExtension.uppercase()} · ${ReceiptStorageHelper.formatFileSize(attached.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            OutlinedButton(
                                onClick = { runOcrAutoFill() },
                                enabled = !isScanningOcr,
                                border = BorderStroke(1.dp, CrimsonBorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("form_ocr_extract_button")
                            ) {
                                if (isScanningOcr) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = RoseVivid,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                }
                                Spacer(Modifier.width(5.dp))
                                Text(if (isScanningOcr) "Scanning" else "OCR Fill")
                            }
                            IconButton(
                                onClick = {
                                    pickedReceipt = null
                                    ocrResult = null
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", tint = TextMuted)
                            }
                        }

                        ocrResult?.let { ocr ->
                            val bg = if (ocr.isUncertain) AmberSurface else EmeraldSurface
                            val tint = if (ocr.isUncertain) AmberCaution else EmeraldPositive
                            Surface(
                                color = bg,
                                border = BorderStroke(1.dp, tint),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = ocr.confidenceMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            } else if (initialExpense != null && initialExpense.hasReceipt && !removeExistingReceipt) {
                Surface(
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, CrimsonBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Attached Receipt",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = initialExpense.receiptFileName.ifBlank { "Receipt linked" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { removeExistingReceipt = true }) {
                            Text("Remove", color = RoseSoft)
                        }
                    }
                }
            }
        }

        Button(
            onClick = { submitForm() },
            enabled = !isSaving,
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
                .testTag("record_expense_button")
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.AddTask,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isSaving) "Saving..." else submitLabel,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localEpochDayToUtcMillis(selectedDateEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDateEpochDay = DateUtils.utcMillisToLocalEpochDay(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirm", color = RoseVivid)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = CharcoalCard)
        ) {
            DatePicker(
                state = datePickerState,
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

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = (selectedTimeMinutes / 60).coerceIn(0, 23),
            initialMinute = (selectedTimeMinutes % 60).coerceIn(0, 59),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = CharcoalCard,
            title = { Text("Select Transaction Time", color = TextPrimary) },
            text = {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = CharcoalElevated,
                        selectorColor = CrimsonPrimary,
                        containerColor = CharcoalCard,
                        periodSelectorSelectedContainerColor = CrimsonMutedSurface,
                        periodSelectorSelectedContentColor = RoseVivid,
                        timeSelectorSelectedContainerColor = CrimsonMutedSurface,
                        timeSelectorSelectedContentColor = RoseVivid,
                        timeSelectorUnselectedContainerColor = CharcoalInput,
                        timeSelectorUnselectedContentColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedTimeMinutes = timePickerState.hour * 60 + timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text("Confirm", color = RoseVivid)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionSheet(
    expense: ExpenseEntity,
    currency: CurrencyCode,
    existingExpenses: List<ExpenseEntity>,
    customCategories: List<String> = emptyList(),
    isSaving: Boolean,
    serverError: String?,
    onClearServerError: () -> Unit,
    onSaveEdit: (TransactionFormSubmission, onComplete: (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CharcoalCard,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Edit Transaction",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            TransactionFormContent(
                currency = currency,
                existingExpenses = existingExpenses,
                customCategories = customCategories,
                isSaving = isSaving,
                serverError = serverError,
                onClearServerError = onClearServerError,
                initialExpense = expense,
                submitLabel = "Save Changes",
                resetOnSuccess = false,
                onSubmit = onSaveEdit
            )
        }
    }
}

@Composable
private fun formFieldColors(isError: Boolean) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CharcoalInput,
    unfocusedContainerColor = CharcoalInput,
    errorContainerColor = CharcoalInput,
    focusedBorderColor = if (isError) RoseVivid else RoseVivid,
    unfocusedBorderColor = CrimsonBorder,
    errorBorderColor = RoseVivid,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = RoseSoft,
    unfocusedLabelColor = TextSecondary,
    cursorColor = RoseVivid
)
