package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CatEntertainmentColor
import com.example.ui.theme.CatSubscriptionsColor
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.RoseVivid

enum class LivingArrangement(
    val displayName: String,
    val shortName: String
) {
    HOSTEL_STUDENT("Hostel Student", "Hostel"),
    DAY_SCHOLAR("Day Scholar", "Day Scholar"),
    PG_SHARED_FLAT("PG / Shared Flat", "PG / Flat");

    companion object {
        fun fromName(name: String?): LivingArrangement {
            return entries.firstOrNull {
                it.name.equals(name, ignoreCase = true) ||
                    it.displayName.equals(name, ignoreCase = true)
            } ?: HOSTEL_STUDENT
        }
    }
}

enum class AvatarAccentColor(
    val label: String,
    val color: Color
) {
    CRIMSON("Crimson", CrimsonPrimary),
    ROSE("Vivid Rose", RoseVivid),
    AMBER("Amber", AmberCaution),
    VIOLET("Violet", CatSubscriptionsColor),
    CYAN("Sky Cyan", CatEntertainmentColor),
    EMERALD("Emerald", EmeraldPositive);

    companion object {
        fun fromName(name: String?): AvatarAccentColor {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CRIMSON
        }
    }
}

data class UserProfile(
    val fullName: String = "",
    val collegeName: String = "",
    val livingArrangement: LivingArrangement = LivingArrangement.HOSTEL_STUDENT,
    val monthlyAllowance: Double? = null,
    val allowanceCurrencyCode: String = CurrencyCode.INR.code,
    val microSpendThreshold: Double? = null,
    val thresholdCurrencyCode: String = CurrencyCode.INR.code,
    val avatarAccent: AvatarAccentColor = AvatarAccentColor.CRIMSON,
    val hasCompletedOnboarding: Boolean = false
) {
    val isPersonalized: Boolean
        get() = fullName.isNotBlank()

    val firstName: String
        get() = fullName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()

    val initials: String
        get() {
            val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            return when {
                parts.isEmpty() -> "SS"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "${parts.first().first()}${parts.last().first()}".uppercase()
            }
        }

    fun effectiveMonthlyAllowance(activeCurrency: CurrencyCode): Double? {
        val raw = monthlyAllowance ?: return null
        if (raw <= 0.0) return null
        return activeCurrency.convertFrom(raw, allowanceCurrencyCode)
    }

    fun effectiveMicroThreshold(activeCurrency: CurrencyCode): Double {
        val raw = microSpendThreshold
        return if (raw != null && raw > 0.0) {
            activeCurrency.convertFrom(raw, thresholdCurrencyCode)
        } else {
            activeCurrency.microThreshold
        }
    }
}
