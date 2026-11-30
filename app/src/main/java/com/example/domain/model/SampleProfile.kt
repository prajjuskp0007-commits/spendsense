package com.example.domain.model

enum class SampleProfile(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    HOSTEL_STUDENT(
        id = "hostel_student",
        displayName = "Hostel Student",
        subtitle = "Canteen meals, late-night chai & UPI micro-spends"
    ),
    DAY_SCHOLAR(
        id = "day_scholar",
        displayName = "Day Scholar",
        subtitle = "Daily metro/bus transit, printouts & campus coffee"
    ),
    WEEKEND_SPENDER(
        id = "weekend_spender",
        displayName = "Weekend Spender",
        subtitle = "Lean weekdays with sharp Fri–Sun social spikes"
    );

    companion object {
        fun fromIdOrName(value: String?): SampleProfile? {
            return entries.firstOrNull {
                it.id.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true)
            }
        }
    }
}

data class QuickPreset(
    val id: String,
    val label: String,
    val defaultAmountInr: Double,
    val category: ExpenseCategory,
    val paymentMode: PaymentMode,
    val note: String
)

object StudentQuickPresets {
    val defaults = listOf(
        QuickPreset(
            id = "chai_snacks",
            label = "Chai & Snacks",
            defaultAmountInr = 45.0,
            category = ExpenseCategory.FOOD_SNACKS,
            paymentMode = PaymentMode.UPI,
            note = "Chai & samosa break"
        ),
        QuickPreset(
            id = "canteen_lunch",
            label = "Canteen Lunch",
            defaultAmountInr = 120.0,
            category = ExpenseCategory.FOOD_SNACKS,
            paymentMode = PaymentMode.UPI,
            note = "Campus canteen meal"
        ),
        QuickPreset(
            id = "auto_bus",
            label = "Auto / Bus",
            defaultAmountInr = 40.0,
            category = ExpenseCategory.TRANSPORT,
            paymentMode = PaymentMode.CASH,
            note = "Local auto / bus fare"
        ),
        QuickPreset(
            id = "study_printout",
            label = "Study Printout",
            defaultAmountInr = 65.0,
            category = ExpenseCategory.ACADEMICS_BOOKS,
            paymentMode = PaymentMode.UPI,
            note = "Lab manual & notes printout"
        ),
        QuickPreset(
            id = "coffee",
            label = "Coffee",
            defaultAmountInr = 140.0,
            category = ExpenseCategory.FOOD_SNACKS,
            paymentMode = PaymentMode.UPI,
            note = "Cold coffee"
        ),
        QuickPreset(
            id = "late_night_maggi",
            label = "Night Maggi",
            defaultAmountInr = 70.0,
            category = ExpenseCategory.FOOD_SNACKS,
            paymentMode = PaymentMode.UPI,
            note = "Late night hostel Maggi"
        )
    )
}
