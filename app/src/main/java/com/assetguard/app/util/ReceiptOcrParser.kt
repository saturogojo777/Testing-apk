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
        val currency = extractCurrency(amountSource ?: rawText).ifEmpty {
            extractCurrency(rawText)
        }
        // Currency is not a confidence chip. It contributes to confidence only when
        // OCR actually found it; a missing symbol must never be replaced with USD.
        val matchedFields = buildList {
            if (merchant.isNotBlank()) add("merchant")
            if (purchaseDate.isNotBlank()) add("purchase date")
            if (totalAmount != null) add("total")
        }
        val confidenceFieldCount = matchedFields.size + if (currency.isNotBlank()) 1 else 0
        val confidence = when (confidenceFieldCount) {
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
        // A SHOP NAME header is common on receipts. Prefer its value over arbitrary
        // body lines, which are often an address or OCR'd Lorem Ipsum placeholder text.
        lines.forEach { line ->
            val match = SHOP_NAME_LABEL.find(line) ?: SHOP_NAME_INLINE.find(line)
            val value = match?.groupValues?.last()?.trim()
            if (value != null && isMerchantCandidate(value)) return value
        }
        val shopNameHeader = lines.indexOfFirst { SHOP_NAME_HEADER.matches(it) }
        if (shopNameHeader >= 0) {
            val value = lines.getOrNull(shopNameHeader + 1)?.trim()
            if (value != null && isMerchantCandidate(value)) return value
        }

        lines.forEach { line ->
            val match = MERCHANT_LABEL.find(line)
            val value = match?.groupValues?.last()?.trim()
            if (value != null && isMerchantCandidate(value)) return value
        }

        return lines.firstOrNull {
            !LABEL_ONLY.matches(it) && isMerchantCandidate(it)
        }.orEmpty()
    }

    private fun isMerchantCandidate(line: String): Boolean {
        val value = line.trim()
        if (value.length < 2 || value.length > 80) return false
        if (value.count { it.isLetter() } < 2) return false
        if (NON_MERCHANT_PREFIX.containsMatchIn(value)) return false
        if (SHOP_NAME_HEADER.matches(value)) return false
        if (BODY_PLACEHOLDER.containsMatchIn(value)) return false
        if (ADDRESS_LINE.containsMatchIn(value)) return false
        if (DATE_REGEX.containsMatchIn(value)) return false
        if (value.contains('@') || value.contains(Regex("(?i)https?://|www\\."))) return false
        return true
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
        val SHOP_NAME_LABEL = Regex("(?i)^shop\\s+name\\s*[:#-]?\\s*(.+)$")
        val SHOP_NAME_INLINE = Regex("(?i)^shop\\s+name\\s+(.+)$")
        val SHOP_NAME_HEADER = Regex("(?i)^shop\\s+name\\s*[:#-]?\\s*$")
        val MERCHANT_LABEL = Regex(
            "(?i)^(merchant|store|vendor|shop)\\s*[:#-]\\s*(.+)$"
        )
        val LABEL_ONLY = Regex(
            "(?i)^(merchant|store|vendor|shop)(?:\\s+name)?\\s*[:#-]?\\s*$"
        )
        val NON_MERCHANT_PREFIX = Regex(
            "(?i)^(receipt|invoice|total|subtotal|date|phone|tel|address|email|website)\\b"
        )
        val BODY_PLACEHOLDER = Regex(
            "(?i)\\b(lorem|ipsum|dolor|consectetur|dummy\\s+text)\\b"
        )
        val ADDRESS_LINE = Regex(
            "(?i)\\b\\d{1,5}\\s+[a-z0-9.'-]+\\s+" +
                "(street|st|road|rd|avenue|ave|lane|ln|drive|dr|way|circle|cir|" +
                "boulevard|blvd|highway|hwy)\\b"
        )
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
