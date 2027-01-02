package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Category
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.common.AssetGridCard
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
    onSearch: () -> Unit,
    thumbnailPaths: Map<Long, String> = emptyMap()
) {
    val tokens = LocalAssetGuardColors.current
    var gridMode by rememberSaveable { mutableStateOf(false) }
    val categoryNames = remember(categories) { categories.associate { it.id to it.name } }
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
                IconButton(onClick = { gridMode = !gridMode }) {
                    Icon(
                        imageVector = if (gridMode) Icons.Filled.ViewList else Icons.Filled.GridView,
                        contentDescription = if (gridMode) "List view" else "Grid view",
                        tint = tokens.primary
                    )
                }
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
                    if (gridMode) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(
                                start = 16.dp, end = 16.dp, bottom = 96.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(assets, key = { it.id }) { asset ->
                                AssetGridCard(
                                    asset = asset,
                                    categoryName = categoryNames[asset.categoryId]
                                        ?: "Uncategorized",
                                    displayCurrency = displayCurrency,
                                    onClick = { onAssetClick(asset.id) },
                                    thumbnailPath = thumbnailPaths[asset.id]
                                )
                            }
                        }
                    } else {
                        AssetListContent(
                            assets = assets,
                            categories = categories,
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onAssetClick = onAssetClick,
                            modifier = Modifier.weight(1f),
                            thumbnailPaths = thumbnailPaths
                        )
                    }
                }
            }
        }
    }
}
