package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.data.local.ReceiptEntity
import com.example.data.receipt.ReceiptStorageHelper
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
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
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    uid: String,
    expense: ExpenseEntity,
    linkedReceipt: ReceiptEntity?,
    currency: CurrencyCode,
    onEdit: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    onViewReceipt: (ReceiptEntity) -> Unit,
    onDownloadReceipt: (ReceiptEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmDelete by remember(expense.id) { mutableStateOf(false) }

    val converted = currency.convertFrom(expense.amount, expense.currencyCode)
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

    val receiptBytes by produceState<ByteArray?>(initialValue = null, key1 = linkedReceipt?.id, key2 = uid) {
        value = if (linkedReceipt == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                ReceiptStorageHelper.resolveReceiptBytes(context, uid, linkedReceipt)
            }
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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expense.displayTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${DateUtils.formatDisplayDate(expense.dateEpochDay)} · ${DateUtils.formatTime(expense.timeMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = currency.format(converted),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(statusBg)
                            .border(1.dp, statusColor, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = expense.status.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailLine("Category", expense.effectiveCategoryLabel)
                    DetailLine("Payment Method", expense.paymentMode.displayName)
                    if (expense.merchantName.isNotBlank()) {
                        DetailLine("Merchant / Receiver", expense.merchantName)
                    }
                    if (expense.upiTransactionId.isNotBlank()) {
                        DetailLine("UPI Txn ID / UTR", expense.upiTransactionId)
                    }
                    if (expense.note.isNotBlank()) {
                        DetailLine("Note / Description", expense.note)
                    }
                    if (expense.hasReceipt) {
                        DetailLine("Receipt File", linkedReceipt?.fileName ?: expense.receiptFileName)
                    }
                }
            }

            if (linkedReceipt != null) {
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    highlighted = true,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = RoseSoft,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Attached Receipt (${linkedReceipt.fileExtension.uppercase()})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        ReceiptBitmapPreview(
                            bytes = receiptBytes,
                            isPdf = linkedReceipt.isPdf,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 180.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onViewReceipt(linkedReceipt) },
                                border = BorderStroke(1.dp, CrimsonBorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("View Full")
                            }
                            OutlinedButton(
                                onClick = { onDownloadReceipt(linkedReceipt) },
                                border = BorderStroke(1.dp, CrimsonBorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download")
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = SubtleBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_edit_transaction_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }

                OutlinedButton(
                    onClick = { confirmDelete = true },
                    border = BorderStroke(1.dp, CrimsonBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseSoft),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_delete_transaction_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete")
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = CharcoalElevated,
            title = { Text("Delete Transaction?", color = TextPrimary) },
            text = {
                Text(
                    "Remove \"${expense.displayTitle}\" (${currency.format(converted)}) from your ledger?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteConfirmed()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    allCount: Int,
    filteredCount: Int,
    hasActiveFilters: Boolean,
    initialUseFiltered: Boolean = hasActiveFilters,
    onDownloadCsv: (useFiltered: Boolean) -> Unit,
    onShareCsv: (useFiltered: Boolean) -> Unit,
    onDownloadPdf: (useFiltered: Boolean) -> Unit,
    onSharePdf: (useFiltered: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var useFiltered by remember(hasActiveFilters, initialUseFiltered) {
        mutableStateOf(hasActiveFilters && initialUseFiltered)
    }
    val effectiveCount = if (useFiltered) filteredCount else allCount

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CharcoalCard,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Export Activity & Reports",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Export structured CSV spreadsheets or multi-page PDF reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "EXPORT SCOPE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = !useFiltered,
                        onClick = { useFiltered = false },
                        label = { Text("All Transactions ($allCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalInput,
                            labelColor = TextSecondary,
                            selectedContainerColor = CrimsonMutedSurface,
                            selectedLabelColor = RoseSoft
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = !useFiltered,
                            borderColor = SubtleBorder,
                            selectedBorderColor = RoseVivid
                        ),
                        modifier = Modifier.testTag("export_scope_all_chip")
                    )
                    FilterChip(
                        selected = useFiltered,
                        onClick = { useFiltered = true },
                        enabled = filteredCount > 0,
                        label = { Text("Filtered ($filteredCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalInput,
                            labelColor = TextSecondary,
                            selectedContainerColor = CrimsonMutedSurface,
                            selectedLabelColor = RoseSoft
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = filteredCount > 0,
                            selected = useFiltered,
                            borderColor = SubtleBorder,
                            selectedBorderColor = RoseVivid
                        ),
                        modifier = Modifier.testTag("export_scope_filtered_chip")
                    )
                }
            }

            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, tint = RoseSoft, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("CSV Activity Export", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "Excel & Google Sheets ready · $effectiveCount records",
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
                            onClick = { onDownloadCsv(useFiltered) },
                            enabled = effectiveCount > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sheet_download_csv_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download CSV")
                        }
                        OutlinedButton(
                            onClick = { onShareCsv(useFiltered) },
                            enabled = effectiveCount > 0,
                            border = BorderStroke(1.dp, CrimsonBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sheet_share_csv_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share CSV")
                        }
                    }
                }
            }

            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                highlighted = true,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = RoseVivid, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("PDF Expense Report", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "Includes student summary, category totals & paginated ledger",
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
                            onClick = { onDownloadPdf(useFiltered) },
                            enabled = effectiveCount > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sheet_download_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download PDF")
                        }
                        OutlinedButton(
                            onClick = { onSharePdf(useFiltered) },
                            enabled = effectiveCount > 0,
                            border = BorderStroke(1.dp, CrimsonBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sheet_share_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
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
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}
