package com.example.ui

import com.example.data.local.ExpenseEntity
import com.example.data.local.ReceiptEntity
import com.example.domain.analytics.DashboardAnalytics
import com.example.domain.model.BudgetThresholdAlert
import com.example.domain.model.CurrencyCode
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ParentInvite
import com.example.domain.model.ParentLink
import com.example.domain.model.PaymentMode
import com.example.domain.model.SharedExpense
import com.example.domain.model.TransactionStatus
import com.example.domain.model.UserProfile

enum class DateFilterPreset(val label: String) {
    ALL("All Dates"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_30_DAYS("Last 30 Days"),
    CUSTOM("Pick Date")
}

enum class TransactionSortOrder(val label: String) {
    NEWEST_FIRST("Newest First"),
    OLDEST_FIRST("Oldest First")
}

data class FilterState(
    val searchQuery: String = "",
    val selectedCategory: ExpenseCategory? = null,
    val selectedCustomCategory: String? = null,
    val selectedPaymentMode: PaymentMode? = null,
    val selectedStatus: TransactionStatus? = null,
    val dateFilter: DateFilterPreset = DateFilterPreset.ALL,
    val customDateEpochDay: Long? = null,
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST_FIRST
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            selectedCategory != null ||
            selectedCustomCategory != null ||
            selectedPaymentMode != null ||
            selectedStatus != null ||
            dateFilter != DateFilterPreset.ALL
}

data class ParentalControlUiState(
    val studentInvite: ParentInvite? = null,
    val studentLink: ParentLink? = null,
    val studentAlerts: List<BudgetThresholdAlert> = emptyList(),
    val linkedStudentsAsParent: List<ParentLink> = emptyList(),
    val selectedLinkedStudentId: String? = null,
    val sharedStudentExpenses: List<SharedExpense> = emptyList(),
    val isBusy: Boolean = false,
    val errorMessage: String? = null
)

data class SpendSenseUiState(
    val userId: String = "",
    val isLoading: Boolean = true,
    val isSavingProfile: Boolean = false,
    val isSavingExpense: Boolean = false,
    val profileSaveError: String? = null,
    val expenseFormError: String? = null,
    val syncErrorMessage: String? = null,
    val isFirebaseReady: Boolean = true,
    val cloudSyncActive: Boolean = true,
    val userEmail: String? = null,
    val currency: CurrencyCode = CurrencyCode.INR,
    val activeProfileLabel: String = "Personal Log",
    val userProfile: UserProfile = UserProfile(),
    val showOnboardingSheet: Boolean = false,
    val allExpenses: List<ExpenseEntity> = emptyList(),
    val filteredExpenses: List<ExpenseEntity> = emptyList(),
    val customCategories: List<String> = emptyList(),
    val receipts: List<ReceiptEntity> = emptyList(),
    val analytics: DashboardAnalytics = DashboardAnalytics.Empty,
    val filterState: FilterState = FilterState(),
    val parentalControl: ParentalControlUiState = ParentalControlUiState(),
    val isDataSheetOpen: Boolean = false,
    val snackbarMessage: String? = null,
    val canUndoDelete: Boolean = false
)

