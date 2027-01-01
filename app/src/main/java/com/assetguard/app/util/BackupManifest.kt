package com.assetguard.app.util

import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Category
import com.assetguard.app.data.local.Event
import com.assetguard.app.data.local.Reminder
import java.io.InputStream
import java.security.MessageDigest

/** Clean, user-presentable rejection of an invalid/corrupt backup. */
class BackupException(message: String) : Exception(message)

/** One payload file inside the backup ZIP, with its integrity checksum. */
data class BackupFileEntry(
    val path: String,
    val sha256: String,
    val sizeBytes: Long
)

/**
 * ZIP manifest (stored as `manifest.json` inside the backup). A sibling
 * `manifest.sha256` entry holds the SHA-256 of the manifest bytes themselves
 * so the manifest is protected without self-hashing.
 */
data class BackupManifest(
    val format: String = BackupManifestCodec.FORMAT,
    val schemaVersion: Int = BackupManifestCodec.SCHEMA_VERSION,
    val databaseVersion: Int = BackupManifestCodec.DATABASE_VERSION,
    val createdAt: Long,
    val includesFiles: Boolean,
    val files: List<BackupFileEntry>,
    val categoryCount: Int,
    val assetCount: Int,
    val documentCount: Int,
    val reminderCount: Int,
    val eventCount: Int
)

/** Document row inside `data.json`; file payloads are referenced by ZIP path. */
data class BackupDocument(
    val id: Long,
    val assetId: Long,
    val type: String,
    val label: String,
    val createdAt: Long,
    val filePath: String?,
    val thumbnailPath: String?,
    val fileName: String
)

/** Full Room snapshot stored as `data.json` inside the backup ZIP. */
data class BackupPayload(
    val categories: List<Category>,
    val assets: List<Asset>,
    val documents: List<BackupDocument>,
    val reminders: List<Reminder>,
    val events: List<Event>
)

object BackupManifestCodec {
    const val FORMAT = "assetguard-backup"
    const val SCHEMA_VERSION = 1
    const val DATABASE_VERSION = 1
    const val MANIFEST_FILE = "manifest.json"
    const val CHECKSUM_FILE = "manifest.sha256"
    const val DATA_FILE = "data.json"
    const val FILES_DIR = "files/"

    private val SHA256_PATTERN = Regex("^[0-9a-f]{64}$")

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()

