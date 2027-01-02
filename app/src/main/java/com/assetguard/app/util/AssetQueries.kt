package com.assetguard.app.util

import com.assetguard.app.data.local.Asset
import java.time.LocalDate
import java.util.Locale

enum class WarrantyFilter(val label: String) {
    ALL("All warranties"),
    UNDER_WARRANTY("Active"),
    EXPIRING_SOON("Expiring ≤30d"),
    EXPIRED("Expired"),
    NO_WARRANTY("No warranty")
}

enum class AssetSort(val label: String) {
    NEWEST("Newest"),
    NAME("Name"),
    VALUE("Value"),
    WARRANTY_EXPIRY("Warranty expiry")
}

data class AssetQuery(
    val search: String = "",
    val warrantyFilter: WarrantyFilter = WarrantyFilter.ALL,
    val categoryId: Long? = null,
    val currency: String? = null,
    val sort: AssetSort = AssetSort.NEWEST
)

/** Search, filter, and sort rules shared by the list and search screens. */
object AssetQueryUtils {
    fun apply(assets: List<Asset>, query: AssetQuery, today: LocalDate): List<Asset> {
        val needle = query.search.trim()
        val filtered = assets.filter { asset ->
            val matchesSearch = needle.isEmpty() || listOf(
                asset.name,
                asset.brand,
                asset.model,
                asset.serialNumber,
                asset.retailer,
                asset.notes
            ).any { it.contains(needle, ignoreCase = true) }
            val status = WarrantyUtils.evaluate(
                FormatUtils.fromEpoch(asset.warrantyEnd),
                today
            ).status
            val matchesWarranty = when (query.warrantyFilter) {
                WarrantyFilter.ALL -> true
                WarrantyFilter.UNDER_WARRANTY -> status == WarrantyStatus.UNDER_WARRANTY
                WarrantyFilter.EXPIRING_SOON -> status == WarrantyStatus.EXPIRING_SOON
                WarrantyFilter.EXPIRED -> status == WarrantyStatus.EXPIRED
                WarrantyFilter.NO_WARRANTY -> status == WarrantyStatus.NO_WARRANTY
            }
            val matchesCategory = query.categoryId == null || asset.categoryId == query.categoryId
            val matchesCurrency = query.currency.isNullOrBlank() ||
                asset.currency?.trim()?.equals(query.currency.trim(), ignoreCase = true) == true
            matchesSearch && matchesWarranty && matchesCategory && matchesCurrency
        }

        return when (query.sort) {
            AssetSort.NEWEST -> filtered.sortedWith(
                compareByDescending<Asset> { it.createdAt }
                    .thenByDescending { it.updatedAt }
                    .thenBy { it.id }
            )
            AssetSort.NAME -> filtered.sortedWith(
                compareBy<Asset> { it.name.lowercase() }.thenBy { it.id }
            )
            AssetSort.VALUE -> filtered.sortedWith(
                compareByDescending<Asset> { it.purchasePrice ?: Double.NEGATIVE_INFINITY }
                    .thenBy { it.name.lowercase() }
            )
            AssetSort.WARRANTY_EXPIRY -> filtered.sortedWith(
                compareBy<Asset> { it.warrantyEnd ?: Long.MAX_VALUE }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    /** Distinct normalized currency codes actually present on assets (Phase 6 filter sheet). */
    fun presentCurrencies(assets: List<Asset>): List<String> =
        assets.mapNotNull { asset ->
            asset.currency
                ?.trim()
                ?.uppercase(Locale.ROOT)
                ?.takeIf { it.isNotEmpty() }
        }.distinct().sorted()
}
