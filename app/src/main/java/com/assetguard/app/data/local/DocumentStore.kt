package com.assetguard.app.data.local

import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.exifinterface.media.ExifInterface
import com.assetguard.app.util.CropMath
import com.assetguard.app.util.ImageSizing
import com.assetguard.app.util.NormalizedRect
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class StoredDocumentFile(
    val uri: String,
    val thumbnailUri: String?,
    val mimeType: String
)

/** Stores attachments below the app-private files directory; Room stores paths, never blobs. */
class DocumentStore(context: Context) {
    private val appContext = context.applicationContext
    private val root = File(appContext.filesDir, "assetguard_documents").apply { mkdirs() }
    private val thumbnailRoot = File(root, "thumbnails").apply { mkdirs() }

    suspend fun importCameraFile(source: File): StoredDocumentFile = withContext(Dispatchers.IO) {
        try {
            compressImage(source)
        } finally {
            // Camera output is a temporary cache file, never a user document.
            source.delete()
        }
    }

    suspend fun importImage(uri: Uri): StoredDocumentFile = withContext(Dispatchers.IO) {
        val temporary = copyToCache(uri)
        try {
            compressImage(temporary)
        } finally {
            temporary.delete()
        }
    }

    suspend fun importDocument(uri: Uri, mimeType: String? = null): StoredDocumentFile {
        val resolvedType = mimeType ?: appContext.contentResolver.getType(uri)
        val name = displayName(uri)
        val isImage = resolvedType?.startsWith("image/") == true ||
            name.substringAfterLast('.', "").lowercase(Locale.ROOT) in imageExtensions
        return if (isImage) {
            importImage(uri)
        } else {
            withContext(Dispatchers.IO) { copyDocument(uri, resolvedType, name) }
        }
    }

    fun thumbnailFor(uri: String): String? {
        val file = File(uri)
        val thumbnail = File(thumbnailRoot, "${file.nameWithoutExtension}_thumb.jpg")
        return thumbnail.takeIf { it.isFile }?.absolutePath
    }

    fun isImage(uri: String): Boolean =
        File(uri).extension.lowercase(Locale.ROOT) in imageExtensions

    /** Deletes only files below our private directory; content URIs are never deleted. */
    fun delete(uri: String) {
        privateFile(uri)?.delete()
        thumbnailFor(uri)?.let { privateFile(it)?.delete() }
    }

    fun delete(document: Document) = delete(document.uri)

    /** App-private directory holding original attachments (used by backup/restore). */
    val storageRoot: File get() = root

    /**
     * Deterministic restored-file location for a backup document. The document
     * id plus a sanitized original name makes re-restoring the same backup
     * overwrite the same path instead of creating duplicates.
     */
    fun restoredDocumentFile(documentId: Long, originalFileName: String): File =
        File(root, "restore_${documentId}_${sanitizeFileName(originalFileName)}")

    /** Thumbnail location that [thumbnailFor] derives from a restored main file. */
    fun restoredThumbnailFile(documentFile: File): File =
        File(thumbnailRoot, "${documentFile.nameWithoutExtension}_thumb.jpg")

    /** Copies a picked image into a temp cache file for the crop step. Caller owns deletion. */
    suspend fun cacheImageFromUri(uri: Uri): File = withContext(Dispatchers.IO) {
        copyToCache(uri)
    }

