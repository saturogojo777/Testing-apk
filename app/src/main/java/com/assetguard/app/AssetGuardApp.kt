package com.assetguard.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.assetguard.app.data.local.AppPreferences
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.AssetGuardDatabase
import com.assetguard.app.data.local.LocalAssetGuardRepository
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.screens.AppearanceScreen
import com.assetguard.app.ui.screens.ComingSoonScreen
import com.assetguard.app.ui.screens.DashboardScreen
import com.assetguard.app.ui.screens.OnboardingScreen
import com.assetguard.app.ui.screens.SettingsScreen
import com.assetguard.app.ui.screens.SplashScreen
import com.assetguard.app.ui.theme.AssetGuardTheme
import com.assetguard.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.map

@Composable
fun AssetGuardApp(onFinish: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val navController = rememberNavController()
    val repository = remember {
        LocalAssetGuardRepository(AssetGuardDatabase.getInstance(context))
    }
    var themeMode by remember { mutableStateOf(preferences.themeMode) }
    var onboardingComplete by remember { mutableStateOf(preferences.onboardingComplete) }
    val assets by repository.assets
        .map { assetList -> assetList as List<Asset>? }
        .collectAsState(initial = null)

    fun completeOnboarding() {
        preferences.completeOnboarding()
        onboardingComplete = preferences.onboardingComplete
    }

    fun openDashboardFromOnboarding() {
        navController.navigate(Routes.DASHBOARD) {
            popUpTo(Routes.ONBOARDING_1) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun navigateTab(route: String) {
        val currentRoute = navController.currentDestination?.route
        if (currentRoute == route) return
        if (currentRoute == Routes.DASHBOARD || currentRoute == Routes.SETTINGS) {
            navController.popBackStack()
        }
        navController.navigate(route) { launchSingleTop = true }
    }

    fun openComingSoon(phase: Int, key: String) {
        navController.navigate(Routes.comingSoon(phase, key))
    }

    AssetGuardTheme(themeMode = themeMode) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onRoutingComplete = {
                        val destination = if (onboardingComplete) {
                            Routes.DASHBOARD
                        } else {
                            Routes.ONBOARDING_1
                        }
                        navController.navigate(destination) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(Routes.ONBOARDING_1) {
                BackHandler { onFinish() }
                OnboardingScreen(
                    slide = 1,
                    onPrimaryAction = { navController.navigate(Routes.ONBOARDING_2) },
                    onSkip = {
                        completeOnboarding()
                        openDashboardFromOnboarding()
                    }
                )
            }
            composable(Routes.ONBOARDING_2) {
                BackHandler { navController.popBackStack() }
                OnboardingScreen(
                    slide = 2,
                    onPrimaryAction = {
                        completeOnboarding()
                        openDashboardFromOnboarding()
                    },
                    onSkip = {
                        completeOnboarding()
                        openDashboardFromOnboarding()
                    }
                )
            }
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    assets = assets,
                    onDashboard = { navigateTab(Routes.DASHBOARD) },
                    onAssets = { openComingSoon(2, "assets") },
                    onAddOption = { phase, key -> openComingSoon(phase, key) },
                    onReminders = { openComingSoon(4, "reminders") },
                    onSettings = { navigateTab(Routes.SETTINGS) }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onDashboard = { navigateTab(Routes.DASHBOARD) },
                    onAssets = { openComingSoon(2, "assets") },
                    onAddOption = { phase, key -> openComingSoon(phase, key) },
                    onReminders = { openComingSoon(4, "reminders") },
                    onSettings = { navigateTab(Routes.SETTINGS) },
                    onAppearance = { navController.navigate(Routes.APPEARANCE) },
                    onComingSoon = { phase, key -> openComingSoon(phase, key) }
                )
            }
            composable(Routes.APPEARANCE) {
                AppearanceScreen(
                    currentMode = themeMode,
                    onModeSelected = { mode: ThemeMode ->
                        preferences.themeMode = mode
                        themeMode = mode
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "${Routes.COMING_SOON}/{phase}/{key}",
                arguments = listOf(
                    navArgument("phase") { type = NavType.IntType },
                    navArgument("key") { type = NavType.StringType }
                )
            ) { entry ->
                val phase = entry.arguments?.getInt("phase") ?: 2
                val key = entry.arguments?.getString("key") ?: "feature"
                ComingSoonScreen(
                    phase = phase,
                    feature = featureName(key),
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

private fun featureName(key: String): String = when (key) {
    "assets" -> "Assets"
    "add" -> "Add asset"
    "scan_receipt" -> "Scan receipt"
    "barcode" -> "Scan barcode & QR"
    "reminders" -> "Reminders"
    "categories" -> "Categories"
    "currency" -> "Currency & units"
    "backup" -> "Backup & restore"
    "notifications" -> "Notifications"
    else -> "This feature"
}
