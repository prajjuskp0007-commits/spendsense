package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.data.local.ReceiptEntity
import com.example.data.receipt.OcrExtractionResult
import com.example.data.receipt.PickedReceiptFile
import com.example.data.receipt.ReceiptOcrExtractor
import com.example.data.receipt.ReceiptStorageHelper
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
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
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoseVivid
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReceiptBitmapPreview(
    bytes: ByteArray?,
    isPdf: Boolean,
    pageIndex: Int = 0,
    onPageCountResolved: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewState by produceState<Pair<Bitmap?, Int>>(
        initialValue = null to 0,
        key1 = bytes,
        key2 = isPdf,
        key3 = pageIndex
    ) {
        value = if (bytes == null || bytes.isEmpty()) {
            null to 0
        } else {
            withContext(Dispatchers.IO) {
                ReceiptStorageHelper.decodePreviewBitmapFromBytes(
                    context = context,
                    bytes = bytes,
                    isPdf = isPdf,
                    pageIndex = pageIndex
                )
            }
        }
        onPageCountResolved(value.second)
    }

    val bitmap = previewState.first
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = if (isPdf) "PDF receipt page preview" else "Receipt image preview",
            contentScale = ContentScale.Fit,
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(CharcoalInput)
                .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(CharcoalInput)
                .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = RoseSoft,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = if (isPdf) "PDF Receipt Ready" else "Preview unavailable",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptUploadSheet(
    currency: CurrencyCode,
    expenses: List<ExpenseEntity>,
    isSaving: Boolean,
    onSaveReceipt: (
        pickedReceipt: PickedReceiptFile,
        amount: Double,
        merchantName: String,
        upiTransactionId: String,
        details: String,
        linkedExpenseId: String,
        ocrExtracted: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var pickedFile by remember { mutableStateOf<PickedReceiptFile?>(null) }
    var fileError by remember { mutableStateOf<String?>(null) }
    var ocrResult by remember { mutableStateOf<OcrExtractionResult?>(null) }
    var isScanningOcr by remember { mutableStateOf(false) }

    var amountText by remember { mutableStateOf("") }
    var merchantText by remember { mutableStateOf("") }
    var upiIdText by remember { mutableStateOf("") }
    var detailsText by remember { mutableStateOf("") }
    var linkedExpenseId by remember { mutableStateOf("") }

    fun handlePickedUri(uri: android.net.Uri) {
        scope.launch {
            fileError = null
            ocrResult = null
            val result = withContext(Dispatchers.IO) {
                ReceiptStorageHelper.readPickedReceipt(context, uri)
            }
            result
                .onSuccess { picked ->
                    pickedFile = picked
                }
                .onFailure { err ->
                    fileError = err.localizedMessage ?: err.message ?: "Unable to read receipt file."
                }
        }
    }

    fun runOcrExtraction() {
        val current = pickedFile ?: return
        scope.launch {
            isScanningOcr = true
            fileError = null
            val res = withContext(Dispatchers.IO) {
                ReceiptOcrExtractor.extractFromBytes(context, current.bytes, current.isPdf)
            }
            isScanningOcr = false
            res
                .onSuccess { extracted ->
                    ocrResult = extracted
                    extracted.amount?.let { amt ->
                        if (amountText.isBlank()) amountText = String.format(java.util.Locale.US, "%.2f", amt)
                    }
                    extracted.merchantName?.let { merch ->
                        if (merchantText.isBlank()) merchantText = merch
                    }
                    extracted.upiTransactionId?.let { utr ->
                        if (upiIdText.isBlank()) upiIdText = utr
                    }
                }
                .onFailure { err ->
                    ocrResult = OcrExtractionResult(
                        rawText = "",
                        isUncertain = true,
                        confidenceMessage = err.localizedMessage ?: "OCR could not read text cleanly. Enter details manually."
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Upload Bill or Receipt",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Supports JPG, JPEG, PNG, and PDF receipts with optional OCR auto-fill.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                        .testTag("receipt_pick_image_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Screenshot / Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        .testTag("receipt_pick_document_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF / Bill File", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (fileError != null) {
                Surface(
                    color = CrimsonMutedSurface,
                    border = BorderStroke(1.dp, RoseVivid),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = fileError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseSoft,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            pickedFile?.let { file ->
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    highlighted = true,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReceiptBitmapPreview(
                            bytes = file.bytes,
                            isPdf = file.isPdf,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 200.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${file.fileExtension.uppercase()} · ${ReceiptStorageHelper.formatFileSize(file.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            OutlinedButton(
                                onClick = { runOcrExtraction() },
                                enabled = !isScanningOcr,
                                border = BorderStroke(1.dp, CrimsonBorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("receipt_ocr_scan_button")
                            ) {
                                if (isScanningOcr) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = RoseVivid,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (isScanningOcr) "Scanning..." else "Auto-Extract OCR")
                            }
                        }

                        ocrResult?.let { ocr ->
                            val bannerBg = if (ocr.isUncertain) AmberSurface else EmeraldSurface
                            val bannerBorder = if (ocr.isUncertain) AmberCaution else EmeraldPositive
                            val bannerText = if (ocr.isUncertain) AmberCaution else EmeraldPositive
                            Surface(
                                color = bannerBg,
                                border = BorderStroke(1.dp, bannerBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (ocr.isUncertain) Icons.Rounded.WarningAmber else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = bannerText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = ocr.confidenceMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = merchantText,
                onValueChange = { merchantText = it },
                label = { Text("Merchant / Payee Name") },
                placeholder = { Text("e.g., Campus Canteen, Swiggy") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = receiptFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receipt_merchant_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        val sanitized = input.filter { it.isDigit() || it == '.' }
                        if (sanitized.count { it == '.' } <= 1) amountText = sanitized
                    },
                    label = { Text("Amount (${currency.symbol})") },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    colors = receiptFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("receipt_amount_input")
                )

                OutlinedTextField(
                    value = upiIdText,
                    onValueChange = { upiIdText = it },
                    label = { Text("UPI Txn ID / UTR") },
                    placeholder = { Text("Optional") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = receiptFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("receipt_utr_input")
                )
            }

            OutlinedTextField(
                value = detailsText,
                onValueChange = { detailsText = it },
                label = { Text("Transaction Details / Note") },
                placeholder = { Text("Items purchased or reference note") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = receiptFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receipt_details_input")
            )

            if (expenses.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ATTACH TO EXISTING EXPENSE (OPTIONAL)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = linkedExpenseId.isEmpty(),
                                onClick = { linkedExpenseId = "" },
                                label = { Text("Standalone Receipt") },
                                colors = receiptChipColors(),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = linkedExpenseId.isEmpty(),
                                    borderColor = SubtleBorder,
                                    selectedBorderColor = RoseVivid
                                )
                            )
                        }
                        items(expenses.take(12).size) { idx ->
                            val item = expenses[idx]
                            val selected = linkedExpenseId == item.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    linkedExpenseId = if (selected) "" else item.id
                                    if (!selected) {
                                        if (merchantText.isBlank()) merchantText = item.displayTitle
                                        if (amountText.isBlank()) {
                                            val conv = currency.convertFrom(item.amount, item.currencyCode)
                                            amountText = String.format(java.util.Locale.US, "%.2f", conv)
                                        }
                                        if (upiIdText.isBlank() && item.upiTransactionId.isNotBlank()) {
                                            upiIdText = item.upiTransactionId
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        "${item.displayTitle} · ${currency.format(currency.convertFrom(item.amount, item.currencyCode))}",
                                        maxLines = 1
                                    )
                                },
                                colors = receiptChipColors(),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = SubtleBorder,
                                    selectedBorderColor = RoseVivid
                                )
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val file = pickedFile
                    if (file == null) {
                        fileError = "Please pick a JPG, JPEG, PNG, or PDF receipt file first."
                        return@Button
                    }
                    val parsedAmt = amountText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onSaveReceipt(
                        file,
                        parsedAmt,
                        merchantText,
                        upiIdText,
                        detailsText,
                        linkedExpenseId,
                        ocrResult != null
                    )
                },
                enabled = !isSaving && pickedFile != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = CharcoalElevated,
                    disabledContentColor = TextMuted
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("receipt_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save Receipt", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptViewerSheet(
    uid: String,
    receipt: ReceiptEntity,
    currency: CurrencyCode,
    onDownloadReceipt: (ReceiptEntity) -> Unit,
    onShareReceipt: (ReceiptEntity) -> Unit,
    onDeleteReceipt: (ReceiptEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentPage by remember(receipt.id) { mutableIntStateOf(0) }
    var totalPages by remember(receipt.id) { mutableIntStateOf(1) }
    var confirmDelete by remember(receipt.id) { mutableStateOf(false) }

    val receiptBytes by produceState<ByteArray?>(initialValue = null, key1 = receipt.id, key2 = uid) {
        value = withContext(Dispatchers.IO) {
            ReceiptStorageHelper.resolveReceiptBytes(context, uid, receipt)
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = receipt.fileName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${receipt.fileExtension.uppercase()} · ${ReceiptStorageHelper.formatFileSize(receipt.sizeBytes)} · Uploaded ${DateUtils.formatDisplayDate(receipt.uploadDateEpochDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            ReceiptBitmapPreview(
                bytes = receiptBytes,
                isPdf = receipt.isPdf,
                pageIndex = currentPage,
                onPageCountResolved = { pages -> if (pages > 0) totalPages = pages },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 320.dp)
            )

            if (receipt.isPdf && totalPages > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (currentPage > 0) currentPage -= 1 },
                        enabled = currentPage > 0
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                            contentDescription = "Previous page",
                            tint = if (currentPage > 0) TextPrimary else TextMuted
                        )
                    }
                    Text(
                        text = "Page ${currentPage + 1} of $totalPages",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    IconButton(
                        onClick = { if (currentPage < totalPages - 1) currentPage += 1 },
                        enabled = currentPage < totalPages - 1
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                            contentDescription = "Next page",
                            tint = if (currentPage < totalPages - 1) TextPrimary else TextMuted
                        )
                    }
                }
            }

            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReceiptMetaLine("Merchant", receipt.merchantName.ifBlank { "Not specified" })
                    val formattedAmount = if (receipt.amount > 0.0) {
                        currency.format(currency.convertFrom(receipt.amount, receipt.currencyCode))
                    } else {
                        "Not specified"
                    }
                    ReceiptMetaLine("Amount", formattedAmount)
                    if (receipt.upiTransactionId.isNotBlank()) {
                        ReceiptMetaLine("UPI Txn ID", receipt.upiTransactionId)
                    }
                    if (receipt.transactionDetails.isNotBlank()) {
                        ReceiptMetaLine("Details", receipt.transactionDetails)
                    }
                    if (receipt.ocrExtracted) {
                        ReceiptMetaLine("OCR Scan", "Auto-extracted fields verified")
                    }
                }
            }

            HorizontalDivider(color = SubtleBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onDownloadReceipt(receipt) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("viewer_download_receipt_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download")
                }

                OutlinedButton(
                    onClick = { onShareReceipt(receipt) },
                    border = BorderStroke(1.dp, CrimsonBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("viewer_share_receipt_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }

            OutlinedButton(
                onClick = { confirmDelete = true },
                border = BorderStroke(1.dp, CrimsonBorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("viewer_delete_receipt_button")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Delete Receipt")
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = CharcoalElevated,
            title = { Text("Delete Receipt?", color = TextPrimary) },
            text = {
                Text(
                    "Remove ${receipt.fileName} from your receipt storage? Any linked expense will stay intact.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteReceipt(receipt)
                        onDismiss()
                    }
                ) {
                    Text("Delete", color = RoseVivid, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ReceiptMetaLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun receiptFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CharcoalInput,
    unfocusedContainerColor = CharcoalInput,
    focusedBorderColor = RoseVivid,
    unfocusedBorderColor = SubtleBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = RoseSoft,
    unfocusedLabelColor = TextSecondary,
    cursorColor = RoseVivid
)

@Composable
private fun receiptChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = CharcoalInput,
    labelColor = TextSecondary,
    selectedContainerColor = CrimsonMutedSurface,
    selectedLabelColor = RoseSoft
)
