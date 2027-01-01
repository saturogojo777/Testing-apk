package com.assetguard.app.data.backup

import android.content.Context
import android.net.Uri
import com.assetguard.app.data.local.AssetGuardRepository
import com.assetguard.app.data.local.DocumentStore
import com.assetguard.app.util.BackupDocument
import com.assetguard.app.util.BackupException
import com.assetguard.app.util.BackupManifest
import com.assetguard.app.util.BackupManifestCodec
import com.assetguard.app.util.BackupFileEntry
import com.assetguard.app.util.BackupPayload
import com.assetguard.app.util.BackupPayloadCodec
import com.assetguard.app.util.BackupPayloadValidator
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BackupExportResult(
    val assetCount: Int,
    val documentCount: Int,
    val fileCount: Int
)

/**
 * Verified restore preview. [stagedFiles] maps ZIP entry paths to extracted
 * staging files; call [cleanup] when the restore is applied or abandoned.
 */
class BackupInspection(
    val manifest: BackupManifest,
    val payload: BackupPayload,
    val stagedFiles: Map<String, File>,
    private val stagingDir: File
) {
    fun cleanup() {
        stagingDir.deleteRecursively()
    }
}

/**
 * SAF-backed local backup & restore (S-SET-02/03).
 *
 * Export writes a ZIP containing `data.json` (full Room snapshot),
 * `manifest.json`, `manifest.sha256`, and the referenced private document
 * files under `files/`. Restore copies the chosen archive to a temp file,
 * verifies the manifest checksum, schema, record structure, and every
 * payload SHA-256 from the random-access [ZipFile] — all before any Room
 * write — then applies a stable-id upsert transaction, which makes repeated
 * restores idempotent (no duplicate records or files).
 */
