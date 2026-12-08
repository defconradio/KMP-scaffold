package com.example.shared

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.shared.presentation.navigation.AppRoute
import com.example.shared.presentation.navigation.TopLevelDestination
import com.example.shared.presentation.ui.screens.ScreenA
import com.example.shared.presentation.ui.screens.ScreenB
import com.example.shared.presentation.ui.screens.ScreenC
import com.example.shared.presentation.ui.theme.AppTheme
import org.koin.compose.KoinContext

@Composable
fun App(modifier: Modifier = Modifier) {
    KoinContext {
        AppTheme {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            fun navigateToTab(route: AppRoute) {
                navController.navigate(route) {
                    popUpTo<AppRoute.Home> {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            Scaffold(
                modifier = modifier,
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    AppBottomBar(
                        currentDestination = currentDestination,
                        onSelectDestination = ::navigateToTab,
                    )
                },
            ) { paddingValues ->
                NavHost(
                    navController = navController,
                    startDestination = AppRoute.Home,
                    modifier = Modifier
                        .padding(paddingValues)
                        .fillMaxSize(),
                ) {
                    composable<AppRoute.Home> {
                        ScreenA(onNavigateToTrade = { navigateToTab(AppRoute.Trade) })
                    }
                    composable<AppRoute.Trade> {
                        ScreenB(
                            onNavigateToProfile = { navigateToTab(AppRoute.Profile) },
                            onNavigateBack = { navigateToTab(AppRoute.Home) },
                        )
                    }
                    composable<AppRoute.Profile> {
                        ScreenC(
                            onNavigateToHome = { navigateToTab(AppRoute.Home) },
                            onNavigateBack = { navigateToTab(AppRoute.Trade) },
                        )
                    }
                    composable<AppRoute.Settings> {
                        ScreenA(onNavigateToTrade = { navigateToTab(AppRoute.Trade) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AppBottomBar(
    currentDestination: NavDestination?,
    onSelectDestination: (AppRoute) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination?.hierarchy?.any {
                it.hasRoute(destination.route::class)
            } == true
            NavigationBarItem(
                icon = {
                    Icon(destination.icon, contentDescription = destination.title)
                },
                label = { Text(destination.title) },
                selected = selected,
                onClick = { onSelectDestination(destination.route) },
            )
        }
    }
}

