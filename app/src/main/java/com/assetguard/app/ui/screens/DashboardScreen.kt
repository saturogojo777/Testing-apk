package com.assetguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Category
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.common.BottomNavigationShell
import com.assetguard.app.ui.common.ThumbnailImage
import com.assetguard.app.ui.theme.AssetGuardBorders
import com.assetguard.app.ui.theme.AssetGuardSizes
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.ui.theme.NumeralStyles
import com.assetguard.app.ui.theme.StatusPill
import com.assetguard.app.ui.theme.enterStagger
import com.assetguard.app.ui.theme.pressScale
import com.assetguard.app.ui.theme.rememberAnimatedPercent
import com.assetguard.app.ui.theme.rememberAnimatedProgress
import com.assetguard.app.ui.theme.skeletonShimmer
import com.assetguard.app.ui.theme.tnum
import com.assetguard.app.util.DashboardStatsCalculator
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.WarrantyStatus
import com.assetguard.app.util.WarrantyUtils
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
            DashboardSkeleton()
        } else if (assets.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 96.dp)
            ) {
                DashboardHeader(onSearch = onSearch)
                EmptyState(
                    title = "No assets yet",
                    body = "Add your first asset to start your warranty vault.",
                    actionLabel = "Add asset",
                    onAction = onAddAsset,
                    icon = Icons.Outlined.Inventory2
                )
            }
        } else {
            val stats = remember(assets) {
                DashboardStatsCalculator.calculate(assets, LocalDate.now())
            }
            val breakdown = remember(assets) {
                val today = LocalDate.now()
                val evaluations = assets.map {
                    WarrantyUtils.evaluate(FormatUtils.fromEpoch(it.warrantyEnd), today).status
                }
                Breakdown(
                    underWarranty = evaluations.count { it == WarrantyStatus.UNDER_WARRANTY },
                    expiringSoon = evaluations.count { it == WarrantyStatus.EXPIRING_SOON },
                    expired = evaluations.count { it == WarrantyStatus.EXPIRED },
                    noWarranty = evaluations.count { it == WarrantyStatus.NO_WARRANTY }
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 96.dp)
            ) {
                DashboardHeader(onSearch = onSearch)
                CoverageCard(
                    percent = stats.underWarrantyPercent,
                    totalAssets = stats.totalAssets,
                    breakdown = breakdown,
                    modifier = Modifier
                        .padding(horizontal = AssetGuardSpacing.space16)
                        .enterStagger(0)
                )
                Spacer(Modifier.height(AssetGuardSpacing.space12))
                TotalsCard(
                    totalsByCurrency = stats.totalsByCurrency,
                    hasMixedCurrencies = stats.hasMixedCurrencies,
                    modifier = Modifier
                        .padding(horizontal = AssetGuardSpacing.space16)
                        .enterStagger(1)
                )
                SectionTitle("Expiring soon")
                if (stats.expiringSoon.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AssetGuardSpacing.space16)
                            .enterStagger(2),
                        color = tokens.surface,
                        shape = RoundedCornerShape(AssetGuardSpacing.card),
                        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
                    ) {
                        Text(
                            text = "No warranties expiring within 30 days.",
                            color = tokens.textSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(AssetGuardSpacing.space16)
                        )
                    }
                } else {
                    val today = LocalDate.now()
                    stats.expiringSoon.take(3).forEachIndexed { index, asset ->
                        val days = WarrantyUtils.evaluate(
                            FormatUtils.fromEpoch(asset.warrantyEnd),
                            today
                        ).daysRemaining
                        ExpiringSoonRow(
                            asset = asset,
                            categoryName = categoryName(asset, categories),
                            daysRemaining = days,
                            onClick = { onAssetClick(asset.id) },
                            thumbnailPath = thumbnailPaths[asset.id],
                            modifier = Modifier
                                .padding(horizontal = AssetGuardSpacing.space16)
                                .enterStagger(2 + index)
                        )
                        Spacer(Modifier.height(AssetGuardSpacing.space8))
                    }
                    if (stats.expiringSoon.size > 3) {
                        TextButton(
                            onClick = onAssets,
                            modifier = Modifier.padding(horizontal = AssetGuardSpacing.space16)
                        ) {
                            Text("View all assets")
                        }
                    }
                }
                SectionTitle("Recent assets")
                val recentAssets = stats.recentAssets.take(3)
                if (recentAssets.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AssetGuardSpacing.space16)
                            .enterStagger(5),
                        color = tokens.surface,
                        shape = RoundedCornerShape(AssetGuardSpacing.card),
                        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
                    ) {
                        Column {
                            recentAssets.forEachIndexed { index, asset ->
                                if (index > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            // Inset aligns with row text: 12dp pad + 48dp thumb + 12dp gap.
                                            .padding(start = 72.dp)
                                            .height(AssetGuardBorders.divider)
                                            .background(tokens.outline)
                                    )
                                }
                                RecentAssetRow(
                                    asset = asset,
                                    categoryName = categoryName(asset, categories),
                                    displayCurrency = displayCurrency,
                                    dateFormat = dateFormat,
                                    onClick = { onAssetClick(asset.id) },
                                    thumbnailPath = thumbnailPaths[asset.id]
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Breakdown(
    val underWarranty: Int,
    val expiringSoon: Int,
    val expired: Int,
    val noWarranty: Int
)

@Composable
private fun DashboardHeader(onSearch: () -> Unit) {
    val tokens = LocalAssetGuardColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AssetGuardSpacing.space16, vertical = AssetGuardSpacing.space8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Dashboard",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Your on-device asset overview",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        IconButton(onClick = onSearch) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Search",
                tint = tokens.textSecondary
            )
        }
    }
}

