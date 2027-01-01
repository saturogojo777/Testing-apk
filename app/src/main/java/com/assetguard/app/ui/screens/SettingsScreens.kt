package com.assetguard.app.ui.screens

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.common.BottomNavigationShell
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.ui.theme.ThemeMode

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
    onComingSoon: (phase: Int, key: String) -> Unit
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
                subtitle = "Coming in Phase 4",
                onClick = { onComingSoon(4, "backup") }
            )
            SettingsRow(
                title = "Notifications",
                subtitle = "Coming in Phase 4",
                onClick = { onComingSoon(4, "notifications") }
            )
            Spacer(Modifier.height(AssetGuardSpacing.space24))
            Text(
                text = "Version 1.0-phase2 · local-only foundation",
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
