package com.assetguard.app.data.local

import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.WarrantyEvaluation
import com.assetguard.app.util.WarrantyStatus
import com.assetguard.app.util.WarrantyUtils
import java.io.File
import java.io.OutputStream
import java.time.LocalDate

/**
 * Basic asset-passport PDF (S-AST-10) built only with Android's framework
 * [PdfDocument] API — no third-party or GPL PDF libraries. The first attached
 * receipt (or image) document is embedded when available.
 */
object PassportPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 in points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 48f

    fun write(
        asset: Asset,
        documents: List<Document>,
        categoryName: String,
        displayCurrency: DisplayCurrency,
        dateFormat: DateFormat,
        output: OutputStream
    ) {
        val document = PdfDocument()
        try {
            val writer = PageWriter(document)
            val titlePaint = textPaint(24f, bold = true, color = Color.BLACK)
            val headingPaint = textPaint(13f, bold = true, color = Color.DKGRAY)
            val bodyPaint = textPaint(12f, bold = false, color = Color.BLACK)

            writer.drawWrapped(
                text = asset.name.ifBlank { "Asset passport" },
                paint = titlePaint
            )
            writer.advance(6f)
            writer.drawLine("AssetGuard passport · exported locally on device", headingPaint)
            writer.advance(14f)

            val evaluation = WarrantyUtils.evaluate(
                FormatUtils.fromEpoch(asset.warrantyEnd),
                LocalDate.now()
            )
            val rows = listOf(
                "Category" to categoryName,
                "Brand" to asset.brand,
                "Model" to asset.model,
                "Serial number" to asset.serialNumber,
                "SKU" to asset.sku,
                "Retailer" to asset.retailer,
                "Purchase date" to FormatUtils.formatDate(asset.purchaseDate, dateFormat),
                "Value" to FormatUtils.formatMoney(asset.purchasePrice, displayCurrency),
                "Warranty start" to FormatUtils.formatDate(asset.warrantyStart, dateFormat),
                "Warranty end" to FormatUtils.formatDate(asset.warrantyEnd, dateFormat),
                "Warranty provider" to asset.warrantyProvider,
                "Warranty terms" to asset.warrantyTerms,
                "Warranty status" to warrantyStatusText(evaluation),
                "Notes" to asset.notes
            )
            rows.forEach { (label, value) ->
                writer.drawWrapped(
                    text = "$label: ${value.ifBlank { "—" }}",
                    paint = bodyPaint
                )
            }

            writer.advance(12f)
            writer.drawLine("Attached documents (${documents.size})", headingPaint)
            if (documents.isEmpty()) {
                writer.drawLine("No documents attached.", bodyPaint)
            } else {
                documents.forEach { attached ->
                    val label = attached.label.ifBlank { attached.type }
                    writer.drawLine("• $label (${attached.type})", bodyPaint)
                }
            }

            val receiptImage = findReceiptImage(documents)
            if (receiptImage != null) {
                writer.advance(16f)
                writer.drawLine("Receipt image", headingPaint)
                writer.advance(8f)
                writer.drawImageFit(receiptImage)
            }

            writer.finish()
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun textPaint(size: Float, bold: Boolean, color: Int): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
            this.color = color
        }

    private fun warrantyStatusText(evaluation: WarrantyEvaluation): String =
        when (evaluation.status) {
            WarrantyStatus.NO_WARRANTY -> "No warranty end date"
            WarrantyStatus.EXPIRED -> "Expired (${-(evaluation.daysRemaining ?: 0L)} days ago)"
            WarrantyStatus.EXPIRING_SOON ->
                "Expiring soon (${evaluation.daysRemaining} days remaining)"
            WarrantyStatus.UNDER_WARRANTY ->
                "Under warranty (${evaluation.daysRemaining} days remaining)"
        }

    private fun findReceiptImage(documents: List<Document>): File? {
        val images = documents.filter { doc ->
            File(doc.uri).isFile &&
                doc.uri.substringAfterLast('.', "").lowercase() in DocumentStore.imageExtensions
        }
        val chosen = images.firstOrNull { it.type == "RECEIPT" } ?: images.firstOrNull()
        return chosen?.let { File(it.uri) }
    }

    private class PageWriter(private val document: PdfDocument) {
        private var pageNumber = 1
        private var page: PdfDocument.Page = newPage()
        private var canvas: Canvas = page.canvas
        private var y: Float = MARGIN + 8f

        private fun newPage(): PdfDocument.Page = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )

        fun advance(amount: Float) {
            y += amount
        }

        fun drawLine(text: String, paint: Paint) {
            val lineHeight = paint.textSize + 8f
            if (y > PAGE_HEIGHT - MARGIN) {
                nextPage()
            }
            canvas.drawText(text, MARGIN, y, paint)
            y += lineHeight
        }

        fun drawWrapped(text: String, paint: Paint) {
            val maxWidth = PAGE_WIDTH - 2 * MARGIN
            var remaining = text
            while (remaining.isNotEmpty()) {
                if (paint.measureText(remaining) <= maxWidth) {
                    drawLine(remaining, paint)
                    remaining = ""
                } else {
                    var end = remaining.length
                    while (end > 1 && paint.measureText(remaining.substring(0, end)) > maxWidth) {
                        end--
                    }
                    drawLine(remaining.substring(0, end), paint)
                    remaining = remaining.substring(end)
                }
            }
        }

        fun drawImageFit(file: File) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return
            val maxWidth = PAGE_WIDTH - 2 * MARGIN
            val maxHeight = 620f
            val sampleSize = maxOf(
                bounds.outWidth / maxWidth.toInt().coerceAtLeast(1),
                bounds.outHeight / maxHeight.toInt().coerceAtLeast(1)
            ).coerceAtLeast(1)
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return
            try {
                val scale = minOf(
                    maxWidth / bitmap.width.toFloat(),
                    maxHeight / bitmap.height.toFloat()
                ).coerceAtMost(1f)
                val drawWidth = bitmap.width * scale
                val drawHeight = bitmap.height * scale
                if (y + drawHeight > PAGE_HEIGHT - MARGIN) {
                    nextPage()
                }
                val destination = RectF(MARGIN, y, MARGIN + drawWidth, y + drawHeight)
                canvas.drawBitmap(bitmap, null, destination, Paint(Paint.FILTER_BITMAP_FLAG))
                y += drawHeight + 8f
            } finally {
                bitmap.recycle()
            }
        }

        private fun nextPage() {
            document.finishPage(page)
            pageNumber++
            page = newPage()
            canvas = page.canvas
            y = MARGIN + 8f
        }

        fun finish() {
            document.finishPage(page)
        }
    }
}
