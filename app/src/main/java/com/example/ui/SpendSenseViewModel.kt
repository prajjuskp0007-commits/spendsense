package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ExpenseEntity
import com.example.data.local.ReceiptEntity
import com.example.data.receipt.PickedReceiptFile
import com.example.data.receipt.ReceiptStorageHelper
import com.example.data.remote.FirebaseManager
import com.example.data.remote.FirebaseRepository
import com.example.data.remote.FirestorePayloads
import com.example.data.remote.FirestoreUserProfile
import com.example.data.remote.ParentalControlRepository
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.ParentalAlertCalculator
import com.example.domain.model.AvatarAccentColor
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.LivingArrangement
import com.example.domain.model.ParentInvite
import com.example.domain.model.ParentLink
import com.example.domain.model.PaymentMode
import com.example.domain.model.QuickPreset
import com.example.domain.model.SharedExpense
import com.example.domain.model.TransactionStatus
import com.example.domain.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private sealed interface StreamResult<out T> {
    data object Loading : StreamResult<Nothing>
    data class Data<T>(val value: T) : StreamResult<T>
    data class Error(val message: String) : StreamResult<Nothing>
}

private data class BaseDataSnapshot(
    val profileRes: StreamResult<FirestoreUserProfile?>,
    val expensesRes: StreamResult<List<ExpenseEntity>>,
    val receiptsRes: StreamResult<List<ReceiptEntity>>,
    val initialized: Boolean,
    val isFirebaseReady: Boolean
)

private data class ParentalStreamSnapshot(
    val studentInvite: ParentInvite? = null,
    val studentLink: ParentLink? = null,
    val linkedStudentsAsParent: List<ParentLink> = emptyList(),
    val selectedLinkedStudentId: String? = null,
    val sharedStudentExpenses: List<SharedExpense> = emptyList(),
    val isBusy: Boolean = false,
    val errorMessage: String? = null
)

private data class UiInteractionSnapshot(
    val filter: FilterState,
    val sheetOpen: Boolean,
    val snack: Pair<String?, Boolean>,
    val isSavingProfile: Boolean,
    val isSavingExpense: Boolean,
    val profileSaveError: String?,
    val expenseFormError: String?
)

