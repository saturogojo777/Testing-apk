package com.assetguard.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.assetguard.app.data.local.AppPreferences
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.AssetGuardDatabase
import com.assetguard.app.data.local.Category
import com.assetguard.app.data.local.LocalAssetGuardRepository
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.screens.AppearanceScreen
import com.assetguard.app.ui.screens.AssetFormScreen
import com.assetguard.app.ui.screens.AssetListScreen
import com.assetguard.app.ui.screens.AssetPassportScreen
import com.assetguard.app.ui.screens.AssetSearchScreen
import com.assetguard.app.ui.screens.CategoriesScreen
import com.assetguard.app.ui.screens.ComingSoonScreen
import com.assetguard.app.ui.screens.CurrencyScreen
import com.assetguard.app.ui.screens.DashboardScreen
import com.assetguard.app.ui.screens.OnboardingScreen
import com.assetguard.app.ui.screens.SettingsScreen
import com.assetguard.app.ui.screens.SplashScreen
import com.assetguard.app.ui.theme.AssetGuardTheme
import com.assetguard.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun AssetGuardApp(onFinish: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val repository = remember {
        LocalAssetGuardRepository(AssetGuardDatabase.getInstance(context))
    }
    var themeMode by remember { mutableStateOf(preferences.themeMode) }
    var onboardingComplete by remember { mutableStateOf(preferences.onboardingComplete) }
    var displayCurrency by remember { mutableStateOf(preferences.displayCurrency) }
    var dateFormat by remember { mutableStateOf(preferences.dateFormat) }
    val assetsFlow: Flow<List<Asset>?> = repository.assets
    val assets by assetsFlow.collectAsState(initial = null)
    val categoriesFlow: Flow<List<Category>?> = repository.categories
    val categories by categoriesFlow.collectAsState(initial = null)
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDarkTheme
    }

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
        if (currentRoute == Routes.DASHBOARD || currentRoute == Routes.SETTINGS ||
            currentRoute == Routes.ASSETS
        ) {
            navController.popBackStack()
        }
        navController.navigate(route) { launchSingleTop = true }
    }

    fun openAssetList() {
        navController.navigate(Routes.ASSETS) { launchSingleTop = true }
    }

    fun openAssetDetail(assetId: Long) {
        navController.navigate(Routes.assetDetail(assetId))
    }

    fun openAddAsset() {
        navController.navigate(Routes.ASSET_ADD)
    }

    fun openEditAsset(assetId: Long) {
        navController.navigate(Routes.assetEdit(assetId))
    }

    fun openSearch() {
        navController.navigate(Routes.SEARCH)
    }

    fun openCategories() {
        navController.navigate(Routes.CATEGORIES)
    }

    fun openCurrency() {
        navController.navigate(Routes.CURRENCY)
    }

    fun openComingSoon(phase: Int, key: String) {
        navController.navigate(Routes.comingSoon(phase, key))
    }

    fun openAddOption(phase: Int, key: String) {
        if (phase == 2 && key == "add") openAddAsset() else openComingSoon(phase, key)
    }

    fun saveNewAsset(asset: Asset) {
        coroutineScope.launch {
            repository.insertAsset(asset)
            navController.popBackStack()
        }
    }

    fun saveEditedAsset(asset: Asset) {
        coroutineScope.launch {
            repository.updateAsset(asset)
            navController.popBackStack()
        }
    }

    fun deleteAssetWithUndo(assetId: Long) {
        coroutineScope.launch {
            val snapshot = repository.deleteAssetWithSnapshot(assetId) ?: return@launch
            navController.popBackStack()
            val result = withTimeoutOrNull(5_000L) {
                snackbarHostState.showSnackbar(
                    message = "Asset deleted",
                    actionLabel = "Undo"
                )
            }
            if (result == SnackbarResult.ActionPerformed) {
                repository.restoreAssetSnapshot(snapshot)
            }
        }
    }

    AssetGuardTheme(themeMode = themeMode) {
        AssetGuardSystemBars(darkTheme = darkTheme)
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars),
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
                            categories = categories.orEmpty(),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onDashboard = { navigateTab(Routes.DASHBOARD) },
                            onAssets = { openAssetList() },
                            onAddOption = { phase, key -> openAddOption(phase, key) },
                            onReminders = { openComingSoon(4, "reminders") },
                            onSettings = { navigateTab(Routes.SETTINGS) },
                            onAddAsset = { openAddAsset() },
                            onAssetClick = { openAssetDetail(it) },
                            onSearch = { openSearch() }
                        )
                    }
                    composable(Routes.ASSETS) {
                        AssetListScreen(
                            assets = assets,
                            categories = categories.orEmpty(),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onDashboard = { navigateTab(Routes.DASHBOARD) },
                            onAssets = { openAssetList() },
                            onAddOption = { phase, key -> openAddOption(phase, key) },
                            onReminders = { openComingSoon(4, "reminders") },
                            onSettings = { navigateTab(Routes.SETTINGS) },
                            onAddAsset = { openAddAsset() },
                            onAssetClick = { openAssetDetail(it) },
                            onSearch = { openSearch() }
                        )
                    }
                    composable(Routes.SEARCH) {
                        AssetSearchScreen(
                            assets = assets,
                            categories = categories.orEmpty(),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onBack = { navController.popBackStack() },
                            onAssetClick = { openAssetDetail(it) }
                        )
                    }
                    composable(
                        route = "${Routes.ASSET_DETAIL}/{assetId}",
                        arguments = listOf(
                            navArgument("assetId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val assetId = entry.arguments?.getLong("assetId") ?: 0L
                        val asset = assets?.firstOrNull { it.id == assetId }
                        val eventsFlow = remember(assetId) { repository.eventsForAsset(assetId) }
                        val events by eventsFlow.collectAsState(initial = emptyList())
                        AssetPassportScreen(
                            asset = asset,
                            events = events,
                            categories = categories.orEmpty(),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onBack = { navController.popBackStack() },
                            onEdit = { openEditAsset(assetId) },
                            onDelete = { deleteAssetWithUndo(it) }
                        )
                    }
                    composable(Routes.ASSET_ADD) {
                        AssetFormScreen(
                            asset = null,
                            editMode = false,
                            categories = categories.orEmpty(),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onCancel = { navController.popBackStack() },
                            onSave = { saveNewAsset(it) }
                        )
                    }
                    composable(
                        route = "${Routes.ASSET_EDIT}/{assetId}",
                        arguments = listOf(
                            navArgument("assetId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val assetId = entry.arguments?.getLong("assetId") ?: 0L
                        val asset = assets?.firstOrNull { it.id == assetId }
                        AssetFormScreen(
                            asset = asset,
                            editMode = true,
                            categories = categories.orEmpty(),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onCancel = { navController.popBackStack() },
                            onSave = { saveEditedAsset(it) }
                        )
                    }
                    composable(Routes.CATEGORIES) {
                        CategoriesScreen(
                            categories = categories,
                            onBack = { navController.popBackStack() },
                            onCreate = { name ->
                                coroutineScope.launch {
                                    repository.insertCategory(
                                        Category(
                                            name = name,
                                            isSystem = false,
                                            createdAt = System.currentTimeMillis()
                                        )
                                    )
                                }
                            },
                            onRename = { category ->
                                coroutineScope.launch { repository.renameCategory(category) }
                            },
                            onDelete = { categoryId ->
                                coroutineScope.launch {
                                    repository.deleteCategorySafely(categoryId)
                                }
                            }
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            onDashboard = { navigateTab(Routes.DASHBOARD) },
                            onAssets = { openAssetList() },
                            onAddOption = { phase, key -> openAddOption(phase, key) },
                            onReminders = { openComingSoon(4, "reminders") },
                            onSettings = { navigateTab(Routes.SETTINGS) },
                            onAppearance = { navController.navigate(Routes.APPEARANCE) },
                            onCategories = { openCategories() },
                            onCurrency = { openCurrency() },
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
                    composable(Routes.CURRENCY) {
                        CurrencyScreen(
                            currentCurrency = displayCurrency,
                            currentDateFormat = dateFormat,
                            onCurrencySelected = { currency ->
                                preferences.displayCurrency = currency
                                displayCurrency = currency
                            },
                            onDateFormatSelected = { format ->
                                preferences.dateFormat = format
                                dateFormat = format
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
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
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
