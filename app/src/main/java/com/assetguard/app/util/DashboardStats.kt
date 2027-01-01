package com.assetguard.app.util

import com.assetguard.app.data.local.Asset
import java.time.LocalDate

data class DashboardStats(
    val totalAssets: Int,
    val totalValue: Double,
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
        return DashboardStats(
            totalAssets = assets.size,
            totalValue = assets.sumOf { it.purchasePrice ?: 0.0 },
            underWarrantyPercent = percent,
            expiringSoon = evaluations
                .filter { it.second == WarrantyStatus.EXPIRING_SOON }
                .map { it.first }
                .sortedBy { it.warrantyEnd ?: Long.MAX_VALUE },
            recentAssets = assets.sortedByDescending { it.createdAt }
        )
    }
}
