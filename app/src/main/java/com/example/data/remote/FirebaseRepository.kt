package com.example.data.remote

import com.example.data.local.ExpenseEntity
import com.example.data.local.ReceiptEntity
import com.example.data.remote.FirestorePayloads.buildCreateExpensePayload
import com.example.data.remote.FirestorePayloads.buildCreateReceiptPayload
import com.example.data.remote.FirestorePayloads.buildCreateUserPayload
import com.example.data.remote.FirestorePayloads.buildUpdateExpensePayload
import com.example.data.remote.FirestorePayloads.normalizeCustomCategoryName
import com.example.data.remote.FirestorePayloads.normalizeUpiTransactionId
import com.example.domain.model.AvatarAccentColor
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.LivingArrangement
import com.example.domain.model.PaymentMode
import com.example.domain.model.TransactionStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDocRef(uid: String): DocumentReference = db.collection("users").document(uid)
    private fun expensesCollection(uid: String) = userDocRef(uid).collection("expenses")
    private fun receiptsCollection(uid: String) = userDocRef(uid).collection("receipts")

    fun observeUserProfile(): Flow<FirestoreUserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDocRef(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toSafeFirestoreUserProfile()
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeExpenses(): Flow<List<ExpenseEntity>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/expenses"
        emitAll(
            expensesCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            runCatching { doc.toSafeFirestoreExpense()?.toExpenseEntity() }.getOrNull()
                        }
                        .sortedWith(
                            compareByDescending<ExpenseEntity> { it.dateEpochDay }
                                .thenByDescending { it.timeMinutes }
                                .thenByDescending { it.createdAtMillis }
                        )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeReceipts(): Flow<List<ReceiptEntity>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/receipts"
        emitAll(
            receiptsCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            runCatching { doc.toSafeFirestoreReceipt()?.toReceiptEntity() }.getOrNull()
                        }
                        .sortedByDescending { it.uploadTimestampMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Initializes a fresh zero-spending profile document for a brand-new user.
     * Never seeds sample, demo, or fake transactions.
     */
    suspend fun ensureInitialProfileIfNeeded(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = userDocRef(uid)
            docPath = userRef.path
            val userSnapshot = userRef.get().await()
            if (!userSnapshot.exists()) {
                userRef.set(
                    buildCreateUserPayload(
                        uid = uid,
                        fullName = "",
                        collegeName = "",
                        livingArrangement = LivingArrangement.HOSTEL_STUDENT,
                        monthlyAllowance = 0.0,
                        allowanceCurrencyCode = CurrencyCode.INR,
                        microSpendThreshold = 200.0,
                        thresholdCurrencyCode = CurrencyCode.INR,
                        preferredCurrency = CurrencyCode.INR,
                        avatarAccent = AvatarAccentColor.CRIMSON,
                        activeDatasetLabel = "Personal Log",
                        onboardingCompleted = false,
                        seededInitialData = false
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(
        fullName: String,
        collegeName: String,
        livingArrangement: LivingArrangement,
        monthlyAllowance: Double?,
        microSpendThreshold: Double?,
        preferredCurrency: CurrencyCode,
        avatarAccent: AvatarAccentColor
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Full name cannot be empty." }
            val cleanCollege = collegeName.trim().take(100)
            val safeAllowance = (monthlyAllowance ?: 0.0)
                .takeIf { it.isFinite() && it >= 0.0 }
                ?.coerceAtMost(100_000_000.0) ?: 0.0
            val defaultThreshold = preferredCurrency.microThreshold.coerceAtLeast(1.0)
            val safeThreshold = (microSpendThreshold ?: defaultThreshold)
                .takeIf { it.isFinite() && it > 0.0 }
                ?.coerceAtMost(10_000_000.0) ?: defaultThreshold

            val docRef = userDocRef(uid)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val mergeUpdates = mapOf(
                    "fullName" to cleanName,
                    "collegeName" to cleanCollege,
                    "livingArrangement" to livingArrangement.name,
                    "monthlyAllowance" to safeAllowance,
                    "allowanceCurrencyCode" to preferredCurrency.code,
                    "microSpendThreshold" to safeThreshold,
                    "thresholdCurrencyCode" to preferredCurrency.code,
                    "preferredCurrency" to preferredCurrency.code,
                    "avatarAccent" to avatarAccent.name,
                    "activeDatasetLabel" to "Personal Log",
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(mergeUpdates, SetOptions.merge()).await()
            } else {
                docRef.set(
                    buildCreateUserPayload(
                        uid = uid,
                        fullName = cleanName,
                        collegeName = cleanCollege,
                        livingArrangement = livingArrangement,
                        monthlyAllowance = safeAllowance,
                        allowanceCurrencyCode = preferredCurrency,
                        microSpendThreshold = safeThreshold,
                        thresholdCurrencyCode = preferredCurrency,
                        preferredCurrency = preferredCurrency,
                        avatarAccent = avatarAccent,
                        activeDatasetLabel = "Personal Log",
                        onboardingCompleted = true,
                        seededInitialData = false
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun skipOnboarding(): Result<Unit> = updateOnboardingFlag(completed = true)

    suspend fun setCurrency(currency: CurrencyCode): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = userDocRef(uid)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.set(
                    mapOf("preferredCurrency" to currency.code, "updatedAt" to FieldValue.serverTimestamp()),
                    SetOptions.merge()
                ).await()
            } else {
                docRef.set(
                    buildCreateUserPayload(
                        uid = uid,
                        fullName = "",
                        collegeName = "",
                        livingArrangement = LivingArrangement.HOSTEL_STUDENT,
                        monthlyAllowance = 0.0,
                        allowanceCurrencyCode = currency,
                        microSpendThreshold = currency.microThreshold,
                        thresholdCurrencyCode = currency,
                        preferredCurrency = currency,
                        avatarAccent = AvatarAccentColor.CRIMSON,
                        activeDatasetLabel = "Personal Log",
                        onboardingCompleted = false,
                        seededInitialData = false
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetUserProfile(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = userDocRef(uid)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.set(
                    mapOf(
                        "fullName" to "",
                        "collegeName" to "",
                        "livingArrangement" to LivingArrangement.HOSTEL_STUDENT.name,
                        "monthlyAllowance" to 0.0,
                        "allowanceCurrencyCode" to CurrencyCode.INR.code,
                        "microSpendThreshold" to 200.0,
                        "thresholdCurrencyCode" to CurrencyCode.INR.code,
                        "preferredCurrency" to CurrencyCode.INR.code,
                        "avatarAccent" to AvatarAccentColor.CRIMSON.name,
                        "activeDatasetLabel" to "Personal Log",
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            } else {
                docRef.set(
                    buildCreateUserPayload(
                        uid = uid,
                        fullName = "",
                        collegeName = "",
                        livingArrangement = LivingArrangement.HOSTEL_STUDENT,
                        monthlyAllowance = 0.0,
                        allowanceCurrencyCode = CurrencyCode.INR,
                        microSpendThreshold = 200.0,
                        thresholdCurrencyCode = CurrencyCode.INR,
                        preferredCurrency = CurrencyCode.INR,
                        avatarAccent = AvatarAccentColor.CRIMSON,
                        activeDatasetLabel = "Personal Log",
                        onboardingCompleted = true,
                        seededInitialData = false
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun ensureUniqueUpiTransactionId(
        uid: String,
        normalizedUtr: String,
        excludeExpenseId: String? = null
    ) {
        if (normalizedUtr.isEmpty()) return
        require(normalizedUtr.length in 6..64 && VALID_UTR_REGEX.matches(normalizedUtr)) {
            "UPI Transaction ID / UTR must be 6–64 alphanumeric characters."
        }
        val matches = expensesCollection(uid)
            .whereEqualTo("upiTransactionId", normalizedUtr)
            .get()
            .await()
        val duplicateExists = matches.documents.any { it.id != excludeExpenseId }
        if (duplicateExists) {
            throw IllegalArgumentException(
                "Duplicate UPI Transaction ID ($normalizedUtr). This transaction is already recorded."
            )
        }
    }

    suspend fun addExpense(
        amount: Double,
        currencyCode: CurrencyCode,
        category: ExpenseCategory,
        customCategoryName: String = "",
        paymentMode: PaymentMode,
        dateEpochDay: Long,
        timeMinutes: Int = DateUtils.currentTimeMinutes(),
        merchantName: String = "",
        upiTransactionId: String = "",
        status: TransactionStatus = TransactionStatus.SUCCESS,
        note: String = "",
        pendingReceipt: ReceiptEntity? = null
    ): Result<Pair<String, String?>> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            require(amount.isFinite() && amount > 0.0 && amount <= 100_000_000.0) {
                "Amount must be greater than 0."
            }
            val cleanCustomCat = normalizeCustomCategoryName(category, customCategoryName)
            if (category == ExpenseCategory.OTHER_CUSTOM) {
                require(cleanCustomCat.isNotBlank()) { "Please enter your custom expense category." }
            }
            val normalizedUtr = normalizeUpiTransactionId(upiTransactionId)
            ensureUniqueUpiTransactionId(uid, normalizedUtr)

            val expenseRef = expensesCollection(uid).document()
            docPath = expenseRef.path
            val batch = db.batch()

            var savedReceiptId: String? = null
            var savedReceiptName = ""
            if (pendingReceipt != null) {
                val receiptRef = receiptsCollection(uid).document()
                savedReceiptId = receiptRef.id
                savedReceiptName = pendingReceipt.fileName
                val finalReceipt = pendingReceipt.copy(
                    id = receiptRef.id,
                    expenseId = expenseRef.id,
                    amount = amount,
                    currencyCode = currencyCode.code,
                    merchantName = merchantName.trim().ifBlank { pendingReceipt.merchantName },
                    transactionDetails = note.trim().ifBlank { pendingReceipt.transactionDetails },
                    upiTransactionId = normalizedUtr.ifBlank { pendingReceipt.upiTransactionId }
                )
                batch.set(receiptRef, buildCreateReceiptPayload(uid, finalReceipt))
            }

            val entity = ExpenseEntity(
                id = expenseRef.id,
                amount = amount,
                currencyCode = currencyCode.code,
                category = category,
                customCategoryName = cleanCustomCat,
                paymentMode = paymentMode,
                dateEpochDay = dateEpochDay.coerceIn(0L, 100_000L),
                timeMinutes = timeMinutes.coerceIn(0, 1439),
                merchantName = merchantName.trim().take(100),
                upiTransactionId = normalizedUtr,
                status = status,
                note = note.trim().take(200),
                receiptId = savedReceiptId.orEmpty(),
                receiptFileName = savedReceiptName,
                createdAtMillis = System.currentTimeMillis().coerceAtLeast(0L),
                sampleEntry = false
            )
            batch.set(expenseRef, buildCreateExpensePayload(uid, entity))
            batch.commit().await()
            Result.success(expenseRef.id to savedReceiptId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateExpense(
        expense: ExpenseEntity,
        newReceipt: ReceiptEntity? = null,
        removeExistingReceipt: Boolean = false
    ): Result<String?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/${expense.id}"
        return try {
            val uid = requireUserId()
            require(expense.id.matches(VALID_ID_REGEX)) { "Invalid expense ID." }
            require(expense.amount.isFinite() && expense.amount > 0.0 && expense.amount <= 100_000_000.0) {
                "Amount must be greater than 0."
            }
            val cleanCustomCat = normalizeCustomCategoryName(expense.category, expense.customCategoryName)
            if (expense.category == ExpenseCategory.OTHER_CUSTOM) {
                require(cleanCustomCat.isNotBlank()) { "Please enter your custom expense category." }
            }
            val normalizedUtr = normalizeUpiTransactionId(expense.upiTransactionId)
            ensureUniqueUpiTransactionId(uid, normalizedUtr, excludeExpenseId = expense.id)

            val expenseRef = expensesCollection(uid).document(expense.id)
            docPath = expenseRef.path
            val batch = db.batch()

            var finalReceiptId = if (removeExistingReceipt) "" else expense.receiptId
            var finalReceiptName = if (removeExistingReceipt) "" else expense.receiptFileName
            var createdReceiptId: String? = null

            if (removeExistingReceipt && expense.receiptId.matches(VALID_ID_REGEX)) {
                val oldReceiptRef = receiptsCollection(uid).document(expense.receiptId)
                batch.update(
                    oldReceiptRef,
                    mapOf("expenseId" to "", "updatedAt" to FieldValue.serverTimestamp())
                )
            }

            if (newReceipt != null) {
                val receiptRef = receiptsCollection(uid).document()
                createdReceiptId = receiptRef.id
                finalReceiptId = receiptRef.id
                finalReceiptName = newReceipt.fileName
                val linkedReceipt = newReceipt.copy(
                    id = receiptRef.id,
                    expenseId = expense.id,
                    amount = expense.amount,
                    currencyCode = expense.currencyCode,
                    merchantName = expense.merchantName.trim().ifBlank { newReceipt.merchantName },
                    transactionDetails = expense.note.trim().ifBlank { newReceipt.transactionDetails },
                    upiTransactionId = normalizedUtr.ifBlank { newReceipt.upiTransactionId }
                )
                batch.set(receiptRef, buildCreateReceiptPayload(uid, linkedReceipt))
            }

            val updatedEntity = expense.copy(
                customCategoryName = cleanCustomCat,
                upiTransactionId = normalizedUtr,
                receiptId = finalReceiptId,
                receiptFileName = finalReceiptName
            )
            batch.update(expenseRef, buildUpdateExpensePayload(updatedEntity))
            batch.commit().await()
            Result.success(createdReceiptId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveStandaloneReceipt(receipt: ReceiptEntity): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/receipts"
        return try {
            val uid = requireUserId()
            val receiptRef = receiptsCollection(uid).document()
            docPath = receiptRef.path
            val batch = db.batch()
            batch.set(receiptRef, buildCreateReceiptPayload(uid, receipt.copy(id = receiptRef.id)))

            if (receipt.expenseId.matches(VALID_ID_REGEX)) {
                val expRef = expensesCollection(uid).document(receipt.expenseId)
                if (expRef.get().await().exists()) {
                    batch.update(
                        expRef,
                        mapOf(
                            "receiptId" to receiptRef.id,
                            "receiptFileName" to receipt.fileName.take(160),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(receiptRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReceipt(receipt: ReceiptEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/receipts/${receipt.id}"
        return try {
            val uid = requireUserId()
            require(receipt.id.matches(VALID_ID_REGEX)) { "Invalid receipt ID." }
            val receiptRef = receiptsCollection(uid).document(receipt.id)
            docPath = receiptRef.path
            val batch = db.batch()
            batch.delete(receiptRef)

            if (receipt.expenseId.matches(VALID_ID_REGEX)) {
                val expRef = expensesCollection(uid).document(receipt.expenseId)
                if (expRef.get().await().exists()) {
                    batch.update(
                        expRef,
                        mapOf(
                            "receiptId" to "",
                            "receiptFileName" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun restoreExpense(expense: ExpenseEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            val col = expensesCollection(uid)
            val docRef = if (expense.id.matches(VALID_ID_REGEX)) col.document(expense.id) else col.document()
            docPath = docRef.path
            docRef.set(buildCreateExpensePayload(uid, expense)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank()) { "Expense ID cannot be empty." }
            val docRef = expensesCollection(uid).document(expenseId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllExpenses(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            val existingDocs = expensesCollection(uid).get().await().documents
            val operations = mutableListOf<(WriteBatch) -> Unit>()
            existingDocs.forEach { doc -> operations.add { batch -> batch.delete(doc.reference) } }

            val userRef = userDocRef(uid)
            val userExists = userRef.get().await().exists()
            operations.add { batch ->
                if (userExists) {
                    batch.set(
                        userRef,
                        mapOf(
                            "activeDatasetLabel" to "Personal Log",
                            "seededInitialData" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                } else {
                    batch.set(
                        userRef,
                        buildCreateUserPayload(
                            uid = uid,
                            fullName = "",
                            collegeName = "",
                            livingArrangement = LivingArrangement.HOSTEL_STUDENT,
                            monthlyAllowance = 0.0,
                            allowanceCurrencyCode = CurrencyCode.INR,
                            microSpendThreshold = 200.0,
                            thresholdCurrencyCode = CurrencyCode.INR,
                            preferredCurrency = CurrencyCode.INR,
                            avatarAccent = AvatarAccentColor.CRIMSON,
                            activeDatasetLabel = "Personal Log",
                            onboardingCompleted = false,
                            seededInitialData = false
                        )
                    )
                }
            }
            commitChunked(operations)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun updateOnboardingFlag(completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = userDocRef(uid)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.set(
                    mapOf("onboardingCompleted" to completed, "updatedAt" to FieldValue.serverTimestamp()),
                    SetOptions.merge()
                ).await()
            } else {
                docRef.set(
                    buildCreateUserPayload(
                        uid = uid,
                        fullName = "",
                        collegeName = "",
                        livingArrangement = LivingArrangement.HOSTEL_STUDENT,
                        monthlyAllowance = 0.0,
                        allowanceCurrencyCode = CurrencyCode.INR,
                        microSpendThreshold = 200.0,
                        thresholdCurrencyCode = CurrencyCode.INR,
                        preferredCurrency = CurrencyCode.INR,
                        avatarAccent = AvatarAccentColor.CRIMSON,
                        activeDatasetLabel = "Personal Log",
                        onboardingCompleted = completed,
                        seededInitialData = false
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun commitChunked(operations: List<(WriteBatch) -> Unit>) {
        operations.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private companion object {
        val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_-]{1,128}$")
        val VALID_UTR_REGEX = Regex("^[A-Z0-9_-]{6,64}$")
    }
}