class SpendSenseViewModel(
    private val repository: FirebaseRepository,
    private val parentalRepository: ParentalControlRepository,
    private val userId: String,
    private val userEmail: String?,
    private val isFirebaseReadyFlow: StateFlow<Boolean> = FirebaseManager.isFirebaseReady
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())
    private val isDataSheetOpen = MutableStateFlow(false)
    private val snackbarState = MutableStateFlow<Pair<String?, Boolean>>(null to false)
    private val isInitialized = MutableStateFlow(false)
    private val isSavingProfile = MutableStateFlow(false)
    private val isSavingExpense = MutableStateFlow(false)
    private val profileSaveError = MutableStateFlow<String?>(null)
    private val expenseFormError = MutableStateFlow<String?>(null)
    private val selectedLinkedStudentId = MutableStateFlow<String?>(null)
    private val isParentalBusy = MutableStateFlow(false)
    private val parentalErrorMessage = MutableStateFlow<String?>(null)
    private val syncTrigger = MutableStateFlow(0)
    private var lastDeletedExpense: ExpenseEntity? = null

    private fun retrySeed() {
        viewModelScope.launch {
            try {
                val seedResult = repository.ensureInitialProfileIfNeeded()
                seedResult.onFailure { err ->
                    snackbarState.value = (err.localizedMessage ?: err.message ?: "Cloud sync pending") to false
                }
            } finally {
                isInitialized.value = true
            }
        }
    }

    fun retrySync() {
        isInitialized.value = false
        syncTrigger.update { it + 1 }
        retrySeed()
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val profileStream = syncTrigger.flatMapLatest {
        repository.observeUserProfile()
            .map<FirestoreUserProfile?, StreamResult<FirestoreUserProfile?>> { StreamResult.Data(it) }
            .onStart { emit(StreamResult.Loading) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                emit(StreamResult.Error(root.localizedMessage ?: root.message ?: "Failed to sync profile"))
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val expensesStream = syncTrigger.flatMapLatest {
        repository.observeExpenses()
            .map<List<ExpenseEntity>, StreamResult<List<ExpenseEntity>>> { StreamResult.Data(it) }
            .onStart { emit(StreamResult.Loading) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                emit(StreamResult.Error(root.localizedMessage ?: root.message ?: "Failed to sync expenses"))
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val receiptsStream = syncTrigger.flatMapLatest {
        repository.observeReceipts()
            .map<List<ReceiptEntity>, StreamResult<List<ReceiptEntity>>> { StreamResult.Data(it) }
            .onStart { emit(StreamResult.Loading) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                emit(StreamResult.Error(root.localizedMessage ?: root.message ?: "Failed to sync receipts"))
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val studentInviteStream = syncTrigger.flatMapLatest {
        parentalRepository.observeStudentInvite()
            .catch { emit(null) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val studentLinkStream = syncTrigger.flatMapLatest {
        parentalRepository.observeStudentParentLink()
            .catch { emit(null) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val linkedStudentsStream = syncTrigger.flatMapLatest {
        parentalRepository.observeLinkedStudentsAsParent()
            .catch { emit(emptyList()) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val sharedStudentExpensesStream = combine(
        linkedStudentsStream,
        selectedLinkedStudentId
    ) { links, explicitSelected ->
        val activeLink = links.firstOrNull { it.studentId == explicitSelected } ?: links.firstOrNull()
        activeLink
    }.distinctUntilChanged { old, new ->
        old?.studentId == new?.studentId && old?.allowTransactionDetails == new?.allowTransactionDetails
    }.flatMapLatest { activeLink ->
        if (activeLink == null || !activeLink.allowTransactionDetails) {
            flowOf(emptyList())
        } else {
            parentalRepository.observeSharedStudentExpenses(activeLink.studentId)
                .catch { emit(emptyList()) }
        }
    }

    private fun startParentalSnapshotSync() {
        viewModelScope.launch {
            combine(
                studentLinkStream,
                expensesStream,
                profileStream
            ) { link, expensesRes, profileRes ->
                Triple(
                    link,
                    (expensesRes as? StreamResult.Data)?.value,
                    (profileRes as? StreamResult.Data)?.value
                )
            }
                .distinctUntilChanged()
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { (link, expenses, profileDoc) ->
                    if (link != null && expenses != null) {
                        val studentName = profileDoc?.fullName?.takeIf { it.isNotBlank() }
                            ?: userEmail?.substringBefore("@").orEmpty()
                        parentalRepository.syncStudentParentalSnapshot(
                            link = link,
                            studentName = studentName,
                            studentEmail = userEmail.orEmpty(),
                            expenses = expenses
                        )
                    }
                }
        }
    }

    private val baseDataFlow = combine(
        profileStream,
        expensesStream,
        receiptsStream,
        isInitialized,
        isFirebaseReadyFlow
    ) { profileRes, expensesRes, receiptsRes, initialized, firebaseReady ->
        BaseDataSnapshot(
            profileRes = profileRes,
            expensesRes = expensesRes,
            receiptsRes = receiptsRes,
            initialized = initialized,
            isFirebaseReady = firebaseReady
        )
    }

    private val parentalStreamFlow = combine(
        studentInviteStream,
        studentLinkStream,
        linkedStudentsStream,
        selectedLinkedStudentId,
        sharedStudentExpensesStream,
        isParentalBusy,
        parentalErrorMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ParentalStreamSnapshot(
            studentInvite = values[0] as ParentInvite?,
            studentLink = values[1] as ParentLink?,
            linkedStudentsAsParent = values[2] as List<ParentLink>,
            selectedLinkedStudentId = values[3] as String?,
            sharedStudentExpenses = values[4] as List<SharedExpense>,
            isBusy = values[5] as Boolean,
            errorMessage = values[6] as String?
        )
    }

    private val uiInteractionFlow = combine(
        filterState,
        isDataSheetOpen,
        snackbarState,
        isSavingProfile,
        isSavingExpense,
        profileSaveError,
        expenseFormError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        UiInteractionSnapshot(
            filter = values[0] as FilterState,
            sheetOpen = values[1] as Boolean,
            snack = values[2] as Pair<String?, Boolean>,
            isSavingProfile = values[3] as Boolean,
            isSavingExpense = values[4] as Boolean,
            profileSaveError = values[5] as String?,
            expenseFormError = values[6] as String?
        )
    }

    val uiState: StateFlow<SpendSenseUiState> = combine(
        baseDataFlow,
        uiInteractionFlow,
        parentalStreamFlow
    ) { base, interaction, parental ->
        val profileDoc = (base.profileRes as? StreamResult.Data)?.value
        val expenses = (base.expensesRes as? StreamResult.Data)?.value.orEmpty()
        val receipts = (base.receiptsRes as? StreamResult.Data)?.value.orEmpty()
        val streamError = (base.profileRes as? StreamResult.Error)?.message
            ?: (base.expensesRes as? StreamResult.Error)?.message
            ?: (base.receiptsRes as? StreamResult.Error)?.message

        val profile = profileDoc?.toDomainProfile() ?: UserProfile()
        val activeCurrency = profileDoc?.resolveCurrency() ?: CurrencyCode.INR
        val activeDatasetLabel = profileDoc?.activeDatasetLabel?.takeIf { it.isNotBlank() }
            ?: "Personal Log"

        val today = DateUtils.todayEpochDay()
        val analytics = AnalyticsCalculator.calculate(
            expenses = expenses,
            currency = activeCurrency,
            todayEpochDay = today,
            microThresholdOverride = profile.effectiveMicroThreshold(activeCurrency),
            monthlyAllowanceOverride = profile.effectiveMonthlyAllowance(activeCurrency)
        )

        val customCategories = expenses
            .filter { it.category == ExpenseCategory.OTHER_CUSTOM && it.customCategoryName.isNotBlank() }
            .map { it.customCategoryName.trim() }
            .distinctBy { it.lowercase() }
            .sorted()

        val studentAlerts = parental.studentLink?.let { link ->
            val limitCurrency = activeCurrency
            val convertedMonthlyLimit = limitCurrency.convertFrom(link.monthlyLimit, link.limitCurrencyCode)
            val convertedCategoryLimits = link.categoryLimits.mapValues { (_, amt) ->
                limitCurrency.convertFrom(amt, link.limitCurrencyCode)
            }
            val categoryTotals = analytics.categoryBreakdown.associate { it.label to it.amount }
            ParentalAlertCalculator.computeAlerts(
                monthlySpent = analytics.monthlySpent,
                categoryTotals = categoryTotals,
                monthlyLimit = convertedMonthlyLimit,
                categoryLimits = convertedCategoryLimits,
                currency = limitCurrency,
                alertsEnabled = link.alertsEnabled
            )
        }.orEmpty()

        val resolvedSelectedStudentId = parental.linkedStudentsAsParent
            .firstOrNull { it.studentId == parental.selectedLinkedStudentId }?.studentId
            ?: parental.linkedStudentsAsParent.firstOrNull()?.studentId

        val filtered = applyExpenseFilters(expenses, interaction.filter, today)
        val streamsStillLoading = base.profileRes is StreamResult.Loading ||
            base.expensesRes is StreamResult.Loading

        SpendSenseUiState(
            userId = userId,
            isLoading = !base.initialized || streamsStillLoading,
            isSavingProfile = interaction.isSavingProfile,
            isSavingExpense = interaction.isSavingExpense,
            profileSaveError = interaction.profileSaveError,
            expenseFormError = interaction.expenseFormError,
            syncErrorMessage = streamError ?: if (!base.isFirebaseReady) {
                "Firebase is initializing or unavailable."
            } else {
                null
            },
            isFirebaseReady = base.isFirebaseReady,
            cloudSyncActive = base.isFirebaseReady && streamError == null,
            userEmail = userEmail,
            currency = activeCurrency,
            activeProfileLabel = activeDatasetLabel,
            userProfile = profile,
            showOnboardingSheet = base.initialized &&
                base.isFirebaseReady &&
                base.profileRes is StreamResult.Data &&
                !profile.hasCompletedOnboarding,
            allExpenses = expenses,
            filteredExpenses = filtered,
            customCategories = customCategories,
            receipts = receipts,
            analytics = analytics,
            filterState = interaction.filter,
            parentalControl = ParentalControlUiState(
                studentInvite = parental.studentInvite,
                studentLink = parental.studentLink,
                studentAlerts = studentAlerts,
                linkedStudentsAsParent = parental.linkedStudentsAsParent,
                selectedLinkedStudentId = resolvedSelectedStudentId,
                sharedStudentExpenses = parental.sharedStudentExpenses,
                isBusy = parental.isBusy,
                errorMessage = parental.errorMessage
            ),
            isDataSheetOpen = interaction.sheetOpen,
            snackbarMessage = interaction.snack.first,
            canUndoDelete = interaction.snack.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SpendSenseUiState(
            userId = userId,
            userEmail = userEmail,
            isFirebaseReady = isFirebaseReadyFlow.value,
            cloudSyncActive = isFirebaseReadyFlow.value
        )
    )

    init {
        retrySeed()
        startParentalSnapshotSync()
    }

    private fun applyExpenseFilters(
        expenses: List<ExpenseEntity>,
        filter: FilterState,
        today: Long
    ): List<ExpenseEntity> {
        val query = filter.searchQuery.trim().lowercase()
        val matched = expenses.filter { item ->
            val matchesCategory = when {
                !filter.selectedCustomCategory.isNullOrBlank() ->
                    item.category == ExpenseCategory.OTHER_CUSTOM &&
                        item.customCategoryName.trim().equals(filter.selectedCustomCategory.trim(), ignoreCase = true)
                filter.selectedCategory != null -> item.category == filter.selectedCategory
                else -> true
            }
            val matchesMode = filter.selectedPaymentMode == null || item.paymentMode == filter.selectedPaymentMode
            val matchesStatus = filter.selectedStatus == null || item.status == filter.selectedStatus
            val matchesDate = when (filter.dateFilter) {
                DateFilterPreset.ALL -> true
                DateFilterPreset.TODAY -> item.dateEpochDay == today
                DateFilterPreset.LAST_7_DAYS -> item.dateEpochDay in (today - 6)..today
                DateFilterPreset.LAST_30_DAYS -> item.dateEpochDay in (today - 29)..today
                DateFilterPreset.CUSTOM -> filter.customDateEpochDay == null || item.dateEpochDay == filter.customDateEpochDay
            }
            val matchesQuery = query.isEmpty() ||
                item.merchantName.lowercase().contains(query) ||
                item.note.lowercase().contains(query) ||
                item.upiTransactionId.lowercase().contains(query) ||
                item.receiptFileName.lowercase().contains(query) ||
                item.effectiveCategoryLabel.lowercase().contains(query) ||
                item.category.displayName.lowercase().contains(query) ||
                item.paymentMode.displayName.lowercase().contains(query) ||
                item.status.displayName.lowercase().contains(query)
            matchesCategory && matchesMode && matchesStatus && matchesDate && matchesQuery
        }

        return when (filter.sortOrder) {
            TransactionSortOrder.NEWEST_FIRST -> matched.sortedWith(
                compareByDescending<ExpenseEntity> { it.dateEpochDay }
                    .thenByDescending { it.timeMinutes }
                    .thenByDescending { it.createdAtMillis }
            )
            TransactionSortOrder.OLDEST_FIRST -> matched.sortedWith(
                compareBy<ExpenseEntity> { it.dateEpochDay }
                    .thenBy { it.timeMinutes }
                    .thenBy { it.createdAtMillis }
            )
        }
    }

    fun selectCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            repository.setCurrency(currency).onFailure { err ->
                snackbarState.value = (err.localizedMessage ?: err.message ?: "Failed to switch currency") to false
            }
        }
    }

    fun clearAllExpenses() {
        viewModelScope.launch {
            repository.clearAllExpenses()
                .onSuccess {
                    isDataSheetOpen.value = false
                    lastDeletedExpense = null
                    snackbarState.value = "All expenses cleared" to false
                }
                .onFailure { err ->
                    snackbarState.value = (err.localizedMessage ?: err.message ?: "Failed to clear expenses") to false
                }
        }
    }

    fun saveUserProfile(
        fullName: String,
        collegeName: String,
        livingArrangement: LivingArrangement,
        monthlyAllowance: Double?,
        microSpendThreshold: Double?,
        preferredCurrency: CurrencyCode,
        avatarAccent: AvatarAccentColor
    ) {
        val trimmedName = fullName.trim()
        if (trimmedName.isEmpty()) {
            val msg = "Please enter your full name."
            profileSaveError.value = msg
            snackbarState.value = msg to false
            return
        }
        viewModelScope.launch {
            profileSaveError.value = null
            isSavingProfile.value = true
            val result = repository.saveUserProfile(
                fullName = trimmedName,
                collegeName = collegeName,
                livingArrangement = livingArrangement,
                monthlyAllowance = monthlyAllowance ?: 0.0,
                microSpendThreshold = microSpendThreshold ?: if (preferredCurrency == CurrencyCode.INR) 200.0 else preferredCurrency.microThreshold,
                preferredCurrency = preferredCurrency,
                avatarAccent = avatarAccent
            )
            isSavingProfile.value = false
            result
                .onSuccess { snackbarState.value = "Profile saved to cloud" to false }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Failed to save profile"
                    profileSaveError.value = msg
                    snackbarState.value = msg to false
                }
        }
    }

    fun saveQuickOnboardingProfile(
        fullName: String,
        livingArrangement: LivingArrangement,
        monthlyAllowance: Double?
    ) {
        val trimmedName = fullName.trim()
        if (trimmedName.isEmpty()) {
            profileSaveError.value = "Please enter your full name."
            return
        }
        val current = uiState.value
        viewModelScope.launch {
            profileSaveError.value = null
            isSavingProfile.value = true
            val result = repository.saveUserProfile(
                fullName = trimmedName,
                collegeName = current.userProfile.collegeName,
                livingArrangement = livingArrangement,
                monthlyAllowance = monthlyAllowance ?: 0.0,
                microSpendThreshold = current.userProfile.microSpendThreshold
                    ?: if (current.currency == CurrencyCode.INR) 200.0 else current.currency.microThreshold,
                preferredCurrency = current.currency,
                avatarAccent = current.userProfile.avatarAccent
            )
            isSavingProfile.value = false
            result
                .onSuccess { snackbarState.value = "Profile saved to cloud" to false }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Failed to save profile"
                    profileSaveError.value = msg
                    snackbarState.value = msg to false
                }
        }
    }

    fun clearProfileSaveError() { profileSaveError.value = null }
    fun clearExpenseFormError() { expenseFormError.value = null }

    fun skipOnboarding() {
        viewModelScope.launch {
            profileSaveError.value = null
            repository.skipOnboarding().onFailure { err ->
                snackbarState.value = (err.localizedMessage ?: err.message ?: "Failed to dismiss onboarding") to false
            }
        }
    }

    fun resetUserProfile() {
        viewModelScope.launch {
            profileSaveError.value = null
            repository.resetUserProfile()
                .onSuccess { snackbarState.value = "Student profile reset to defaults" to false }
                .onFailure { err ->
                    snackbarState.value = (err.localizedMessage ?: err.message ?: "Failed to reset profile") to false
                }
        }
    }

    fun addExpense(
        context: Context,
        amount: Double,
        category: ExpenseCategory,
        customCategoryName: String = "",
        paymentMode: PaymentMode,
        dateEpochDay: Long,
        timeMinutes: Int,
        merchantName: String,
        upiTransactionId: String,
        status: TransactionStatus,
        note: String,
        pickedReceipt: PickedReceiptFile?,
        ocrExtracted: Boolean,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val currentCurrency = uiState.value.currency
        val cleanCustomCat = FirestorePayloads.normalizeCustomCategoryName(category, customCategoryName)
        if (category == ExpenseCategory.OTHER_CUSTOM && cleanCustomCat.isBlank()) {
            val msg = "Please enter your custom expense category."
            expenseFormError.value = msg
            snackbarState.value = msg to false
            onComplete(false)
            return
        }

        val normalizedUtr = FirestorePayloads.normalizeUpiTransactionId(upiTransactionId)
        if (normalizedUtr.isNotEmpty() &&
            uiState.value.allExpenses.any { it.upiTransactionId.equals(normalizedUtr, ignoreCase = true) }
        ) {
            val msg = "Duplicate UPI Transaction ID ($normalizedUtr) already exists."
            expenseFormError.value = msg
            snackbarState.value = msg to false
            onComplete(false)
            return
        }

        viewModelScope.launch {
            expenseFormError.value = null
            isSavingExpense.value = true
            val pendingReceipt = pickedReceipt?.let { picked ->
                ReceiptEntity(
                    fileName = picked.fileName,
                    mimeType = picked.mimeType,
                    fileExtension = picked.fileExtension,
                    sizeBytes = picked.sizeBytes,
                    uploadDateEpochDay = DateUtils.todayEpochDay(),
                    uploadTimestampMillis = System.currentTimeMillis(),
                    amount = amount,
                    currencyCode = currentCurrency.code,
                    merchantName = merchantName.trim(),
                    transactionDetails = note.trim(),
                    upiTransactionId = normalizedUtr,
                    ocrExtracted = ocrExtracted,
                    inlineContentBase64 = picked.inlineContentBase64
                )
            }

            val result = repository.addExpense(
                amount = amount,
                currencyCode = currentCurrency,
                category = category,
                customCategoryName = cleanCustomCat,
                paymentMode = paymentMode,
                dateEpochDay = dateEpochDay,
                timeMinutes = timeMinutes,
                merchantName = merchantName,
                upiTransactionId = normalizedUtr,
                status = status,
                note = note,
                pendingReceipt = pendingReceipt
            )
            isSavingExpense.value = false
            result
                .onSuccess { (_, savedReceiptId) ->
                    if (pickedReceipt != null && !savedReceiptId.isNullOrBlank()) {
                        runCatching {
                            ReceiptStorageHelper.saveLocalReceiptCopy(
                                context = context,
                                uid = userId,
                                receiptId = savedReceiptId,
                                fileExtension = pickedReceipt.fileExtension,
                                bytes = pickedReceipt.bytes
                            )
                        }
                    }
                    val catFallback = if (category == ExpenseCategory.OTHER_CUSTOM && cleanCustomCat.isNotBlank()) {
                        cleanCustomCat
                    } else {
                        category.shortName
                    }
                    val label = merchantName.trim().ifBlank { catFallback }
                    snackbarState.value = "Recorded ${currentCurrency.format(amount)} · $label" to false
                    onComplete(true)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Failed to save expense"
                    expenseFormError.value = msg
                    snackbarState.value = msg to false
                    onComplete(false)
                }
        }
    }

    fun updateExpense(
        context: Context,
        expense: ExpenseEntity,
        newPickedReceipt: PickedReceiptFile?,
        ocrExtracted: Boolean,
        removeExistingReceipt: Boolean,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val normalizedUtr = FirestorePayloads.normalizeUpiTransactionId(expense.upiTransactionId)
        if (normalizedUtr.isNotEmpty() &&
            uiState.value.allExpenses.any {
                it.id != expense.id && it.upiTransactionId.equals(normalizedUtr, ignoreCase = true)
            }
        ) {
            val msg = "Duplicate UPI Transaction ID ($normalizedUtr) already exists."
            expenseFormError.value = msg
            snackbarState.value = msg to false
            onComplete(false)
            return
        }

        viewModelScope.launch {
            expenseFormError.value = null
            isSavingExpense.value = true
            val newReceiptEntity = newPickedReceipt?.let { picked ->
                ReceiptEntity(
                    expenseId = expense.id,
                    fileName = picked.fileName,
                    mimeType = picked.mimeType,
                    fileExtension = picked.fileExtension,
                    sizeBytes = picked.sizeBytes,
                    uploadDateEpochDay = DateUtils.todayEpochDay(),
                    uploadTimestampMillis = System.currentTimeMillis(),
                    amount = expense.amount,
                    currencyCode = expense.currencyCode,
                    merchantName = expense.merchantName.trim(),
                    transactionDetails = expense.note.trim(),
                    upiTransactionId = normalizedUtr,
                    ocrExtracted = ocrExtracted,
                    inlineContentBase64 = picked.inlineContentBase64
                )
            }

            val result = repository.updateExpense(
                expense = expense.copy(upiTransactionId = normalizedUtr),
                newReceipt = newReceiptEntity,
                removeExistingReceipt = removeExistingReceipt
            )
            isSavingExpense.value = false
            result
                .onSuccess { createdReceiptId ->
                    if (newPickedReceipt != null && !createdReceiptId.isNullOrBlank()) {
                        runCatching {
                            ReceiptStorageHelper.saveLocalReceiptCopy(
                                context = context,
                                uid = userId,
                                receiptId = createdReceiptId,
                                fileExtension = newPickedReceipt.fileExtension,
                                bytes = newPickedReceipt.bytes
                            )
                        }
                    }
                    snackbarState.value = "Updated transaction" to false
                    onComplete(true)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Failed to update transaction"
                    expenseFormError.value = msg
                    snackbarState.value = msg to false
                    onComplete(false)
                }
        }
    }

    fun uploadStandaloneReceipt(
        context: Context,
        pickedReceipt: PickedReceiptFile,
        amount: Double,
        merchantName: String,
        upiTransactionId: String,
        transactionDetails: String,
        linkedExpenseId: String,
        ocrExtracted: Boolean,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val currentCurrency = uiState.value.currency
        viewModelScope.launch {
            isSavingExpense.value = true
            val entity = ReceiptEntity(
                expenseId = linkedExpenseId.trim(),
                fileName = pickedReceipt.fileName,
                mimeType = pickedReceipt.mimeType,
                fileExtension = pickedReceipt.fileExtension,
                sizeBytes = pickedReceipt.sizeBytes,
                uploadDateEpochDay = DateUtils.todayEpochDay(),
                uploadTimestampMillis = System.currentTimeMillis(),
                amount = amount.coerceAtLeast(0.0),
                currencyCode = currentCurrency.code,
                merchantName = merchantName.trim(),
                transactionDetails = transactionDetails.trim(),
                upiTransactionId = FirestorePayloads.normalizeUpiTransactionId(upiTransactionId),
                ocrExtracted = ocrExtracted,
                inlineContentBase64 = pickedReceipt.inlineContentBase64
            )
            val result = repository.saveStandaloneReceipt(entity)
            isSavingExpense.value = false
            result
                .onSuccess { savedId ->
                    runCatching {
                        ReceiptStorageHelper.saveLocalReceiptCopy(
                            context = context,
                            uid = userId,
                            receiptId = savedId,
                            fileExtension = pickedReceipt.fileExtension,
                            bytes = pickedReceipt.bytes
                        )
                    }
                    snackbarState.value = "Receipt saved: ${pickedReceipt.fileName}" to false
                    onComplete(true)
                }
                .onFailure { err ->
                    snackbarState.value = (err.localizedMessage ?: err.message ?: "Failed to save receipt") to false
                    onComplete(false)
                }
        }
    }

    fun deleteReceipt(context: Context, receipt: ReceiptEntity) {
        viewModelScope.launch {
            repository.deleteReceipt(receipt)
                .onSuccess {
                    ReceiptStorageHelper.deleteLocalReceiptCopy(
                        context = context,
                        uid = userId,
                        receiptId = receipt.id,
                        fileExtension = receipt.fileExtension
                    )
                    snackbarState.value = "Deleted receipt ${receipt.fileName}" to false
                }
                .onFailure { err ->
                    snackbarState.value = (err.localizedMessage ?: err.message ?: "Failed to delete receipt") to false
                }
        }
    }

    fun addQuickPreset(preset: QuickPreset) {
        val currentCurrency = uiState.value.currency
        val converted = currentCurrency.convertFrom(preset.defaultAmountInr, CurrencyCode.INR.code)
        val cleanAmount = if (currentCurrency == CurrencyCode.INR) {
            converted.roundToInt().toDouble().coerceAtLeast(1.0)
        } else {
            ((converted * 2.0).roundToInt() / 2.0).coerceAtLeast(0.5)
        }
        viewModelScope.launch {
            repository.addExpense(
                amount = cleanAmount,
                currencyCode = currentCurrency,
                category = preset.category,
                paymentMode = preset.paymentMode,
                dateEpochDay = DateUtils.todayEpochDay(),
                timeMinutes = DateUtils.currentTimeMinutes(),
                merchantName = preset.label,
                upiTransactionId = "",
                status = TransactionStatus.SUCCESS,
                note = preset.note,
                pendingReceipt = null
            )
                .onSuccess {
                    snackbarState.value = "Quick-added ${preset.label} (${currentCurrency.format(cleanAmount)})" to false
                }
                .onFailure { err ->
                    snackbarState.value = (err.localizedMessage ?: err.message ?: "Failed to add preset") to false
                }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        lastDeletedExpense = expense
        viewModelScope.launch {
            repository.deleteExpense(expense.id)
                .onSuccess { snackbarState.value = "Removed transaction" to true }
                .onFailure { err ->
                    lastDeletedExpense = null
                    snackbarState.value = (err.localizedMessage ?: err.message ?: "Failed to remove transaction") to false
                }
        }
    }

    fun undoDelete() {
        val target = lastDeletedExpense ?: return
        lastDeletedExpense = null
        viewModelScope.launch {
            repository.restoreExpense(target)
                .onSuccess { snackbarState.value = "Restored transaction" to false }
                .onFailure { err ->
                    snackbarState.value = (err.localizedMessage ?: err.message ?: "Failed to restore transaction") to false
                }
        }
    }

    fun updateSearchQuery(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun selectFilterCategory(category: ExpenseCategory?) {
        filterState.update {
            it.copy(
                selectedCategory = if (it.selectedCategory == category) null else category,
                selectedCustomCategory = null
            )
        }
    }

    fun selectFilterCustomCategory(customLabel: String?) {
        filterState.update {
            val toggled = if (it.selectedCustomCategory.equals(customLabel, ignoreCase = true)) {
                null
            } else {
                customLabel?.trim()?.takeIf { lbl -> lbl.isNotEmpty() }
            }
            it.copy(
                selectedCategory = null,
                selectedCustomCategory = toggled
            )
        }
    }

    fun selectFilterPaymentMode(mode: PaymentMode?) {
        filterState.update {
            it.copy(selectedPaymentMode = if (it.selectedPaymentMode == mode) null else mode)
        }
    }

    fun selectFilterStatus(status: TransactionStatus?) {
        filterState.update {
            it.copy(selectedStatus = if (it.selectedStatus == status) null else status)
        }
    }

    fun selectDateFilter(preset: DateFilterPreset, customEpochDay: Long? = null) {
        filterState.update {
            it.copy(
                dateFilter = preset,
                customDateEpochDay = if (preset == DateFilterPreset.CUSTOM) {
                    customEpochDay ?: it.customDateEpochDay ?: DateUtils.todayEpochDay()
                } else {
                    null
                }
            )
        }
    }

    fun toggleSortOrder() {
        filterState.update {
            val next = if (it.sortOrder == TransactionSortOrder.NEWEST_FIRST) {
                TransactionSortOrder.OLDEST_FIRST
            } else {
                TransactionSortOrder.NEWEST_FIRST
            }
            it.copy(sortOrder = next)
        }
    }

    fun clearFilters() {
        filterState.value = FilterState()
    }

    // --- Parental Control Actions ---

    fun generateParentInviteCode() {
        viewModelScope.launch {
            parentalErrorMessage.value = null
            isParentalBusy.value = true
            val studentName = uiState.value.userProfile.fullName
                .ifBlank { userEmail?.substringBefore("@").orEmpty() }
                .ifBlank { "Student" }
            val result = parentalRepository.generateParentInvite(
                studentName = studentName,
                studentEmail = userEmail.orEmpty()
            )
            isParentalBusy.value = false
            result
                .onSuccess { invite ->
                    snackbarState.value = "Invitation code generated: ${invite.inviteCode}" to false
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Failed to generate invite code"
                    parentalErrorMessage.value = msg
                    snackbarState.value = msg to false
                }
        }
    }

    fun revokeParentInviteCode(inviteCode: String) {
        viewModelScope.launch {
            parentalErrorMessage.value = null
            isParentalBusy.value = true
            val result = parentalRepository.revokeParentInvite(inviteCode)
            isParentalBusy.value = false
            result
                .onSuccess { snackbarState.value = "Invitation code revoked" to false }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Failed to revoke invite code"
                    parentalErrorMessage.value = msg
                    snackbarState.value = msg to false
                }
        }
    }

    fun linkAsParentWithCode(rawCode: String) {
        viewModelScope.launch {
            parentalErrorMessage.value = null
            isParentalBusy.value = true
            val parentName = uiState.value.userProfile.fullName
                .ifBlank { userEmail?.substringBefore("@").orEmpty() }
                .ifBlank { "Parent" }
            val result = parentalRepository.linkAsParentWithInvite(
                rawCode = rawCode,
                parentName = parentName,
                parentEmail = userEmail.orEmpty()
            )
            isParentalBusy.value = false
            result
                .onSuccess { studentId ->
                    selectedLinkedStudentId.value = studentId
                    snackbarState.value = "Linked student account successfully" to false
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Could not link student account"
                    parentalErrorMessage.value = msg
                    snackbarState.value = msg to false
                }
        }
    }

    fun updateParentalLimits(
        link: ParentLink,
        monthlyLimit: Double,
        limitCurrency: CurrencyCode,
        categoryLimits: Map<String, Double>,
        alertsEnabled: Boolean
    ) {
        viewModelScope.launch {
            parentalErrorMessage.value = null
            isParentalBusy.value = true
            val parentName = uiState.value.userProfile.fullName
                .ifBlank { link.parentName }
                .ifBlank { "Parent" }
            val result = parentalRepository.updateParentLimits(
                link = link,
                monthlyLimit = monthlyLimit,
                limitCurrencyCode = limitCurrency,
                categoryLimits = categoryLimits,
                alertsEnabled = alertsEnabled,
                parentName = parentName,
                parentEmail = userEmail ?: link.parentEmail
            )
            isParentalBusy.value = false
            result
                .onSuccess { snackbarState.value = "Parental spending limits saved" to false }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Failed to update limits"
                    parentalErrorMessage.value = msg
                    snackbarState.value = msg to false
                }
        }
    }

    fun toggleTransactionDetailsSharing(allowDetails: Boolean) {
        val link = uiState.value.parentalControl.studentLink ?: return
        val currentExpenses = uiState.value.allExpenses
        viewModelScope.launch {
            parentalErrorMessage.value = null
            isParentalBusy.value = true
            val result = parentalRepository.setStudentTransactionDetailsSharing(
                link = link,
                allowDetails = allowDetails,
                currentExpenses = currentExpenses
            )
            isParentalBusy.value = false
            result
                .onSuccess {
                    snackbarState.value = if (allowDetails) {
                        "Transaction details shared with parent"
                    } else {
                        "Transaction details hidden from parent"
                    } to false
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Failed to update sharing preference"
                    parentalErrorMessage.value = msg
                    snackbarState.value = msg to false
                }
        }
    }

    fun selectObservedStudent(studentId: String) {
        selectedLinkedStudentId.value = studentId
    }

    fun unlinkParentAccount(studentId: String) {
        viewModelScope.launch {
            parentalErrorMessage.value = null
            isParentalBusy.value = true
            val result = parentalRepository.unlinkParentAccount(studentId)
            isParentalBusy.value = false
            result
                .onSuccess {
                    if (selectedLinkedStudentId.value == studentId) {
                        selectedLinkedStudentId.value = null
                    }
                    snackbarState.value = "Parental link removed" to false
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Failed to unlink account"
                    parentalErrorMessage.value = msg
                    snackbarState.value = msg to false
                }
        }
    }

    fun clearParentalError() { parentalErrorMessage.value = null }

    fun openDataSheet() { isDataSheetOpen.value = true }
    fun closeDataSheet() { isDataSheetOpen.value = false }
    fun showMessage(message: String) { snackbarState.value = message to false }
    fun consumeSnackbar() { snackbarState.value = null to false }

    class Factory(
        private val repository: FirebaseRepository,
        private val parentalRepository: ParentalControlRepository,
        private val userId: String,
        private val userEmail: String?,
        private val isFirebaseReadyFlow: StateFlow<Boolean> = FirebaseManager.isFirebaseReady
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SpendSenseViewModel(
                repository = repository,
                parentalRepository = parentalRepository,
                userId = userId,
                userEmail = userEmail,
                isFirebaseReadyFlow = isFirebaseReadyFlow
            ) as T
        }
    }
}
