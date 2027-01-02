package com.assetguard.app.ui.screens

import com.assetguard.app.BuildConfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.common.BottomNavigationShell
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.ui.theme.ThemeMode
import com.assetguard.app.util.ReminderSettings

@Composable
fun SettingsScreen(
    onDashboard: () -> Unit,
    onAssets: () -> Unit,
    onAddOption: (phase: Int, key: String) -> Unit,
    onReminders: () -> Unit,
    onSettings: () -> Unit,
    onAppearance: () -> Unit,
    onCategories: () -> Unit,
    onCurrency: () -> Unit,
    onBackup: () -> Unit,
    onNotifications: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    BottomNavigationShell(
        selectedRoute = Routes.SETTINGS,
        onDashboard = onDashboard,
        onAssets = onAssets,
        onAddOption = onAddOption,
        onReminders = onReminders,
        onSettings = onSettings
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            ScreenHeader(title = "Settings")
            SettingsRow(
                title = "Assets",
                subtitle = "Room-backed list, search and passport",
                onClick = onAssets
            )
            SettingsRow(
                title = "Appearance",
                subtitle = "Light, dark, or follow system",
                onClick = onAppearance
            )
            SettingsRow(
                title = "Categories",
                subtitle = "Create, rename and safely delete custom categories",
                onClick = onCategories
            )
            SettingsRow(
                title = "Currency & units",
                subtitle = "Display currency and date format",
                onClick = onCurrency
            )
            SettingsRow(
                title = "Backup & restore",
                subtitle = "Offline ZIP backup via system file picker",
                onClick = onBackup
            )
            SettingsRow(
                title = "Notifications",
                subtitle = "Warranty reminder alerts and permission",
                onClick = onNotifications
            )
            Spacer(Modifier.height(AssetGuardSpacing.space24))
            Text(
                text = "Version ${BuildConfig.VERSION_NAME} · local-only foundation",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(AssetGuardSpacing.space16)
            )
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = subtitle,
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = "→",
                color = tokens.primary,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
fun AppearanceScreen(
    currentMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit,
    onBack: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(title = "Appearance", onBack = onBack)
        Text(
            text = "Choose a fixed-brand theme. Your choice is saved on this device.",
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(AssetGuardSpacing.space16)
        )
        ThemeMode.entries.forEach { mode ->
            val selected = mode == currentMode
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = AssetGuardSpacing.space16,
                        vertical = AssetGuardSpacing.space4
                    ),
                color = if (selected) tokens.primaryContainer else tokens.surface,
                shape = MaterialTheme.shapes.medium
            ) {
                TextButton(
                    onClick = { onModeSelected(mode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = mode.displayName,
                            color = tokens.textPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (selected) {
                            Text(
                                text = "Selected",
                                color = tokens.primary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

private val ThemeMode.displayName: String
    get() = when (this) {
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
        ThemeMode.SYSTEM -> "System"
    }

/** Shared >=48dp switch row used by notification/reminder-rule screens. */
@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = AssetGuardSpacing.space16, vertical = AssetGuardSpacing.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = subtitle,
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * S-SET-06 Notifications. Permission is requested contextually only from the
 * Enable button here (never on cold start or onboarding).
 */
@Composable
fun NotificationsScreen(
    settings: ReminderSettings,
    notificationsAllowed: Boolean,
    needsPermissionRequest: Boolean,
    onRefreshNotificationPermission: () -> Unit = {},
    onSettingsChanged: (ReminderSettings) -> Unit,
    onEnableNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReminderRules: () -> Unit,
    onTestNotification: () -> Unit,
    onBack: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    RefreshNotificationPermissionOnResume(onRefreshNotificationPermission)
    var testMessage by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(title = "Notifications", onBack = onBack)
        Text(
            text = "Warranty reminders are checked locally once a day (non-exact). " +
                "Turning notifications off keeps the in-app schedule but stops system alerts.",
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(AssetGuardSpacing.space16)
        )
        SettingsSwitchRow(
            title = "Warranty notifications",
            subtitle = "Master switch for all local reminder alerts",
            checked = settings.notificationsEnabled,
            onCheckedChange = { enabled ->
                onSettingsChanged(settings.copy(notificationsEnabled = enabled))
                if (enabled && needsPermissionRequest) onEnableNotifications()
            }
        )
        SettingsSwitchRow(
            title = "Reminder rules",
            subtitle = thresholdsSummary(settings),
            checked = settings.anyThresholdEnabled,
            onCheckedChange = { enabled ->
                onSettingsChanged(
                    settings.copy(
                        at30Days = enabled,
                        at7Days = enabled,
                        at1Day = enabled,
                        onExpiry = enabled
                    )
                )
            }
        )
        TextButton(
            onClick = onOpenReminderRules,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AssetGuardSpacing.space16)
                .heightIn(min = 48.dp)
        ) {
            Text("Edit reminder rules (30 / 7 / 1 days)")
        }

        Spacer(Modifier.height(AssetGuardSpacing.space12))
        Text(
            text = if (notificationsAllowed) {
                "System permission: granted"
            } else if (needsPermissionRequest) {
                "System permission: not granted yet. AssetGuard asks only when you tap Enable below."
            } else {
                "System permission: denied. In-app reminders still work; open app settings to allow alerts."
            },
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = AssetGuardSpacing.space16)
        )
        if (!notificationsAllowed) {
            Spacer(Modifier.height(AssetGuardSpacing.space8))
            Button(
                onClick = onEnableNotifications,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AssetGuardSpacing.space16)
                    .heightIn(min = 48.dp)
            ) {
                Text("Enable notifications")
            }
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AssetGuardSpacing.space16)
                    .heightIn(min = 48.dp)
            ) {
                Text("Open app settings")
            }
        }
        Spacer(Modifier.height(AssetGuardSpacing.space8))
        TextButton(
            onClick = {
                onTestNotification()
                testMessage = if (notificationsAllowed) {
                    "Test notification sent."
                } else {
                    "No test sent: notification permission is not granted. In-app reminders still work."
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AssetGuardSpacing.space16)
                .heightIn(min = 48.dp)
        ) {
            Text("Send test notification")
        }
        testMessage?.let { message ->
            Text(
                text = message,
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = AssetGuardSpacing.space16)
            )
        }
        Spacer(Modifier.height(AssetGuardSpacing.space16))
    }
}

fun thresholdsSummary(settings: ReminderSettings): String {
    val enabled = settings.enabledThresholds()
    if (enabled.isEmpty()) return "All warranty thresholds are off"
    val labels = enabled.map { threshold ->
        if (threshold == 0) "expiry day" else "$threshold days before"
    }
    return "Enabled: ${labels.joinToString(", ")}"
}