    fun sha256Hex(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().toHexString()
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xFF) }

    fun serialize(manifest: BackupManifest): String {
        val out = StringBuilder()
        out.append("{\n")
        out.append("  \"format\": ").append(MiniJson.quote(manifest.format)).append(",\n")
        out.append("  \"schemaVersion\": ").append(manifest.schemaVersion).append(",\n")
        out.append("  \"databaseVersion\": ").append(manifest.databaseVersion).append(",\n")
        out.append("  \"createdAt\": ").append(manifest.createdAt).append(",\n")
        out.append("  \"includesFiles\": ").append(manifest.includesFiles).append(",\n")
        out.append("  \"counts\": {")
            .append("\"categories\": ").append(manifest.categoryCount).append(", ")
            .append("\"assets\": ").append(manifest.assetCount).append(", ")
            .append("\"documents\": ").append(manifest.documentCount).append(", ")
            .append("\"reminders\": ").append(manifest.reminderCount).append(", ")
            .append("\"events\": ").append(manifest.eventCount)
            .append("},\n")
        out.append("  \"files\": [")
        manifest.files.forEachIndexed { index, entry ->
            if (index > 0) out.append(",")
            out.append("\n    ")
                .append("{\"path\": ").append(MiniJson.quote(entry.path))
                .append(", \"sha256\": ").append(MiniJson.quote(entry.sha256))
                .append(", \"sizeBytes\": ").append(entry.sizeBytes)
                .append("}")
        }
        if (manifest.files.isNotEmpty()) out.append("\n  ")
        out.append("]\n}")
        return out.toString()
    }

    fun parse(text: String): BackupManifest {
        val root = try {
            MiniJson.parse(text)
        } catch (e: JsonParseException) {
            throw BackupException("Backup manifest is not valid JSON: ${e.message}")
        }
        val obj = root as? Map<*, *>
            ?: throw BackupException("Backup manifest must be a JSON object")

        val format = obj.requireString("format")
        if (format != FORMAT) {
            throw BackupException("Unsupported backup format '$format' (expected '$FORMAT')")
        }
        val schemaVersion = obj.requireLong("schemaVersion").toIntChecked("schemaVersion")
        if (schemaVersion != SCHEMA_VERSION) {
            throw BackupException("Unsupported backup schema version $schemaVersion")
        }
        val databaseVersion = obj.requireLong("databaseVersion").toIntChecked("databaseVersion")
        if (databaseVersion != DATABASE_VERSION) {
            throw BackupException("Unsupported backup database version $databaseVersion")
        }
        val createdAt = obj.requireLong("createdAt")
        val includesFiles = obj.requireBoolean("includesFiles")

        val counts = obj["counts"] as? Map<*, *>
            ?: throw BackupException("Backup manifest is missing the counts object")
        val filesRaw = obj["files"] as? List<*>
            ?: throw BackupException("Backup manifest is missing the files array")
        val files = filesRaw.map { raw ->
            val entryObj = raw as? Map<*, *>
                ?: throw BackupException("Backup file entry must be an object")
            val path = entryObj.requireString("path")
            requireSafeZipPath(path)
            val sha = entryObj.requireString("sha256").lowercase()
            if (!SHA256_PATTERN.matches(sha)) {
                throw BackupException("File entry '$path' has an invalid SHA-256 checksum")
            }
            val size = entryObj.requireLong("sizeBytes")
            if (size < 0L) throw BackupException("File entry '$path' has a negative size")
            BackupFileEntry(path = path, sha256 = sha, sizeBytes = size)
        }
        val seenPaths = HashSet<String>()
        for (entry in files) {
            if (!seenPaths.add(entry.path)) {
                throw BackupException("Duplicate file entry '${entry.path}' in backup manifest")
            }
        }
        if (DATA_FILE !in seenPaths) {
            throw BackupException("Backup manifest does not list $DATA_FILE")
        }
        return BackupManifest(
            format = format,
            schemaVersion = schemaVersion,
            databaseVersion = databaseVersion,
            createdAt = createdAt,
            includesFiles = includesFiles,
            files = files,
            categoryCount = counts.requireCount("categories"),
            assetCount = counts.requireCount("assets"),
            documentCount = counts.requireCount("documents"),
            reminderCount = counts.requireCount("reminders"),
            eventCount = counts.requireCount("events")
        )
    }

    /** True when [checksumFileText] (the `manifest.sha256` entry) matches [manifestBytes]. */
    fun manifestChecksumMatches(manifestBytes: ByteArray, checksumFileText: String): Boolean {
        val expected = checksumFileText.trim().split(Regex("\\s+")).firstOrNull()?.lowercase()
        return expected != null && expected == sha256Hex(manifestBytes)
    }

    fun verifyManifestChecksum(manifestBytes: ByteArray, checksumFileText: String) {
        if (!manifestChecksumMatches(manifestBytes, checksumFileText)) {
            throw BackupException("Backup manifest checksum mismatch; the file may be corrupted")
        }
    }

    /** Verifies every manifest-listed payload byte array (size + SHA-256). */
    fun verifyFiles(manifest: BackupManifest, payloads: Map<String, ByteArray>) {
        val manifestPaths = manifest.files.map { it.path }.toSet()
        for (path in payloads.keys) {
            if (path !in manifestPaths) {
                throw BackupException("Unexpected file '$path' in backup archive")
            }
        }
        for (entry in manifest.files) {
            val bytes = payloads[entry.path]
                ?: throw BackupException("Backup is missing file '${entry.path}'")
            if (bytes.size.toLong() != entry.sizeBytes) {
                throw BackupException("File '${entry.path}' has an unexpected size")
            }
            if (sha256Hex(bytes) != entry.sha256) {
                throw BackupException("Checksum mismatch for file '${entry.path}'")
            }
        }
    }

    /**
     * Backup ZIP paths must stay inside the archive: either [DATA_FILE] or a
     * payload below [FILES_DIR], with no traversal, absolutes, or backslashes.
     */
    fun requireSafeZipPath(path: String) {
        val safe = path == DATA_FILE ||
            (path.startsWith(FILES_DIR) && path.length > FILES_DIR.length)
        if (!safe || path.contains('\\') || path.startsWith("/") ||
            path.split('/').any { it == ".." || it.isEmpty() }
        ) {
            throw BackupException("Unsafe file path '$path' in backup archive")
        }
    }
}

/** Serialization for the `data.json` Room snapshot inside a backup. */
object BackupPayloadCodec {

