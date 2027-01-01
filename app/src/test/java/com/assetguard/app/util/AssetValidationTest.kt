package com.assetguard.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetValidationTest {
    private val format = DateFormat.DD_MM_YYYY

    @Test
    fun `required name category and invalid values have inline errors`() {
        val errors = AssetFormValidator.validate(
            AssetFormValues(
                name = " ",
                categoryId = 0,
                purchasePrice = "-2",
                purchaseDate = "31/02/2024"
            ),
            format
        )

        assertEquals("Asset name is required", errors["name"])
        assertEquals("Select a category", errors["category"])
        assertEquals("Enter a valid non-negative amount", errors["purchasePrice"])
        assertEquals("Use DD/MM/YYYY", errors["purchaseDate"])
    }

    @Test
    fun `valid form passes validation`() {
        val errors = AssetFormValidator.validate(
            AssetFormValues(
                name = "Laptop",
                categoryId = 2,
                purchasePrice = "1200.50",
                purchaseDate = "29/02/2024",
                warrantyStart = "01/03/2024",
                warrantyDurationMonths = "12",
                warrantyEnd = "01/03/2025"
            ),
            format
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun `warranty end cannot precede start`() {
        val errors = AssetFormValidator.validate(
            AssetFormValues(
                name = "Phone",
                categoryId = 2,
                warrantyStart = "10/01/2024",
                warrantyEnd = "09/01/2024"
            ),
            format
        )

        assertEquals("Warranty end cannot be before its start", errors["warrantyEnd"])
    }
}
