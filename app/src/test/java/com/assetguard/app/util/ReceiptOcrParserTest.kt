package com.assetguard.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptOcrParserTest {
    private val parser = ReceiptOcrParser()

    @Test
    fun `day first receipt extracts fields and high confidence`() {
        val result = parser.parse(
            "Merchant: Corner Shop\nDate: 31/01/2024\nTotal: \u00241,234.50",
            DateFormat.DD_MM_YYYY
        )

        assertEquals("Corner Shop", result.merchant)
        assertEquals("31/01/2024", result.purchaseDate)
        assertEquals(1234.50, result.totalAmount!!, 0.001)
        assertEquals("USD", result.currency)
        assertEquals(OcrConfidence.HIGH, result.confidence)
    }

    @Test
    fun `month first locale is honored and output uses active format`() {
        val result = parser.parse(
            "Store: Market\nDate: 01/31/2024\nTotal: 25.00 USD",
            DateFormat.MM_DD_YYYY
        )

        assertEquals("01/31/2024", result.purchaseDate)
        assertEquals("Market", result.merchant)
        assertEquals(25.0, result.totalAmount!!, 0.001)
    }

    @Test
    fun `european decimal comma and currency are parsed`() {
        val result = parser.parse(
            "Vendor: Bakery\nDate: 2024-02-29\nGrand total: 1.234,56 €",
            DateFormat.DD_MM_YYYY
        )

        assertEquals("29/02/2024", result.purchaseDate)
        assertEquals(1234.56, result.totalAmount!!, 0.001)
        assertEquals("EUR", result.currency)
    }

    @Test
    fun `empty and malformed input stay empty and low confidence`() {
        val empty = parser.parse("  ", DateFormat.DD_MM_YYYY)
        val malformed = parser.parse("not a receipt 99/99/9999", DateFormat.DD_MM_YYYY)

        assertTrue(empty.matchedFields.isEmpty())
        assertEquals(OcrConfidence.LOW, empty.confidence)
        assertNull(empty.totalAmount)
        assertEquals("", malformed.purchaseDate)
        assertEquals(OcrConfidence.LOW, malformed.confidence)
    }

    @Test
    fun `confidence reflects actual extracted field count`() {
        val low = parser.parse("Merchant: Only Shop", DateFormat.DD_MM_YYYY)
        val medium = parser.parse("Merchant: Shop\nDate: 01/02/2024", DateFormat.DD_MM_YYYY)

        assertEquals(OcrConfidence.LOW, low.confidence)
        assertEquals(OcrConfidence.MEDIUM, medium.confidence)
    }
}
