package com.example.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.export.CsvExporter
import com.example.data.export.PdfReportExporter
import com.example.data.local.ExpenseEntity
import com.example.data.local.ReceiptEntity
import com.example.data.receipt.ReceiptStorageHelper
import com.example.ui.SpendSenseViewModel
import com.example.ui.components.DataManagementSheet
import com.example.ui.components.EditTransactionSheet
import com.example.ui.components.ExportReportSheet
import com.example.ui.components.OnboardingProfileSheet
import com.example.ui.components.ParentalControlSheet
import com.example.ui.components.ReceiptUploadSheet
import com.example.ui.components.ReceiptViewerSheet
import com.example.ui.components.TransactionDetailSheet
import com.example.ui.screens.ActivityInsightsScreen
import com.example.ui.screens.LogExpenseScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonMutedSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoseVivid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

const val ROUTE_OVERVIEW = "overview"
const val ROUTE_LOG = "log_expense"
const val ROUTE_ACTIVITY = "activity_insights"
const val ROUTE_PROFILE = "profile"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTab(
        route = ROUTE_OVERVIEW,
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_overview"
    ),
    NavTab(
        route = ROUTE_LOG,
        labelRes = R.string.nav_log,
        selectedIcon = Icons.Rounded.AddCircle,
        unselectedIcon = Icons.Outlined.AddCircleOutline,
        testTag = "nav_log"
    ),
    NavTab(
        route = ROUTE_ACTIVITY,
        labelRes = R.string.nav_activity,
        selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
        testTag = "nav_activity"
    ),
    NavTab(
        route = ROUTE_PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)

