package com.assetguard.app.util

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatUtilsTest {
    @Test
    fun `warranty duration auto calculation handles month boundaries`() {
        assertEquals(
            LocalDate.of(2024, 2, 29),
            FormatUtils.calculateWarrantyEnd(LocalDate.of(2024, 1, 31), 1)
        )
        assertEquals(
            LocalDate.of(2025, 3, 1),
            FormatUtils.calculateWarrantyEnd(LocalDate.of(2024, 3, 1), 12)
        )
    }

    @Test
    fun `date parsing and formatting round trip in selected format`() {
        val zone = ZoneId.of("UTC")
        val date = LocalDate.of(2024, 2, 29)
        val epoch = FormatUtils.toEpoch(date, zone)
        val formatted = FormatUtils.formatDate(epoch, DateFormat.YYYY_MM_DD, zone)

        assertEquals("2024-02-29", formatted)
        assertEquals(date, FormatUtils.parseDate(formatted, DateFormat.YYYY_MM_DD, zone))
    }

    @Test
    fun `money formatting uses selected currency`() {
        assertTrue(FormatUtils.formatMoney(1234.5, DisplayCurrency.USD).contains("1,234"))
        assertEquals("—", FormatUtils.formatMoney(null, DisplayCurrency.PKR))
    }

    @Test
    fun `PKR money formatting keeps a space after the Rs symbol`() {
        val formatted = FormatUtils.formatMoney(100000.0, DisplayCurrency.PKR)
        assertTrue(
            "Expected 'Rs ' or 'PKR ' prefix in: $formatted",
            formatted.contains("Rs ") || formatted.contains("PKR ")
        )
        assertTrue("Symbol glued to amount in: $formatted", !formatted.contains("Rs1"))
        val negative = FormatUtils.formatMoney(-100000.0, DisplayCurrency.PKR)
        assertTrue("Symbol glued to amount in: $negative", !negative.contains("Rs1"))
    }
}
