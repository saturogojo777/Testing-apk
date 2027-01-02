package com.assetguard.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.DocumentStore
import com.assetguard.app.data.local.ReceiptCapture
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.util.CropMath
import com.assetguard.app.util.NormalizedRect
import com.assetguard.app.util.OfflineOcr
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class CropHandle { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, MOVE, NONE }

/**
 * Phase 6: crop & rotate step between capture and OCR review. The preview is
 * decoded off the main thread at screen size; confirming re-runs the full
 * DocumentStore pipeline (EXIF + total rotation + normalized crop + 1600px
 * JPEG + thumbnail) and only then OCR, so the review screen contract is
 * unchanged.
 */
@Composable
fun ReceiptCropScreen(
    imagePath: String,
    onBack: () -> Unit,
    onReview: (ReceiptCapture) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalAssetGuardColors.current
    val scope = rememberCoroutineScope()
    val store = remember { DocumentStore(context) }

    var quarterTurns by rememberSaveable { mutableIntStateOf(0) }
    var cropLeft by rememberSaveable { mutableFloatStateOf(0f) }
    var cropTop by rememberSaveable { mutableFloatStateOf(0f) }
    var cropRight by rememberSaveable { mutableFloatStateOf(1f) }
    var cropBottom by rememberSaveable { mutableFloatStateOf(1f) }
    var displayBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val createdBitmaps = remember { mutableListOf<Bitmap>() }

    DisposableEffect(Unit) {
        onDispose {
            createdBitmaps.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    LaunchedEffect(imagePath, quarterTurns) {
        val bitmap = store.loadOrientedPreview(
            path = imagePath,
            extraRotationDegreesCw = quarterTurns * 90,
            maxEdge = 1024
        )
        if (bitmap != null) {
            createdBitmaps += bitmap
            displayBitmap = bitmap.asImageBitmap()
            loadFailed = false
        } else {
            loadFailed = true
        }
    }

    fun currentRect() = NormalizedRect(cropLeft, cropTop, cropRight, cropBottom)

    fun applyRect(rect: NormalizedRect) {
        cropLeft = rect.left
        cropTop = rect.top
        cropRight = rect.right
        cropBottom = rect.bottom
    }

    fun proceed(skipCrop: Boolean) {
        if (busy) return
        busy = true
        error = null
        val crop = if (skipCrop) null else currentRect().clamped()
        val degrees = quarterTurns * 90
        scope.launch {
            try {
                val stored = store.importProcessedImage(
                    source = File(imagePath),
                    rotationDegreesCw = degrees,
                    crop = crop
                )
                var ocrError: String? = null
                val rawText = try {
                    OfflineOcr.recognize(context, stored.uri)
                } catch (_: Exception) {
                    ocrError = "OCR is unavailable or the image is too unclear. " +
                        "Review and enter the fields manually; the photo is saved."
                    ""
                }
                onReview(ReceiptCapture(stored.uri, rawText, ocrError))
            } catch (exception: Exception) {
                busy = false
                error = exception.message ?: "Unable to prepare this photo"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Crop receipt", onBack = if (busy) null else onBack)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = displayBitmap
            if (bitmap != null) {
                CropCanvas(
                    bitmap = bitmap,
                    rect = currentRect(),
                    borderColor = tokens.primary,
                    onRectChanged = { applyRect(it) }
                )
            } else if (loadFailed) {
                Text(
                    text = "This photo is no longer available. Go back and take it again.",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                CircularProgressIndicator()
            }
        }
        if (error != null) {
            Text(
                text = error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Drag the corners to adjust the scan area, or drag inside to move it.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (busy) return@OutlinedButton
                        applyRect(CropMath.rotateClockwise(currentRect(), 1))
                        quarterTurns = (quarterTurns + 1) % 4
                    },
                    enabled = !busy && displayBitmap != null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.RotateRight, contentDescription = null)
                    Text("Rotate 90°")
                }
                TextButton(
                    onClick = { proceed(skipCrop = true) },
                    enabled = !busy && displayBitmap != null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Skip crop")
                }
            }
            Button(
                onClick = { proceed(skipCrop = false) },
                enabled = !busy && displayBitmap != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (busy) "Preparing scan…" else "Crop & scan")
            }
        }
    }
}

