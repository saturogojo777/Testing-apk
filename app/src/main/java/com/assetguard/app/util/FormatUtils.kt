package com.assetguard.app.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Currency
import java.util.Locale

enum class DisplayCurrency(val code: String, val locale: Locale) {
    USD("USD", Locale.US),
    GBP("GBP", Locale.UK),
    EUR("EUR", Locale.GERMANY),
    CAD("CAD", Locale.CANADA),
    AUD("AUD", Locale("en", "AU")),
    PKR("PKR", Locale("en", "PK")),
    INR("INR", Locale("en", "IN")),
    JPY("JPY", Locale.JAPAN);

    companion object {
        fun fromCode(code: String?): DisplayCurrency? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class DateFormat(val pattern: String, val label: String) {
    DD_MM_YYYY("dd/MM/uuuu", "DD/MM/YYYY"),
    MM_DD_YYYY("MM/dd/uuuu", "MM/DD/YYYY"),
    YYYY_MM_DD("uuuu-MM-dd", "YYYY-MM-DD")
}

/** Pure formatting and date conversion helpers shared by all Phase 2 screens. */
object FormatUtils {
    /**
     * Matches a letter currency symbol glued straight onto the amount
     * (Android ICU can render PKR as `Rs100,000.00`); already-spaced output
     * such as `Rs 100,000.00` or `$1,234.50` is left untouched.
     */
    private val gluedCurrencySymbol = Regex("""^([^\d]*[A-Za-z])(?=\d)""")

    fun formatMoney(value: Double?, currency: DisplayCurrency): String {
        if (value == null || !value.isFinite()) return "—"
        val formatter = NumberFormat.getCurrencyInstance(currency.locale)
        formatter.currency = Currency.getInstance(currency.code)
        val formatted = formatter.format(value)
        return gluedCurrencySymbol.replace(formatted) { it.groupValues[1] + " " }
    }

    fun formatDate(
        epochMillis: Long?,
        format: DateFormat,
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val date = fromEpoch(epochMillis, zone) ?: return "—"
        return DateTimeFormatter.ofPattern(format.pattern).format(date)
    }

    fun parseDate(
        value: String,
        format: DateFormat,
        zone: ZoneId = ZoneId.systemDefault()
    ): LocalDate? {
        if (value.isBlank()) return null
        return try {
            LocalDate.parse(
                value.trim(),
                DateTimeFormatter.ofPattern(format.pattern)
                    .withResolverStyle(ResolverStyle.STRICT)
            )
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun toEpoch(date: LocalDate?, zone: ZoneId = ZoneId.systemDefault()): Long? =
        date?.atStartOfDay(zone)?.toInstant()?.toEpochMilli()

    fun fromEpoch(
        epochMillis: Long?,
        zone: ZoneId = ZoneId.systemDefault()
    ): LocalDate? = epochMillis?.let {
        Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
    }

    fun calculateWarrantyEnd(start: LocalDate?, durationMonths: Long?): LocalDate? {
        if (start == null || durationMonths == null || durationMonths <= 0L) return null
        return WarrantyUtils.addMonths(start, durationMonths)
    }
}
