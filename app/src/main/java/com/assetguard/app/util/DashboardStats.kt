package com.assetguard.app.util

import com.assetguard.app.data.local.Asset
import java.time.LocalDate

data class DashboardStats(
    val totalAssets: Int,
    /** Totals are kept separate; amounts in different currencies are never added together. */
    val totalsByCurrency: Map<String, Double>,
    val hasMixedCurrencies: Boolean,
    val underWarrantyPercent: Int,
    val expiringSoon: List<Asset>,
    val recentAssets: List<Asset>
)

object DashboardStatsCalculator {
    fun calculate(assets: List<Asset>, today: LocalDate): DashboardStats {
        val evaluations = assets.map { asset ->
            asset to WarrantyUtils.evaluate(FormatUtils.fromEpoch(asset.warrantyEnd), today).status
        }
        val activeWarrantyCount = evaluations.count { (_, status) ->
            status == WarrantyStatus.UNDER_WARRANTY || status == WarrantyStatus.EXPIRING_SOON
        }
        val percent = if (assets.isEmpty()) 0 else {
            Math.round(activeWarrantyCount * 100.0 / assets.size).toInt()
        }
        val totals = assets
            .filter { it.purchasePrice != null && it.purchasePrice!!.isFinite() }
            .groupBy { it.currency?.trim()?.uppercase().orEmpty().ifEmpty { "UNKNOWN" } }
            .mapValues { (_, grouped) -> grouped.sumOf { it.purchasePrice ?: 0.0 } }
        return DashboardStats(
            totalAssets = assets.size,
            totalsByCurrency = totals.toSortedMap(),
            hasMixedCurrencies = totals.size > 1,
            underWarrantyPercent = percent,
            expiringSoon = evaluations
                .filter { it.second == WarrantyStatus.EXPIRING_SOON }
                .map { it.first }
                .sortedBy { it.warrantyEnd ?: Long.MAX_VALUE },
            recentAssets = assets.sortedByDescending { it.createdAt }
        )
    }
}
