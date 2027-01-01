package com.assetguard.app.data.local

import com.assetguard.app.util.OcrConfidence

data class ReceiptCapture(
    val imageUri: String,
    val rawText: String = "",
    val error: String? = null
)

data class ReceiptDraft(
    val imageUri: String,
    val rawText: String,
    val merchant: String,
    val purchaseDate: String,
    val totalAmount: String,
    val currency: String,
    val warrantyEnd: String,
    val confidence: OcrConfidence,
    val matchedFields: List<String>
)

data class BarcodeDraft(
    val value: String,
    val format: String
)