@Composable
private fun CropCanvas(
    bitmap: ImageBitmap,
    rect: NormalizedRect,
    borderColor: Color,
    onRectChanged: (NormalizedRect) -> Unit
) {
    val minFraction = NormalizedRect.MIN_FRACTION
    val currentRectState = rememberUpdatedState(rect)
    val currentOnRectChanged = rememberUpdatedState(onRectChanged)
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(bitmap, currentRectState) {
                var handle = CropHandle.NONE
                var grabDx = 0f
                var grabDy = 0f

                fun fitRect(): FloatArray {
                    val scale = minOf(
                        size.width.toFloat() / bitmap.width,
                        size.height.toFloat() / bitmap.height
                    )
                    val dw = bitmap.width * scale
                    val dh = bitmap.height * scale
                    return floatArrayOf(
                        (size.width - dw) / 2f,
                        (size.height - dh) / 2f,
                        dw,
                        dh
                    )
                }

                fun toNormalized(offset: Offset): Offset {
                    val fit = fitRect()
                    return Offset(
                        ((offset.x - fit[0]) / fit[2]).coerceIn(0f, 1f),
                        ((offset.y - fit[1]) / fit[3]).coerceIn(0f, 1f)
                    )
                }

                fun hitTest(offset: Offset, current: NormalizedRect): CropHandle {
                    val fit = fitRect()
                    val point = toNormalized(offset)
                    val thresholdX = 36.dp.toPx() / fit[2]
                    val thresholdY = 36.dp.toPx() / fit[3]
                    val corners = listOf(
                        CropHandle.TOP_LEFT to Offset(current.left, current.top),
                        CropHandle.TOP_RIGHT to Offset(current.right, current.top),
                        CropHandle.BOTTOM_LEFT to Offset(current.left, current.bottom),
                        CropHandle.BOTTOM_RIGHT to Offset(current.right, current.bottom)
                    )
                    var best: CropHandle? = null
                    var bestDistance = Float.MAX_VALUE
                    corners.forEach { (corner, cornerPoint) ->
                        val dx = kotlin.math.abs(point.x - cornerPoint.x) / thresholdX
                        val dy = kotlin.math.abs(point.y - cornerPoint.y) / thresholdY
                        val distance = dx * dx + dy * dy
                        if (distance < bestDistance) {
                            bestDistance = distance
                            best = corner
                        }
                    }
                    if (bestDistance <= 1f) return best ?: CropHandle.NONE
                    return if (point.x in current.left..current.right &&
                        point.y in current.top..current.bottom
                    ) {
                        CropHandle.MOVE
                    } else {
                        CropHandle.NONE
                    }
                }

                detectDragGestures(
                    onDragStart = { offset ->
                        val current = currentRectState.value
                        handle = hitTest(offset, current)
                        val point = toNormalized(offset)
                        grabDx = point.x - current.left
                        grabDy = point.y - current.top
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val rect = currentRectState.value
                        val point = toNormalized(change.position)
                        val updated = when (handle) {
                            CropHandle.TOP_LEFT -> rect.copy(
                                left = point.x.coerceAtMost(rect.right - minFraction),
                                top = point.y.coerceAtMost(rect.bottom - minFraction)
                            )
                            CropHandle.TOP_RIGHT -> rect.copy(
                                right = point.x.coerceAtLeast(rect.left + minFraction),
                                top = point.y.coerceAtMost(rect.bottom - minFraction)
                            )
                            CropHandle.BOTTOM_LEFT -> rect.copy(
                                left = point.x.coerceAtMost(rect.right - minFraction),
                                bottom = point.y.coerceAtLeast(rect.top + minFraction)
                            )
                            CropHandle.BOTTOM_RIGHT -> rect.copy(
                                right = point.x.coerceAtLeast(rect.left + minFraction),
                                bottom = point.y.coerceAtLeast(rect.top + minFraction)
                            )
                            CropHandle.MOVE -> {
                                val width = rect.width
                                val height = rect.height
                                val newLeft = (point.x - grabDx).coerceIn(0f, 1f - width)
                                val newTop = (point.y - grabDy).coerceIn(0f, 1f - height)
                                rect.copy(
                                    left = newLeft,
                                    top = newTop,
                                    right = newLeft + width,
                                    bottom = newTop + height
                                )
                            }
                            CropHandle.NONE -> rect
                        }
                        if (updated != rect) currentOnRectChanged.value(updated)
                    },
                    onDragEnd = { currentOnRectChanged.value(currentRectState.value.clamped()) },
                    onDragCancel = { currentOnRectChanged.value(currentRectState.value.clamped()) }
                )
            }
    ) {
        val scale = minOf(size.width / bitmap.width, size.height / bitmap.height)
        val dw = bitmap.width * scale
        val dh = bitmap.height * scale
        val originX = (size.width - dw) / 2f
        val originY = (size.height - dh) / 2f
        drawImage(
            image = bitmap,
            dstOffset = IntOffset(originX.roundToInt(), originY.roundToInt()),
            dstSize = IntSize(dw.roundToInt(), dh.roundToInt())
        )
        val cropLeftPx = originX + rect.left * dw
        val cropTopPx = originY + rect.top * dh
        val cropRightPx = originX + rect.right * dw
        val cropBottomPx = originY + rect.bottom * dh
        val dim = Color.Black.copy(alpha = 0.45f)
        drawRect(dim, topLeft = Offset(originX, originY), size = Size(dw, cropTopPx - originY))
        drawRect(
            dim,
            topLeft = Offset(originX, cropBottomPx),
            size = Size(dw, originY + dh - cropBottomPx)
        )
        drawRect(
            dim,
            topLeft = Offset(originX, cropTopPx),
            size = Size(cropLeftPx - originX, cropBottomPx - cropTopPx)
        )
        drawRect(
            dim,
            topLeft = Offset(cropRightPx, cropTopPx),
            size = Size(originX + dw - cropRightPx, cropBottomPx - cropTopPx)
        )
        val thirdColor = Color.White.copy(alpha = 0.35f)
        val strokeWidth = 1.dp.toPx()
        for (fraction in listOf(1f / 3f, 2f / 3f)) {
            val x = cropLeftPx + (cropRightPx - cropLeftPx) * fraction
            val y = cropTopPx + (cropBottomPx - cropTopPx) * fraction
            drawLine(thirdColor, Offset(x, cropTopPx), Offset(x, cropBottomPx), strokeWidth)
            drawLine(thirdColor, Offset(cropLeftPx, y), Offset(cropRightPx, y), strokeWidth)
        }
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(cropLeftPx, cropTopPx),
            size = Size(cropRightPx - cropLeftPx, cropBottomPx - cropTopPx),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        val handleRadius = 7.dp.toPx()
        listOf(
            Offset(cropLeftPx, cropTopPx),
            Offset(cropRightPx, cropTopPx),
            Offset(cropLeftPx, cropBottomPx),
            Offset(cropRightPx, cropBottomPx)
        ).forEach { corner ->
            drawCircle(borderColor, radius = handleRadius, center = corner)
            drawCircle(
                Color.White,
                radius = handleRadius * 0.45f,
                center = corner
            )
        }
    }
}
