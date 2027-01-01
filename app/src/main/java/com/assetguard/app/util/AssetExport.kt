package com.assetguard.app.util

import com.assetguard.app.data.local.Asset
import java.time.ZoneId

/**
 * Pure CSV/JSON serialization for the S-AST-10 asset-list export.
 * No Android APIs are used, so escaping and schema output are JVM tested.
 */
object AssetExport {

    const val JSON_SCHEMA = "assetguard-assets"
    const val JSON_SCHEMA_VERSION = 1

    val CSV_COLUMNS: List<String> = listOf(
        "id", "name", "brand", "model", "serial_number", "sku", "category",
        "purchase_date", "purchase_price", "currency", "retailer", "quantity",
        "warranty_start", "warranty_end", "warranty_provider", "warranty_terms",
        "notes"
    )

    /** RFC 4180 field escaping: quote when needed and double embedded quotes. */
    fun escapeCsvField(value: String): String {
        val needsQuoting = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuoting) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    fun toCsv(
        assets: List<Asset>,
        categoryNames: Map<Long, String>,
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val out = StringBuilder()
        out.append(CSV_COLUMNS.joinToString(","))
        out.append("\r\n")
        for (asset in assets) {
            val fields = listOf(
                asset.id.toString(),
                asset.name,
                asset.brand,
                asset.model,
                asset.serialNumber,
                asset.sku,
                categoryNames[asset.categoryId].orEmpty(),
                isoDate(asset.purchaseDate, zone),
                asset.purchasePrice?.takeIf { it.isFinite() }?.toString().orEmpty(),
                asset.currency.orEmpty(),
                asset.retailer,
                asset.quantity.toString(),
                isoDate(asset.warrantyStart, zone),
                isoDate(asset.warrantyEnd, zone),
                asset.warrantyProvider,
                asset.warrantyTerms,
                asset.notes
            )
            out.append(fields.joinToString(",") { escapeCsvField(it) })
            out.append("\r\n")
        }
        return out.toString()
    }

    fun toJson(
        assets: List<Asset>,
        categoryNames: Map<Long, String>,
        exportedAtEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val out = StringBuilder()
        out.append("{\n")
        out.append("  \"schema\": ").append(MiniJson.quote(JSON_SCHEMA)).append(",\n")
        out.append("  \"schemaVersion\": ").append(JSON_SCHEMA_VERSION).append(",\n")
        out.append("  \"exportedAt\": ").append(exportedAtEpochMillis).append(",\n")
        out.append("  \"assets\": [")
        assets.forEachIndexed { index, asset ->
            if (index > 0) out.append(",")
            out.append("\n    ")
            out.append(assetToJsonObject(asset, categoryNames, zone))
        }
        if (assets.isNotEmpty()) out.append("\n  ")
        out.append("]\n")
        out.append("}")
        return out.toString()
    }

    private fun assetToJsonObject(
        asset: Asset,
        categoryNames: Map<Long, String>,
        zone: ZoneId
    ): String {
        fun stringField(name: String, value: String): String =
            "\"$name\": ${MiniJson.quote(value)}"

        fun nullableDateField(name: String, epochMillis: Long?): String {
            val date = epochMillis?.let { FormatUtils.fromEpoch(it, zone) }
            return "\"$name\": ${date?.let { MiniJson.quote(it.toString()) } ?: "null"}"
        }

        val price = asset.purchasePrice?.takeIf { it.isFinite() }
        val fields = listOf(
            "\"id\": ${asset.id}",
            stringField("name", asset.name),
            stringField("brand", asset.brand),
            stringField("model", asset.model),
            stringField("serialNumber", asset.serialNumber),
            stringField("sku", asset.sku),
            "\"categoryId\": ${asset.categoryId}",
            stringField("category", categoryNames[asset.categoryId].orEmpty()),
            nullableDateField("purchaseDate", asset.purchaseDate),
            "\"purchasePrice\": ${price?.toString() ?: "null"}",
            "\"currency\": ${asset.currency?.let { MiniJson.quote(it) } ?: "null"}",
            stringField("retailer", asset.retailer),
            "\"quantity\": ${asset.quantity}",
            nullableDateField("warrantyStart", asset.warrantyStart),
            nullableDateField("warrantyEnd", asset.warrantyEnd),
            stringField("warrantyProvider", asset.warrantyProvider),
            stringField("warrantyTerms", asset.warrantyTerms),
            stringField("notes", asset.notes),
            "\"createdAt\": ${asset.createdAt}",
            "\"updatedAt\": ${asset.updatedAt}"
        )
        return fields.joinToString(prefix = "{", postfix = "}", separator = ", ")
    }

    private fun isoDate(epochMillis: Long?, zone: ZoneId): String {
        if (epochMillis == null) return ""
        return FormatUtils.fromEpoch(epochMillis, zone)?.toString().orEmpty()
    }
}
