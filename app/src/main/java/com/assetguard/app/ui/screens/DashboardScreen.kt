package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.common.BottomNavigationShell
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.LocalAssetGuardColors

@Composable
fun DashboardScreen(
    assets: List<Asset>?,
    onDashboard: () -> Unit,
    onAssets: () -> Unit,
    onAddOption: (phase: Int, key: String) -> Unit,
    onReminders: () -> Unit,
    onSettings: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    BottomNavigationShell(
        selectedRoute = Routes.DASHBOARD,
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
                .padding(AssetGuardSpacing.space16)
        ) {
            Text(
                text = "Dashboard",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.displaySmall
            )
            Spacer(Modifier.height(AssetGuardSpacing.space8))
            Text(
                text = "Your on-device asset overview",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(AssetGuardSpacing.space24))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = tokens.surface,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(AssetGuardSpacing.space16),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Assets on this device",
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = assets?.size?.toString() ?: "—",
                        color = tokens.textPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            Spacer(Modifier.height(AssetGuardSpacing.space24))
            when {
                assets == null -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = tokens.primary
                    )
                }
                assets.isEmpty() -> {
                    EmptyState(
                        title = "No assets yet",
                        body = "Your Room database is ready and no assets are stored. Asset creation is Coming in Phase 2.",
                        actionLabel = "Add asset — Phase 2",
                        onAction = { onAddOption(2, "add") }
                    )
                }
                else -> {
                    Text(
                        text = "Asset list and passport details are Coming in Phase 2.",
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
