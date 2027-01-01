package com.assetguard.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Reminder
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.common.BottomNavigationShell
import com.assetguard.app.ui.common.DateInputField
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.ReminderEngine
import com.assetguard.app.util.ReminderSegment
import com.assetguard.app.util.ReminderSettings
import java.time.LocalDate
import java.time.ZoneId

/**
 * Re-runs [onResume] whenever the host activity returns to the foreground.
 * Used to re-check the Android 13+ notification permission after the user
 * returns from system App Settings, so stale "notifications are off" banners
 * disappear immediately instead of lingering until the next recomposition.
 */
@Composable
fun RefreshNotificationPermissionOnResume(onResume: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnResume by rememberUpdatedState(onResume)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

/**
 * S-RMD-01 Reminders tab: Room-backed schedule split into
 * Upcoming / Done / Expired. Auto warranty rows are generated from asset
 * warranty dates + rules; manual rows are user-created in S-RMD-02.
 */
@Composable
fun RemindersScreen(
    assets: List<Asset>?,
    reminders: List<Reminder>?,
    dateFormat: DateFormat,
    notificationsAllowed: Boolean,
    needsPermissionRequest: Boolean,
    permissionDenied: Boolean,
    onEnsureSchedule: () -> Unit,
    onRefreshNotificationPermission: () -> Unit = {},
    onEnableNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRules: () -> Unit,
    onAddReminder: () -> Unit,
    onOpenReminder: (Long) -> Unit,
    onOpenAsset: (Long) -> Unit,
    onDashboard: () -> Unit,
    onAssets: () -> Unit,
    onAddOption: (phase: Int, key: String) -> Unit,
    onSettings: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    var segment by remember { mutableStateOf(ReminderSegment.UPCOMING) }

    LaunchedEffect(assets) {
        if (assets != null) onEnsureSchedule()
    }
    RefreshNotificationPermissionOnResume(onRefreshNotificationPermission)

    BottomNavigationShell(
        selectedRoute = Routes.REMINDERS,
        onDashboard = onDashboard,
        onAssets = onAssets,
        onAddOption = onAddOption,
        onReminders = {},
        onSettings = onSettings
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(title = "Reminders")
            Text(
                text = "Upcoming warranty deadlines and reminders, stored only on this device.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            if (!notificationsAllowed) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    color = tokens.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (permissionDenied) {
                                "System notifications are off. In-app reminders still work; " +
                                    "allow notifications in app settings to get alerts."
                            } else {
                                "Notifications are not enabled yet. AssetGuard asks only when " +
                                    "you tap Enable, never on launch or onboarding."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (needsPermissionRequest && !permissionDenied) {
                                Button(
                                    onClick = onEnableNotifications,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Enable notifications")
                                }
                            }
                            TextButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Open app settings")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReminderSegment.entries.forEach { item ->
                    val selected = item == segment
                    TextButton(
                        onClick = { segment = item },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = item.label,
                            color = if (selected) tokens.primary else tokens.textSecondary,
                            style = if (selected) {
                                MaterialTheme.typography.titleSmall
                            } else {
                                MaterialTheme.typography.bodyMedium
                            }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onAddReminder, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Add reminder")
                }
                TextButton(onClick = onOpenRules, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Reminder rules")
                }
            }

            when {
                assets == null || reminders == null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                else -> {
                    val today = LocalDate.now()
                    val assetById = assets.associateBy { it.id }
                    val visible = reminders.filter { reminder ->
                        val asset = assetById[reminder.assetId]
                        ReminderEngine.segmentFor(
                            status = reminder.status,
                            rule = reminder.rule,
                            dueDate = FormatUtils.fromEpoch(reminder.dueAt) ?: today,
                            warrantyEnd = asset?.let { FormatUtils.fromEpoch(it.warrantyEnd) },
                            today = today
                        ) == segment
                    }
                    if (visible.isEmpty()) {
                        EmptyState(
                            title = when (segment) {
                                ReminderSegment.UPCOMING -> "Nothing upcoming"
                                ReminderSegment.DONE -> "No completed reminders"
                                ReminderSegment.EXPIRED -> "Nothing expired"
                            },
                            body = when (segment) {
                                ReminderSegment.UPCOMING ->
                                    "Warranty deadlines within your enabled thresholds and manual reminders appear here."
                                ReminderSegment.DONE -> "Reminders you mark done will appear here."
                                ReminderSegment.EXPIRED ->
                                    "Overdue manual reminders and expired warranties appear here."
                            },
                            actionLabel = if (segment == ReminderSegment.UPCOMING) {
                                "Add reminder"
                            } else {
                                null
                            },
                            onAction = if (segment == ReminderSegment.UPCOMING) onAddReminder else null
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(visible, key = { it.id }) { reminder ->
                                val asset = assetById[reminder.assetId]
                                ReminderRow(
                                    reminder = reminder,
                                    asset = asset,
                                    dateFormat = dateFormat,
                                    onClick = { onOpenReminder(reminder.id) },
                                    onOpenAsset = {
                                        asset?.let { onOpenAsset(it.id) }
                                    }
                                )
                            }
                            item { Spacer(Modifier.height(72.dp)) }
                        }
                    }
                }
            }
        }
    }
}

