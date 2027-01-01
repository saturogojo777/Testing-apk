package com.assetguard.app.util

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WarrantyUtilsTest {
    @Test
    fun `missing warranty end has no warranty status`() {
        val result = WarrantyUtils.evaluate(null, LocalDate.of(2024, 2, 29))

        assertEquals(WarrantyStatus.NO_WARRANTY, result.status)
        assertNull(result.daysRemaining)
    }

    @Test
    fun `month boundary uses leap day`() {
        assertEquals(
            LocalDate.of(2024, 2, 29),
            WarrantyUtils.addMonths(LocalDate.of(2024, 1, 31), 1)
        )
        assertEquals(
            LocalDate.of(2023, 2, 28),
            WarrantyUtils.addMonths(LocalDate.of(2023, 1, 31), 1)
        )
    }

    @Test
    fun `year boundary preserves leap day when the target year allows it`() {
        assertEquals(
            LocalDate.of(2025, 2, 28),
            WarrantyUtils.addYears(LocalDate.of(2024, 2, 29), 1)
        )
        assertEquals(
            LocalDate.of(2028, 2, 29),
            WarrantyUtils.addYears(LocalDate.of(2024, 2, 29), 4)
        )
    }

    @Test
    fun `day count crosses year boundary`() {
        assertEquals(
            1L,
            WarrantyUtils.daysBetween(
                LocalDate.of(2023, 12, 31),
                LocalDate.of(2024, 1, 1)
            )
        )
    }

    @Test
    fun `day count includes leap day`() {
        assertEquals(
            2L,
            WarrantyUtils.daysBetween(
                LocalDate.of(2024, 2, 28),
                LocalDate.of(2024, 3, 1)
            )
        )
        assertEquals(
            1L,
            WarrantyUtils.daysBetween(
                LocalDate.of(2023, 2, 28),
                LocalDate.of(2023, 3, 1)
            )
        )
    }

    @Test
    fun `warranty ending today is expiring soon rather than expired`() {
        val today = LocalDate.of(2024, 2, 29)
        val result = WarrantyUtils.evaluate(today, today)

        assertEquals(WarrantyStatus.EXPIRING_SOON, result.status)
        assertEquals(Long.valueOf(0L), result.daysRemaining)
    }

    @Test
    fun `thirty days remaining is expiring soon and thirty one is under warranty`() {
        val today = LocalDate.of(2024, 1, 1)

        assertEquals(
            WarrantyStatus.EXPIRING_SOON,
            WarrantyUtils.evaluate(today.plusDays(30), today).status
        )
        assertEquals(
            WarrantyStatus.UNDER_WARRANTY,
            WarrantyUtils.evaluate(today.plusDays(31), today).status
        )
    }

    @Test
    fun `past warranty end is expired`() {
        val today = LocalDate.of(2024, 3, 1)
        val result = WarrantyUtils.evaluate(LocalDate.of(2024, 2, 29), today)

        assertEquals(WarrantyStatus.EXPIRED, result.status)
        assertEquals(Long.valueOf(-1L), result.daysRemaining)
    }
}
