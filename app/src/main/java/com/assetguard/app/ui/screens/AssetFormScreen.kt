package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.assetguard.app.data.local.Category
import com.assetguard.app.data.local.DefaultData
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
    onSave: (Asset) -> Unit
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
                onOptionSelected = { currencyCode = it.code }
            )
            FormTextField(
                value = purchaseDate,
                onValueChange = { purchaseDate = it; errors = errors - "purchaseDate" },
                label = "Purchase date (${dateFormat.label})",
                error = errors["purchaseDate"]
            )
            FormTextField(
                value = warrantyStart,
                onValueChange = {
                    warrantyStart = it
                    errors = errors - "warrantyStart"
                },
                label = "Warranty start (${dateFormat.label})",
                error = errors["warrantyStart"]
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
            FormTextField(
                value = warrantyEnd,
                onValueChange = {
                    warrantyEnd = it
                    warrantyEndManuallyEdited = true
                    errors = errors - "warrantyEnd"
                },
                label = "Warranty end (${dateFormat.label}) — editable override",
                error = errors["warrantyEnd"]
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
            Text(
                text = "Values are displayed in ${displayCurrency.code}; no currency conversion is performed.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Button(
                onClick = {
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
                    } else {
                        val now = System.currentTimeMillis()
                        val base = asset ?: Asset()
                        onSave(
                            base.copy(
                                name = name.trim(),
                                brand = brand.trim(),
                                model = model.trim(),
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
                },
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
