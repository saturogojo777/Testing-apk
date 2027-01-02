package com.assetguard.app.ui.common

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.assetguard.app.util.ImageSizing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Process-wide in-memory thumbnail cache (Phase 6). Sized to ~1/8 of heap.
 * Cached bitmaps are deliberately not recycled on eviction — a bitmap may
 * still be bound to a composition; GC reclaims the native memory.
 */
object ThumbnailBitmapCache {
    private val maxKb: Int = (Runtime.getRuntime().maxMemory() / 1024L)
        .toInt()
        .coerceAtLeast(4 * 1024) / 8

    private val cache = object : LruCache<String, ImageBitmap>(maxKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4 / 1024).coerceAtLeast(1)
    }

    fun peek(key: String): ImageBitmap? = cache.get(key)

    suspend fun load(path: String, targetPx: Int): ImageBitmap? {
        val key = "$path#$targetPx"
        cache.get(key)?.let { return it }
        val bitmap = withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext null
            }
            val sample = ImageSizing.decoderSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, options)
        } ?: return null
        val imageBitmap = bitmap.asImageBitmap()
        cache.put(key, imageBitmap)
        return imageBitmap
    }
}

/**
 * Async private-storage thumbnail: decodes off the main thread with
 * downsampling, serves instantly from [ThumbnailBitmapCache] on rebind, and
 * shows [fallback] until the bitmap is ready (or when [path] is null).
 */
@Composable
fun ThumbnailImage(
    path: String?,
    modifier: Modifier = Modifier,
    targetPx: Int = 256,
    contentDescription: String? = null,
    fallback: @Composable () -> Unit = {}
) {
    val key = if (path.isNullOrBlank()) null else "$path#$targetPx"
    var bitmap by remember(key) { mutableStateOf(key?.let { ThumbnailBitmapCache.peek(it) }) }
    LaunchedEffect(key) {
        bitmap = if (key == null) {
            null
        } else {
            ThumbnailBitmapCache.load(path!!, targetPx)
        }
    }
    val current = bitmap
    if (current != null) {
        Image(
            bitmap = current,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        fallback()
    }
}
