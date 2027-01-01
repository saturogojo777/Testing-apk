package com.assetguard.app

import android.net.Uri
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
import com.assetguard.app.data.local.BarcodeDraft
import com.assetguard.app.data.local.Category
import com.assetguard.app.data.local.Document
import com.assetguard.app.data.local.DocumentStore
import com.assetguard.app.data.local.LocalAssetGuardRepository
import com.assetguard.app.data.local.ReceiptCapture
import com.assetguard.app.data.local.ReceiptDraft
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.screens.AppearanceScreen
import com.assetguard.app.ui.screens.AssetFormScreen
import com.assetguard.app.ui.screens.AssetListScreen
import com.assetguard.app.ui.screens.AssetPassportScreen
import com.assetguard.app.ui.screens.AssetSearchScreen
import com.assetguard.app.ui.screens.BarcodeScanScreen
import com.assetguard.app.ui.screens.CategoriesScreen
import com.assetguard.app.ui.screens.ComingSoonScreen
import com.assetguard.app.ui.screens.CurrencyScreen
import com.assetguard.app.ui.screens.DashboardScreen
import com.assetguard.app.ui.screens.DocumentViewerScreen
import com.assetguard.app.ui.screens.DocumentsScreen
import com.assetguard.app.ui.screens.OnboardingScreen
import com.assetguard.app.ui.screens.ReceiptCaptureScreen
import com.assetguard.app.ui.screens.ReceiptReviewScreen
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
    var barcodeDraft by remember { mutableStateOf<BarcodeDraft?>(null) }
    var receiptDraft by remember { mutableStateOf<ReceiptDraft?>(null) }
    var activeReceiptCapture by remember { mutableStateOf<ReceiptCapture?>(null) }
    var scanOrigin by remember { mutableStateOf("global") }
    var receiptOrigin by remember { mutableStateOf("global") }
    var receiptAssetId by remember { mutableStateOf(0L) }
    val documentStore = remember { DocumentStore(context) }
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

    fun openBarcodeScanner(origin: String) {
        scanOrigin = origin
        navController.navigate(Routes.BARCODE_SCAN)
    }

    fun openReceiptCapture(origin: String, assetId: Long = 0L) {
        receiptOrigin = origin
        receiptAssetId = assetId
        navController.navigate(Routes.RECEIPT_CAPTURE)
    }

    fun attachDocument(assetId: Long, uri: Uri, type: String) {
        coroutineScope.launch {
            try {
                val stored = documentStore.importDocument(
                    uri,
                    context.contentResolver.getType(uri)
                )
                repository.insertDocument(
                    Document(
                        assetId = assetId,
                        type = type,
                        uri = stored.uri,
                        label = uri.lastPathSegment ?: "Document",
                        createdAt = System.currentTimeMillis()
                    )
                )
            } catch (exception: Exception) {
                snackbarHostState.showSnackbar(
                    message = exception.message ?: "Unable to attach document"
                )
            }
        }
    }

    fun attachStoredReceipt(draft: ReceiptDraft) {
        coroutineScope.launch {
            repository.insertDocument(
                Document(
                    assetId = receiptAssetId,
                    type = "RECEIPT",
                    uri = draft.imageUri,
                    label = "Receipt",
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun finishReceiptDraft(draft: ReceiptDraft) {
        val origin = receiptOrigin
        if (origin == "documents") {
            attachStoredReceipt(draft)
        } else {
            receiptDraft = draft
        }
        activeReceiptCapture = null
        navController.popBackStack() // review
        navController.popBackStack() // capture
        if (origin == "global") openAddAsset()
    }

    fun openComingSoon(phase: Int, key: String) {
        navController.navigate(Routes.comingSoon(phase, key))
    }

    fun openAddOption(phase: Int, key: String) {
        when {
            phase == 2 && key == "add" -> openAddAsset()
            phase == 3 && key == "scan_receipt" -> openReceiptCapture("global")
            phase == 3 && key == "barcode" -> openBarcodeScanner("global")
            else -> openComingSoon(phase, key)
        }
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
                        val documentsFlow = remember(assetId) { repository.documentsForAsset(assetId) }
                        val documents by documentsFlow.collectAsState(initial = emptyList())
                        AssetPassportScreen(
                            asset = asset,
                            events = events,
                            categories = categories.orEmpty(),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onBack = { navController.popBackStack() },
                            onEdit = { openEditAsset(assetId) },
                            onDelete = { deleteAssetWithUndo(it) },
                            documents = documents,
                            onDocuments = { navController.navigate(Routes.assetDocuments(assetId)) }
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
                            onSave = { saveNewAsset(it) },
                            onScanReceipt = { openReceiptCapture("add") },
                            onScanBarcode = { openBarcodeScanner("add") },
                            receiptDraft = receiptDraft,
                            barcodeDraft = barcodeDraft,
                            onReceiptDraftConsumed = { receiptDraft = null },
                            onBarcodeDraftConsumed = { barcodeDraft = null }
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
                            onSave = { saveEditedAsset(it) },
                            onScanReceipt = { openReceiptCapture("edit", assetId) },
                            onScanBarcode = { openBarcodeScanner("edit") },
                            receiptDraft = receiptDraft,
                            barcodeDraft = barcodeDraft,
                            onReceiptDraftConsumed = { receiptDraft = null },
                            onBarcodeDraftConsumed = { barcodeDraft = null }
                        )
                    }
                    composable(
                        route = "${Routes.ASSET_DOCUMENTS}/{assetId}",
                        arguments = listOf(
                            navArgument("assetId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val assetId = entry.arguments?.getLong("assetId") ?: 0L
                        val asset = assets?.firstOrNull { it.id == assetId }
                        val documentsFlow = remember(assetId) { repository.documentsForAsset(assetId) }
                        val documents by documentsFlow.collectAsState(initial = emptyList())
                        DocumentsScreen(
                            asset = asset,
                            documents = documents,
                            onBack = { navController.popBackStack() },
                            onAttachCamera = { openReceiptCapture("documents", assetId) },
                            onAttachGallery = { uri, type -> attachDocument(assetId, uri, type) },
                            onAttachFile = { uri, type -> attachDocument(assetId, uri, type) },
                            onDelete = { document ->
                                coroutineScope.launch {
                                    val deleted = repository.deleteDocument(document.id)
                                    if (deleted != null) documentStore.delete(deleted)
                                }
                            },
                            onOpenDocument = { document ->
                                navController.navigate(
                                    Routes.documentViewer(assetId, document.id)
                                )
                            }
                        )
                    }
                    composable(
                        route = "${Routes.DOCUMENT_VIEWER}/{assetId}/{documentId}",
                        arguments = listOf(
                            navArgument("assetId") { type = NavType.LongType },
                            navArgument("documentId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val documentId = entry.arguments?.getLong("documentId") ?: 0L
                        val documentFlow = remember(documentId) { repository.documentForId(documentId) }
                        val document by documentFlow.collectAsState(initial = null)
                        DocumentViewerScreen(
                            document = document,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.RECEIPT_CAPTURE) {
                        ReceiptCaptureScreen(
                            onBack = { navController.popBackStack() },
                            onReview = { capture ->
                                activeReceiptCapture = capture
                                navController.navigate(Routes.RECEIPT_REVIEW)
                            }
                        )
                    }
                    composable(Routes.RECEIPT_REVIEW) {
                        val capture = activeReceiptCapture
                        if (capture != null) {
                            ReceiptReviewScreen(
                                capture = capture,
                                dateFormat = dateFormat,
                                displayCurrency = displayCurrency,
                                attachMode = receiptOrigin == "documents",
                                onBack = { navController.popBackStack() },
                                onUse = { finishReceiptDraft(it) }
                            )
                        }
                    }
                    composable(Routes.BARCODE_SCAN) {
                        BarcodeScanScreen(
                            onBack = { navController.popBackStack() },
                            onScan = { value, format ->
                                barcodeDraft = BarcodeDraft(value, format)
                                val origin = scanOrigin
                                navController.popBackStack()
                                if (origin == "global") openAddAsset()
                            }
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
