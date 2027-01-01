package com.assetguard.app.util

import java.time.DateTimeException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class OcrConfidence(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

data class ReceiptOcrResult(
    val merchant: String = "",
    /** Purchase date formatted in the active DateFormat. */
    val purchaseDate: String = "",
    val totalAmount: Double? = null,
    val currency: String = "",
    val confidence: OcrConfidence = OcrConfidence.LOW,
    val matchedFields: List<String> = emptyList()
)

/**
 * Best-effort, deterministic receipt parsing. It never performs network lookups and never
 * invents a value when the text is empty or malformed.
 */
class ReceiptOcrParser {
    fun parse(rawText: String, dateFormat: DateFormat): ReceiptOcrResult {
        if (rawText.isBlank()) return ReceiptOcrResult()

        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val merchant = extractMerchant(lines)
        val purchaseDate = extractDate(rawText, dateFormat)
        val amountLine = lines.lastOrNull { isAmountLine(it) }
        val amountSource = amountLine ?: lines.lastOrNull { containsCurrency(it) }
        val totalAmount = amountSource?.let(::extractAmount)
        val currency = extractCurrency(amountSource ?: rawText)
        val matchedFields = buildList {
            if (merchant.isNotBlank()) add("merchant")
            if (purchaseDate.isNotBlank()) add("purchase date")
            if (totalAmount != null) add("total")
            if (currency.isNotBlank()) add("currency")
        }
        val confidence = when (matchedFields.size) {
            4 -> OcrConfidence.HIGH
            in 2..3 -> OcrConfidence.MEDIUM
            else -> OcrConfidence.LOW
        }
        return ReceiptOcrResult(
            merchant = merchant,
            purchaseDate = purchaseDate,
            totalAmount = totalAmount,
            currency = currency,
            confidence = confidence,
            matchedFields = matchedFields
        )
    }

    private fun extractMerchant(lines: List<String>): String {
        lines.forEach { line ->
            val match = Regex(
                "(?i)^(merchant|store|vendor|shop)\\s*[:#-]\\s*(.+)$"
            ).find(line)
            if (match != null) return match.groupValues[2].trim()
        }
        val first = lines.firstOrNull { line ->
            line.length <= 80 &&
                !line.contains(Regex("(?i)receipt|invoice|total|date|phone|tel|address")) &&
                !line.matches(Regex(".*\\d{1,4}[-/.]\\d{1,2}[-/.]\\d{1,4}.*"))
        } ?: return ""
        return first.replace(Regex("(?i)^(receipt|invoice)\\s*[:#-]\\s*"), "").trim()
    }

    private fun extractDate(text: String, activeFormat: DateFormat): String {
        val candidates = DATE_REGEX.findAll(text).map { it.value }.toList()
        for (candidate in candidates) {
            val normalized = candidate.replace(" ", "")
            val formats = if (normalized.take(4).all { it.isDigit() } && normalized.length >= 8) {
                listOf(DateFormat.YYYY_MM_DD)
            } else {
                listOf(activeFormat) + DateFormat.entries.filter { it != activeFormat }
            }
            for (format in formats) {
                val parsed = parseNumericDate(normalized, format) ?: continue
                return DateTimeFormatter.ofPattern(activeFormat.pattern).format(parsed)
            }
        }
        return ""
    }

    private fun parseNumericDate(value: String, format: DateFormat): LocalDate? {
        val separator = if (value.contains('-')) '-' else if (value.contains('.')) '.' else '/'
        val parts = value.split(separator).map { it.toIntOrNull() ?: return null }
        if (parts.size != 3) return null
        val firstYear = parts[0] >= 1000
        val (year, month, day) = if (firstYear || format == DateFormat.YYYY_MM_DD) {
            Triple(parts[0], parts[1], parts[2])
        } else if (format == DateFormat.DD_MM_YYYY) {
            Triple(parts[2], parts[1], parts[0])
        } else {
            Triple(parts[2], parts[0], parts[1])
        }
        val fullYear = if (year < 100) 2000 + year else year
        return try {
            LocalDate.of(fullYear, month, day)
        } catch (_: DateTimeException) {
            null
        }
    }

    private fun isAmountLine(line: String): Boolean =
        Regex("(?i)\\b(grand\\s+total|total|amount|balance\\s+due|payable)\\b").containsMatchIn(line)

    private fun containsCurrency(line: String): Boolean =
        CURRENCY_CODES.any { Regex("(?i)\\b${Regex.escape(it)}\\b").containsMatchIn(line) } ||
            CURRENCY_SYMBOLS.keys.any { line.contains(it) }

    private fun extractAmount(line: String): Double? {
        val tokens = NUMBER_REGEX.findAll(line).map { it.value.trim() }.toList()
        for (token in tokens.asReversed()) {
            parseAmount(token)?.let { return it }
        }
        return null
    }

    private fun parseAmount(token: String): Double? {
        var value = token.trim().removeSuffix(".").removeSuffix(",").replace(" ", "")
        if (value.isEmpty()) return null
        val comma = value.lastIndexOf(',')
        val dot = value.lastIndexOf('.')
        value = when {
            comma >= 0 && dot >= 0 -> {
                if (comma > dot) value.replace(".", "").replace(',', '.')
                else value.replace(",", "")
            }
            comma >= 0 -> {
                if (Regex(",\\d{1,2}$").containsMatchIn(value)) value.replace(',', '.')
                else value.replace(",", "")
            }
            dot >= 0 && value.indexOf('.') != value.lastIndexOf('.') -> value.replace(".", "")
            else -> value
        }
        return value.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
    }

    private fun extractCurrency(text: String): String {
        CURRENCY_CODES.forEach { code ->
            if (Regex("(?i)\\b${Regex.escape(code)}\\b").containsMatchIn(text)) return code
        }
        CURRENCY_SYMBOLS.forEach { (symbol, code) ->
            if (text.contains(symbol)) return code
        }
        return ""
    }

    private companion object {
        val DATE_REGEX = Regex(
            "(?<!\\d)(\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}|\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{2,4})(?!\\d)"
        )
        val NUMBER_REGEX = Regex("-?\\d[\\d\\s.,]*")
        val CURRENCY_CODES = listOf("USD", "EUR", "GBP", "AUD", "CAD", "PKR", "INR", "JPY")
        val CURRENCY_SYMBOLS = linkedMapOf(
            "A\u0024" to "AUD",
            "C\u0024" to "CAD",
            "\u0024" to "USD",
            "€" to "EUR",
            "£" to "GBP",
            "¥" to "JPY"
        )
    }
}
