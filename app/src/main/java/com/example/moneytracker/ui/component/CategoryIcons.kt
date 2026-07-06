package com.example.moneytracker.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIcons {
    private val iconMap = mapOf(
        "restaurant" to Icons.Filled.Restaurant,
        "shopping_bag" to Icons.Filled.ShoppingBag,
        "home" to Icons.Filled.Home,
        "directions_car" to Icons.Filled.DirectionsCar,
        "eco" to Icons.Filled.Eco,
        "nutrition" to Icons.Filled.LocalDining,
        "cookie" to Icons.Filled.Cookie,
        "fitness_center" to Icons.Filled.FitnessCenter,
        "sports_esports" to Icons.Filled.SportsEsports,
        "phone_in_talk" to Icons.Filled.PhoneInTalk,
        "checkroom" to Icons.Filled.Checkroom,
        "face_retouching_natural" to Icons.Filled.Face,
        "apartment" to Icons.Filled.Apartment,
        "weekend" to Icons.Filled.Weekend,
        "child_care" to Icons.Filled.ChildCare,
        "elderly" to Icons.Filled.Elderly,
        "groups" to Icons.Filled.Groups,
        "flight" to Icons.Filled.Flight,
        "local_bar" to Icons.Filled.LocalBar,
        "devices" to Icons.Filled.Devices,
        "directions_car_filled" to Icons.Filled.DirectionsCar,
        "local_hospital" to Icons.Filled.LocalHospital,
        "menu_book" to Icons.Filled.MenuBook,
        "school" to Icons.Filled.School,
        "pets" to Icons.Filled.Pets,
        "paid" to Icons.Filled.Paid,
        "card_giftcard" to Icons.Filled.CardGiftcard,
        "work" to Icons.Filled.Work,
        "schedule" to Icons.Filled.Schedule,
        "trending_up" to Icons.Filled.TrendingUp,
        "redeem" to Icons.Filled.Redeem,
        "more_horiz" to Icons.Filled.MoreHoriz,
        "settings" to Icons.Filled.Settings,
        "payments" to Icons.Filled.Payments,
        "account_balance" to Icons.Filled.AccountBalance,
        "account_balance_wallet" to Icons.Filled.AccountBalanceWallet,
        "chat" to Icons.Filled.Chat,
        "credit_card" to Icons.Filled.CreditCard,
    )

    fun get(key: String): ImageVector {
        return iconMap[key] ?: Icons.Filled.Category
    }
}
