package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.BarcodeDraft
import com.assetguard.app.data.local.Category
import com.assetguard.app.data.local.DefaultData
import com.assetguard.app.data.local.ReceiptDraft
import com.assetguard.app.ui.common.DateInputField
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.util.AssetFormValues
import com.assetguard.app.util.AssetFormValidator
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.FormatUtils
import java.time.temporal.ChronoUnit

@Composable
fun AssetFormScreen(
    asset: Asset?,
    editMode: Boolean,
    categories: List<Category>,
    displayCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    onCancel: () -> Unit,
    onSave: (Asset) -> Unit,
    onScanReceipt: () -> Unit = {},
    onScanBarcode: () -> Unit = {},
    receiptDraft: ReceiptDraft? = null,
    barcodeDraft: BarcodeDraft? = null,
    onReceiptDraftConsumed: () -> Unit = {},
    onBarcodeDraftConsumed: () -> Unit = {}
) {
    if (editMode && asset == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(title = "Edit asset", onBack = onCancel)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        return
    }

    val formKey = asset?.id ?: -1L
    var name by rememberSaveable(formKey) { mutableStateOf(asset?.name.orEmpty()) }
    var brand by rememberSaveable(formKey) { mutableStateOf(asset?.brand.orEmpty()) }
    var model by rememberSaveable(formKey) { mutableStateOf(asset?.model.orEmpty()) }
    var sku by rememberSaveable(formKey) { mutableStateOf(asset?.sku.orEmpty()) }
    var serialNumber by rememberSaveable(formKey) {
        mutableStateOf(asset?.serialNumber.orEmpty())
    }
    var retailer by rememberSaveable(formKey) { mutableStateOf(asset?.retailer.orEmpty()) }
    var notes by rememberSaveable(formKey) { mutableStateOf(asset?.notes.orEmpty()) }
    var categoryId by rememberSaveable(formKey) {
        mutableStateOf(asset?.categoryId ?: DefaultData.UNCATEGORIZED_CATEGORY_ID)
    }
    var purchasePrice by rememberSaveable(formKey) {
        mutableStateOf(asset?.purchasePrice?.toString().orEmpty())
    }
    var currencyCode by rememberSaveable(formKey) {
        mutableStateOf(asset?.currency ?: displayCurrency.code)
    }
    var currencyTouched by rememberSaveable(formKey) { mutableStateOf(false) }
    var purchaseDate by rememberSaveable(formKey) {
        mutableStateOf(dateText(asset?.purchaseDate, dateFormat))
    }
    var warrantyStart by rememberSaveable(formKey) {
        mutableStateOf(dateText(asset?.warrantyStart, dateFormat))
    }
    val initialDuration = asset?.let { value ->
        val start = FormatUtils.fromEpoch(value.warrantyStart)
        val end = FormatUtils.fromEpoch(value.warrantyEnd)
        if (start != null && end != null) {
            ChronoUnit.MONTHS.between(start, end).toString()
        } else {
            ""
        }
    }.orEmpty()
    var warrantyDurationMonths by rememberSaveable(formKey) {
        mutableStateOf(initialDuration)
    }
    var warrantyEnd by rememberSaveable(formKey) {
        mutableStateOf(dateText(asset?.warrantyEnd, dateFormat))
    }
    var warrantyEndManuallyEdited by rememberSaveable(formKey) {
        mutableStateOf(asset?.warrantyEnd != null)
    }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var scanNotice by remember { mutableStateOf("") }
    var showDateWarning by remember { mutableStateOf(false) }
    var dateWarningConfirmed by remember { mutableStateOf(false) }

    LaunchedEffect(receiptDraft) {
        val draft = receiptDraft ?: return@LaunchedEffect
        if (name.isBlank()) name = draft.merchant
        if (retailer.isBlank()) retailer = draft.merchant
        if (purchasePrice.isBlank()) purchasePrice = draft.totalAmount
        if (purchaseDate.isBlank()) purchaseDate = draft.purchaseDate
        if (!currencyTouched && asset == null) {
            DisplayCurrency.fromCode(draft.currency)?.let { currencyCode = it.code }
        }
        if (warrantyEnd.isBlank() && draft.warrantyEnd.isNotBlank()) {
            warrantyEnd = draft.warrantyEnd
            warrantyEndManuallyEdited = true
        }
        scanNotice = "Scanned values filled only empty fields. Review them before saving."
        onReceiptDraftConsumed()
    }

    LaunchedEffect(barcodeDraft) {
        val draft = barcodeDraft ?: return@LaunchedEffect
        if (serialNumber.isBlank()) serialNumber = draft.value
        if (draft.format == "QR_CODE" && sku.isBlank()) sku = draft.value
        scanNotice = "Scanned value was not used to overwrite an existing field."
        onBarcodeDraftConsumed()
    }

    fun calculatedEndText(): String {
        val start = FormatUtils.parseDate(warrantyStart, dateFormat)
        val months = warrantyDurationMonths.trim().toLongOrNull()
        val end = FormatUtils.calculateWarrantyEnd(start, months)
        return dateText(FormatUtils.toEpoch(end), dateFormat)
    }

    LaunchedEffect(warrantyStart, warrantyDurationMonths, warrantyEndManuallyEdited, dateFormat) {
        if (!warrantyEndManuallyEdited) {
            warrantyEnd = calculatedEndText()
        }
    }

    val selectedCategoryName = categories.firstOrNull { it.id == categoryId }?.name
        ?: "Uncategorized"
    val selectedCurrency = DisplayCurrency.fromCode(currencyCode) ?: displayCurrency
    val purchase = FormatUtils.parseDate(purchaseDate, dateFormat)
    val warranty = FormatUtils.parseDate(warrantyStart, dateFormat)
    val dateWarning = purchase != null && warranty != null && warranty.isBefore(purchase)

    fun saveAsset() {
        val values = AssetFormValues(
            name = name,
            brand = brand,
            model = model,
            serialNumber = serialNumber,
            retailer = retailer,
            notes = notes,
            categoryId = categoryId,
            purchasePrice = purchasePrice,
            purchaseDate = purchaseDate,
            warrantyStart = warrantyStart,
            warrantyDurationMonths = warrantyDurationMonths,
            warrantyEnd = warrantyEnd
        )
        val validation = AssetFormValidator.validate(values, dateFormat)
        if (validation.isNotEmpty()) {
            errors = validation
            return
        }
        if (dateWarning && !dateWarningConfirmed) {
            showDateWarning = true
            return
        }
        val now = System.currentTimeMillis()
        val base = asset ?: Asset()
        onSave(
            base.copy(
                name = name.trim(),
                brand = brand.trim(),
                model = model.trim(),
                sku = sku.trim(),
                serialNumber = serialNumber.trim(),
                retailer = retailer.trim(),
                notes = notes.trim(),
                categoryId = categoryId,
                purchaseDate = FormatUtils.toEpoch(
                    FormatUtils.parseDate(purchaseDate, dateFormat)
                ),
                purchasePrice = purchasePrice.trim().toDoubleOrNull(),
                currency = currencyCode,
                warrantyStart = FormatUtils.toEpoch(
                    FormatUtils.parseDate(warrantyStart, dateFormat)
                ),
                warrantyEnd = FormatUtils.toEpoch(
                    FormatUtils.parseDate(warrantyEnd, dateFormat)
                ),
                createdAt = if (base.id == 0L) now else base.createdAt,
                updatedAt = now
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = if (editMode) "Edit asset" else "Add asset",
            onBack = onCancel
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onScanReceipt, modifier = Modifier.weight(1f)) {
                    Text("Scan receipt")
                }
                Button(onClick = onScanBarcode, modifier = Modifier.weight(1f)) {
                    Text("Scan code")
                }
            }
            if (scanNotice.isNotBlank()) {
                Text(
                    text = scanNotice,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            FormTextField(
                value = name,
                onValueChange = { name = it; errors = errors - "name" },
                label = "Asset name *",
                error = errors["name"]
            )
            FormTextField(
                value = brand,
                onValueChange = { brand = it },
                label = "Brand"
            )
            FormTextField(
                value = model,
                onValueChange = { model = it },
                label = "Model"
            )
            FormTextField(
                value = sku,
                onValueChange = { sku = it },
                label = "SKU"
            )
            FormTextField(
                value = serialNumber,
                onValueChange = { serialNumber = it },
                label = "Serial number"
            )
            FormTextField(
                value = retailer,
                onValueChange = { retailer = it },
                label = "Retailer"
            )
            FormTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                singleLine = false
            )
            FormDropdown(
                label = "Category",
                selectedLabel = selectedCategoryName,
                options = categories,
                optionLabel = { it.name },
                onOptionSelected = { categoryId = it.id }
            )
            if (errors["category"] != null) {
                Text(
                    text = errors.getValue("category"),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            FormTextField(
                value = purchasePrice,
                onValueChange = { purchasePrice = it; errors = errors - "purchasePrice" },
                label = "Purchase price (${selectedCurrency.code})",
                error = errors["purchasePrice"]
            )
            FormDropdown(
                label = "Entry currency",
                selectedLabel = selectedCurrency.code,
                options = DisplayCurrency.entries,
                optionLabel = { it.code },
                onOptionSelected = {
                    currencyCode = it.code
                    currencyTouched = true
                }
            )
            DateInputField(
                value = purchaseDate,
                onValueChange = { purchaseDate = it; errors = errors - "purchaseDate" },
                label = "Purchase date (${dateFormat.label})",
                dateFormat = dateFormat,
                error = errors["purchaseDate"],
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            DateInputField(
                value = warrantyStart,
                onValueChange = {
                    warrantyStart = it
                    errors = errors - "warrantyStart"
                },
                label = "Warranty start (${dateFormat.label})",
                dateFormat = dateFormat,
                error = errors["warrantyStart"],
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            FormTextField(
                value = warrantyDurationMonths,
                onValueChange = {
                    warrantyDurationMonths = it
                    errors = errors - "warrantyDurationMonths"
                },
                label = "Warranty duration (months)",
                error = errors["warrantyDurationMonths"]
            )
            DateInputField(
                value = warrantyEnd,
                onValueChange = {
                    warrantyEnd = it
                    warrantyEndManuallyEdited = true
                    errors = errors - "warrantyEnd"
                },
                label = "Warranty end (${dateFormat.label}) — editable override",
                dateFormat = dateFormat,
                error = errors["warrantyEnd"],
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            TextButton(
                onClick = {
                    warrantyEndManuallyEdited = false
                    warrantyEnd = calculatedEndText()
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text("Auto-calculate warranty end")
            }
            if (dateWarning) {
                Text(
                    text = "Warranty start is before purchase date. You can save this edge case after confirmation.",
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Text(
                text = "Entry currency is stored with each asset; no currency conversion is performed.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Button(
                onClick = { saveAsset() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 48.dp)
            ) {
                Text(if (editMode) "Save changes" else "Save asset")
            }
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showDateWarning) {
        AlertDialog(
            onDismissRequest = { showDateWarning = false },
            title = { Text("Save this date combination?") },
            text = { Text("Warranty start is before purchase date. Save anyway if this is intentional.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateWarningConfirmed = true
                        showDateWarning = false
                        saveAsset()
                    }
                ) { Text("Save anyway") }
            },
            dismissButton = {
                TextButton(onClick = { showDateWarning = false }) { Text("Keep editing") }
            }
        )
    }
}

private fun dateText(epochMillis: Long?, dateFormat: DateFormat): String {
    val formatted = FormatUtils.formatDate(epochMillis, dateFormat)
    return if (formatted == "—") "" else formatted
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            isError = error != null,
            singleLine = singleLine,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )
        if (error != null) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun <T> FormDropdown(
    label: String,
    selectedLabel: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("$label: $selectedLabel")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