private val ReminderSegment.label: String
    get() = when (this) {
        ReminderSegment.UPCOMING -> "Upcoming"
        ReminderSegment.DONE -> "Done"
        ReminderSegment.EXPIRED -> "Expired"
    }

@Composable
private fun ReminderRow(
    reminder: Reminder,
    asset: Asset?,
    dateFormat: DateFormat,
    onClick: () -> Unit,
    onOpenAsset: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    val today = LocalDate.now()
    val dueDate = FormatUtils.fromEpoch(reminder.dueAt) ?: today
    val warrantyEnd = asset?.let { FormatUtils.fromEpoch(it.warrantyEnd) }
    // Primary countdown is always to this reminder's own due date; the
    // linked warranty expiry (when different) is labelled separately below.
    val rightLabel = if (reminder.status == ReminderEngine.STATUS_DONE) {
        "Done"
    } else {
        ReminderEngine.dueCountdownLabel(dueDate, today)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = tokens.surface,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reminder.title.ifBlank { "Reminder" },
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = rightLabel,
                    color = tokens.primary,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Text(
                text = asset?.name ?: "Unknown asset",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Due ${FormatUtils.formatDate(reminder.dueAt, dateFormat)} · " +
                    "${reminder.status} · ${reminder.rule}",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            if (reminder.rule.startsWith("WARRANTY") && warrantyEnd != null) {
                Text(
                    text = "${ReminderEngine.warrantyCountdownLabel(warrantyEnd, today)} · " +
                        "ends ${FormatUtils.formatDate(asset?.warrantyEnd, dateFormat)}",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (asset != null) {
                TextButton(onClick = onOpenAsset, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Open asset")
                }
            }
        }
    }
}

/**
 * S-RMD-02 reminder detail (existing) and create (null [reminder]) modes.
 * Manual reminders can be created here; auto warranty rows can be marked
 * done, snoozed, edited, or deleted.
 */
@Composable
fun ReminderDetailScreen(
    reminder: Reminder?,
    assets: List<Asset>,
    preselectedAssetId: Long,
    dateFormat: DateFormat,
    onBack: () -> Unit,
    onSaveNew: (Reminder) -> Unit,
    onSaveExisting: (Reminder) -> Unit,
    onMarkDone: (Reminder) -> Unit,
    onSnooze: (Reminder) -> Unit,
    onDelete: (Long) -> Unit,
    onOpenAsset: (Long) -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    val zone = ZoneId.systemDefault()
    var title by remember(reminder?.id) { mutableStateOf(reminder?.title.orEmpty()) }
    var dueDateText by remember(reminder?.id) {
        mutableStateOf(
            FormatUtils.formatDate(reminder?.dueAt, dateFormat)
                .takeIf { it != "—" }
                .orEmpty()
        )
    }
    var selectedAssetId by remember(reminder?.id, preselectedAssetId) {
        mutableStateOf(reminder?.assetId ?: preselectedAssetId)
    }
    var assetMenuExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val selectedAsset = assets.firstOrNull { it.id == selectedAssetId }
    val isMissing = reminder == null && preselectedAssetId == 0L && assets.isEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp)
    ) {
        ScreenHeader(
            title = if (reminder == null) "New reminder" else "Reminder",
            onBack = onBack
        )
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (reminder != null) {
                TextButton(
                    onClick = { onOpenAsset(reminder.assetId) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Open asset: ${selectedAsset?.name ?: "Unknown"}")
                }
                Text(
                    text = "Rule: ${reminder.rule} · Status: ${reminder.status}",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                TextButton(
                    onClick = { assetMenuExpanded = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        "Asset: ${selectedAsset?.name ?: if (assets.isEmpty()) "No assets yet" else "Choose asset"}"
                    )
                }
                DropdownMenu(
                    expanded = assetMenuExpanded,
                    onDismissRequest = { assetMenuExpanded = false }
                ) {
                    assets.forEach { asset ->
                        DropdownMenuItem(
                            text = { Text(asset.name) },
                            onClick = {
                                selectedAssetId = asset.id
                                assetMenuExpanded = false
                            }
                        )
                    }
                }
                if (isMissing) {
                    Text(
                        text = "Add an asset first, then create a reminder for it.",
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                isError = error == "title",
                modifier = Modifier.fillMaxWidth()
            )
            DateInputField(
                value = dueDateText,
                onValueChange = { dueDateText = it },
                label = "Due date",
                dateFormat = dateFormat,
                error = if (error == "date") "Choose a valid due date" else null
            )
            if (error == "asset") {
                Text(
                    text = "Choose which asset this reminder is for.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val parsedDate = FormatUtils.parseDate(dueDateText, dateFormat, zone)
                    when {
                        title.isBlank() -> error = "title"
                        reminder == null && selectedAssetId == 0L -> error = "asset"
                        parsedDate == null -> error = "date"
                        else -> {
                            error = null
                            val dueAt = FormatUtils.toEpoch(parsedDate, zone) ?: 0L
                            val now = System.currentTimeMillis()
                            if (reminder == null) {
                                onSaveNew(
                                    Reminder(
                                        assetId = selectedAssetId,
                                        title = title.trim(),
                                        dueAt = dueAt,
                                        rule = ReminderEngine.RULE_MANUAL,
                                        status = ReminderEngine.STATUS_PENDING,
                                        channel = "LOCAL",
                                        createdAt = now,
                                        updatedAt = now
                                    )
                                )
                            } else {
                                onSaveExisting(
                                    reminder.copy(
                                        title = title.trim(),
                                        dueAt = dueAt,
                                        updatedAt = now
                                    )
                                )
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(if (reminder == null) "Save reminder" else "Save changes")
            }

            if (reminder != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { onMarkDone(reminder) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Mark done")
                    }
                    TextButton(
                        onClick = { onSnooze(reminder) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Snooze 7 days")
                    }
                }
                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete reminder")
                }
            }
        }
    }

    if (showDeleteDialog && reminder != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete reminder?") },
            text = { Text("This reminder will be removed. Warranty schedule rows can be regenerated from Reminder rules.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(reminder.id)
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

/** S-RMD-03 automatic warranty reminder rules. */
@Composable
fun ReminderRulesScreen(
    settings: ReminderSettings,
    notificationsAllowed: Boolean,
    needsPermissionRequest: Boolean,
    permissionDenied: Boolean,
    onRefreshNotificationPermission: () -> Unit = {},
    onSettingsChanged: (ReminderSettings) -> Unit,
    onEnableNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    RefreshNotificationPermissionOnResume(onRefreshNotificationPermission)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp)
    ) {
        ScreenHeader(title = "Reminder rules", onBack = onBack)
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = "Choose when AssetGuard warns you before a warranty ends. " +
                    "Changing rules regenerates pending warranty reminders only; " +
                    "done reminders stay untouched. Checks run locally once a day " +
                    "with WorkManager (non-exact, no alarms).",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            SettingsSwitchRow(
                title = "Notifications",
                subtitle = "Master switch for system alerts",
                checked = settings.notificationsEnabled,
                onCheckedChange = { enabled ->
                    onSettingsChanged(settings.copy(notificationsEnabled = enabled))
                    if (enabled && needsPermissionRequest) onEnableNotifications()
                }
            )
            SettingsSwitchRow(
                title = "30 days before",
                subtitle = "Warn one month ahead of expiry",
                checked = settings.at30Days,
                onCheckedChange = { onSettingsChanged(settings.copy(at30Days = it)) }
            )
            SettingsSwitchRow(
                title = "7 days before",
                subtitle = "Warn one week ahead of expiry",
                checked = settings.at7Days,
                onCheckedChange = { onSettingsChanged(settings.copy(at7Days = it)) }
            )
            SettingsSwitchRow(
                title = "1 day before",
                subtitle = "Warn the day before expiry",
                checked = settings.at1Day,
                onCheckedChange = { onSettingsChanged(settings.copy(at1Day = it)) }
            )
            SettingsSwitchRow(
                title = "On expiry day",
                subtitle = "Warn on the expiry date and once after it passes",
                checked = settings.onExpiry,
                onCheckedChange = { onSettingsChanged(settings.copy(onExpiry = it)) }
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Timezone: ${ZoneId.systemDefault().id}",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Text(
                text = when {
                    notificationsAllowed -> "System permission: granted."
                    permissionDenied ->
                        "System permission was denied. In-app reminders still work; open app settings to allow alerts."
                    needsPermissionRequest ->
                        "System permission: not requested yet. AssetGuard will ask only when you tap Enable."
                    else -> "System permission: unavailable on this Android version."
                },
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            if (!notificationsAllowed) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (needsPermissionRequest && !permissionDenied) {
                        Button(
                            onClick = onEnableNotifications,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Enable notifications")
                        }
                    }
                    TextButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Open app settings")
                    }
                }
            }
        }
    }
}