@Composable
private fun CoverageCard(
    percent: Int,
    totalAssets: Int,
    breakdown: Breakdown,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAssetGuardColors.current
    val animatedPercent = rememberAnimatedPercent(percent)
    val animatedProgress = rememberAnimatedProgress(percent / 100f)
    val ringColor = when {
        percent >= 100 -> tokens.success
        percent >= 50 -> tokens.primary
        percent > 0 -> tokens.warning
        else -> tokens.ringTrack
    }
    val verdict = when {
        percent >= 100 -> "Fully covered"
        percent >= 50 -> "Mostly covered"
        percent > 0 -> "Needs attention"
        else -> "No coverage yet"
    }
    val coveredCount = breakdown.underWarranty + breakdown.expiringSoon
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tokens.surface,
        shape = RoundedCornerShape(AssetGuardSpacing.card),
        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(AssetGuardSpacing.space16),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(AssetGuardSizes.coverageRingHero),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.size(AssetGuardSizes.coverageRingHero),
                    color = ringColor,
                    trackColor = tokens.ringTrack,
                    strokeWidth = AssetGuardSizes.coverageRingStrokeHero,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$animatedPercent%",
                        color = tokens.textPrimary,
                        style = NumeralStyles.large
                    )
                    Text(
                        text = "covered",
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Spacer(Modifier.height(AssetGuardSpacing.space12))
            Text(
                text = verdict,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "$coveredCount of $totalAssets assets under warranty",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium.tnum()
            )
            Spacer(Modifier.height(AssetGuardSpacing.space12))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AssetGuardBorders.divider)
                    .background(tokens.outline)
            )
            Spacer(Modifier.height(AssetGuardSpacing.space12))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverageMiniStat(value = breakdown.underWarranty, label = "Active", modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(AssetGuardBorders.divider)
                        .height(32.dp)
                        .background(tokens.outline)
                )
                CoverageMiniStat(value = breakdown.expiringSoon, label = "Expiring", modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(AssetGuardBorders.divider)
                        .height(32.dp)
                        .background(tokens.outline)
                )
                CoverageMiniStat(value = breakdown.expired, label = "Expired", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CoverageMiniStat(value: Int, label: String, modifier: Modifier = Modifier) {
    val tokens = LocalAssetGuardColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            color = tokens.textPrimary,
            style = NumeralStyles.medium
        )
        Text(
            text = label,
            color = tokens.textSecondary,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TotalsCard(
    totalsByCurrency: Map<String, Double>,
    hasMixedCurrencies: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAssetGuardColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tokens.surface,
        shape = RoundedCornerShape(AssetGuardSpacing.card),
        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
    ) {
        Column(modifier = Modifier.padding(AssetGuardSpacing.space16)) {
            Text(
                text = "Totals by currency",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium
            )
            if (totalsByCurrency.isEmpty()) {
                Spacer(Modifier.height(AssetGuardSpacing.space8))
                Text(
                    text = "No priced assets yet.",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Spacer(Modifier.height(AssetGuardSpacing.space8))
                totalsByCurrency.entries.forEachIndexed { index, (code, total) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = code,
                            color = tokens.textSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatCurrencyTotal(code, total),
                            color = tokens.textPrimary,
                            style = NumeralStyles.small
                        )
                    }
                    if (index < totalsByCurrency.size - 1) {
                        Spacer(Modifier.height(AssetGuardSpacing.space8))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(AssetGuardBorders.divider)
                                .background(tokens.outline)
                        )
                        Spacer(Modifier.height(AssetGuardSpacing.space8))
                    }
                }
                if (hasMixedCurrencies) {
                    Spacer(Modifier.height(AssetGuardSpacing.space8))
                    Text(
                        text = "Mixed currencies — totals are not converted or combined.",
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpiringSoonRow(
    asset: Asset,
    categoryName: String,
    daysRemaining: Long?,
    onClick: () -> Unit,
    thumbnailPath: String?,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAssetGuardColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(pressed)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        color = tokens.surface,
        shape = RoundedCornerShape(AssetGuardSpacing.card),
        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(AssetGuardSpacing.space12),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(AssetGuardSizes.thumbnail)
                    .clip(RoundedCornerShape(AssetGuardSpacing.input))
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
            Spacer(Modifier.width(AssetGuardSpacing.space12))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = asset.name,
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = categoryName,
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(status = WarrantyStatus.EXPIRING_SOON)
                Spacer(Modifier.height(AssetGuardSpacing.space4))
                Text(
                    text = expiringLabel(daysRemaining),
                    color = tokens.warningContent,
                    style = NumeralStyles.caption
                )
            }
        }
    }
}

private fun expiringLabel(days: Long?): String = when (days) {
    null -> "Expiring soon"
    0L -> "Expires today"
    1L -> "Expires tomorrow"
    else -> "Expires in $days days"
}

/**
 * Dense recent-assets row for the single grouped dashboard card (Mockup 01):
 * same information as the standalone AssetListItem card,
 * card, without per-asset card chrome — rows are stacked inside one bordered
 * surface separated by hairline dividers.
 */
@Composable
private fun RecentAssetRow(
    asset: Asset,
    categoryName: String,
    displayCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    onClick: () -> Unit,
    thumbnailPath: String?
) {
    val tokens = LocalAssetGuardColors.current
    val evaluation = WarrantyUtils.evaluate(
        FormatUtils.fromEpoch(asset.warrantyEnd),
        LocalDate.now()
    )
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(AssetGuardSpacing.space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(AssetGuardSizes.thumbnail)
                .clip(RoundedCornerShape(AssetGuardSpacing.input))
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
        Spacer(Modifier.width(AssetGuardSpacing.space12))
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
            Spacer(Modifier.height(AssetGuardSpacing.space4))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(status = evaluation.status)
                Spacer(Modifier.weight(1f))
                Text(
                    text = FormatUtils.formatMoney(
                        asset.purchasePrice,
                        DisplayCurrency.fromCode(asset.currency) ?: displayCurrency
                    ),
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.titleSmall.tnum(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Purchased ${FormatUtils.formatDate(asset.purchaseDate, dateFormat)}",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall.tnum()
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    val tokens = LocalAssetGuardColors.current
    Text(
        text = title,
        color = tokens.textPrimary,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(
            horizontal = AssetGuardSpacing.space16,
            vertical = AssetGuardSpacing.space12
        )
    )
}

@Composable
private fun DashboardSkeleton() {
    val tokens = LocalAssetGuardColors.current
    val base = tokens.surfaceVariant
    val highlight = tokens.surface
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 96.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AssetGuardSpacing.space16, vertical = AssetGuardSpacing.space8),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(width = 140.dp, height = 22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .skeletonShimmer(base, highlight)
                )
                Spacer(Modifier.height(AssetGuardSpacing.space8))
                Box(
                    modifier = Modifier
                        .size(width = 200.dp, height = 15.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .skeletonShimmer(base, highlight)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .skeletonShimmer(base, highlight)
            )
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AssetGuardSpacing.space16),
            color = tokens.surface,
            shape = RoundedCornerShape(AssetGuardSpacing.card),
            border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(AssetGuardSpacing.space16),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(AssetGuardSizes.coverageRingHero)
                        .clip(RoundedCornerShape(80.dp))
                        .skeletonShimmer(base, highlight)
                )
                Spacer(Modifier.height(AssetGuardSpacing.space12))
                Box(
                    modifier = Modifier
                        .size(width = 140.dp, height = 17.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .skeletonShimmer(base, highlight)
                )
                Spacer(Modifier.height(AssetGuardSpacing.space8))
                Box(
                    modifier = Modifier
                        .size(width = 200.dp, height = 15.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .skeletonShimmer(base, highlight)
                )
                Spacer(Modifier.height(AssetGuardSpacing.space12))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AssetGuardBorders.divider)
                        .background(tokens.outline)
                )
                Spacer(Modifier.height(AssetGuardSpacing.space12))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .size(width = 60.dp, height = 15.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .skeletonShimmer(base, highlight)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .size(width = 60.dp, height = 15.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .skeletonShimmer(base, highlight)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .size(width = 60.dp, height = 15.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .skeletonShimmer(base, highlight)
                    )
                }
            }
        }
        Spacer(Modifier.height(AssetGuardSpacing.space12))
        repeat(3) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AssetGuardSpacing.space16, vertical = AssetGuardSpacing.space4),
                color = tokens.surface,
                shape = RoundedCornerShape(AssetGuardSpacing.card),
                border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(AssetGuardSpacing.space12),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(AssetGuardSizes.thumbnail)
                            .clip(RoundedCornerShape(AssetGuardSpacing.input))
                            .skeletonShimmer(base, highlight)
                    )
                    Spacer(Modifier.width(AssetGuardSpacing.space12))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(width = 140.dp, height = 15.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .skeletonShimmer(base, highlight)
                        )
                        Spacer(Modifier.height(AssetGuardSpacing.space8))
                        Box(
                            modifier = Modifier
                                .size(width = 100.dp, height = 12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .skeletonShimmer(base, highlight)
                        )
                    }
                }
            }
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
