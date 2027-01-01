package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.ReceiptCapture
import com.assetguard.app.data.local.ReceiptDraft
import com.assetguard.app.ui.common.DateInputField
import com.assetguard.app.ui.common.PrivateImagePreview
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.OcrConfidence
import com.assetguard.app.util.ReceiptOcrParser

@Composable
fun ReceiptReviewScreen(
    capture: ReceiptCapture,
    dateFormat: DateFormat,
    displayCurrency: DisplayCurrency,
    attachMode: Boolean = false,
    onBack: () -> Unit,
    onUse: (ReceiptDraft) -> Unit
) {
    val parsed = remember(capture.imageUri) {
        ReceiptOcrParser().parse(capture.rawText, dateFormat)
    }
    var merchant by remember(capture.imageUri) { mutableStateOf(parsed.merchant) }
    var purchaseDate by remember(capture.imageUri) { mutableStateOf(parsed.purchaseDate) }
    var totalAmount by remember(capture.imageUri) {
        mutableStateOf(parsed.totalAmount?.toString().orEmpty())
    }
    var currency by remember(capture.imageUri) {
        mutableStateOf(parsed.currency.ifEmpty { displayCurrency.code })
    }
    var warrantyEnd by remember(capture.imageUri) { mutableStateOf("") }
    var rawExpanded by remember { mutableStateOf(false) }
    val matchedCount = listOf(
        merchant.isNotBlank(),
        purchaseDate.isNotBlank(),
        totalAmount.isNotBlank(),
        currency.isNotBlank()
    ).count { it }
    val confidence = when (matchedCount) {
        4 -> OcrConfidence.HIGH
        in 2..3 -> OcrConfidence.MEDIUM
        else -> OcrConfidence.LOW
    }
    val matchedFields = buildList {
        if (merchant.isNotBlank()) add("merchant")
        if (purchaseDate.isNotBlank()) add("date")
        if (totalAmount.isNotBlank()) add("total")
        if (currency.isNotBlank()) add("currency")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Review receipt", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            PrivateImagePreview(
                uri = capture.imageUri,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
            capture.error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
                )
            }
            Text(
                text = "${confidence.label} confidence · ${if (matchedFields.isEmpty()) "no reliable fields extracted" else matchedFields.joinToString()}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Text(
                text = "Review and edit every field. Nothing is applied until you confirm.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            ReviewField(
                value = merchant,
                onValueChange = { merchant = it },
                label = "Merchant"
            )
            DateInputField(
                value = purchaseDate,
                onValueChange = { purchaseDate = it },
                label = "Purchase date (${dateFormat.label})",
                dateFormat = dateFormat,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            ReviewField(
                value = totalAmount,
                onValueChange = { totalAmount = it },
                label = "Total amount"
            )
            ReviewField(
                value = currency,
                onValueChange = { currency = it.uppercase() },
                label = "Currency code"
            )
            DateInputField(
                value = warrantyEnd,
                onValueChange = { warrantyEnd = it },
                label = "Warranty End Date (${dateFormat.label})",
                dateFormat = dateFormat,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            TextButton(onClick = { rawExpanded = !rawExpanded }) {
                Text(if (rawExpanded) "Hide raw text" else "Show raw text")
            }
            if (rawExpanded) {
                Text(
                    text = capture.rawText.ifBlank { "No text was extracted. You can still enter the fields manually." },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    onUse(
                        ReceiptDraft(
                            imageUri = capture.imageUri,
                            rawText = capture.rawText,
                            merchant = merchant.trim(),
                            purchaseDate = purchaseDate,
                            totalAmount = totalAmount.trim(),
                            currency = currency.trim().uppercase(),
                            warrantyEnd = warrantyEnd,
                            confidence = confidence,
                            matchedFields = matchedFields
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(if (attachMode) "Attach receipt" else "Use details")
            }
        }
    }
}

@Composable
private fun ReviewField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    )
}
