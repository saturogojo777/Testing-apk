package com.assetguard.app.util

import com.assetguard.app.data.local.Asset
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AssetQueriesTest {
    private val today = LocalDate.of(2024, 1, 1)

    @Test
    fun `search matches every requested text field`() {
        val asset = Asset(
            id = 1,
            name = "Alpha Laptop",
            brand = "Acme",
            model = "X1",
            serialNumber = "SN-42",
            retailer = "Local Shop",
            notes = "Gift receipt"
        )

        listOf("alpha", "acme", "x1", "sn-42", "local shop", "gift").forEach { term ->
            val result = AssetQueryUtils.apply(
                listOf(asset),
                AssetQuery(search = term),
                today
            )
            assertEquals("Search term $term", listOf(asset), result)
        }
    }

    @Test
    fun `warranty and category filters are applied`() {
        val assets = listOf(
            asset(id = 1, warrantyEnd = today.plusDays(10)),
            asset(id = 2, warrantyEnd = today.plusDays(60)),
            asset(id = 3, warrantyEnd = today.minusDays(1)),
            asset(id = 4, warrantyEnd = null, categoryId = 2)
        )

        assertEquals(
            listOf(1L),
            ids(assets, AssetQuery(warrantyFilter = WarrantyFilter.EXPIRING_SOON))
        )
        assertEquals(
            listOf(2L),
            ids(assets, AssetQuery(warrantyFilter = WarrantyFilter.UNDER_WARRANTY))
        )
        assertEquals(
            listOf(3L),
            ids(assets, AssetQuery(warrantyFilter = WarrantyFilter.EXPIRED))
        )
        assertEquals(
            listOf(4L),
            ids(assets, AssetQuery(warrantyFilter = WarrantyFilter.NO_WARRANTY))
        )
        assertEquals(
            listOf(4L),
            ids(assets, AssetQuery(categoryId = 2))
        )
    }

    @Test
    fun `all sort modes are deterministic`() {
        val assets = listOf(
            asset(id = 1, name = "Beta", price = 20.0, createdAt = 10, warrantyEnd = today.plusDays(20)),
            asset(id = 2, name = "alpha", price = 100.0, createdAt = 30, warrantyEnd = null),
            asset(id = 3, name = "Gamma", price = 50.0, createdAt = 20, warrantyEnd = today.plusDays(5))
        )

        assertEquals(listOf(2L, 3L, 1L), ids(assets, AssetQuery(sort = AssetSort.NEWEST)))
        assertEquals(listOf(2L, 1L, 3L), ids(assets, AssetQuery(sort = AssetSort.NAME)))
        assertEquals(listOf(2L, 3L, 1L), ids(assets, AssetQuery(sort = AssetSort.VALUE)))
        assertEquals(listOf(3L, 1L, 2L), ids(assets, AssetQuery(sort = AssetSort.WARRANTY_EXPIRY)))
    }

    @Test
    fun `currency filter matches only that currency case-insensitively`() {
        val assets = listOf(
            asset(id = 1, currency = "USD"),
            asset(id = 2, currency = "pkr"),
            asset(id = 3, currency = null),
            asset(id = 4, currency = " USD ")
        )
        // NAME sort pins id order (default NEWEST would reverse these ids).
        assertEquals(
            listOf(1L, 4L),
            ids(assets, AssetQuery(currency = "usd", sort = AssetSort.NAME))
        )
        assertEquals(
            listOf(2L),
            ids(assets, AssetQuery(currency = "PKR", sort = AssetSort.NAME))
        )
        // No currency filter keeps every asset, including blank-currency ones.
        assertEquals(
            listOf(1L, 2L, 3L, 4L),
            ids(assets, AssetQuery(sort = AssetSort.NAME))
        )
    }

    @Test
    fun `present currencies are distinct normalized and sorted`() {
        val assets = listOf(
            asset(id = 1, currency = "usd"),
            asset(id = 2, currency = "PKR"),
            asset(id = 3, currency = " USD "),
            asset(id = 4, currency = null),
            asset(id = 5, currency = "")
        )
        assertEquals(
            listOf("PKR", "USD"),
            AssetQueryUtils.presentCurrencies(assets)
        )
    }

    @Test
    fun `warranty category and currency filters combine`() {
        val assets = listOf(
            asset(id = 1, warrantyEnd = today.plusDays(10), categoryId = 2, currency = "PKR"),
            asset(id = 2, warrantyEnd = today.plusDays(10), categoryId = 1, currency = "PKR"),
            asset(id = 3, warrantyEnd = today.plusDays(60), categoryId = 2, currency = "PKR")
        )
        assertEquals(
            listOf(1L),
            ids(
                assets,
                AssetQuery(
                    warrantyFilter = WarrantyFilter.EXPIRING_SOON,
                    categoryId = 2,
                    currency = "PKR"
                )
            )
        )
    }

    private fun ids(assets: List<Asset>, query: AssetQuery): List<Long> =
        AssetQueryUtils.apply(assets, query, today).map { it.id }

    private fun asset(
        id: Long,
        name: String = "Asset $id",
        price: Double? = null,
        createdAt: Long = id,
        warrantyEnd: LocalDate? = null,
        categoryId: Long = 1,
        currency: String? = null
    ) = Asset(
        id = id,
        name = name,
        purchasePrice = price,
        createdAt = createdAt,
        updatedAt = createdAt,
        categoryId = categoryId,
        warrantyEnd = FormatUtils.toEpoch(warrantyEnd),
        currency = currency
    )
}
