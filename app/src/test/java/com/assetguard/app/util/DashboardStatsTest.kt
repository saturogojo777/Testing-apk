package com.assetguard.app.util

import com.assetguard.app.data.local.Asset
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardStatsTest {
    @Test
    fun `mixed currencies are grouped and never blindly summed`() {
        val result = DashboardStatsCalculator.calculate(
            listOf(
                Asset(purchasePrice = 100.0, currency = "USD"),
                Asset(purchasePrice = 200.0, currency = "EUR"),
                Asset(purchasePrice = 50.0, currency = "USD")
            ),
            LocalDate.of(2027, 1, 1)
        )

        assertTrue(result.hasMixedCurrencies)
        assertEquals(mapOf("EUR" to 200.0, "USD" to 150.0), result.totalsByCurrency)
    }

    @Test
    fun `single currency remains a single total`() {
        val result = DashboardStatsCalculator.calculate(
            listOf(
                Asset(purchasePrice = 10.0, currency = "PKR"),
                Asset(purchasePrice = 15.0, currency = "pkr")
            ),
            LocalDate.of(2027, 1, 1)
        )

        assertFalse(result.hasMixedCurrencies)
        assertEquals(mapOf("PKR" to 25.0), result.totalsByCurrency)
    }

    @Test
    fun `missing prices do not create a false currency total`() {
        val result = DashboardStatsCalculator.calculate(
            listOf(Asset(purchasePrice = null, currency = "USD")),
            LocalDate.of(2027, 1, 1)
        )

        assertTrue(result.totalsByCurrency.isEmpty())
        assertFalse(result.hasMixedCurrencies)
    }
}
