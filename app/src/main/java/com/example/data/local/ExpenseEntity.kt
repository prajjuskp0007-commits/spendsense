package com.example.data.local

import com.example.domain.model.ExpenseCategory
import com.example.domain.model.PaymentMode
import com.example.domain.model.TransactionStatus

data class ExpenseEntity(
    val id: String = "",
    val amount: Double,
    val currencyCode: String = "INR",
    val category: ExpenseCategory,
    val customCategoryName: String = "",
    val paymentMode: PaymentMode,
    val dateEpochDay: Long,
    val timeMinutes: Int = 720,
    val merchantName: String = "",
    val upiTransactionId: String = "",
    val status: TransactionStatus = TransactionStatus.SUCCESS,
    val note: String = "",
    val receiptId: String = "",
    val receiptFileName: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val sampleEntry: Boolean = false
) {
    val effectiveCategoryLabel: String
        get() = if (category == ExpenseCategory.OTHER_CUSTOM && customCategoryName.isNotBlank()) {
            customCategoryName.trim()
        } else {
            category.displayName
        }

    val effectiveCategoryShortLabel: String
        get() = if (category == ExpenseCategory.OTHER_CUSTOM && customCategoryName.isNotBlank()) {
            customCategoryName.trim()
        } else {
            category.shortName
        }

    val displayTitle: String
        get() = merchantName.trim().ifBlank {
            note.trim().ifBlank { effectiveCategoryLabel }
        }

    val hasReceipt: Boolean
        get() = receiptId.isNotBlank() || receiptFileName.isNotBlank()
}