    fun toJson(payload: BackupPayload): String {
        val out = StringBuilder()
        out.append("{\n")
        out.append("  \"categories\": [")
        payload.categories.forEachIndexed { index, c ->
            if (index > 0) out.append(",")
            out.append("\n    {\"id\": ").append(c.id)
                .append(", \"name\": ").append(MiniJson.quote(c.name))
                .append(", \"isSystem\": ").append(c.isSystem)
                .append(", \"createdAt\": ").append(c.createdAt)
                .append("}")
        }
        if (payload.categories.isNotEmpty()) out.append("\n  ")
        out.append("],\n")

        out.append("  \"assets\": [")
        payload.assets.forEachIndexed { index, a ->
            if (index > 0) out.append(",")
            out.append("\n    {\"id\": ").append(a.id)
                .append(", \"name\": ").append(MiniJson.quote(a.name))
                .append(", \"brand\": ").append(MiniJson.quote(a.brand))
                .append(", \"model\": ").append(MiniJson.quote(a.model))
                .append(", \"serialNumber\": ").append(MiniJson.quote(a.serialNumber))
                .append(", \"sku\": ").append(MiniJson.quote(a.sku))
                .append(", \"categoryId\": ").append(a.categoryId)
                .append(", \"purchaseDate\": ").append(a.purchaseDate?.toString() ?: "null")
                .append(", \"purchasePrice\": ")
                .append(a.purchasePrice?.takeIf { it.isFinite() }?.toString() ?: "null")
                .append(", \"currency\": ")
                .append(a.currency?.let { MiniJson.quote(it) } ?: "null")
                .append(", \"retailer\": ").append(MiniJson.quote(a.retailer))
                .append(", \"quantity\": ").append(a.quantity)
                .append(", \"warrantyStart\": ").append(a.warrantyStart?.toString() ?: "null")
                .append(", \"warrantyEnd\": ").append(a.warrantyEnd?.toString() ?: "null")
                .append(", \"warrantyProvider\": ").append(MiniJson.quote(a.warrantyProvider))
                .append(", \"warrantyTerms\": ").append(MiniJson.quote(a.warrantyTerms))
                .append(", \"notes\": ").append(MiniJson.quote(a.notes))
                .append(", \"createdAt\": ").append(a.createdAt)
                .append(", \"updatedAt\": ").append(a.updatedAt)
                .append("}")
        }
        if (payload.assets.isNotEmpty()) out.append("\n  ")
        out.append("],\n")

        out.append("  \"documents\": [")
        payload.documents.forEachIndexed { index, d ->
            if (index > 0) out.append(",")
            out.append("\n    {\"id\": ").append(d.id)
                .append(", \"assetId\": ").append(d.assetId)
                .append(", \"type\": ").append(MiniJson.quote(d.type))
                .append(", \"label\": ").append(MiniJson.quote(d.label))
                .append(", \"createdAt\": ").append(d.createdAt)
                .append(", \"filePath\": ")
                .append(d.filePath?.let { MiniJson.quote(it) } ?: "null")
                .append(", \"thumbnailPath\": ")
                .append(d.thumbnailPath?.let { MiniJson.quote(it) } ?: "null")
                .append(", \"fileName\": ").append(MiniJson.quote(d.fileName))
                .append("}")
        }
        if (payload.documents.isNotEmpty()) out.append("\n  ")
        out.append("],\n")

        out.append("  \"reminders\": [")
        payload.reminders.forEachIndexed { index, r ->
            if (index > 0) out.append(",")
            out.append("\n    {\"id\": ").append(r.id)
                .append(", \"assetId\": ").append(r.assetId)
                .append(", \"title\": ").append(MiniJson.quote(r.title))
                .append(", \"dueAt\": ").append(r.dueAt)
                .append(", \"rule\": ").append(MiniJson.quote(r.rule))
                .append(", \"status\": ").append(MiniJson.quote(r.status))
                .append(", \"channel\": ").append(MiniJson.quote(r.channel))
                .append(", \"createdAt\": ").append(r.createdAt)
                .append(", \"updatedAt\": ").append(r.updatedAt)
                .append("}")
        }
        if (payload.reminders.isNotEmpty()) out.append("\n  ")
        out.append("],\n")

        out.append("  \"events\": [")
        payload.events.forEachIndexed { index, e ->
            if (index > 0) out.append(",")
            out.append("\n    {\"id\": ").append(e.id)
                .append(", \"assetId\": ").append(e.assetId)
                .append(", \"type\": ").append(MiniJson.quote(e.type))
                .append(", \"message\": ").append(MiniJson.quote(e.message))
                .append(", \"createdAt\": ").append(e.createdAt)
                .append("}")
        }
        if (payload.events.isNotEmpty()) out.append("\n  ")
        out.append("]\n}")
        return out.toString()
    }

