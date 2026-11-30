package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ExpenseEntity
import com.example.data.remote.FirebaseInitResult
import com.example.data.remote.FirebaseManager
import com.example.data.remote.FirebaseRepository
import com.example.data.remote.ParentalControlRepository
import com.example.data.remote.SafeFirestoreMapper
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.PaymentMode
import com.example.domain.model.TransactionStatus
import com.example.domain.model.UserProfile
import com.example.ui.ParentalControlUiState
import com.example.ui.SpendSenseUiState
import com.example.ui.SpendSenseViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.createCredentialManagerOrNull
import com.example.ui.navigation.SpendSenseApp
import com.example.ui.screens.ActivityInsightsScreen
import com.example.ui.screens.LogExpenseScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.SpendSenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpendSenseLaunchRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `mainActivity launches without crashing`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(controller.get())
        composeRule.waitForIdle()
    }

    @Test
    fun `spendSenseViewModel initializes flows before combine and composes SpendSenseApp`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val initResult = FirebaseManager.initialize(context)
        assertTrue(initResult is FirebaseInitResult.Ready)
        val ready = initResult as FirebaseInitResult.Ready
        val viewModel = SpendSenseViewModel(
            repository = FirebaseRepository(db = ready.firestore, auth = ready.auth),
            parentalRepository = ParentalControlRepository(db = ready.firestore, auth = ready.auth),
            userId = "test_uid",
            userEmail = "student@example.com"
        )
        composeRule.setContent {
            SpendSenseTheme {
                SpendSenseApp(
                    viewModel = viewModel,
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertNotNull(viewModel.uiState.value)
    }

    @Test
    fun `launcher icon resources decode within safe bounds`() {
        val context: Context = ApplicationProvider.getApplicationContext()

        val image = context.resources.openRawResource(R.drawable.ic_launcher_fg_432).use {
            javax.imageio.ImageIO.read(it)
        }
        assertNotNull(image)
        assertTrue(
            "Expected safe foreground width <= 512, was ${image.width}",
            image.width in 1..512
        )
        assertTrue(
            "Expected safe foreground height <= 512, was ${image.height}",
            image.height in 1..512
        )

        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_fg_432))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground))
        assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher))
        assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round))
    }

    @Test
    fun `firebaseManager and credentialManager initialize safely`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val initResult = FirebaseManager.initialize(context)
        assertTrue(
            initResult is FirebaseInitResult.Ready || initResult is FirebaseInitResult.Unavailable
        )
        // CredentialManager creation should never throw an uncaught exception.
        createCredentialManagerOrNull(context)
    }

    @Test
    fun `safeFirestoreMapper handles nulls and mismatched types without throwing`() {
        val profile = SafeFirestoreMapper.userProfileFromMap(
            docId = "user_1",
            data = mapOf(
                "userId" to null,
                "fullName" to null,
                "collegeName" to null,
                "livingArrangement" to null,
                "monthlyAllowance" to "10000",
                "microSpendThreshold" to null,
                "preferredCurrency" to null,
                "onboardingCompleted" to "true",
                "activeDatasetLabel" to ""
            )
        ).toDomainProfile()
        assertEquals("", profile.fullName)
        assertEquals(10000.0, profile.monthlyAllowance ?: 0.0, 0.01)
        assertTrue(profile.hasCompletedOnboarding)

        val expense = SafeFirestoreMapper.expenseFromMap(
            docId = "exp_1",
            data = mapOf(
                "amount" to "250.5",
                "category" to null,
                "customCategoryName" to null,
                "paymentMode" to "UNKNOWN",
                "dateEpochDay" to null,
                "timeMinutes" to 99999,
                "merchantName" to null,
                "upiTransactionId" to null,
                "status" to null,
                "note" to null
            )
        ).toExpenseEntity()
        assertEquals("exp_1", expense.id)
        assertEquals(250.5, expense.amount, 0.01)
        assertEquals(ExpenseCategory.MISC, expense.category)
        assertEquals(1439, expense.timeMinutes)

        val receipt = SafeFirestoreMapper.receiptFromMap(
            docId = "rec_1",
            data = mapOf(
                "fileName" to null,
                "mimeType" to "",
                "amount" to null,
                "ocrExtracted" to "true"
            )
        ).toReceiptEntity()
        assertEquals("image/jpeg", receipt.mimeType)
        assertTrue(receipt.ocrExtracted)

        val invite = SafeFirestoreMapper.parentInviteFromMap(
            docId = "ABCD1234",
            data = mapOf("inviteCode" to null, "used" to null)
        ).toDomain()
        assertEquals("ABCD1234", invite.inviteCode)

        val link = SafeFirestoreMapper.parentLinkFromMap(
            docId = "student_1",
            data = mapOf(
                "studentId" to null,
                "categoryLimits" to mapOf("Food" to "500", "Bad" to null, "" to 10.0),
                "activeAlerts" to listOf("Alert 1", null, 42),
                "monthlyLimit" to null
            )
        ).toDomain()
        assertEquals("student_1", link.studentId)
        assertEquals(mapOf("Food" to 500.0), link.categoryLimits)
        assertEquals(listOf("Alert 1"), link.activeAlerts)

        val shared = SafeFirestoreMapper.sharedExpenseFromMap(
            docId = "shared_1",
            data = mapOf("amount" to null, "category" to null, "note" to null)
        ).toDomain()
        assertEquals("shared_1", shared.id)
    }

    @Test
    fun `expenseCategory customAccentColor handles Int MIN_VALUE hashCode`() {
        // "polygenelubricants".hashCode() == Int.MIN_VALUE
        assertNotNull(ExpenseCategory.customAccentColor("polygenelubricants"))
        assertNotNull(ExpenseCategory.customAccentColor(""))
    }

    @Test
    fun `authScreen and all primary screens compose cleanly`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertNotNull(context)

        val today = DateUtils.todayEpochDay()
        val expenses = listOf(
            ExpenseEntity(
                id = "e1",
                amount = 150.0,
                currencyCode = "INR",
                category = ExpenseCategory.FOOD_SNACKS,
                paymentMode = PaymentMode.UPI,
                dateEpochDay = today,
                merchantName = "Campus Canteen",
                status = TransactionStatus.SUCCESS
            ),
            ExpenseEntity(
                id = "e2",
                amount = 600.0,
                currencyCode = "INR",
                category = ExpenseCategory.OTHER_CUSTOM,
                customCategoryName = "Gym",
                paymentMode = PaymentMode.CARD,
                dateEpochDay = today - 1,
                merchantName = "Campus Gym",
                status = TransactionStatus.SUCCESS
            )
        )
        val populatedState = SpendSenseUiState(
            userId = "test_uid",
            isLoading = false,
            isFirebaseReady = true,
            cloudSyncActive = true,
            currency = CurrencyCode.INR,
            userProfile = UserProfile(
                fullName = "Aarav Sharma",
                collegeName = "IIT Delhi",
                monthlyAllowance = 10000.0,
                hasCompletedOnboarding = true
            ),
            allExpenses = expenses,
            filteredExpenses = expenses,
            customCategories = listOf("Gym"),
            analytics = AnalyticsCalculator.calculate(
                expenses = expenses,
                currency = CurrencyCode.INR,
                todayEpochDay = today,
                monthlyAllowanceOverride = 10000.0
            ),
            parentalControl = ParentalControlUiState()
        )

        composeRule.setContent {
            SpendSenseTheme {
                AuthScreen(onAuthSuccess = {})
                OverviewScreen(
                    uiState = populatedState,
                    onSelectCurrency = {},
                    onOpenDataSheet = {},
                    onNavigateToLog = {},
                    onNavigateToActivity = {},
                    onNavigateToProfile = {},
                    onOpenParentalControl = {},
                    onSelectTransaction = {}
                )
                LogExpenseScreen(
                    uiState = populatedState,
                    onSubmitTransaction = { _, cb -> cb(true) },
                    onClearFormError = {},
                    onQuickPresetTap = {}
                )
                ActivityInsightsScreen(
                    uiState = populatedState,
                    onSearchQueryChange = {},
                    onSelectCategoryFilter = {},
                    onSelectCustomCategoryFilter = {},
                    onSelectPaymentModeFilter = {},
                    onSelectStatusFilter = {},
                    onSelectDateFilter = { _, _ -> },
                    onToggleSortOrder = {},
                    onClearFilters = {},
                    onSelectExpense = {},
                    onDeleteExpense = {},
                    onOpenUploadReceipt = {},
                    onViewReceipt = {},
                    onDownloadReceipt = {},
                    onOpenExportCsv = {},
                    onOpenExportPdf = {},
                    onOpenDataSheet = {},
                    onNavigateToLog = {}
                )
                ProfileScreen(
                    uiState = populatedState,
                    onSaveProfile = { _, _, _, _, _, _, _ -> },
                    onClearProfileError = {},
                    onResetProfile = {},
                    onOpenParentalControl = {},
                    onOpenDataSheet = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
    }
}
