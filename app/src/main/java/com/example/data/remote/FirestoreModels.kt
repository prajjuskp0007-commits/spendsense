package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.ExpenseEntity
import com.example.data.local.ReceiptEntity
import com.example.domain.model.AvatarAccentColor
import com.example.domain.model.CurrencyCode
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.LivingArrangement
import com.example.domain.model.ParentInvite
import com.example.domain.model.ParentLink
import com.example.domain.model.PaymentMode
import com.example.domain.model.SharedExpense
import com.example.domain.model.TransactionStatus
import com.example.domain.model.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val collegeName: String = "",
    val livingArrangement: String = LivingArrangement.HOSTEL_STUDENT.name,
    val monthlyAllowance: Double = 0.0,
    val allowanceCurrencyCode: String = CurrencyCode.INR.code,
    val microSpendThreshold: Double = 200.0,
    val thresholdCurrencyCode: String = CurrencyCode.INR.code,
    val preferredCurrency: String = CurrencyCode.INR.code,
    val avatarAccent: String = AvatarAccentColor.CRIMSON.name,
    val activeDatasetLabel: String = "Personal Log",
    val onboardingCompleted: Boolean = false,
    val seededInitialData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomainProfile(): UserProfile {
        return UserProfile(
            fullName = fullName,
            collegeName = collegeName,
            livingArrangement = LivingArrangement.fromName(livingArrangement),
            monthlyAllowance = monthlyAllowance.takeIf { it > 0.0 },
            allowanceCurrencyCode = CurrencyCode.fromCode(allowanceCurrencyCode).code,
            microSpendThreshold = microSpendThreshold.takeIf { it > 0.0 },
            thresholdCurrencyCode = CurrencyCode.fromCode(thresholdCurrencyCode).code,
            avatarAccent = AvatarAccentColor.fromName(avatarAccent),
            hasCompletedOnboarding = onboardingCompleted
        )
    }

    fun resolveCurrency(): CurrencyCode = CurrencyCode.fromCode(preferredCurrency)
}

