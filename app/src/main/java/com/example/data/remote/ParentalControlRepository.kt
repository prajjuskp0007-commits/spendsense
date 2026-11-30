package com.example.data.remote

import com.example.data.local.ExpenseEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.ParentalAlertCalculator
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ParentInvite
import com.example.domain.model.ParentLink
import com.example.domain.model.SharedExpense
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import kotlin.math.abs

class ParentalControlRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val random = SecureRandom()

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before using Parental Control.")
    }

    private fun invitesCollection() = db.collection("parent_invites")
    private fun parentLinksCollection() = db.collection("parent_links")
    private fun sharedExpensesCollection(studentId: String) =
        parentLinksCollection().document(studentId).collection("shared_expenses")

    fun observeStudentInvite(): Flow<ParentInvite?> = flow {
        val uid = requireUserId()
        val path = "parent_invites"
        emitAll(
            invitesCollection()
                .whereEqualTo("studentId", uid)
                .snapshots()
                .map { snapshot ->
                    val now = System.currentTimeMillis()
                    snapshot.documents
                        .mapNotNull { doc ->
                            runCatching { doc.toSafeFirestoreParentInvite()?.toDomain() }.getOrNull()
                        }
                        .filter { !it.used && !it.isExpired(now) }
                        .maxByOrNull { it.createdAtMillis }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudentParentLink(): Flow<ParentLink?> = flow {
        val uid = requireUserId()
        val path = "parent_links/$uid"
        emitAll(
            parentLinksCollection()
                .document(uid)
                .snapshots()
                .map { snapshot ->
                    runCatching { snapshot.toSafeFirestoreParentLink()?.toDomain() }.getOrNull()
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLinkedStudentsAsParent(): Flow<List<ParentLink>> = flow {
        val uid = requireUserId()
        val path = "parent_links"
        emitAll(
            parentLinksCollection()
                .whereEqualTo("parentUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            runCatching { doc.toSafeFirestoreParentLink()?.toDomain() }.getOrNull()
                        }
                        .sortedBy { it.studentName.ifBlank { it.studentEmail } }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSharedStudentExpenses(studentId: String): Flow<List<SharedExpense>> = flow {
        val uid = requireUserId()
        if (!studentId.matches(VALID_ID_REGEX)) {
            emit(emptyList())
            return@flow
        }
        val path = "parent_links/$studentId/shared_expenses"
        emitAll(
            sharedExpensesCollection(studentId)
                .whereEqualTo("parentUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            runCatching { doc.toSafeFirestoreSharedExpense()?.toDomain() }.getOrNull()
                        }
                        .sortedWith(
                            compareByDescending<SharedExpense> { it.dateEpochDay }
                                .thenByDescending { it.timeMinutes }
                                .thenByDescending { it.createdAtMillis }
                        )
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun generateParentInvite(
        studentName: String,
        studentEmail: String
    ): Result<ParentInvite> {
        var path = "parent_invites"
        return try {
            val uid = requireUserId()
            val code = buildRandomInviteCode()
            val nowMs = System.currentTimeMillis()
            val expiresMs = nowMs + INVITE_TTL_MILLIS

            val existingInvites = invitesCollection()
                .whereEqualTo("studentId", uid)
                .get()
                .await()
            val batch = db.batch()
            existingInvites.documents.forEach { doc ->
                batch.delete(doc.reference)
            }

            val ref = invitesCollection().document(code)
            path = ref.path
            val payload = mapOf(
                "inviteCode" to code,
                "studentId" to uid,
                "studentName" to studentName.trim().take(80),
                "studentEmail" to studentEmail.trim().take(120),
                "createdAtMillis" to nowMs,
                "expiresAtMillis" to expiresMs,
                "used" to false,
                "usedByParentId" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(ref, payload)
            batch.commit().await()

            Result.success(
                ParentInvite(
                    inviteCode = code,
                    studentId = uid,
                    studentName = studentName.trim().take(80),
                    studentEmail = studentEmail.trim().take(120),
                    createdAtMillis = nowMs,
                    expiresAtMillis = expiresMs,
                    used = false,
                    usedByParentId = ""
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeParentInvite(inviteCode: String): Result<Unit> {
        var path = "parent_invites/$inviteCode"
        return try {
            requireUserId()
            val cleanCode = inviteCode.trim().uppercase()
            require(VALID_INVITE_REGEX.matches(cleanCode)) { "Invalid invitation code." }
            val ref = invitesCollection().document(cleanCode)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun linkAsParentWithInvite(
        rawCode: String,
        parentName: String,
        parentEmail: String
    ): Result<String> {
        var path = "parent_links"
        return try {
            val parentUid = requireUserId()
            val code = rawCode.trim().uppercase().replace(Regex("\\s+"), "")
            require(VALID_INVITE_REGEX.matches(code)) {
                "Enter the valid 8-character invitation code from your student."
            }

            val inviteRef = invitesCollection().document(code)
            path = inviteRef.path
            val inviteSnap = inviteRef.get().await()
            if (!inviteSnap.exists()) {
                throw IllegalArgumentException("Invitation code not found or already revoked.")
            }
            val invite = inviteSnap.toSafeFirestoreParentInvite()?.toDomain()
                ?: throw IllegalArgumentException("Invalid invitation data.")

            if (invite.used) {
                throw IllegalStateException("This invitation code has already been used.")
            }
            if (invite.isExpired()) {
                throw IllegalStateException("This invitation code has expired. Ask the student to generate a new code.")
            }
            if (invite.studentId == parentUid) {
                throw IllegalArgumentException("You cannot link your own account as both student and parent.")
            }

            val linkRef = parentLinksCollection().document(invite.studentId)
            path = linkRef.path
            val existingLink = runCatching { linkRef.get().await() }.getOrNull()
            if (existingLink != null && existingLink.exists()) {
                throw IllegalStateException("This student is already linked to a parent account.")
            }

            val batch = db.batch()
            batch.set(
                linkRef,
                mapOf(
                    "studentId" to invite.studentId,
                    "studentName" to invite.studentName.take(80),
                    "studentEmail" to invite.studentEmail.take(120),
                    "parentUid" to parentUid,
                    "parentName" to parentName.trim().take(80),
                    "parentEmail" to parentEmail.trim().take(120),
                    "inviteCode" to code,
                    "status" to "ACTIVE",
                    "allowTransactionDetails" to false,
                    "alertsEnabled" to true,
                    "monthlyLimit" to 0.0,
                    "limitCurrencyCode" to CurrencyCode.INR.code,
                    "categoryLimits" to emptyMap<String, Double>(),
                    "summaryTotalSpent" to 0.0,
                    "summaryDailySpent" to 0.0,
                    "summaryMonthlySpent" to 0.0,
                    "summaryTransactionCount" to 0,
                    "summaryCategoryTotals" to emptyMap<String, Double>(),
                    "summaryUpdatedAtMillis" to 0L,
                    "activeAlerts" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                inviteRef,
                mapOf(
                    "used" to true,
                    "usedByParentId" to parentUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(invite.studentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateParentLimits(
        link: ParentLink,
        monthlyLimit: Double,
        limitCurrencyCode: CurrencyCode,
        categoryLimits: Map<String, Double>,
        alertsEnabled: Boolean,
        parentName: String,
        parentEmail: String
    ): Result<Unit> {
        var path = "parent_links/${link.studentId}"
        return try {
            requireUserId()
            val safeMonthlyLimit = monthlyLimit.takeIf { it.isFinite() && it >= 0.0 }
                ?.coerceAtMost(100_000_000.0) ?: 0.0
            val cleanCategoryLimits = categoryLimits
                .filterKeys { it.isNotBlank() }
                .mapKeys { it.key.trim().take(40) }
                .mapValues { (_, amt) -> amt.takeIf { it.isFinite() && it > 0.0 }?.coerceAtMost(100_000_000.0) ?: 0.0 }
                .filterValues { it > 0.0 }
                .entries
                .take(25)
                .associate { it.key to it.value }

            val convertedMonthlySpent = limitCurrencyCode.convertFrom(link.summaryMonthlySpent, link.limitCurrencyCode)
            val convertedCategoryTotals = link.summaryCategoryTotals.mapValues { (_, amt) ->
                limitCurrencyCode.convertFrom(amt, link.limitCurrencyCode)
            }
            val alerts = ParentalAlertCalculator.computeAlerts(
                monthlySpent = convertedMonthlySpent,
                categoryTotals = convertedCategoryTotals,
                monthlyLimit = safeMonthlyLimit,
                categoryLimits = cleanCategoryLimits,
                currency = limitCurrencyCode,
                alertsEnabled = alertsEnabled
            ).map { it.message }.take(30)

            val ref = parentLinksCollection().document(link.studentId)
            path = ref.path
            ref.update(
                mapOf(
                    "monthlyLimit" to safeMonthlyLimit,
                    "limitCurrencyCode" to limitCurrencyCode.code,
                    "categoryLimits" to cleanCategoryLimits,
                    "alertsEnabled" to alertsEnabled,
                    "activeAlerts" to alerts,
                    "parentName" to parentName.trim().take(80),
                    "parentEmail" to parentEmail.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setStudentTransactionDetailsSharing(
        link: ParentLink,
        allowDetails: Boolean,
        currentExpenses: List<ExpenseEntity>
    ): Result<Unit> {
        var path = "parent_links/${link.studentId}"
        return try {
            val uid = requireUserId()
            require(uid == link.studentId) { "Only the student can change transaction detail visibility." }
            val ref = parentLinksCollection().document(uid)
            path = ref.path

            if (allowDetails) {
                // Enable flag first so Firestore rules permit creating shared_expenses
                ref.update(
                    mapOf(
                        "allowTransactionDetails" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                syncSharedExpenses(studentId = uid, parentUid = link.parentUid, expenses = currentExpenses)
            } else {
                purgeSharedExpenses(studentId = uid)
                ref.update(
                    mapOf(
                        "allowTransactionDetails" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStudentParentalSnapshot(
        link: ParentLink,
        studentName: String,
        studentEmail: String,
        expenses: List<ExpenseEntity>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (uid != link.studentId) return Result.success(Unit)
        val path = "parent_links/$uid"
        return try {
            val limitCurrency = CurrencyCode.fromCode(link.limitCurrencyCode)
            val analytics = AnalyticsCalculator.calculate(
                expenses = expenses,
                currency = limitCurrency,
                todayEpochDay = DateUtils.todayEpochDay()
            )
            val categoryTotals = analytics.categoryBreakdown
                .take(50)
                .associate { it.label to it.amount }
            val alerts = ParentalAlertCalculator.computeAlerts(
                monthlySpent = analytics.monthlySpent,
                categoryTotals = categoryTotals,
                monthlyLimit = link.monthlyLimit,
                categoryLimits = link.categoryLimits,
                currency = limitCurrency,
                alertsEnabled = link.alertsEnabled
            ).map { it.message }.take(30)

            val cleanName = studentName.trim().take(80)
            val cleanEmail = studentEmail.trim().take(120)
            val summaryChanged = abs(link.summaryTotalSpent - analytics.totalSpent) > 0.01 ||
                abs(link.summaryDailySpent - analytics.todaySpent) > 0.01 ||
                abs(link.summaryMonthlySpent - analytics.monthlySpent) > 0.01 ||
                link.summaryTransactionCount != analytics.successfulCount ||
                link.summaryCategoryTotals != categoryTotals ||
                link.activeAlerts != alerts ||
                link.studentName != cleanName ||
                link.studentEmail != cleanEmail

            if (summaryChanged) {
                parentLinksCollection().document(uid).update(
                    mapOf(
                        "studentName" to cleanName,
                        "studentEmail" to cleanEmail,
                        "summaryTotalSpent" to analytics.totalSpent.coerceAtLeast(0.0),
                        "summaryDailySpent" to analytics.todaySpent.coerceAtLeast(0.0),
                        "summaryMonthlySpent" to analytics.monthlySpent.coerceAtLeast(0.0),
                        "summaryTransactionCount" to analytics.successfulCount.coerceAtLeast(0),
                        "summaryCategoryTotals" to categoryTotals,
                        "summaryUpdatedAtMillis" to System.currentTimeMillis(),
                        "activeAlerts" to alerts,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (link.allowTransactionDetails) {
                syncSharedExpenses(studentId = uid, parentUid = link.parentUid, expenses = expenses)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlinkParentAccount(studentId: String): Result<Unit> {
        var path = "parent_links/$studentId"
        return try {
            requireUserId()
            require(studentId.matches(VALID_ID_REGEX)) { "Invalid student ID." }
            purgeSharedExpenses(studentId)
            val linkRef = parentLinksCollection().document(studentId)
            path = linkRef.path
            linkRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncSharedExpenses(
        studentId: String,
        parentUid: String,
        expenses: List<ExpenseEntity>
    ) {
        val col = sharedExpensesCollection(studentId)
        val existingSnap = col.get().await()
        val existingById = existingSnap.documents.associateBy { it.id }
        val targetById = expenses.filter { it.id.matches(VALID_ID_REGEX) }.associateBy { it.id }

        val ops = mutableListOf<(WriteBatch) -> Unit>()
        existingById.keys
            .filter { it !in targetById }
            .forEach { obsoleteId ->
                ops.add { batch -> batch.delete(col.document(obsoleteId)) }
            }

        targetById.values.forEach { expense ->
            val existingDoc = existingById[expense.id]
            if (existingDoc == null) {
                ops.add { batch ->
                    batch.set(
                        col.document(expense.id),
                        FirestorePayloads.buildCreateSharedExpensePayload(studentId, parentUid, expense)
                    )
                }
            } else {
                val oldDto = runCatching { existingDoc.toSafeFirestoreSharedExpense() }.getOrNull()
                val changed = oldDto == null ||
                    abs(oldDto.amount - expense.amount) > 0.001 ||
                    oldDto.currencyCode != expense.currencyCode ||
                    oldDto.category != expense.category.name ||
                    oldDto.customCategoryName != expense.customCategoryName ||
                    oldDto.paymentMode != expense.paymentMode.name ||
                    oldDto.dateEpochDay != expense.dateEpochDay ||
                    oldDto.timeMinutes != expense.timeMinutes ||
                    oldDto.merchantName != expense.merchantName.trim() ||
                    oldDto.status != expense.status.name ||
                    oldDto.note != expense.note.trim()
                if (changed) {
                    val safeAmount = expense.amount.takeIf { it.isFinite() && it > 0.0 }
                        ?.coerceAtMost(100_000_000.0) ?: 1.0
                    ops.add { batch ->
                        batch.update(
                            col.document(expense.id),
                            mapOf(
                                "amount" to safeAmount,
                                "currencyCode" to CurrencyCode.fromCode(expense.currencyCode).code,
                                "category" to expense.category.name,
                                "customCategoryName" to FirestorePayloads.normalizeCustomCategoryName(
                                    expense.category,
                                    expense.customCategoryName
                                ),
                                "paymentMode" to expense.paymentMode.name,
                                "dateEpochDay" to expense.dateEpochDay.coerceIn(0L, 100_000L),
                                "timeMinutes" to expense.timeMinutes.coerceIn(0, 1439),
                                "merchantName" to expense.merchantName.trim().take(100),
                                "status" to expense.status.name,
                                "note" to expense.note.trim().take(200),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }
        }
        commitChunked(ops)
    }

    private suspend fun purgeSharedExpenses(studentId: String) {
        val snap = sharedExpensesCollection(studentId).get().await()
        if (snap.isEmpty) return
        val ops: List<(WriteBatch) -> Unit> = snap.documents.map { doc ->
            val op: (WriteBatch) -> Unit = { batch -> batch.delete(doc.reference) }
            op
        }
        commitChunked(ops)
    }

    private suspend fun commitChunked(operations: List<(WriteBatch) -> Unit>) {
        operations.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    private fun buildRandomInviteCode(): String {
        val chars = INVITE_ALPHABET
        return buildString(8) {
            repeat(8) {
                append(chars[random.nextInt(chars.length)])
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private companion object {
        const val INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        const val INVITE_TTL_MILLIS = 24L * 60L * 60L * 1000L
        val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_-]{1,128}$")
        val VALID_INVITE_REGEX = Regex("^[A-Z0-9]{8}$")
    }
}
