package com.example.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatAcademicsColor
import com.example.ui.theme.CatCustomColor
import com.example.ui.theme.CatEntertainmentColor
import com.example.ui.theme.CatFoodColor
import com.example.ui.theme.CatMiscColor
import com.example.ui.theme.CatSubscriptionsColor
import com.example.ui.theme.CatTransportColor
import com.example.ui.theme.CustomCategoryPalette

enum class ExpenseCategory(
    val displayName: String,
    val shortName: String,
    val accentColor: Color,
    val icon: ImageVector
) {
    FOOD_SNACKS(
        displayName = "Food & Snacks",
        shortName = "Food",
        accentColor = CatFoodColor,
        icon = Icons.Rounded.Fastfood
    ),
    TRANSPORT(
        displayName = "Transport",
        shortName = "Transit",
        accentColor = CatTransportColor,
        icon = Icons.Rounded.DirectionsBus
    ),
    ACADEMICS_BOOKS(
        displayName = "Academics & Books",
        shortName = "Academics",
        accentColor = CatAcademicsColor,
        icon = Icons.Rounded.AutoStories
    ),
    SUBSCRIPTIONS_DIGITAL(
        displayName = "Subscriptions & Digital",
        shortName = "Digital",
        accentColor = CatSubscriptionsColor,
        icon = Icons.Rounded.Subscriptions
    ),
    ENTERTAINMENT(
        displayName = "Entertainment",
        shortName = "Fun",
        accentColor = CatEntertainmentColor,
        icon = Icons.Rounded.Movie
    ),
    MISC(
        displayName = "Misc",
        shortName = "Misc",
        accentColor = CatMiscColor,
        icon = Icons.Rounded.MoreHoriz
    ),
    OTHER_CUSTOM(
        displayName = "Other / Custom",
        shortName = "Custom",
        accentColor = CatCustomColor,
        icon = Icons.Rounded.Category
    );

    companion object {
        val suggestedCustomLabels: List<String> = listOf(
            "Mobile Recharge",
            "College Fees",
            "Stationery",
            "Personal Care",
            "Gifts",
            "Miscellaneous"
        )

        fun customAccentColor(label: String): Color {
            val clean = label.trim().lowercase()
            if (clean.isEmpty()) return CatCustomColor
            val idx = (clean.hashCode() and 0x7fffffff) % CustomCategoryPalette.size
            return CustomCategoryPalette[idx]
        }
    }
}
