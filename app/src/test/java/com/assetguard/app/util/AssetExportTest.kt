package com.assetguard.app.util

import com.assetguard.app.data.local.Asset
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetExportTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    private fun asset(): Asset = Asset(
        id = 7L,
        name = "Washer, \"Pro\" \nXL",
        brand = "Brand\\Co",
        model = "M-1",
        serialNumber = "SN-1",
        sku = "SKU,1",
        categoryId = 2L,
        purchaseDate = FormatUtils.toEpoch(LocalDate.of(2026, 1, 2), zone),
        purchasePrice = 499.5,
        currency = "USD",
        retailer = "Shop",
        quantity = 1,
        warrantyStart = FormatUtils.toEpoch(LocalDate.of(2026, 1, 2), zone),
        warrantyEnd = FormatUtils.toEpoch(LocalDate.of(2027, 1, 2), zone),
        warrantyProvider = "Maker",
        warrantyTerms = "2 years",
        notes = "line1\nline2, with \"quotes\"",
        createdAt = 111L,
        updatedAt = 222L
    )

    private val categories = mapOf(2L to "Electronics")

    @Test
    fun `csv escaping follows RFC 4180 quoting`() {
        assertEquals("plain", AssetExport.escapeCsvField("plain"))
        assertEquals("\"a,b\"", AssetExport.escapeCsvField("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", AssetExport.escapeCsvField("say \"hi\""))
        assertEquals("\"a\nb\"", AssetExport.escapeCsvField("a\nb"))
        assertEquals("\"a\rb\"", AssetExport.escapeCsvField("a\rb"))
    }

    @Test
    fun `csv export has fixed header and escaped rows with ISO dates`() {
        val csv = AssetExport.toCsv(listOf(asset()), categories, zone)
        val lines = csv.trimEnd('\r', '\n').split("\r\n")

        assertEquals(2, lines.size)
        assertEquals(AssetExport.CSV_COLUMNS.joinToString(","), lines[0])
        assertTrue(lines[1].contains("\"Washer, \"\"Pro\"\" \nXL\""))
        assertTrue(lines[1].contains("2026-01-02"))
        assertTrue(lines[1].contains("499.5"))
        assertTrue(lines[1].contains("\"line1\nline2, with \"\"quotes\"\"\""))
        assertTrue(csv.endsWith("\r\n"))
    }

    @Test
    fun `csv export of empty list is header only`() {
        val csv = AssetExport.toCsv(emptyList(), emptyMap(), zone)
        assertEquals(AssetExport.CSV_COLUMNS.joinToString(",") + "\r\n", csv)
    }

    @Test
    fun `json export schema round trips through the JSON parser`() {
        val json = AssetExport.toJson(listOf(asset()), categories, 123L, zone)

        assertTrue(json.contains("\"schema\": \"assetguard-assets\""))
        assertTrue(json.contains("\"schemaVersion\": 1"))
        assertTrue(json.contains("\"exportedAt\": 123"))

        val parsed = MiniJson.parse(json) as Map<*, *>
        assertEquals("assetguard-assets", parsed["schema"])
        assertEquals(1L, parsed["schemaVersion"])
        val assets = parsed["assets"] as List<*>
        assertEquals(1, assets.size)
        val first = assets[0] as Map<*, *>
        assertEquals(7L, first["id"])
        assertEquals("Washer, \"Pro\" \nXL", first["name"])
        assertEquals("Brand\\Co", first["brand"])
        assertEquals("SKU,1", first["sku"])
        assertEquals("Electronics", first["category"])
        assertEquals("2026-01-02", first["purchaseDate"])
        assertEquals(499.5, first["purchasePrice"])
        assertEquals("2027-01-02", first["warrantyEnd"])
        assertEquals(111L, first["createdAt"])
    }

    @Test
    fun `json export writes nulls for missing optional fields`() {
        val bare = Asset(id = 1L, name = "Bare")
        val json = AssetExport.toJson(listOf(bare), emptyMap(), 0L, zone)
        val parsed = MiniJson.parse(json) as Map<*, *>
        val first = (parsed["assets"] as List<*>)[0] as Map<*, *>

        assertEquals(null, first["purchaseDate"])
        assertEquals(null, first["purchasePrice"])
        assertEquals(null, first["currency"])
        assertEquals(null, first["warrantyEnd"])
        assertEquals("", first["category"])
    }

    @Test
    fun `json escaping covers quotes backslashes and control characters`() {
        assertEquals("\"plain\"", MiniJson.quote("plain"))
        assertEquals("\"a\\\"b\"", MiniJson.quote("a\"b"))
        assertEquals("\"a\\\\b\"", MiniJson.quote("a\\b"))
        assertEquals("\"a\\nb\"", MiniJson.quote("a\nb"))
        assertEquals("\"a\\tb\"", MiniJson.quote("a\tb"))
        assertEquals("\"\\u0001\"", MiniJson.quote("\u0001"))
    }

    @Test
    fun `json parser rejects trailing content and unterminated input`() {
        assertTrue(runCatching { MiniJson.parse("{} extra") }.exceptionOrNull() is JsonParseException)
        assertTrue(runCatching { MiniJson.parse("{\"a\": ") }.exceptionOrNull() is JsonParseException)
        assertTrue(runCatching { MiniJson.parse("[1,") }.exceptionOrNull() is JsonParseException)
        assertEquals("ok", MiniJson.parse("  \"ok\"  "))
    }
}
