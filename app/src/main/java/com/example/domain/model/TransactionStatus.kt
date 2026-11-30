package com.example.domain.model

enum class TransactionStatus(val displayName: String) {
    SUCCESS("Success"),
    PENDING("Pending"),
    FAILED("Failed");

    companion object {
        fun fromName(raw: String?): TransactionStatus {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SUCCESS
        }
    }
}
