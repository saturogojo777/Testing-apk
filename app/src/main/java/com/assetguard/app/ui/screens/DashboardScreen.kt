package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Category
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.common.AssetListItem
import com.assetguard.app.ui.common.BottomNavigationShell
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.util.DashboardStatsCalculator
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.FormatUtils
import java.time.LocalDate

@Composable
fun DashboardScreen(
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
    BottomNavigationShell(
        selectedRoute = Routes.DASHBOARD,
        onDashboard = onDashboard,
        onAssets = onAssets,
        onAddOption = onAddOption,
        onReminders = onReminders,
        onSettings = onSettings
    ) {
        if (assets == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val stats = remember(assets) {
                DashboardStatsCalculator.calculate(assets, LocalDate.now())
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 96.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dashboard",
                        color = tokens.textPrimary,
                        style = MaterialTheme.typography.displaySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onSearch) {
                        Text("Search")
                    }
                }
                Text(
                    text = "Your on-device asset overview",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        label = "Assets",
                        value = stats.totalAssets.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = if (stats.hasMixedCurrencies) "Mixed currencies" else "Total value",
                        value = when {
                            stats.totalsByCurrency.isEmpty() -> "—"
                            stats.hasMixedCurrencies -> "${stats.totalsByCurrency.size} currencies"
                            else -> stats.totalsByCurrency.entries.first().let { (code, total) ->
                                DisplayCurrency.fromCode(code)?.let {
                                    FormatUtils.formatMoney(total, it)
                                } ?: "$code ${"%.2f".format(total)}"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (stats.totalsByCurrency.isNotEmpty()) {
                    Text(
                        text = "Totals by currency",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    stats.totalsByCurrency.forEach { (code, total) ->
                        Text(
                            text = "$code  ${formatCurrencyTotal(code, total)}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }
                    if (stats.hasMixedCurrencies) {
                        Text(
                            text = "Mixed currencies — totals are not converted or combined.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.padding(horizontal = 16.dp)) {
                    StatCard(
                        label = "Under warranty",
                        value = "${stats.underWarrantyPercent}%",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAddAsset,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Add asset")
                }
                TextButton(
                    onClick = onAssets,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text("View all assets")
                }

                SectionTitle("Expiring soon")
                if (stats.expiringSoon.isEmpty()) {
                    Text(
                        text = "No warranties expiring within 30 days.",
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else {
                    stats.expiringSoon.take(3).forEach { asset ->
                        AssetListItem(
                            asset = asset,
                            categoryName = categoryName(asset, categories),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onClick = { onAssetClick(asset.id) },
                            thumbnailPath = thumbnailPaths[asset.id]
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }

                SectionTitle("Recent assets")
                if (stats.recentAssets.isEmpty()) {
                    EmptyState(
                        title = "No assets yet",
                        body = "Add an asset to see real Room-backed statistics here.",
                        actionLabel = "Add asset",
                        onAction = onAddAsset
                    )
                } else {
                    stats.recentAssets.take(3).forEach { asset ->
                        AssetListItem(
                            asset = asset,
                            categoryName = categoryName(asset, categories),
                            displayCurrency = displayCurrency,
                            dateFormat = dateFormat,
                            onClick = { onAssetClick(asset.id) },
                            thumbnailPath = thumbnailPaths[asset.id]
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val tokens = LocalAssetGuardColors.current
    Surface(
        modifier = modifier,
        color = tokens.surface,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun categoryName(asset: Asset, categories: List<Category>): String =
    categories.firstOrNull { it.id == asset.categoryId }?.name ?: "Uncategorized"

private fun formatCurrencyTotal(
    code: String,
    total: Double
): String = DisplayCurrency.fromCode(code)?.let {
    FormatUtils.formatMoney(total, it)
} ?: "$code ${"%.2f".format(total)}"
