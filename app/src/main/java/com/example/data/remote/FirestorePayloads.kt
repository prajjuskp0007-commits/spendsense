package com.example.data.remote

import com.example.data.local.ExpenseEntity
import com.example.data.local.ReceiptEntity
import com.example.domain.model.AvatarAccentColor
import com.example.domain.model.CurrencyCode
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.LivingArrangement
import com.google.firebase.firestore.FieldValue

internal object FirestorePayloads {

    fun normalizeUpiTransactionId(raw: String): String {
        return raw.trim().uppercase().replace(Regex("\\s+"), "").take(64)
    }

    fun normalizeCustomCategoryName(category: ExpenseCategory, raw: String): String {
        return if (category == ExpenseCategory.OTHER_CUSTOM) {
            raw.trim().take(40)
        } else {
            ""
        }
    }

    fun buildCreateUserPayload(
        uid: String,
        fullName: String,
        collegeName: String,
        livingArrangement: LivingArrangement,
        monthlyAllowance: Double,
        allowanceCurrencyCode: CurrencyCode,
        microSpendThreshold: Double,
        thresholdCurrencyCode: CurrencyCode,
        preferredCurrency: CurrencyCode,
        avatarAccent: AvatarAccentColor,
        activeDatasetLabel: String,
        onboardingCompleted: Boolean,
        seededInitialData: Boolean
    ): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "fullName" to fullName.trim().take(80),
            "collegeName" to collegeName.trim().take(100),
            "livingArrangement" to livingArrangement.name,
            "monthlyAllowance" to monthlyAllowance.coerceIn(0.0, 100_000_000.0),
            "allowanceCurrencyCode" to allowanceCurrencyCode.code,
            "microSpendThreshold" to microSpendThreshold.coerceIn(1.0, 10_000_000.0),
            "thresholdCurrencyCode" to thresholdCurrencyCode.code,
            "preferredCurrency" to preferredCurrency.code,
            "avatarAccent" to avatarAccent.name,
            "activeDatasetLabel" to activeDatasetLabel.trim().ifEmpty { "Personal Log" }.take(60),
            "onboardingCompleted" to onboardingCompleted,
            "seededInitialData" to seededInitialData,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun buildCreateExpensePayload(
        uid: String,
        expense: ExpenseEntity
    ): Map<String, Any> {
        val safeAmount = expense.amount.takeIf { it.isFinite() && it > 0.0 }
            ?.coerceAtMost(100_000_000.0) ?: 1.0
        val safeCurrency = CurrencyCode.fromCode(expense.currencyCode).code
        val safeDate = expense.dateEpochDay.coerceIn(0L, 100_000L)
        val safeTime = expense.timeMinutes.coerceIn(0, 1439)
        val safeMerchant = expense.merchantName.trim().take(100)
        val safeUtr = normalizeUpiTransactionId(expense.upiTransactionId)
        val safeNote = expense.note.trim().take(200)
        val safeReceiptId = expense.receiptId.trim().take(128)
        val safeReceiptFile = expense.receiptFileName.trim().take(160)
        val safeCreatedAtMillis = expense.createdAtMillis.coerceAtLeast(0L)
        val safeCustomCategory = normalizeCustomCategoryName(expense.category, expense.customCategoryName)
        return mapOf(
            "userId" to uid,
            "amount" to safeAmount,
            "currencyCode" to safeCurrency,
            "category" to expense.category.name,
            "customCategoryName" to safeCustomCategory,
            "paymentMode" to expense.paymentMode.name,
            "dateEpochDay" to safeDate,
            "timeMinutes" to safeTime,
            "merchantName" to safeMerchant,
            "upiTransactionId" to safeUtr,
            "status" to expense.status.name,
            "note" to safeNote,
            "receiptId" to safeReceiptId,
            "receiptFileName" to safeReceiptFile,
            "createdAtMillis" to safeCreatedAtMillis,
            "sampleEntry" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun buildUpdateExpensePayload(expense: ExpenseEntity): Map<String, Any> {
        val safeAmount = expense.amount.takeIf { it.isFinite() && it > 0.0 }
            ?.coerceAtMost(100_000_000.0) ?: 1.0
        val safeCurrency = CurrencyCode.fromCode(expense.currencyCode).code
        val safeDate = expense.dateEpochDay.coerceIn(0L, 100_000L)
        val safeTime = expense.timeMinutes.coerceIn(0, 1439)
        val safeMerchant = expense.merchantName.trim().take(100)
        val safeUtr = normalizeUpiTransactionId(expense.upiTransactionId)
        val safeNote = expense.note.trim().take(200)
        val safeReceiptId = expense.receiptId.trim().take(128)
        val safeReceiptFile = expense.receiptFileName.trim().take(160)
        val safeCustomCategory = normalizeCustomCategoryName(expense.category, expense.customCategoryName)
        return mapOf(
            "amount" to safeAmount,
            "currencyCode" to safeCurrency,
            "category" to expense.category.name,
            "customCategoryName" to safeCustomCategory,
            "paymentMode" to expense.paymentMode.name,
            "dateEpochDay" to safeDate,
            "timeMinutes" to safeTime,
            "merchantName" to safeMerchant,
            "upiTransactionId" to safeUtr,
            "status" to expense.status.name,
            "note" to safeNote,
            "receiptId" to safeReceiptId,
            "receiptFileName" to safeReceiptFile,
            "sampleEntry" to false,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun buildCreateReceiptPayload(
        uid: String,
        receipt: ReceiptEntity
    ): Map<String, Any> {
        val safeAmount = receipt.amount.takeIf { it.isFinite() && it >= 0.0 }
            ?.coerceAtMost(100_000_000.0) ?: 0.0
        return mapOf(
            "userId" to uid,
            "expenseId" to receipt.expenseId.trim().take(128),
            "fileName" to receipt.fileName.trim().ifEmpty { "receipt.jpg" }.take(160),
            "mimeType" to receipt.mimeType.trim().lowercase(),
            "fileExtension" to receipt.fileExtension.trim().lowercase(),
            "sizeBytes" to receipt.sizeBytes.coerceIn(0L, 25_000_000L),
            "uploadDateEpochDay" to receipt.uploadDateEpochDay.coerceIn(0L, 100_000L),
            "uploadTimestampMillis" to receipt.uploadTimestampMillis.coerceAtLeast(0L),
            "amount" to safeAmount,
            "currencyCode" to CurrencyCode.fromCode(receipt.currencyCode).code,
            "merchantName" to receipt.merchantName.trim().take(100),
            "transactionDetails" to receipt.transactionDetails.trim().take(300),
            "upiTransactionId" to normalizeUpiTransactionId(receipt.upiTransactionId),
            "ocrExtracted" to receipt.ocrExtracted,
            "inlineContentBase64" to receipt.inlineContentBase64.take(650_000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun buildCreateSharedExpensePayload(
        studentId: String,
        parentUid: String,
        expense: ExpenseEntity
    ): Map<String, Any> {
        val safeCustomCategory = normalizeCustomCategoryName(expense.category, expense.customCategoryName)
        val safeAmount = expense.amount.takeIf { it.isFinite() && it > 0.0 }?.coerceAtMost(100_000_000.0) ?: 1.0
        return mapOf(
            "studentId" to studentId,
            "parentUid" to parentUid,
            "amount" to safeAmount,
            "currencyCode" to CurrencyCode.fromCode(expense.currencyCode).code,
            "category" to expense.category.name,
            "customCategoryName" to safeCustomCategory,
            "paymentMode" to expense.paymentMode.name,
            "dateEpochDay" to expense.dateEpochDay.coerceIn(0L, 100_000L),
            "timeMinutes" to expense.timeMinutes.coerceIn(0, 1439),
            "merchantName" to expense.merchantName.trim().take(100),
            "status" to expense.status.name,
            "note" to expense.note.trim().take(200),
            "createdAtMillis" to expense.createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}
