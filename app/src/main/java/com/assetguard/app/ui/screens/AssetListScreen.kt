package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Category
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.common.AssetListContent
import com.assetguard.app.ui.common.BottomNavigationShell
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency

@Composable
fun AssetListScreen(
    assets: List<Asset>?,
    categories: List<Category>,
    displayCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    onDashboard: () -> Unit,
    onAssets: () -> Unit,
    onAddOption: (phase: Int, key: String) -> Unit,
    onReminders: () -> Unit,
    onSettings: () -> Unit,
    onAddAsset: () -> Unit,
    onAssetClick: (Long) -> Unit,
    onSearch: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    BottomNavigationShell(
        selectedRoute = Routes.ASSETS,
        onDashboard = onDashboard,
        onAssets = onAssets,
        onAddOption = onAddOption,
        onReminders = onReminders,
        onSettings = onSettings
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Assets",
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onSearch) {
                    Text("Search & filters")
                }
            }
            when {
                assets == null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                assets.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = "No assets yet",
                            body = "Add your first asset to start a persistent on-device record.",
                            actionLabel = "Add asset",
                            onAction = onAddAsset
                        )
                    }
                }
                else -> {
                    AssetListContent(
                        assets = assets,
                        categories = categories,
                        displayCurrency = displayCurrency,
                        dateFormat = dateFormat,
                        onAssetClick = onAssetClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