    /**
     * Phase 6 receipt pipeline: EXIF orientation, user rotation (90° steps),
     * optional normalized crop, then the standard 1600px + thumbnail store.
     * The source temp file is always deleted, mirroring [importCameraFile].
     */
    suspend fun importProcessedImage(
        source: File,
        rotationDegreesCw: Int,
        crop: NormalizedRect?
    ): StoredDocumentFile = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IOException("Unable to decode image")
            }
            val sample = ImageSizing.decoderSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                ImageSizing.MAX_LONG_EDGE
            )
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeFile(source.absolutePath, options)
                ?: throw IOException("Unable to decode image")
            var croppedReference: Bitmap? = null
            var rotatedReference: Bitmap? = null
            var orientedReference: Bitmap? = null
            try {
                val oriented = applyExifRotation(source, decoded)
                orientedReference = oriented
                val rotated = rotateBitmap(oriented, rotationDegreesCw)
                rotatedReference = rotated
                val finalBitmap = if (crop == null || crop == NormalizedRect.FULL) {
                    rotated
                } else {
                    val pixels = CropMath.toPixelRect(crop, rotated.width, rotated.height)
                        ?: throw IOException("Image is too small to crop")
                    Bitmap.createBitmap(
                        rotated, pixels.left, pixels.top, pixels.width, pixels.height
                    ).also { croppedReference = it }
                }
                writeScaledAndThumbnail(finalBitmap)
            } finally {
                if (croppedReference !== null && croppedReference !== rotatedReference) {
                    croppedReference?.recycle()
                }
                if (rotatedReference !== null && rotatedReference !== orientedReference) {
                    rotatedReference?.recycle()
                }
                if (orientedReference !== null && orientedReference !== decoded) {
                    orientedReference?.recycle()
                }
                if (!decoded.isRecycled) decoded.recycle()
            }
        } finally {
            source.delete()
        }
    }

    /**
     * Decodes an EXIF-oriented, optionally rotated preview bitmap for the crop
     * UI. Returns null for missing/undecodable files. Caller owns the bitmap.
     */
    suspend fun loadOrientedPreview(
        path: String,
        extraRotationDegreesCw: Int = 0,
        maxEdge: Int = 1024
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.isFile) return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        val sample = ImageSizing.decoderSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: return@withContext null
        val oriented = applyExifRotation(file, decoded)
        val rotated = rotateBitmap(oriented, extraRotationDegreesCw)
        listOf(decoded, oriented)
            .filter { it !== rotated }
            .forEach { if (!it.isRecycled) it.recycle() }
        rotated
    }

    private fun rotateBitmap(bitmap: Bitmap, degreesCw: Int): Bitmap {
        val degrees = ((degreesCw % 360) + 360) % 360
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun compressImage(source: File): StoredDocumentFile {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Unable to decode image")
        }
        val sample = ImageSizing.decoderSampleSize(
            bounds.outWidth,
            bounds.outHeight,
            ImageSizing.MAX_LONG_EDGE
        )
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeFile(source.absolutePath, options)
            ?: throw IOException("Unable to decode image")
        var orientedReference: Bitmap? = null
        try {
            val oriented = applyExifRotation(source, decoded)
            orientedReference = oriented
            return writeScaledAndThumbnail(oriented)
        } finally {
            if (orientedReference !== null && orientedReference !== decoded) {
                orientedReference.recycle()
            }
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    /**
     * Scales [source] to the 1600px long-edge budget, writes the main JPEG and
     * its 256px thumbnail, and cleans up partials on failure. Intermediate
     * bitmaps created here are recycled; [source] stays caller-owned.
     */
    private fun writeScaledAndThumbnail(source: Bitmap): StoredDocumentFile {
        val mainSize = ImageSizing.fitWithin(
            source.width,
            source.height,
            ImageSizing.MAX_LONG_EDGE
        )
        val scaled = if (source.width == mainSize.width && source.height == mainSize.height) {
            source
        } else {
            Bitmap.createScaledBitmap(source, mainSize.width, mainSize.height, true)
        }
        var thumbnailReference: Bitmap? = null
        var mainFile: File? = null
        var thumbFile: File? = null
        var succeeded = false
        try {
            val thumbSize = ImageSizing.fitWithin(
                scaled.width,
                scaled.height,
                ImageSizing.THUMBNAIL_LONG_EDGE
            )
            val thumbnail = if (scaled.width == thumbSize.width && scaled.height == thumbSize.height) {
                scaled
            } else {
                Bitmap.createScaledBitmap(scaled, thumbSize.width, thumbSize.height, true)
            }
            thumbnailReference = thumbnail
            val baseName = "img_${System.currentTimeMillis()}_${UUID.randomUUID()}"
            val output = File(root, "$baseName.jpg")
            val outputThumbnail = File(thumbnailRoot, "${baseName}_thumb.jpg")
            mainFile = output
            thumbFile = outputThumbnail
            writeJpeg(scaled, output)
            writeJpeg(thumbnail, outputThumbnail)
            succeeded = true
            return StoredDocumentFile(
                uri = output.absolutePath,
                thumbnailUri = outputThumbnail.absolutePath,
                mimeType = "image/jpeg"
            )
        } finally {
            if (!succeeded) {
                mainFile?.delete()
                thumbFile?.delete()
            }
            if (thumbnailReference !== null && thumbnailReference !== scaled) {
                thumbnailReference?.recycle()
            }
            if (scaled !== source) scaled.recycle()
        }
    }

    private fun applyExifRotation(source: File, bitmap: Bitmap): Bitmap {
        val orientation = try {
            ExifInterface(source.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: IOException) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
        val flipHorizontal = orientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL ||
            orientation == ExifInterface.ORIENTATION_TRANSPOSE
        val flipVertical = orientation == ExifInterface.ORIENTATION_FLIP_VERTICAL ||
            orientation == ExifInterface.ORIENTATION_TRANSVERSE
        if (degrees == 0 && !flipHorizontal && !flipVertical) return bitmap
        val matrix = Matrix().apply {
            if (degrees != 0) postRotate(degrees.toFloat())
            if (flipHorizontal || flipVertical) postScale(
                if (flipHorizontal) -1f else 1f,
                if (flipVertical) -1f else 1f
            )
        }
        return Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true
        )
    }

    private fun writeJpeg(bitmap: Bitmap, file: File) {
        FileOutputStream(file).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, ImageSizing.JPEG_QUALITY, output)) {
                throw IOException("Unable to compress image")
            }
        }
    }

    private fun copyToCache(uri: Uri): File {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open selected image")
        val output = File.createTempFile("assetguard_import_", ".tmp", appContext.cacheDir)
        input.use { source ->
            FileOutputStream(output).use { destination -> source.copyTo(destination) }
        }
        return output
    }

    private fun copyDocument(uri: Uri, mimeType: String?, name: String): StoredDocumentFile {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open selected document")
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            ?: name.substringAfterLast('.', "").ifEmpty { "bin" }
        val safeName = name.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
        val destination = File(root, "doc_${System.currentTimeMillis()}_$safeName.$extension")
        input.use { source ->
            FileOutputStream(destination).use { output -> source.copyTo(output) }
        }
        return StoredDocumentFile(
            uri = destination.absolutePath,
            thumbnailUri = null,
            mimeType = mimeType ?: "application/octet-stream"
        )
    }

    private fun displayName(uri: Uri): String {
        val cursor: Cursor? = appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )
        return cursor?.use {
            if (it.moveToFirst()) it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
            else "document"
        } ?: "document"
    }

    private fun privateFile(uri: String): File? {
        return try {
            val candidate = File(uri).canonicalFile
            val privateRoot = root.canonicalFile
            candidate.takeIf {
                it.path.startsWith(privateRoot.path + File.separator) && it.isFile
            }
        } catch (_: IOException) {
            null
        }
    }

    companion object {
        val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "heif")

        /** Safe single file name for private storage and backup zip entries. */
        fun sanitizeFileName(name: String): String {
            val cleaned = name.substringAfterLast('/').substringAfterLast('\\')
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .trim('.', '_')
                .take(80)
            return cleaned.ifBlank { "file" }
        }
    }
}