    fun parse(text: String): BackupPayload {
        val root = try {
            MiniJson.parse(text)
        } catch (e: JsonParseException) {
            throw BackupException("Backup data is not valid JSON: ${e.message}")
        }
        val obj = root as? Map<*, *>
            ?: throw BackupException("Backup data must be a JSON object")

        val categories = obj.requireArray("categories").map { raw ->
            val o = raw.requireObject()
            Category(
                id = o.requireLong("id"),
                name = o.requireString("name"),
                isSystem = o.requireBoolean("isSystem"),
                createdAt = o.requireLong("createdAt")
            )
        }
        val assets = obj.requireArray("assets").map { raw ->
            val o = raw.requireObject()
            Asset(
                id = o.requireLong("id"),
                name = o.requireString("name"),
                brand = o.requireString("brand"),
                model = o.requireString("model"),
                serialNumber = o.requireString("serialNumber"),
                sku = o.requireString("sku"),
                categoryId = o.requireLong("categoryId"),
                purchaseDate = o.optionalLong("purchaseDate"),
                purchasePrice = o.optionalDouble("purchasePrice"),
                currency = o.optionalString("currency"),
                retailer = o.requireString("retailer"),
                quantity = o.requireLong("quantity").toIntChecked("quantity"),
                warrantyStart = o.optionalLong("warrantyStart"),
                warrantyEnd = o.optionalLong("warrantyEnd"),
                warrantyProvider = o.requireString("warrantyProvider"),
                warrantyTerms = o.requireString("warrantyTerms"),
                notes = o.requireString("notes"),
                createdAt = o.requireLong("createdAt"),
                updatedAt = o.requireLong("updatedAt")
            )
        }
        val documents = obj.requireArray("documents").map { raw ->
            val o = raw.requireObject()
            val filePath = o.optionalString("filePath")
            val thumbnailPath = o.optionalString("thumbnailPath")
            filePath?.let { BackupManifestCodec.requireSafeZipPath(it) }
            thumbnailPath?.let { BackupManifestCodec.requireSafeZipPath(it) }
            BackupDocument(
                id = o.requireLong("id"),
                assetId = o.requireLong("assetId"),
                type = o.requireString("type"),
                label = o.requireString("label"),
                createdAt = o.requireLong("createdAt"),
                filePath = filePath,
                thumbnailPath = thumbnailPath,
                fileName = o.requireString("fileName")
            )
        }
        val reminders = obj.requireArray("reminders").map { raw ->
            val o = raw.requireObject()
            Reminder(
                id = o.requireLong("id"),
                assetId = o.requireLong("assetId"),
                title = o.requireString("title"),
                dueAt = o.requireLong("dueAt"),
                rule = o.requireString("rule"),
                status = o.requireString("status"),
                channel = o.requireString("channel"),
                createdAt = o.requireLong("createdAt"),
                updatedAt = o.requireLong("updatedAt")
            )
        }
        val events = obj.requireArray("events").map { raw ->
            val o = raw.requireObject()
            Event(
                id = o.requireLong("id"),
                assetId = o.requireLong("assetId"),
                type = o.requireString("type"),
                message = o.requireString("message"),
                createdAt = o.requireLong("createdAt")
            )
        }
        return BackupPayload(
            categories = categories,
            assets = assets,
            documents = documents,
            reminders = reminders,
            events = events
        )
    }
}

/**
 * Structural validation of a parsed backup + manifest pair. Runs entirely
 * before any database write in the restore flow.
 */
object BackupPayloadValidator {

