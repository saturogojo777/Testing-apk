package com.assetguard.app.util

import java.time.LocalDate

data class AssetFormValues(
    val name: String = "",
    val brand: String = "",
    val model: String = "",
    val serialNumber: String = "",
    val retailer: String = "",
    val notes: String = "",
    val categoryId: Long = 1L,
    val purchasePrice: String = "",
    val purchaseDate: String = "",
    val warrantyStart: String = "",
    val warrantyDurationMonths: String = "",
    val warrantyEnd: String = ""
)

/** Validation is pure so the same rules can be tested without Android or Room. */
object AssetFormValidator {
    fun validate(values: AssetFormValues, dateFormat: DateFormat): Map<String, String> {
        val errors = linkedMapOf<String, String>()
        if (values.name.isBlank()) errors["name"] = "Asset name is required"
        if (values.categoryId <= 0L) errors["category"] = "Select a category"

        val price = values.purchasePrice.trim().toDoubleOrNull()
        if (values.purchasePrice.isNotBlank() &&
            (price == null || !price.isFinite() || price < 0.0)
        ) {
            errors["purchasePrice"] = "Enter a valid non-negative amount"
        }

        val purchaseDate = parseIfPresent(values.purchaseDate, dateFormat)
        if (values.purchaseDate.isNotBlank() && purchaseDate == null) {
            errors["purchaseDate"] = "Use ${dateFormat.label}"
        }

        val warrantyStart = parseIfPresent(values.warrantyStart, dateFormat)
        if (values.warrantyStart.isNotBlank() && warrantyStart == null) {
            errors["warrantyStart"] = "Use ${dateFormat.label}"
        }

        val duration = values.warrantyDurationMonths.trim().toLongOrNull()
        if (values.warrantyDurationMonths.isNotBlank() &&
            (duration == null || duration <= 0L || duration > 1200L)
        ) {
            errors["warrantyDurationMonths"] = "Enter 1–1200 months"
        }

        val warrantyEnd = parseIfPresent(values.warrantyEnd, dateFormat)
        if (values.warrantyEnd.isNotBlank() && warrantyEnd == null) {
            errors["warrantyEnd"] = "Use ${dateFormat.label}"
        }
        if (warrantyStart != null && warrantyEnd != null && warrantyEnd.isBefore(warrantyStart)) {
            errors["warrantyEnd"] = "Warranty end cannot be before its start"
        }
        return errors
    }

    fun parseIfPresent(value: String, dateFormat: DateFormat): LocalDate? =
        if (value.isBlank()) null else FormatUtils.parseDate(value, dateFormat)
}