@Keep
@IgnoreExtraProperties
data class FirestoreExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Double = 0.0,
    val currencyCode: String = CurrencyCode.INR.code,
    val category: String = ExpenseCategory.MISC.name,
    val customCategoryName: String = "",
    val paymentMode: String = PaymentMode.UPI.name,
    val dateEpochDay: Long = 0L,
    val timeMinutes: Int = 720,
    val merchantName: String = "",
    val upiTransactionId: String = "",
    val status: String = TransactionStatus.SUCCESS.name,
    val note: String = "",
    val receiptId: String = "",
    val receiptFileName: String = "",
    val createdAtMillis: Long = 0L,
    val sampleEntry: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toExpenseEntity(): ExpenseEntity {
        val resolvedCategory = ExpenseCategory.entries.firstOrNull { it.name == category }
            ?: ExpenseCategory.MISC
        val resolvedMode = PaymentMode.entries.firstOrNull { it.name == paymentMode }
            ?: PaymentMode.UPI
        val resolvedStatus = TransactionStatus.fromName(status)
        return ExpenseEntity(
            id = id,
            amount = amount,
            currencyCode = CurrencyCode.fromCode(currencyCode).code,
            category = resolvedCategory,
            customCategoryName = customCategoryName.trim(),
            paymentMode = resolvedMode,
            dateEpochDay = dateEpochDay,
            timeMinutes = timeMinutes.coerceIn(0, 1439),
            merchantName = merchantName,
            upiTransactionId = upiTransactionId,
            status = resolvedStatus,
            note = note,
            receiptId = receiptId,
            receiptFileName = receiptFileName,
            createdAtMillis = createdAtMillis,
            sampleEntry = sampleEntry
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreReceipt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val expenseId: String = "",
    val fileName: String = "",
    val mimeType: String = "image/jpeg",
    val fileExtension: String = "jpg",
    val sizeBytes: Long = 0L,
    val uploadDateEpochDay: Long = 0L,
    val uploadTimestampMillis: Long = 0L,
    val amount: Double = 0.0,
    val currencyCode: String = CurrencyCode.INR.code,
    val merchantName: String = "",
    val transactionDetails: String = "",
    val upiTransactionId: String = "",
    val ocrExtracted: Boolean = false,
    val inlineContentBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toReceiptEntity(): ReceiptEntity {
        return ReceiptEntity(
            id = id,
            expenseId = expenseId,
            fileName = fileName,
            mimeType = mimeType,
            fileExtension = fileExtension,
            sizeBytes = sizeBytes,
            uploadDateEpochDay = uploadDateEpochDay,
            uploadTimestampMillis = uploadTimestampMillis,
            amount = amount,
            currencyCode = CurrencyCode.fromCode(currencyCode).code,
            merchantName = merchantName,
            transactionDetails = transactionDetails,
            upiTransactionId = upiTransactionId,
            ocrExtracted = ocrExtracted,
            inlineContentBase64 = inlineContentBase64
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreParentInvite(
    @DocumentId val id: String = "",
    val inviteCode: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val expiresAtMillis: Long = 0L,
    val createdAtMillis: Long = 0L,
    val used: Boolean = false,
    val usedByParentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ParentInvite = ParentInvite(
        inviteCode = inviteCode.ifBlank { id },
        studentId = studentId,
        studentName = studentName,
        studentEmail = studentEmail,
        createdAtMillis = createdAtMillis,
        expiresAtMillis = expiresAtMillis,
        used = used,
        usedByParentId = usedByParentId
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreParentLink(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val parentUid: String = "",
    val parentName: String = "",
    val parentEmail: String = "",
    val inviteCode: String = "",
    val status: String = "ACTIVE",
    val allowTransactionDetails: Boolean = false,
    val alertsEnabled: Boolean = true,
    val monthlyLimit: Double = 0.0,
    val limitCurrencyCode: String = CurrencyCode.INR.code,
    val categoryLimits: Map<String, Double> = emptyMap(),
    val summaryTotalSpent: Double = 0.0,
    val summaryDailySpent: Double = 0.0,
    val summaryMonthlySpent: Double = 0.0,
    val summaryTransactionCount: Int = 0,
    val summaryCategoryTotals: Map<String, Double> = emptyMap(),
    val summaryUpdatedAtMillis: Long = 0L,
    val activeAlerts: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ParentLink = ParentLink(
        studentId = studentId.ifBlank { id },
        studentName = studentName,
        studentEmail = studentEmail,
        parentUid = parentUid,
        parentName = parentName,
        parentEmail = parentEmail,
        inviteCode = inviteCode,
        status = status,
        allowTransactionDetails = allowTransactionDetails,
        alertsEnabled = alertsEnabled,
        monthlyLimit = monthlyLimit,
        limitCurrencyCode = CurrencyCode.fromCode(limitCurrencyCode).code,
        categoryLimits = categoryLimits,
        summaryTotalSpent = summaryTotalSpent,
        summaryDailySpent = summaryDailySpent,
        summaryMonthlySpent = summaryMonthlySpent,
        summaryTransactionCount = summaryTransactionCount,
        summaryCategoryTotals = summaryCategoryTotals,
        summaryUpdatedAtMillis = summaryUpdatedAtMillis,
        activeAlerts = activeAlerts
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSharedExpense(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val parentUid: String = "",
    val amount: Double = 0.0,
    val currencyCode: String = CurrencyCode.INR.code,
    val category: String = ExpenseCategory.MISC.name,
    val customCategoryName: String = "",
    val paymentMode: String = PaymentMode.UPI.name,
    val dateEpochDay: Long = 0L,
    val timeMinutes: Int = 720,
    val merchantName: String = "",
    val status: String = TransactionStatus.SUCCESS.name,
    val note: String = "",
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SharedExpense = SharedExpense(
        id = id,
        studentId = studentId,
        parentUid = parentUid,
        amount = amount,
        currencyCode = CurrencyCode.fromCode(currencyCode).code,
        category = ExpenseCategory.entries.firstOrNull { it.name == category } ?: ExpenseCategory.MISC,
        customCategoryName = customCategoryName.trim(),
        paymentMode = PaymentMode.entries.firstOrNull { it.name == paymentMode } ?: PaymentMode.UPI,
        dateEpochDay = dateEpochDay,
        timeMinutes = timeMinutes.coerceIn(0, 1439),
        merchantName = merchantName,
        status = TransactionStatus.fromName(status),
        note = note,
        createdAtMillis = createdAtMillis
    )
}

object SafeFirestoreMapper {
    private fun safeString(data: Map<String, Any?>, key: String, default: String = ""): String {
        val raw = data[key] ?: return default
        return when (raw) {
            is String -> raw
            is Number, is Boolean -> raw.toString()
            else -> default
        }
    }

    private fun safeDouble(data: Map<String, Any?>, key: String, default: Double = 0.0): Double {
        val raw = data[key] ?: return default
        val parsed = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().toDoubleOrNull()
            else -> null
        }
        return parsed?.takeIf { it.isFinite() } ?: default
    }

    private fun safeLong(data: Map<String, Any?>, key: String, default: Long = 0L): Long {
        val raw = data[key] ?: return default
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull() ?: default
            is Timestamp -> raw.seconds * 1000L
            else -> default
        }
    }

    private fun safeInt(data: Map<String, Any?>, key: String, default: Int = 0): Int {
        val raw = data[key] ?: return default
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull() ?: default
            else -> default
        }
    }

    private fun safeBoolean(data: Map<String, Any?>, key: String, default: Boolean = false): Boolean {
        val raw = data[key] ?: return default
        return when (raw) {
            is Boolean -> raw
            is String -> when {
                raw.equals("true", ignoreCase = true) -> true
                raw.equals("false", ignoreCase = true) -> false
                else -> default
            }
            is Number -> raw.toInt() != 0
            else -> default
        }
    }

    private fun safeTimestamp(data: Map<String, Any?>, key: String): Timestamp? {
        return data[key] as? Timestamp
    }

    private fun safeStringDoubleMap(data: Map<String, Any?>, key: String): Map<String, Double> {
        val rawMap = data[key] as? Map<*, *> ?: return emptyMap()
        val result = linkedMapOf<String, Double>()
        rawMap.forEach { (k, v) ->
            val keyStr = (k as? String)?.trim().orEmpty()
            val valueDouble = when (v) {
                is Number -> v.toDouble()
                is String -> v.trim().toDoubleOrNull()
                else -> null
            }?.takeIf { it.isFinite() }
            if (keyStr.isNotEmpty() && valueDouble != null) {
                result[keyStr] = valueDouble
            }
        }
        return result
    }

    private fun safeStringList(data: Map<String, Any?>, key: String): List<String> {
        val rawList = data[key] as? Iterable<*> ?: return emptyList()
        return rawList.mapNotNull { item ->
            (item as? String)?.takeIf { it.isNotBlank() }
        }
    }

    fun userProfileFromMap(docId: String, data: Map<String, Any?>): FirestoreUserProfile {
        return FirestoreUserProfile(
            id = docId,
            userId = safeString(data, "userId", docId),
            fullName = safeString(data, "fullName"),
            collegeName = safeString(data, "collegeName"),
            livingArrangement = safeString(data, "livingArrangement", LivingArrangement.HOSTEL_STUDENT.name),
            monthlyAllowance = safeDouble(data, "monthlyAllowance", 0.0),
            allowanceCurrencyCode = safeString(data, "allowanceCurrencyCode", CurrencyCode.INR.code),
            microSpendThreshold = safeDouble(data, "microSpendThreshold", 200.0),
            thresholdCurrencyCode = safeString(data, "thresholdCurrencyCode", CurrencyCode.INR.code),
            preferredCurrency = safeString(data, "preferredCurrency", CurrencyCode.INR.code),
            avatarAccent = safeString(data, "avatarAccent", AvatarAccentColor.CRIMSON.name),
            activeDatasetLabel = safeString(data, "activeDatasetLabel", "Personal Log").ifBlank { "Personal Log" },
            onboardingCompleted = safeBoolean(data, "onboardingCompleted", false),
            seededInitialData = safeBoolean(data, "seededInitialData", false),
            createdAt = safeTimestamp(data, "createdAt"),
            updatedAt = safeTimestamp(data, "updatedAt")
        )
    }

    fun expenseFromMap(docId: String, data: Map<String, Any?>): FirestoreExpense {
        return FirestoreExpense(
            id = docId,
            userId = safeString(data, "userId"),
            amount = safeDouble(data, "amount", 0.0),
            currencyCode = safeString(data, "currencyCode", CurrencyCode.INR.code),
            category = safeString(data, "category", ExpenseCategory.MISC.name),
            customCategoryName = safeString(data, "customCategoryName"),
            paymentMode = safeString(data, "paymentMode", PaymentMode.UPI.name),
            dateEpochDay = safeLong(data, "dateEpochDay", 0L),
            timeMinutes = safeInt(data, "timeMinutes", 720).coerceIn(0, 1439),
            merchantName = safeString(data, "merchantName"),
            upiTransactionId = safeString(data, "upiTransactionId"),
            status = safeString(data, "status", TransactionStatus.SUCCESS.name),
            note = safeString(data, "note"),
            receiptId = safeString(data, "receiptId"),
            receiptFileName = safeString(data, "receiptFileName"),
            createdAtMillis = safeLong(data, "createdAtMillis", 0L),
            sampleEntry = safeBoolean(data, "sampleEntry", false),
            createdAt = safeTimestamp(data, "createdAt"),
            updatedAt = safeTimestamp(data, "updatedAt")
        )
    }

    fun receiptFromMap(docId: String, data: Map<String, Any?>): FirestoreReceipt {
        return FirestoreReceipt(
            id = docId,
            userId = safeString(data, "userId"),
            expenseId = safeString(data, "expenseId"),
            fileName = safeString(data, "fileName"),
            mimeType = safeString(data, "mimeType", "image/jpeg").ifBlank { "image/jpeg" },
            fileExtension = safeString(data, "fileExtension", "jpg").ifBlank { "jpg" },
            sizeBytes = safeLong(data, "sizeBytes", 0L),
            uploadDateEpochDay = safeLong(data, "uploadDateEpochDay", 0L),
            uploadTimestampMillis = safeLong(data, "uploadTimestampMillis", 0L),
            amount = safeDouble(data, "amount", 0.0),
            currencyCode = safeString(data, "currencyCode", CurrencyCode.INR.code),
            merchantName = safeString(data, "merchantName"),
            transactionDetails = safeString(data, "transactionDetails"),
            upiTransactionId = safeString(data, "upiTransactionId"),
            ocrExtracted = safeBoolean(data, "ocrExtracted", false),
            inlineContentBase64 = safeString(data, "inlineContentBase64"),
            createdAt = safeTimestamp(data, "createdAt"),
            updatedAt = safeTimestamp(data, "updatedAt")
        )
    }

    fun parentInviteFromMap(docId: String, data: Map<String, Any?>): FirestoreParentInvite {
        return FirestoreParentInvite(
            id = docId,
            inviteCode = safeString(data, "inviteCode", docId).ifBlank { docId },
            studentId = safeString(data, "studentId"),
            studentName = safeString(data, "studentName"),
            studentEmail = safeString(data, "studentEmail"),
            expiresAtMillis = safeLong(data, "expiresAtMillis", 0L),
            createdAtMillis = safeLong(data, "createdAtMillis", 0L),
            used = safeBoolean(data, "used", false),
            usedByParentId = safeString(data, "usedByParentId"),
            createdAt = safeTimestamp(data, "createdAt"),
            updatedAt = safeTimestamp(data, "updatedAt")
        )
    }

    fun parentLinkFromMap(docId: String, data: Map<String, Any?>): FirestoreParentLink {
        return FirestoreParentLink(
            id = docId,
            studentId = safeString(data, "studentId", docId).ifBlank { docId },
            studentName = safeString(data, "studentName"),
            studentEmail = safeString(data, "studentEmail"),
            parentUid = safeString(data, "parentUid"),
            parentName = safeString(data, "parentName"),
            parentEmail = safeString(data, "parentEmail"),
            inviteCode = safeString(data, "inviteCode"),
            status = safeString(data, "status", "ACTIVE").ifBlank { "ACTIVE" },
            allowTransactionDetails = safeBoolean(data, "allowTransactionDetails", false),
            alertsEnabled = safeBoolean(data, "alertsEnabled", true),
            monthlyLimit = safeDouble(data, "monthlyLimit", 0.0),
            limitCurrencyCode = safeString(data, "limitCurrencyCode", CurrencyCode.INR.code),
            categoryLimits = safeStringDoubleMap(data, "categoryLimits"),
            summaryTotalSpent = safeDouble(data, "summaryTotalSpent", 0.0),
            summaryDailySpent = safeDouble(data, "summaryDailySpent", 0.0),
            summaryMonthlySpent = safeDouble(data, "summaryMonthlySpent", 0.0),
            summaryTransactionCount = safeInt(data, "summaryTransactionCount", 0),
            summaryCategoryTotals = safeStringDoubleMap(data, "summaryCategoryTotals"),
            summaryUpdatedAtMillis = safeLong(data, "summaryUpdatedAtMillis", 0L),
            activeAlerts = safeStringList(data, "activeAlerts"),
            createdAt = safeTimestamp(data, "createdAt"),
            updatedAt = safeTimestamp(data, "updatedAt")
        )
    }

    fun sharedExpenseFromMap(docId: String, data: Map<String, Any?>): FirestoreSharedExpense {
        return FirestoreSharedExpense(
            id = docId,
            studentId = safeString(data, "studentId"),
            parentUid = safeString(data, "parentUid"),
            amount = safeDouble(data, "amount", 0.0),
            currencyCode = safeString(data, "currencyCode", CurrencyCode.INR.code),
            category = safeString(data, "category", ExpenseCategory.MISC.name),
            customCategoryName = safeString(data, "customCategoryName"),
            paymentMode = safeString(data, "paymentMode", PaymentMode.UPI.name),
            dateEpochDay = safeLong(data, "dateEpochDay", 0L),
            timeMinutes = safeInt(data, "timeMinutes", 720).coerceIn(0, 1439),
            merchantName = safeString(data, "merchantName"),
            status = safeString(data, "status", TransactionStatus.SUCCESS.name),
            note = safeString(data, "note"),
            createdAtMillis = safeLong(data, "createdAtMillis", 0L),
            createdAt = safeTimestamp(data, "createdAt"),
            updatedAt = safeTimestamp(data, "updatedAt")
        )
    }
}

private fun DocumentSnapshot.estimatedDataOrNull(): Map<String, Any?>? {
    if (!exists()) return null
    return getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
}

fun DocumentSnapshot.toSafeFirestoreUserProfile(): FirestoreUserProfile? =
    estimatedDataOrNull()?.let { SafeFirestoreMapper.userProfileFromMap(id, it) }

fun DocumentSnapshot.toSafeFirestoreExpense(): FirestoreExpense? =
    estimatedDataOrNull()?.let { SafeFirestoreMapper.expenseFromMap(id, it) }

fun DocumentSnapshot.toSafeFirestoreReceipt(): FirestoreReceipt? =
    estimatedDataOrNull()?.let { SafeFirestoreMapper.receiptFromMap(id, it) }

fun DocumentSnapshot.toSafeFirestoreParentInvite(): FirestoreParentInvite? =
    estimatedDataOrNull()?.let { SafeFirestoreMapper.parentInviteFromMap(id, it) }

fun DocumentSnapshot.toSafeFirestoreParentLink(): FirestoreParentLink? =
    estimatedDataOrNull()?.let { SafeFirestoreMapper.parentLinkFromMap(id, it) }

fun DocumentSnapshot.toSafeFirestoreSharedExpense(): FirestoreSharedExpense? =
    estimatedDataOrNull()?.let { SafeFirestoreMapper.sharedExpenseFromMap(id, it) }

