package com.example.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.ui.graphics.vector.ImageVector

enum class PaymentMode(
    val displayName: String,
    val icon: ImageVector
) {
    UPI("UPI", Icons.Rounded.QrCode2),
    CASH("Cash", Icons.Rounded.AccountBalanceWallet),
    CARD("Card", Icons.Rounded.CreditCard),
    OTHER("Other", Icons.Rounded.Payments)
}
