package com.assetguard.app.util

import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Category
import com.assetguard.app.data.local.Event
import com.assetguard.app.data.local.Reminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupManifestTest {

    private val sha = "a".repeat(64)

    private fun manifest(
        files: List<BackupFileEntry> = listOf(
            BackupFileEntry(BackupManifestCodec.DATA_FILE, sha, 42L)
        ),
        includesFiles: Boolean = true
    ) = BackupManifest(
        createdAt = 1_700_000_000_000L,
        includesFiles = includesFiles,
        files = files,
        categoryCount = 1,
        assetCount = 1,
        documentCount = 0,
        reminderCount = 0,
        eventCount = 0
    )

    private fun payload(): BackupPayload = BackupPayload(
        categories = listOf(
            Category(id = 1L, name = "Uncategorized", isSystem = true, createdAt = 0L)
        ),
        assets = listOf(
            Asset(
                id = 5L,
                name = "TV \"OLED\", 55\"",
                categoryId = 1L,
                warrantyEnd = 1_800_000_000_000L,
                createdAt = 10L,
                updatedAt = 20L
            )
        ),
        documents = listOf(
            BackupDocument(
                id = 9L,
                assetId = 5L,
                type = "RECEIPT",
                label = "Receipt\nscan",
                createdAt = 30L,
                filePath = "files/doc-9-receipt.jpg",
                thumbnailPath = "files/doc-9-receipt_thumb.jpg",
                fileName = "receipt.jpg"
            )
        ),
        reminders = listOf(
            Reminder(
                id = 3L,
                assetId = 5L,
                title = "Warranty expires in 30 days",
                dueAt = 1_790_000_000_000L,
                rule = "WARRANTY_30D",
                status = "PENDING",
                channel = "LOCAL",
                createdAt = 40L,
                updatedAt = 50L
            )
        ),
        events = listOf(
            Event(id = 4L, assetId = 5L, type = "CREATE", message = "Asset created", createdAt = 60L)
        )
    )

    private fun manifestForPayload(payload: BackupPayload) = BackupManifest(
        createdAt = 1_700_000_000_000L,
        includesFiles = true,
        files = listOf(
            BackupFileEntry(BackupManifestCodec.DATA_FILE, sha, 1L),
            BackupFileEntry("files/doc-9-receipt.jpg", "b".repeat(64), 10L),
            BackupFileEntry("files/doc-9-receipt_thumb.jpg", "c".repeat(64), 5L)
        ),
        categoryCount = payload.categories.size,
        assetCount = payload.assets.size,
        documentCount = payload.documents.size,
        reminderCount = payload.reminders.size,
        eventCount = payload.events.size
    )

    @Test
    fun `manifest serialization round trips through the parser`() {
        val original = manifest(
            files = listOf(
                BackupFileEntry(BackupManifestCodec.DATA_FILE, sha, 123L),
                BackupFileEntry("files/doc-1-a.jpg", "b".repeat(64), 456L)
            )
        )

        val parsed = BackupManifestCodec.parse(BackupManifestCodec.serialize(original))

        assertEquals(original, parsed)
    }

    @Test
    fun `sha256 matches known test vectors`() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            BackupManifestCodec.sha256Hex("abc".toByteArray(Charsets.UTF_8))
        )
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            BackupManifestCodec.sha256Hex(ByteArray(0))
        )
    }

    @Test
    fun `manifest checksum file detects tampering`() {
        val bytes = BackupManifestCodec.serialize(manifest()).toByteArray(Charsets.UTF_8)
        val checksum = BackupManifestCodec.sha256Hex(bytes)

        assertTrue(BackupManifestCodec.manifestChecksumMatches(bytes, "$checksum\n"))
        assertTrue(BackupManifestCodec.manifestChecksumMatches(bytes, "  $checksum  "))
        assertFalse(
            BackupManifestCodec.manifestChecksumMatches(bytes, "0".repeat(64))
        )
        assertFalse(
            BackupManifestCodec.manifestChecksumMatches(
                (String(bytes, Charsets.UTF_8) + " ").toByteArray(Charsets.UTF_8),
                "$checksum\n"
            )
        )
    }

    @Test
    fun `verifyFiles accepts matching payloads and rejects tampered or missing ones`() {
        val dataBytes = "payload".toByteArray(Charsets.UTF_8)
        val entry = BackupFileEntry(
            BackupManifestCodec.DATA_FILE,
            BackupManifestCodec.sha256Hex(dataBytes),
            dataBytes.size.toLong()
        )
        val valid = manifest(files = listOf(entry))

        BackupManifestCodec.verifyFiles(valid, mapOf(BackupManifestCodec.DATA_FILE to dataBytes))

        expectBackupException {
            BackupManifestCodec.verifyFiles(
                valid,
                mapOf(BackupManifestCodec.DATA_FILE to "tampered!".toByteArray())
            )
        }
        expectBackupException {
            BackupManifestCodec.verifyFiles(valid, emptyMap())
        }
        expectBackupException {
            BackupManifestCodec.verifyFiles(
                valid,
                mapOf(
                    BackupManifestCodec.DATA_FILE to dataBytes,
                    "files/extra.bin" to byteArrayOf(1)
                )
            )
        }
    }

    @Test
    fun `manifest parser rejects wrong format version and corrupt json`() {
        expectBackupException {
            BackupManifestCodec.parse(
                BackupManifestCodec.serialize(manifest()).replace("assetguard-backup", "other")
            )
        }
        expectBackupException {
            BackupManifestCodec.parse(
                BackupManifestCodec.serialize(manifest()).replace("\"schemaVersion\": 1", "\"schemaVersion\": 2")
            )
        }
        expectBackupException { BackupManifestCodec.parse("{not json") }
        expectBackupException { BackupManifestCodec.parse("[]") }
    }

    @Test
    fun `manifest parser rejects unsafe paths duplicate paths and bad checksums`() {
        expectBackupException {
            BackupManifestCodec.parse(
                BackupManifestCodec.serialize(
                    manifest(files = listOf(BackupFileEntry("../evil.bin", sha, 1L)))
                )
            )
        }
        expectBackupException {
            BackupManifestCodec.parse(
                BackupManifestCodec.serialize(
                    manifest(
                        files = listOf(
                            BackupFileEntry(BackupManifestCodec.DATA_FILE, sha, 1L),
                            BackupFileEntry(BackupManifestCodec.DATA_FILE, sha, 1L)
                        )
                    )
                )
            )
        }
        expectBackupException {
            BackupManifestCodec.parse(
                BackupManifestCodec.serialize(
                    manifest(files = listOf(BackupFileEntry(BackupManifestCodec.DATA_FILE, "xyz", 1L)))
                )
            )
        }
        expectBackupException {
            BackupManifestCodec.parse(
                BackupManifestCodec.serialize(
                    manifest(files = listOf(BackupFileEntry("files/ok.bin", sha, 1L)))
                )
            )
        }
    }

    @Test
    fun `payload serialization round trips exactly`() {
        val original = payload()

        val parsed = BackupPayloadCodec.parse(BackupPayloadCodec.toJson(original))

        assertEquals(original, parsed)
    }

    @Test
    fun `payload parser rejects corrupt json and unsafe document paths`() {
        val json = BackupPayloadCodec.toJson(payload())

        expectBackupException { BackupPayloadCodec.parse(json.dropLast(10)) }
        expectBackupException {
            BackupPayloadCodec.parse(json.replace("files/doc-9-receipt.jpg", "../escape.jpg"))
        }
        expectBackupException {
            BackupPayloadCodec.parse(json.replace("\"assetId\": 5", "\"assetId\": \"five\""))
        }
    }

    @Test
    fun `validator accepts a consistent payload manifest pair`() {
        val data = payload()
        BackupPayloadValidator.validate(manifestForPayload(data), data)
    }

    @Test
    fun `validator rejects count mismatch dangling references and missing files`() {
        val data = payload()
        val goodManifest = manifestForPayload(data)

        expectBackupException {
            BackupPayloadValidator.validate(
                goodManifest.copy(assetCount = 99),
                data
            )
        }
        expectBackupException {
            val broken = data.copy(
                assets = data.assets.map { it.copy(categoryId = 999L) }
            )
            BackupPayloadValidator.validate(goodManifest, broken)
        }
        expectBackupException {
            val broken = data.copy(
                documents = data.documents.map {
                    it.copy(filePath = "files/doc-9-missing.jpg")
                }
            )
            BackupPayloadValidator.validate(goodManifest, broken)
        }
        expectBackupException {
            val broken = data.copy(
                reminders = data.reminders.map { it.copy(assetId = 12345L) }
            )
            BackupPayloadValidator.validate(goodManifest, broken)
        }
        expectBackupException {
            BackupPayloadValidator.validate(
                goodManifest.copy(includesFiles = false),
                data
            )
        }
    }

    @Test
    fun `validator rejects duplicate ids`() {
        val data = payload()
        val duplicateAsset = data.copy(assets = data.assets + data.assets.first())

        expectBackupException {
            BackupPayloadValidator.validate(
                manifestForPayload(data).copy(assetCount = 2),
                duplicateAsset
            )
        }
    }

    private fun expectBackupException(block: () -> Unit) {
        try {
            block()
            fail("Expected BackupException")
        } catch (e: BackupException) {
            assertTrue(e.message.isNullOrBlank().not())
        }
    }
}
