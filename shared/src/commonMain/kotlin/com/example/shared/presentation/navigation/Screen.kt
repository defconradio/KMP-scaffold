package com.example.shared.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose routes backed by Kotlinx Serialization.
 */
@Serializable
sealed interface AppRoute {
    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Trade : AppRoute

    @Serializable
    data object Profile : AppRoute

    @Serializable
    data object Settings : AppRoute
}

/**
 * Metadata for top-level bottom bar destinations paired with their type-safe [AppRoute].
 */
enum class TopLevelDestination(
    val route: AppRoute,
    val title: String,
    val icon: ImageVector,
) {
    HOME(AppRoute.Home, "Home", Icons.Default.Home),
    TRADE(AppRoute.Trade, "Trade", Icons.Default.ShoppingCart),
    PROFILE(AppRoute.Profile, "Profile", Icons.Default.Person),
    SETTINGS(AppRoute.Settings, "Settings", Icons.Default.Settings),
}