class BackupService(
    context: Context,
    private val documentStore: DocumentStore,
    private val repository: AssetGuardRepository
) {
    private val appContext = context.applicationContext

    suspend fun exportBackup(uri: Uri, includeFiles: Boolean): BackupExportResult =
        withContext(Dispatchers.IO) {
            val categories = repository.listCategories()
            val assets = repository.listAssets()
            val documents = repository.listAllDocuments()
            val reminders = repository.listAllReminders()
            val events = repository.listAllEvents()

            val fileEntries = mutableListOf<BackupFileEntry>()
            val sourceByEntry = mutableMapOf<String, File>()
            val backupDocuments = documents.map { document ->
                val source = File(document.uri)
                var filePath: String? = null
                var thumbnailPath: String? = null
                if (includeFiles && source.isFile) {
                    filePath = entryPath(document.id, source.name)
                    fileEntries += hashFileEntry(filePath, source)
                    sourceByEntry[filePath] = source
                    documentStore.thumbnailFor(document.uri)?.let { thumbUri ->
                        val thumb = File(thumbUri)
                        if (thumb.isFile) {
                            thumbnailPath = entryPath(document.id, thumb.name)
                            fileEntries += hashFileEntry(thumbnailPath!!, thumb)
                            sourceByEntry[thumbnailPath!!] = thumb
                        }
                    }
                }
                BackupDocument(
                    id = document.id,
                    assetId = document.assetId,
                    type = document.type,
                    label = document.label,
                    createdAt = document.createdAt,
                    filePath = filePath,
                    thumbnailPath = thumbnailPath,
                    fileName = DocumentStore.sanitizeFileName(source.name)
                )
            }

            val payload = BackupPayload(
                categories = categories,
                assets = assets,
                documents = backupDocuments,
                reminders = reminders,
                events = events
            )
            val dataBytes = BackupPayloadCodec.toJson(payload).toByteArray(Charsets.UTF_8)
            val manifest = BackupManifest(
                createdAt = System.currentTimeMillis(),
                includesFiles = includeFiles,
                files = listOf(
                    BackupFileEntry(
                        path = BackupManifestCodec.DATA_FILE,
                        sha256 = BackupManifestCodec.sha256Hex(dataBytes),
                        sizeBytes = dataBytes.size.toLong()
                    )
                ) + fileEntries,
                categoryCount = categories.size,
                assetCount = assets.size,
                documentCount = documents.size,
                reminderCount = reminders.size,
                eventCount = events.size
            )
            val manifestBytes =
                BackupManifestCodec.serialize(manifest).toByteArray(Charsets.UTF_8)
            val manifestChecksum = BackupManifestCodec.sha256Hex(manifestBytes)

            val output = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: throw BackupException("Unable to open the chosen backup destination")
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry(BackupManifestCodec.MANIFEST_FILE))
                zip.write(manifestBytes)
                zip.closeEntry()
                zip.putNextEntry(ZipEntry(BackupManifestCodec.CHECKSUM_FILE))
                zip.write((manifestChecksum + "\n").toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                zip.putNextEntry(ZipEntry(BackupManifestCodec.DATA_FILE))
                zip.write(dataBytes)
                zip.closeEntry()
                sourceByEntry.forEach { (path, source) ->
                    zip.putNextEntry(ZipEntry(path))
                    FileInputStream(source).use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            BackupExportResult(
                assetCount = assets.size,
                documentCount = documents.size,
                fileCount = fileEntries.size
            )
        }

    /**
     * Reads and fully verifies a backup archive. Throws [BackupException]
     * with a clean message for corrupt/invalid input; Room is never touched
     * during inspection.
     */
    suspend fun inspectBackup(uri: Uri): BackupInspection = withContext(Dispatchers.IO) {
        val tempSource = File(
            appContext.cacheDir,
            "backup-import-${System.currentTimeMillis()}.zip"
        )
        val stagingDir = File(
            appContext.cacheDir,
            "backup-restore-${System.currentTimeMillis()}"
        ).apply { mkdirs() }
        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw BackupException("Unable to open the chosen backup file")
            input.use { source ->
                FileOutputStream(tempSource).use { out -> source.copyTo(out) }
            }

            ZipFile(tempSource).use { zip ->
                val entryNames = zip.entries().toList()
                    .filter { !it.isDirectory }
                    .map { it.name }
                    .toSet()

                val manifestBytes = readEntryBytes(zip, BackupManifestCodec.MANIFEST_FILE)
                    ?: throw BackupException("This file is not an AssetGuard backup (manifest.json missing)")
                val checksumText = readEntryBytes(zip, BackupManifestCodec.CHECKSUM_FILE)
                    ?.toString(Charsets.UTF_8)
                    ?: throw BackupException("Backup checksum file (manifest.sha256) is missing")
                BackupManifestCodec.verifyManifestChecksum(manifestBytes, checksumText)
                val manifest = BackupManifestCodec.parse(
                    manifestBytes.toString(Charsets.UTF_8)
                )

                val allowedNames = manifest.files.map { it.path }.toSet() +
                    BackupManifestCodec.MANIFEST_FILE + BackupManifestCodec.CHECKSUM_FILE
                val unexpected = entryNames - allowedNames
                if (unexpected.isNotEmpty()) {
                    throw BackupException(
                        "Backup archive contains unexpected files: ${unexpected.first()}"
                    )
                }

                val dataEntry = manifest.files.first {
                    it.path == BackupManifestCodec.DATA_FILE
                }
                val dataBytes = readEntryBytes(zip, BackupManifestCodec.DATA_FILE)
                    ?: throw BackupException("Backup data (data.json) is missing")
                if (dataBytes.size.toLong() != dataEntry.sizeBytes ||
                    BackupManifestCodec.sha256Hex(dataBytes) != dataEntry.sha256
                ) {
                    throw BackupException("Backup data checksum mismatch; the file may be corrupted")
                }
                val payload = BackupPayloadCodec.parse(dataBytes.toString(Charsets.UTF_8))
                BackupPayloadValidator.validate(manifest, payload)

                val staged = mutableMapOf<String, File>()
                for (entry in manifest.files) {
                    if (entry.path == BackupManifestCodec.DATA_FILE) continue
                    val zipEntry = zip.getEntry(entry.path)
                        ?: throw BackupException("Backup is missing file '${entry.path}'")
                    val stagedFile = File(stagingDir, "payload-${staged.size}")
                    val digest = java.security.MessageDigest.getInstance("SHA-256")
                    var copied = 0L
                    zip.getInputStream(zipEntry).use { entryInput ->
                        FileOutputStream(stagedFile).use { out ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val read = entryInput.read(buffer)
                                if (read < 0) break
                                digest.update(buffer, 0, read)
                                out.write(buffer, 0, read)
                                copied += read
                            }
                        }
                    }
                    val actualSha = digest.digest()
                        .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xFF) }
                    if (copied != entry.sizeBytes || actualSha != entry.sha256) {
                        throw BackupException(
                            "Checksum mismatch for file '${entry.path}'; the backup may be corrupted"
                        )
                    }
                    staged[entry.path] = stagedFile
                }
                BackupInspection(
                    manifest = manifest,
                    payload = payload,
                    stagedFiles = staged,
                    stagingDir = stagingDir
                )
            }
        } catch (exception: CancellationException) {
            stagingDir.deleteRecursively()
            throw exception
        } catch (exception: BackupException) {
            stagingDir.deleteRecursively()
            throw exception
        } catch (exception: Exception) {
            stagingDir.deleteRecursively()
            throw BackupException(
                "Unable to read this backup file: ${exception.message ?: "invalid ZIP archive"}"
            )
        } finally {
            tempSource.delete()
        }
    }

    /**
     * Applies a previously verified [inspection]. Files are copied to their
     * deterministic private paths first, then Room rows are upserted by
     * stable id in one transaction, so re-restoring never duplicates data.
     */
    suspend fun applyRestore(inspection: BackupInspection) {
        withContext(Dispatchers.IO) {
            try {
                val documentUris = mutableMapOf<Long, String>()
                for (document in inspection.payload.documents) {
                    val filePath = document.filePath
                    if (filePath == null) {
                        documentUris[document.id] = ""
                        continue
                    }
                    val staged = inspection.stagedFiles[filePath]
                        ?: throw BackupException("Missing staged file for document ${document.id}")
                    val destination = documentStore.restoredDocumentFile(
                        document.id,
                        document.fileName.ifBlank { File(filePath).name }
                    )
                    destination.parentFile?.mkdirs()
                    staged.copyTo(destination, overwrite = true)
                    val thumbnailPath = document.thumbnailPath
                    if (thumbnailPath != null) {
                        val stagedThumb = inspection.stagedFiles[thumbnailPath]
                        if (stagedThumb != null) {
                            val thumbDest = documentStore.restoredThumbnailFile(destination)
                            thumbDest.parentFile?.mkdirs()
                            stagedThumb.copyTo(thumbDest, overwrite = true)
                        }
                    }
                    documentUris[document.id] = destination.absolutePath
                }
                repository.restoreBackup(inspection.payload, documentUris)
            } finally {
                inspection.cleanup()
            }
        }
    }

    private fun entryPath(documentId: Long, fileName: String): String =
        "${BackupManifestCodec.FILES_DIR}doc-$documentId-" +
            DocumentStore.sanitizeFileName(fileName)

    private fun hashFileEntry(path: String, source: File): BackupFileEntry {
        val sha = FileInputStream(source).use { input ->
            BackupManifestCodec.sha256Hex(input)
        }
        return BackupFileEntry(path = path, sha256 = sha, sizeBytes = source.length())
    }

    private fun readEntryBytes(zip: ZipFile, name: String): ByteArray? {
        val entry = zip.getEntry(name) ?: return null
        return zip.getInputStream(entry).use { it.readBytes() }
    }
}
