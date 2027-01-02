package com.assetguard.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Category
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.ui.theme.StatusPill
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.WarrantyUtils
import java.time.LocalDate

@Composable
fun AssetListContent(
    assets: List<Asset>,
    categories: List<Category>,
    displayCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    onAssetClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    thumbnailPaths: Map<Long, String> = emptyMap()
) {
    val categoryNames = remember(categories) {
        categories.associate { it.id to it.name }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(assets, key = { it.id }) { asset ->
            AssetListItem(
                asset = asset,
                categoryName = categoryNames[asset.categoryId] ?: "Uncategorized",
                displayCurrency = displayCurrency,
                dateFormat = dateFormat,
                onClick = { onAssetClick(asset.id) },
                thumbnailPath = thumbnailPaths[asset.id]
            )
        }
    }
}

@Composable
fun AssetListItem(
    asset: Asset,
    categoryName: String,
    displayCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    onClick: () -> Unit,
    thumbnailPath: String? = null
) {
    val tokens = LocalAssetGuardColors.current
    val evaluation = WarrantyUtils.evaluate(
        FormatUtils.fromEpoch(asset.warrantyEnd),
        LocalDate.now()
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = tokens.surface,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                ThumbnailImage(path = thumbnailPath, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = tokens.primary
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = asset.name,
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(asset.brand.takeIf { it.isNotBlank() }, categoryName)
                        .joinToString(" · "),
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(status = evaluation.status)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = FormatUtils.formatMoney(
                            asset.purchasePrice,
                            DisplayCurrency.fromCode(asset.currency) ?: displayCurrency
                        ),
                        color = tokens.textPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Purchased ${FormatUtils.formatDate(asset.purchaseDate, dateFormat)}",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** Phase 6: calm 2-column vault card for the Assets grid mode. */
@Composable
fun AssetGridCard(
    asset: Asset,
    categoryName: String,
    displayCurrency: DisplayCurrency,
    onClick: () -> Unit,
    thumbnailPath: String? = null
) {
    val tokens = LocalAssetGuardColors.current
    val evaluation = WarrantyUtils.evaluate(
        FormatUtils.fromEpoch(asset.warrantyEnd),
        LocalDate.now()
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = tokens.surface,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                ThumbnailImage(path = thumbnailPath, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = tokens.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = asset.name,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(asset.brand.takeIf { it.isNotBlank() }, categoryName)
                    .joinToString(" · "),
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(status = evaluation.status)
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = FormatUtils.formatMoney(
                    asset.purchasePrice,
                    DisplayCurrency.fromCode(asset.currency) ?: displayCurrency
                ),
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
