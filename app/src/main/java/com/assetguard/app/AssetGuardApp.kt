package com.assetguard.app

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.assetguard.app.data.backup.BackupInspection
import com.assetguard.app.data.backup.BackupService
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
import com.assetguard.app.data.local.Reminder
import com.assetguard.app.navigation.Routes
import com.assetguard.app.notifications.ReminderNotifications
import com.assetguard.app.notifications.ReminderScheduler
import com.assetguard.app.ui.common.openAppSettings
import com.assetguard.app.ui.screens.AppearanceScreen
import com.assetguard.app.ui.screens.AssetFormScreen
import com.assetguard.app.ui.screens.AssetListScreen
import com.assetguard.app.ui.screens.AssetPassportScreen
import com.assetguard.app.ui.screens.AssetSearchScreen
import com.assetguard.app.ui.screens.BackupScreen
import com.assetguard.app.ui.screens.BarcodeScanScreen
import com.assetguard.app.ui.screens.CategoriesScreen
import com.assetguard.app.ui.screens.ComingSoonScreen
import com.assetguard.app.ui.screens.CurrencyScreen
import com.assetguard.app.ui.screens.DashboardScreen
import com.assetguard.app.ui.screens.DocumentViewerScreen
import com.assetguard.app.ui.screens.DocumentsScreen
import com.assetguard.app.ui.screens.ExportScreen
import com.assetguard.app.ui.screens.NotificationsScreen
import com.assetguard.app.ui.screens.OnboardingScreen
import com.assetguard.app.ui.screens.ReceiptCaptureScreen
import com.assetguard.app.ui.screens.ReceiptCropScreen
import com.assetguard.app.ui.screens.ReceiptReviewScreen
import com.assetguard.app.ui.screens.ReminderDetailScreen
import com.assetguard.app.ui.screens.ReminderRulesScreen
import com.assetguard.app.ui.screens.RemindersScreen
import com.assetguard.app.ui.screens.RestoreScreen
import com.assetguard.app.ui.screens.SettingsScreen
import com.assetguard.app.ui.screens.SplashScreen
import com.assetguard.app.ui.screens.WarrantyScreen
import com.assetguard.app.ui.theme.AssetGuardTheme
import com.assetguard.app.ui.theme.ThemeMode
import com.assetguard.app.ui.theme.assetGuardEnter
import com.assetguard.app.ui.theme.assetGuardExit
import com.assetguard.app.ui.theme.assetGuardPopEnter
import com.assetguard.app.ui.theme.assetGuardPopExit
import com.assetguard.app.ui.theme.rememberReducedMotion
import com.assetguard.app.util.BackupException
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.ReminderEngine
import com.assetguard.app.util.ReminderSettings
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun AssetGuardApp(
    onFinish: () -> Unit,
    pendingAssetId: Long? = null,
    onPendingAssetConsumed: () -> Unit = {}
) {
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
    var pendingReceiptCropPath by remember { mutableStateOf<String?>(null) }
    var activeReceiptCapture by remember { mutableStateOf<ReceiptCapture?>(null) }
    var scanOrigin by remember { mutableStateOf("global") }
    var receiptOrigin by remember { mutableStateOf("global") }
    var receiptAssetId by remember { mutableStateOf(0L) }
    val documentStore = remember { DocumentStore(context) }
    val backupService = remember(repository, documentStore) {
        BackupService(context, documentStore, repository)
    }
    var reminderSettings by remember { mutableStateOf(preferences.reminderSettings) }
    var notificationsAllowed by remember {
        mutableStateOf(ReminderNotifications.areNotificationsAllowed(context))
    }
    var notificationDenied by remember { mutableStateOf(false) }
    var lastBackupAt by remember { mutableStateOf(preferences.lastBackupAtEpochMillis) }
    var backupBusy by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var restoreInspection by remember { mutableStateOf<BackupInspection?>(null) }
    var restoreBusy by remember { mutableStateOf(false) }
    var restoreMessage by remember { mutableStateOf<String?>(null) }
    var restoreError by remember { mutableStateOf<String?>(null) }
    val currentRestoreInspection by rememberUpdatedState(restoreInspection)
    DisposableEffect(Unit) {
        onDispose { currentRestoreInspection?.cleanup() }
    }
    val assetsFlow: Flow<List<Asset>?> = repository.assets
    val assets by assetsFlow.collectAsState(initial = null)
    val categoriesFlow: Flow<List<Category>?> = repository.categories
    val categories by categoriesFlow.collectAsState(initial = null)
    val allRemindersFlow: Flow<List<Reminder>?> = repository.allReminders
    val allReminders by allRemindersFlow.collectAsState(initial = null)
    val allDocumentsFlow: Flow<List<Document>?> = repository.allDocuments
    val allDocuments by allDocumentsFlow.collectAsState(initial = null)
    // Phase 6: first attached image document's private thumbnail per asset.
    val thumbnailPaths = remember(allDocuments, documentStore) {
        val byAsset = allDocuments.orEmpty()
            .filter { documentStore.isImage(it.uri) }
            .groupBy { it.assetId }
        buildMap<Long, String> {
            byAsset.forEach { (assetId, docs) ->
                val first = docs.minByOrNull { it.id } ?: return@forEach
                documentStore.thumbnailFor(first.uri)?.let { put(assetId, it) }
            }
        }
    }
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

    fun syncReminderSchedule() {
        coroutineScope.launch {
            repository.syncAutoReminders(reminderSettings, LocalDate.now())
            ReminderScheduler.scheduleDaily(context)
        }
    }

    fun applyReminderSettings(newSettings: ReminderSettings) {
        preferences.reminderSettings = newSettings
        reminderSettings = newSettings
        coroutineScope.launch {
            repository.syncAutoReminders(newSettings, LocalDate.now())
            ReminderScheduler.scheduleDaily(context)
        }
    }

    // Contextual only: this launcher is invoked from explicit Enable buttons
    // in Reminders / Reminder rules / Notifications, never on cold start.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = ReminderNotifications.areNotificationsAllowed(context)
        notificationDenied = !granted
        if (granted) syncReminderSchedule()
    }

    fun requestNotificationPermission() {
        notificationPermissionLauncher.launch(
            ReminderNotifications.POST_NOTIFICATIONS_PERMISSION
        )
    }

    fun refreshNotificationPermissionState() {
        notificationsAllowed = ReminderNotifications.areNotificationsAllowed(context)
        if (notificationsAllowed) notificationDenied = false
    }

    var currentRoute by remember { mutableStateOf<String?>(null) }
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            currentRoute = destination.route
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }
    LaunchedEffect(pendingAssetId, currentRoute) {
        val assetId = pendingAssetId
        val route = currentRoute
        if (assetId != null && assetId > 0L &&
            (route == Routes.DASHBOARD || route == Routes.ASSETS ||
                route == Routes.REMINDERS || route == Routes.SETTINGS)
        ) {
            navController.navigate(Routes.assetDetail(assetId)) {
                launchSingleTop = true
            }
            onPendingAssetConsumed()
        }
    }

    fun navigateTab(route: String) {
        val currentRoute = navController.currentDestination?.route
        if (currentRoute == route) return
        if (currentRoute == Routes.DASHBOARD || currentRoute == Routes.SETTINGS ||
            currentRoute == Routes.ASSETS || currentRoute == Routes.REMINDERS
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
            phase == 4 && key == "backup" -> navController.navigate(Routes.RESTORE)
            else -> openComingSoon(phase, key)
        }
    }

    fun saveNewAsset(asset: Asset) {
        coroutineScope.launch {
            repository.insertAsset(asset)
            repository.syncAutoReminders(reminderSettings, LocalDate.now())
            ReminderScheduler.scheduleDaily(context)
            navController.popBackStack()
        }
    }

    fun saveEditedAsset(asset: Asset) {
        coroutineScope.launch {
            repository.updateAsset(asset)
            repository.syncAutoReminders(reminderSettings, LocalDate.now())
            ReminderScheduler.scheduleDaily(context)
            navController.popBackStack()
        }
    }

    fun saveNewReminder(reminder: Reminder) {
        coroutineScope.launch {
            repository.insertReminder(reminder)
            ReminderScheduler.scheduleDaily(context)
            navController.popBackStack()
            snackbarHostState.showSnackbar("Reminder saved")
        }
    }

    fun saveExistingReminder(reminder: Reminder) {
        coroutineScope.launch {
            repository.updateReminder(reminder)
            navController.popBackStack()
            snackbarHostState.showSnackbar("Reminder updated")
        }
    }

    fun markReminderDone(reminder: Reminder) {
        coroutineScope.launch {
            repository.updateReminder(
                reminder.copy(
                    status = ReminderEngine.STATUS_DONE,
                    updatedAt = System.currentTimeMillis()
                )
            )
            navController.popBackStack()
            snackbarHostState.showSnackbar("Reminder marked done")
        }
    }

    fun snoozeReminder(reminder: Reminder) {
        coroutineScope.launch {
            val snoozedDate = FormatUtils.fromEpoch(reminder.dueAt)?.plusDays(7)
            val snoozedAt = snoozedDate?.let { FormatUtils.toEpoch(it) }
                ?: (reminder.dueAt + 7L * 24L * 60L * 60L * 1000L)
            repository.updateReminder(
                reminder.copy(
                    dueAt = snoozedAt,
                    status = ReminderEngine.STATUS_SNOOZED,
                    updatedAt = System.currentTimeMillis()
                )
            )
            navController.popBackStack()
            snackbarHostState.showSnackbar("Reminder snoozed for 7 days")
        }
    }

    fun deleteReminderById(reminderId: Long) {
        coroutineScope.launch {
            repository.deleteReminder(reminderId)
            navController.popBackStack()
            snackbarHostState.showSnackbar("Reminder deleted")
        }
    }

    fun exportBackup(uri: Uri, includeFiles: Boolean) {
        backupBusy = true
        backupMessage = null
        coroutineScope.launch {
            try {
                val result = backupService.exportBackup(uri, includeFiles)
                val now = System.currentTimeMillis()
                preferences.lastBackupAtEpochMillis = now
                lastBackupAt = now
                backupMessage = "Backup written: ${result.assetCount} asset(s), " +
                    "${result.documentCount} document(s), ${result.fileCount} file(s)."
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                backupMessage =
                    "Backup failed: ${exception.message ?: "unable to write backup"}"
            } finally {
                backupBusy = false
            }
        }
    }

    fun inspectBackupFile(uri: Uri) {
        restoreBusy = true
        restoreError = null
        restoreMessage = null
        coroutineScope.launch {
            try {
                restoreInspection?.cleanup()
                restoreInspection = backupService.inspectBackup(uri)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: BackupException) {
                restoreInspection = null
                restoreError = exception.message
            } catch (exception: Exception) {
                restoreInspection = null
                restoreError =
                    "Unable to read this backup: ${exception.message ?: "invalid file"}"
            } finally {
                restoreBusy = false
            }
        }
    }

    fun cancelRestoreInspection() {
        restoreInspection?.cleanup()
        restoreInspection = null
        restoreError = null
        restoreMessage = "Restore cancelled. Existing data is unchanged."
    }

    fun applyRestore() {
        val inspection = restoreInspection ?: return
        restoreBusy = true
        restoreError = null
        restoreMessage = null
        coroutineScope.launch {
            try {
                backupService.applyRestore(inspection)
                restoreInspection = null
                syncReminderSchedule()
                restoreMessage = "Restore complete. The same backup can be restored " +
                    "again safely without creating duplicates."
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                restoreError =
                    "Restore failed: ${exception.message ?: "unable to apply backup"}"
            } finally {
                restoreBusy = false
            }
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

    val reducedMotion = rememberReducedMotion()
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
                    startDestination = Routes.SPLASH,
                    enterTransition = { assetGuardEnter(reducedMotion) },
                    exitTransition = { assetGuardExit(reducedMotion) },
                    popEnterTransition = { assetGuardPopEnter(reducedMotion) },
                    popExitTransition = { assetGuardPopExit(reducedMotion) }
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
                            onReminders = { navigateTab(Routes.REMINDERS) },
                            onSettings = { navigateTab(Routes.SETTINGS) },
                            onAddAsset = { openAddAsset() },
                            onAssetClick = { openAssetDetail(it) },
                            onSearch = { openSearch() },
                            thumbnailPaths = thumbnailPaths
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
                            onReminders = { navigateTab(Routes.REMINDERS) },
                            onSettings = { navigateTab(Routes.SETTINGS) },
                            onAddAsset = { openAddAsset() },
                            onAssetClick = { openAssetDetail(it) },
                            onSearch = { openSearch() },
                            thumbnailPaths = thumbnailPaths
                        )
                    }
                    composable(Routes.SEARCH) {
                        AssetSearchScreen(
                            assets = assets,
                            categories = categories.orEmpty(),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onBack = { navController.popBackStack() },
                            onAssetClick = { openAssetDetail(it) },
                            thumbnailPaths = thumbnailPaths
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
                        val heroImagePath = remember(documents) {
                            documents
                                .filter { documentStore.isImage(it.uri) }
                                .minByOrNull { it.id }
                                ?.uri
                        }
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
                            heroImagePath = heroImagePath,
                            onDocuments = { navController.navigate(Routes.assetDocuments(assetId)) },
                            onWarranty = { navController.navigate(Routes.warranty(assetId)) },
                            onExport = { navController.navigate(Routes.exportAsset(assetId)) }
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
                        val heroImagePath = remember(documents) {
                            documents
                                .filter { documentStore.isImage(it.uri) }
                                .minByOrNull { it.id }
                                ?.uri
                        }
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
                            onImageReady = { path ->
                                pendingReceiptCropPath = path
                                navController.navigate(Routes.RECEIPT_CROP)
                            }
                        )
                    }
                    composable(Routes.RECEIPT_CROP) {
                        val cropPath = pendingReceiptCropPath
                        if (cropPath != null) {
                            ReceiptCropScreen(
                                imagePath = cropPath,
                                onBack = {
                                    pendingReceiptCropPath = null
                                    java.io.File(cropPath).delete()
                                    navController.popBackStack()
                                },
                                onReview = { capture ->
                                    activeReceiptCapture = capture
                                    pendingReceiptCropPath = null
                                    navController.navigate(Routes.RECEIPT_REVIEW)
                                }
                            )
                        }
                    }
                    composable(Routes.RECEIPT_REVIEW) {
                        val capture = activeReceiptCapture
                        if (capture != null) {
                            ReceiptReviewScreen(
                                capture = capture,
                                dateFormat = dateFormat,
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
                            onReminders = { navigateTab(Routes.REMINDERS) },
                            onSettings = { navigateTab(Routes.SETTINGS) },
                            onAppearance = { navController.navigate(Routes.APPEARANCE) },
                            onCategories = { openCategories() },
                            onCurrency = { openCurrency() },
                            onBackup = { navController.navigate(Routes.BACKUP) },
                            onNotifications = { navController.navigate(Routes.NOTIFICATIONS) }
                        )
                    }
                    composable(Routes.REMINDERS) {
                        LaunchedEffect(Unit) { refreshNotificationPermissionState() }
                        RemindersScreen(
                            assets = assets,
                            reminders = allReminders,
                            dateFormat = dateFormat,
                            notificationsAllowed = notificationsAllowed,
                            needsPermissionRequest =
                                ReminderNotifications.needsPermissionRequest(context),
                            permissionDenied = notificationDenied,
                            onEnsureSchedule = { syncReminderSchedule() },
                            onRefreshNotificationPermission =
                                { refreshNotificationPermissionState() },
                            onEnableNotifications = { requestNotificationPermission() },
                            onOpenSettings = { openAppSettings(context) },
                            onOpenRules = { navController.navigate(Routes.REMINDER_RULES) },
                            onAddReminder = {
                                navController.navigate(Routes.reminderCreate(0L))
                            },
                            onOpenReminder = { reminderId ->
                                navController.navigate(Routes.reminderDetail(reminderId))
                            },
                            onOpenAsset = { openAssetDetail(it) },
                            onDashboard = { navigateTab(Routes.DASHBOARD) },
                            onAssets = { openAssetList() },
                            onAddOption = { phase, key -> openAddOption(phase, key) },
                            onSettings = { navigateTab(Routes.SETTINGS) }
                        )
                    }
                    composable(
                        route = "${Routes.REMINDER_DETAIL}/{reminderId}",
                        arguments = listOf(
                            navArgument("reminderId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val reminderId = entry.arguments?.getLong("reminderId") ?: 0L
                        val loadedReminders = allReminders
                        if (loadedReminders == null) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else {
                            val reminder = loadedReminders.firstOrNull { it.id == reminderId }
                            if (reminder == null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Reminder unavailable. It may have been deleted.")
                                    Button(
                                        onClick = { navController.popBackStack() },
                                        modifier = Modifier.padding(top = 16.dp)
                                    ) {
                                        Text("Back")
                                    }
                                }
                            } else {
                                ReminderDetailScreen(
                                    reminder = reminder,
                                    assets = assets.orEmpty(),
                                    preselectedAssetId = reminder.assetId,
                                    dateFormat = dateFormat,
                                    onBack = { navController.popBackStack() },
                                    onSaveNew = { saveNewReminder(it) },
                                    onSaveExisting = { saveExistingReminder(it) },
                                    onMarkDone = { markReminderDone(it) },
                                    onSnooze = { snoozeReminder(it) },
                                    onDelete = { deleteReminderById(it) },
                                    onOpenAsset = { openAssetDetail(it) }
                                )
                            }
                        }
                    }
                    composable(
                        route = "${Routes.REMINDER_CREATE}/{assetId}",
                        arguments = listOf(
                            navArgument("assetId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val presetAssetId = entry.arguments?.getLong("assetId") ?: 0L
                        ReminderDetailScreen(
                            reminder = null,
                            assets = assets.orEmpty(),
                            preselectedAssetId = presetAssetId,
                            dateFormat = dateFormat,
                            onBack = { navController.popBackStack() },
                            onSaveNew = { saveNewReminder(it) },
                            onSaveExisting = { saveExistingReminder(it) },
                            onMarkDone = { markReminderDone(it) },
                            onSnooze = { snoozeReminder(it) },
                            onDelete = { deleteReminderById(it) },
                            onOpenAsset = { openAssetDetail(it) }
                        )
                    }
                    composable(Routes.REMINDER_RULES) {
                        LaunchedEffect(Unit) { refreshNotificationPermissionState() }
                        ReminderRulesScreen(
                            settings = reminderSettings,
                            notificationsAllowed = notificationsAllowed,
                            needsPermissionRequest =
                                ReminderNotifications.needsPermissionRequest(context),
                            permissionDenied = notificationDenied,
                            onRefreshNotificationPermission =
                                { refreshNotificationPermissionState() },
                            onSettingsChanged = { applyReminderSettings(it) },
                            onEnableNotifications = { requestNotificationPermission() },
                            onOpenSettings = { openAppSettings(context) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.NOTIFICATIONS) {
                        LaunchedEffect(Unit) { refreshNotificationPermissionState() }
                        NotificationsScreen(
                            settings = reminderSettings,
                            notificationsAllowed = notificationsAllowed,
                            needsPermissionRequest =
                                ReminderNotifications.needsPermissionRequest(context),
                            onRefreshNotificationPermission =
                                { refreshNotificationPermissionState() },
                            onSettingsChanged = { applyReminderSettings(it) },
                            onEnableNotifications = { requestNotificationPermission() },
                            onOpenSettings = { openAppSettings(context) },
                            onOpenReminderRules = {
                                navController.navigate(Routes.REMINDER_RULES)
                            },
                            onTestNotification = {
                                ReminderNotifications.postTest(context)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.BACKUP) {
                        BackupScreen(
                            assetCount = assets?.size,
                            documentCount = allDocuments?.size,
                            lastBackupAtEpochMillis = lastBackupAt,
                            dateFormat = dateFormat,
                            busy = backupBusy,
                            message = backupMessage,
                            onBack = { navController.popBackStack() },
                            onRestoreClick = { navController.navigate(Routes.RESTORE) },
                            onExport = { uri, includeFiles ->
                                exportBackup(uri, includeFiles)
                            }
                        )
                    }
                    composable(Routes.RESTORE) {
                        RestoreScreen(
                            dateFormat = dateFormat,
                            inspection = restoreInspection,
                            busy = restoreBusy,
                            message = restoreMessage,
                            errorMessage = restoreError,
                            onBack = { navController.popBackStack() },
                            onPickResult = { inspectBackupFile(it) },
                            onConfirmRestore = { applyRestore() },
                            onCancelInspection = { cancelRestoreInspection() }
                        )
                    }
                    composable(
                        route = "${Routes.WARRANTY}/{assetId}",
                        arguments = listOf(
                            navArgument("assetId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val assetId = entry.arguments?.getLong("assetId") ?: 0L
                        val warrantyAsset = assets?.firstOrNull { it.id == assetId }
                        val warrantyRemindersFlow =
                            remember(assetId) { repository.remindersForAsset(assetId) }
                        val warrantyReminders by warrantyRemindersFlow
                            .collectAsState(initial = emptyList())
                        WarrantyScreen(
                            asset = warrantyAsset,
                            reminders = warrantyReminders,
                            dateFormat = dateFormat,
                            onBack = { navController.popBackStack() },
                            onEdit = { openEditAsset(assetId) },
                            onExport = {
                                navController.navigate(Routes.exportAsset(assetId))
                            },
                            onAddReminder = {
                                navController.navigate(Routes.reminderCreate(assetId))
                            },
                            onOpenReminder = { reminderId ->
                                navController.navigate(Routes.reminderDetail(reminderId))
                            }
                        )
                    }
                    composable(
                        route = "${Routes.EXPORT}/{assetId}",
                        arguments = listOf(
                            navArgument("assetId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val assetId = entry.arguments?.getLong("assetId") ?: 0L
                        val exportAsset = assets?.firstOrNull { it.id == assetId }
                        val exportDocumentsFlow =
                            remember(assetId) { repository.documentsForAsset(assetId) }
                        val exportDocuments by exportDocumentsFlow
                            .collectAsState(initial = emptyList())
                        ExportScreen(
                            asset = exportAsset,
                            allAssets = assets.orEmpty(),
                            documents = exportDocuments,
                            categories = categories.orEmpty(),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onBack = { navController.popBackStack() }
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