@Composable
fun SpendSenseApp(
    viewModel: SpendSenseViewModel,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_OVERVIEW

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var selectedExpenseForDetail by remember { mutableStateOf<ExpenseEntity?>(null) }
    var expenseToEdit by remember { mutableStateOf<ExpenseEntity?>(null) }
    var isReceiptUploadSheetOpen by remember { mutableStateOf(false) }
    var receiptToView by remember { mutableStateOf<ReceiptEntity?>(null) }
    var pendingReceiptDownload by remember { mutableStateOf<ReceiptEntity?>(null) }
    var isExportSheetOpen by remember { mutableStateOf(false) }
    var exportUseFilteredScope by remember { mutableStateOf(false) }
    var isParentalSheetOpen by remember { mutableStateOf(false) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val exportList = if (exportUseFilteredScope) uiState.filteredExpenses else uiState.allExpenses
            val result = CsvExporter.writeToUri(
                context = context,
                uri = uri,
                expenses = exportList,
                displayCurrency = uiState.currency
            )
            viewModel.closeDataSheet()
            isExportSheetOpen = false
            if (result.isSuccess) {
                viewModel.showMessage("CSV saved (${exportList.size} records)")
            } else {
                viewModel.showMessage("Could not save CSV file")
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val exportList = if (exportUseFilteredScope) uiState.filteredExpenses else uiState.allExpenses
            val result = PdfReportExporter.writeToUri(
                context = context,
                uri = uri,
                expenses = exportList,
                userProfile = uiState.userProfile,
                displayCurrency = uiState.currency,
                isFiltered = exportUseFilteredScope
            )
            isExportSheetOpen = false
            if (result.isSuccess) {
                viewModel.showMessage("PDF report saved (${exportList.size} records)")
            } else {
                viewModel.showMessage("Could not save PDF report")
            }
        }
    }

    val saveReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val target = pendingReceiptDownload
        pendingReceiptDownload = null
        if (uri != null && target != null) {
            val result = ReceiptStorageHelper.writeReceiptToUri(
                context = context,
                targetUri = uri,
                uid = uiState.userId,
                receipt = target
            )
            if (result.isSuccess) {
                viewModel.showMessage("Receipt saved: ${target.fileName}")
            } else {
                viewModel.showMessage(result.exceptionOrNull()?.localizedMessage ?: "Unable to save receipt")
            }
        }
    }

    LaunchedEffect(uiState.snackbarMessage, uiState.canUndoDelete) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (uiState.canUndoDelete) "Undo" else null,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && uiState.canUndoDelete) {
            viewModel.undoDelete()
        }
        viewModel.consumeSnackbar()
    }

    fun navigateTo(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun startReceiptDownload(receipt: ReceiptEntity) {
        pendingReceiptDownload = receipt
        saveReceiptLauncher.launch(receipt.fileName)
    }

    fun launchShareReceipt(receipt: ReceiptEntity) {
        runCatching {
            val intent = ReceiptStorageHelper.createShareReceiptIntent(
                context = context,
                uid = uiState.userId,
                receipt = receipt
            )
            context.startActivity(intent)
        }.onFailure { err ->
            viewModel.showMessage(err.localizedMessage ?: "Unable to share receipt")
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        containerColor = CharcoalElevated,
                        contentColor = TextPrimary,
                        action = {
                            data.visuals.actionLabel?.let { label ->
                                TextButton(onClick = { data.performAction() }) {
                                    Text(text = label, color = RoseVivid)
                                }
                            }
                        }
                    ) {
                        Text(text = data.visuals.message, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            floatingActionButton = {
                if (!useRail && currentRoute != ROUTE_LOG && currentRoute != ROUTE_PROFILE) {
                    FloatingActionButton(
                        onClick = { navigateTo(ROUTE_LOG) },
                        containerColor = CrimsonPrimary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                        modifier = Modifier.testTag("fab_log_expense")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.fab_add_expense)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = CrimsonBorder, thickness = 1.dp)
                        NavigationBar(
                            containerColor = CharcoalCard,
                            contentColor = TextPrimary,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NAV_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RoseVivid,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = CrimsonMutedSurface,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CharcoalCard,
                        contentColor = TextPrimary,
                        header = {
                            if (currentRoute != ROUTE_LOG) {
                                FloatingActionButton(
                                    onClick = { navigateTo(ROUTE_LOG) },
                                    containerColor = CrimsonPrimary,
                                    contentColor = Color.White,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .padding(top = 8.dp, bottom = 12.dp)
                                        .testTag("rail_fab_log_expense")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.fab_add_expense)
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RoseVivid,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = CrimsonMutedSurface,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = CrimsonBorder, thickness = 1.dp)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val syncError = uiState.syncErrorMessage
                    if (syncError != null) {
                        Surface(
                            color = CrimsonMutedSurface,
                            border = BorderStroke(1.dp, RoseVivid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = RoseVivid,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = syncError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                                TextButton(onClick = viewModel::retrySync) {
                                    Text(text = "Retry", color = RoseVivid)
                                }
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_OVERVIEW,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        composable(ROUTE_OVERVIEW) {
                            OverviewScreen(
                                uiState = uiState,
                                onSelectCurrency = viewModel::selectCurrency,
                                onOpenDataSheet = viewModel::openDataSheet,
                                onNavigateToLog = { navigateTo(ROUTE_LOG) },
                                onNavigateToActivity = { navigateTo(ROUTE_ACTIVITY) },
                                onNavigateToProfile = { navigateTo(ROUTE_PROFILE) },
                                onOpenParentalControl = { isParentalSheetOpen = true },
                                onSelectTransaction = { expense -> selectedExpenseForDetail = expense }
                            )
                        }

                        composable(ROUTE_LOG) {
                            LogExpenseScreen(
                                uiState = uiState,
                                onSubmitTransaction = { submission, onComplete ->
                                    viewModel.addExpense(
                                        context = context,
                                        amount = submission.amount,
                                        category = submission.category,
                                        customCategoryName = submission.customCategoryName,
                                        paymentMode = submission.paymentMode,
                                        dateEpochDay = submission.dateEpochDay,
                                        timeMinutes = submission.timeMinutes,
                                        merchantName = submission.merchantName,
                                        upiTransactionId = submission.upiTransactionId,
                                        status = submission.status,
                                        note = submission.note,
                                        pickedReceipt = submission.pickedReceipt,
                                        ocrExtracted = submission.ocrExtracted,
                                        onComplete = onComplete
                                    )
                                },
                                onClearFormError = viewModel::clearExpenseFormError,
                                onQuickPresetTap = viewModel::addQuickPreset
                            )
                        }

                        composable(ROUTE_ACTIVITY) {
                            ActivityInsightsScreen(
                                uiState = uiState,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectCategoryFilter = viewModel::selectFilterCategory,
                                onSelectCustomCategoryFilter = viewModel::selectFilterCustomCategory,
                                onSelectPaymentModeFilter = viewModel::selectFilterPaymentMode,
                                onSelectStatusFilter = viewModel::selectFilterStatus,
                                onSelectDateFilter = viewModel::selectDateFilter,
                                onToggleSortOrder = viewModel::toggleSortOrder,
                                onClearFilters = viewModel::clearFilters,
                                onSelectExpense = { expense -> selectedExpenseForDetail = expense },
                                onDeleteExpense = viewModel::deleteExpense,
                                onOpenUploadReceipt = { isReceiptUploadSheetOpen = true },
                                onViewReceipt = { receipt -> receiptToView = receipt },
                                onDownloadReceipt = { receipt -> startReceiptDownload(receipt) },
                                onOpenExportCsv = {
                                    exportUseFilteredScope = uiState.filterState.hasActiveFilters
                                    isExportSheetOpen = true
                                },
                                onOpenExportPdf = {
                                    exportUseFilteredScope = uiState.filterState.hasActiveFilters
                                    isExportSheetOpen = true
                                },
                                onOpenDataSheet = viewModel::openDataSheet,
                                onNavigateToLog = { navigateTo(ROUTE_LOG) }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                uiState = uiState,
                                onSaveProfile = viewModel::saveUserProfile,
                                onClearProfileError = viewModel::clearProfileSaveError,
                                onResetProfile = viewModel::resetUserProfile,
                                onOpenParentalControl = { isParentalSheetOpen = true },
                                onOpenDataSheet = viewModel::openDataSheet,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showOnboardingSheet) {
        OnboardingProfileSheet(
            currency = uiState.currency,
            isSaving = uiState.isSavingProfile,
            errorMessage = uiState.profileSaveError,
            onClearError = viewModel::clearProfileSaveError,
            onSaveProfile = viewModel::saveQuickOnboardingProfile,
            onSkip = viewModel::skipOnboarding
        )
    }

    if (uiState.isDataSheetOpen) {
        DataManagementSheet(
            hasExpenses = uiState.allExpenses.isNotEmpty(),
            onShareCsv = {
                viewModel.closeDataSheet()
                runCatching {
                    val shareIntent = CsvExporter.createShareIntent(
                        context = context,
                        expenses = uiState.allExpenses,
                        displayCurrency = uiState.currency
                    )
                    context.startActivity(shareIntent)
                }.onFailure { err ->
                    viewModel.showMessage(err.localizedMessage ?: "Unable to share CSV file")
                }
            },
            onSaveCsvFile = {
                exportUseFilteredScope = false
                saveCsvLauncher.launch(CsvExporter.defaultFileName())
            },
            onClearAll = viewModel::clearAllExpenses,
            onDismiss = viewModel::closeDataSheet
        )
    }

    selectedExpenseForDetail?.let { detailExpense ->
        val latestExpense = uiState.allExpenses.firstOrNull { it.id == detailExpense.id } ?: detailExpense
        val linkedReceipt = uiState.receipts.firstOrNull {
            it.id == latestExpense.receiptId || it.expenseId == latestExpense.id
        }
        TransactionDetailSheet(
            uid = uiState.userId,
            expense = latestExpense,
            linkedReceipt = linkedReceipt,
            currency = uiState.currency,
            onEdit = {
                selectedExpenseForDetail = null
                expenseToEdit = latestExpense
            },
            onDeleteConfirmed = {
                selectedExpenseForDetail = null
                viewModel.deleteExpense(latestExpense)
            },
            onViewReceipt = { receipt ->
                selectedExpenseForDetail = null
                receiptToView = receipt
            },
            onDownloadReceipt = { receipt ->
                startReceiptDownload(receipt)
            },
            onDismiss = { selectedExpenseForDetail = null }
        )
    }

    expenseToEdit?.let { editing ->
        EditTransactionSheet(
            expense = editing,
            currency = uiState.currency,
            existingExpenses = uiState.allExpenses,
            customCategories = uiState.customCategories,
            isSaving = uiState.isSavingExpense,
            serverError = uiState.expenseFormError,
            onClearServerError = viewModel::clearExpenseFormError,
            onSaveEdit = { submission, onComplete ->
                val updated = editing.copy(
                    amount = submission.amount,
                    currencyCode = uiState.currency.code,
                    category = submission.category,
                    customCategoryName = submission.customCategoryName,
                    paymentMode = submission.paymentMode,
                    dateEpochDay = submission.dateEpochDay,
                    timeMinutes = submission.timeMinutes,
                    merchantName = submission.merchantName,
                    upiTransactionId = submission.upiTransactionId,
                    status = submission.status,
                    note = submission.note
                )
                viewModel.updateExpense(
                    context = context,
                    expense = updated,
                    newPickedReceipt = submission.pickedReceipt,
                    ocrExtracted = submission.ocrExtracted,
                    removeExistingReceipt = submission.removeExistingReceipt
                ) { ok ->
                    onComplete(ok)
                    if (ok) expenseToEdit = null
                }
            },
            onDismiss = {
                viewModel.clearExpenseFormError()
                expenseToEdit = null
            }
        )
    }

    if (isReceiptUploadSheetOpen) {
        ReceiptUploadSheet(
            currency = uiState.currency,
            expenses = uiState.allExpenses,
            isSaving = uiState.isSavingExpense,
            onSaveReceipt = { picked, amt, merch, utr, details, linkedId, ocrUsed ->
                viewModel.uploadStandaloneReceipt(
                    context = context,
                    pickedReceipt = picked,
                    amount = amt,
                    merchantName = merch,
                    upiTransactionId = utr,
                    transactionDetails = details,
                    linkedExpenseId = linkedId,
                    ocrExtracted = ocrUsed
                ) { ok ->
                    if (ok) isReceiptUploadSheetOpen = false
                }
            },
            onDismiss = { isReceiptUploadSheetOpen = false }
        )
    }

    receiptToView?.let { activeReceipt ->
        val latestReceipt = uiState.receipts.firstOrNull { it.id == activeReceipt.id } ?: activeReceipt
        ReceiptViewerSheet(
            uid = uiState.userId,
            receipt = latestReceipt,
            currency = uiState.currency,
            onDownloadReceipt = { startReceiptDownload(it) },
            onShareReceipt = { launchShareReceipt(it) },
            onDeleteReceipt = { viewModel.deleteReceipt(context, it) },
            onDismiss = { receiptToView = null }
        )
    }

    if (isExportSheetOpen) {
        ExportReportSheet(
            allCount = uiState.allExpenses.size,
            filteredCount = uiState.filteredExpenses.size,
            hasActiveFilters = uiState.filterState.hasActiveFilters,
            initialUseFiltered = exportUseFilteredScope,
            onDownloadCsv = { useFiltered ->
                exportUseFilteredScope = useFiltered
                saveCsvLauncher.launch(CsvExporter.defaultFileName())
            },
            onShareCsv = { useFiltered ->
                isExportSheetOpen = false
                val list = if (useFiltered) uiState.filteredExpenses else uiState.allExpenses
                runCatching {
                    val intent = CsvExporter.createShareIntent(
                        context = context,
                        expenses = list,
                        displayCurrency = uiState.currency
                    )
                    context.startActivity(intent)
                }.onFailure { err ->
                    viewModel.showMessage(err.localizedMessage ?: "Unable to share CSV file")
                }
            },
            onDownloadPdf = { useFiltered ->
                exportUseFilteredScope = useFiltered
                savePdfLauncher.launch(PdfReportExporter.defaultFileName())
            },
            onSharePdf = { useFiltered ->
                isExportSheetOpen = false
                val list = if (useFiltered) uiState.filteredExpenses else uiState.allExpenses
                runCatching {
                    val intent = PdfReportExporter.createShareIntent(
                        context = context,
                        expenses = list,
                        userProfile = uiState.userProfile,
                        displayCurrency = uiState.currency,
                        isFiltered = useFiltered
                    )
                    context.startActivity(intent)
                }.onFailure { err ->
                    viewModel.showMessage(err.localizedMessage ?: "Unable to share PDF report")
                }
            },
            onDismiss = { isExportSheetOpen = false }
        )
    }

    if (isParentalSheetOpen) {
        ParentalControlSheet(
            state = uiState.parentalControl,
            userCurrency = uiState.currency,
            onGenerateInvite = viewModel::generateParentInviteCode,
            onRevokeInvite = viewModel::revokeParentInviteCode,
            onLinkAsParent = viewModel::linkAsParentWithCode,
            onSelectStudent = viewModel::selectObservedStudent,
            onUpdateLimits = viewModel::updateParentalLimits,
            onToggleTransactionDetails = viewModel::toggleTransactionDetailsSharing,
            onUnlink = viewModel::unlinkParentAccount,
            onShowMessage = viewModel::showMessage,
            onClearError = viewModel::clearParentalError,
            onDismiss = {
                viewModel.clearParentalError()
                isParentalSheetOpen = false
            }
        )
    }
}