    fun validate(manifest: BackupManifest, payload: BackupPayload) {
        if (manifest.categoryCount != payload.categories.size ||
            manifest.assetCount != payload.assets.size ||
            manifest.documentCount != payload.documents.size ||
            manifest.reminderCount != payload.reminders.size ||
            manifest.eventCount != payload.events.size
        ) {
            throw BackupException("Backup record counts do not match the manifest")
        }
        val categoryIds = payload.categories.map { it.id }
        requireUniquePositive(categoryIds, "category")
        val assetIds = payload.assets.map { it.id }
        requireUniquePositive(assetIds, "asset")
        requireUniquePositive(payload.documents.map { it.id }, "document")
        requireUniquePositive(payload.reminders.map { it.id }, "reminder")
        requireUniquePositive(payload.events.map { it.id }, "event")

        val categoryIdSet = categoryIds.toSet()
        for (asset in payload.assets) {
            if (asset.categoryId !in categoryIdSet) {
                throw BackupException(
                    "Asset ${asset.id} references missing category ${asset.categoryId}"
                )
            }
        }
        val assetIdSet = assetIds.toSet()
        for (document in payload.documents) {
            if (document.assetId !in assetIdSet) {
                throw BackupException(
                    "Document ${document.id} references missing asset ${document.assetId}"
                )
            }
        }
        for (reminder in payload.reminders) {
            if (reminder.assetId !in assetIdSet) {
                throw BackupException(
                    "Reminder ${reminder.id} references missing asset ${reminder.assetId}"
                )
            }
        }
        for (event in payload.events) {
            if (event.assetId !in assetIdSet) {
                throw BackupException(
                    "Event ${event.id} references missing asset ${event.assetId}"
                )
            }
        }

        val manifestPaths = manifest.files.map { it.path }.toSet()
        for (document in payload.documents) {
            val filePath = document.filePath
            val thumbnailPath = document.thumbnailPath
            if (!manifest.includesFiles && (filePath != null || thumbnailPath != null)) {
                throw BackupException(
                    "Document ${document.id} references files, but this backup excludes files"
                )
            }
            if (filePath != null && filePath !in manifestPaths) {
                throw BackupException("Document ${document.id} file is missing from the backup")
            }
            if (thumbnailPath != null && thumbnailPath !in manifestPaths) {
                throw BackupException("Document ${document.id} thumbnail is missing from the backup")
            }
        }
    }

    private fun requireUniquePositive(ids: List<Long>, label: String) {
        if (ids.any { it <= 0L }) {
            throw BackupException("Backup contains a $label with a non-positive id")
        }
        if (ids.size != ids.toSet().size) {
            throw BackupException("Backup contains duplicate $label ids")
        }
    }
}

// --- Shared JSON object extraction helpers (fail with BackupException) ---

internal fun Map<*, *>.requireString(key: String): String {
    val value = this[key] ?: throw BackupException("Missing required field '$key'")
    return value as? String ?: throw BackupException("Field '$key' must be a string")
}

internal fun Map<*, *>.optionalString(key: String): String? {
    val value = this[key] ?: return null
    return value as? String ?: throw BackupException("Field '$key' must be a string or null")
}

internal fun Map<*, *>.requireBoolean(key: String): Boolean {
    val value = this[key] ?: throw BackupException("Missing required field '$key'")
    return value as? Boolean ?: throw BackupException("Field '$key' must be a boolean")
}

internal fun Map<*, *>.requireLong(key: String): Long {
    val value = this[key] ?: throw BackupException("Missing required field '$key'")
    return when (value) {
        is Long -> value
        is Double -> {
            if (value.isFinite() && value % 1.0 == 0.0) value.toLong()
            else throw BackupException("Field '$key' must be an integer")
        }
        else -> throw BackupException("Field '$key' must be a number")
    }
}

internal fun Map<*, *>.optionalLong(key: String): Long? {
    if (!containsKey(key) || this[key] == null) return null
    return requireLong(key)
}

internal fun Map<*, *>.optionalDouble(key: String): Double? {
    val value = this[key] ?: return null
    return when (value) {
        is Long -> value.toDouble()
        is Double -> value
        else -> throw BackupException("Field '$key' must be a number or null")
    }
}

internal fun Map<*, *>.requireArray(key: String): List<*> {
    val value = this[key] ?: throw BackupException("Missing required field '$key'")
    return value as? List<*> ?: throw BackupException("Field '$key' must be an array")
}

internal fun Any?.requireObject(): Map<*, *> =
    this as? Map<*, *> ?: throw BackupException("Expected a JSON object")

internal fun Map<*, *>.requireCount(key: String): Int =
    requireLong(key).toIntChecked(key).also {
        if (it < 0) throw BackupException("Count '$key' must not be negative")
    }

internal fun Long.toIntChecked(field: String): Int {
    if (this < Int.MIN_VALUE || this > Int.MAX_VALUE) {
        throw BackupException("Field '$field' is out of range")
    }
    return toInt()
}
