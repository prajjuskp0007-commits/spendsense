package com.example.data.local

data class ReceiptEntity(
    val id: String = "",
    val expenseId: String = "",
    val fileName: String,
    val mimeType: String,
    val fileExtension: String,
    val sizeBytes: Long = 0L,
    val uploadDateEpochDay: Long = 0L,
    val uploadTimestampMillis: Long = System.currentTimeMillis(),
    val amount: Double = 0.0,
    val currencyCode: String = "INR",
    val merchantName: String = "",
    val transactionDetails: String = "",
    val upiTransactionId: String = "",
    val ocrExtracted: Boolean = false,
    val inlineContentBase64: String = ""
) {
    val isPdf: Boolean
        get() = mimeType.equals("application/pdf", ignoreCase = true) ||
            fileExtension.equals("pdf", ignoreCase = true)
}
