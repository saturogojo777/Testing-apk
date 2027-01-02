package com.assetguard.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.assetguard.app.ui.common.AssetListContent
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.util.AssetQuery
import com.assetguard.app.util.AssetQueryUtils
import com.assetguard.app.util.AssetSort
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.WarrantyFilter
import java.time.LocalDate

/**
 * Search screen with the Phase 6 filter sheet (D-06): warranty status,
 * category, and currency filters live in a modal bottom sheet with
 * removable active chips; Sort stays an inline dropdown.
 */
@Composable
fun AssetSearchScreen(
    assets: List<Asset>?,
    categories: List<Category>,
    displayCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    onBack: () -> Unit,
    onAssetClick: (Long) -> Unit,
    thumbnailPaths: Map<Long, String> = emptyMap()
) {
    val tokens = LocalAssetGuardColors.current
    var searchText by rememberSaveable { mutableStateOf("") }
    var warrantyName by rememberSaveable { mutableStateOf(WarrantyFilter.ALL.name) }
    var categoryId by rememberSaveable { mutableStateOf(-1L) }
    var currencyCode by rememberSaveable { mutableStateOf("") }
    var sortName by rememberSaveable { mutableStateOf(AssetSort.NEWEST.name) }
    var sortExpanded by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val warrantyFilter = WarrantyFilter.entries.firstOrNull { it.name == warrantyName }
        ?: WarrantyFilter.ALL
    val sort = AssetSort.entries.firstOrNull { it.name == sortName } ?: AssetSort.NEWEST
    val selectedCategoryName = if (categoryId == -1L) {
        "All categories"
    } else {
        categories.firstOrNull { it.id == categoryId }?.name ?: "Unknown category"
    }
    val presentCurrencies = remember(assets) {
        AssetQueryUtils.presentCurrencies(assets.orEmpty())
    }
    val filteredAssets = remember(assets, searchText, warrantyFilter, categoryId, currencyCode, sort) {
        AssetQueryUtils.apply(
            assets.orEmpty(),
            AssetQuery(
                search = searchText,
                warrantyFilter = warrantyFilter,
                categoryId = if (categoryId == -1L) null else categoryId,
                currency = currencyCode.ifBlank { null },
                sort = sort
            ),
            LocalDate.now()
        )
    }
    val activeFilterCount = (if (warrantyFilter != WarrantyFilter.ALL) 1 else 0) +
        (if (categoryId != -1L) 1 else 0) +
        (if (currencyCode.isNotBlank()) 1 else 0)

    fun clearAllFilters() {
        warrantyName = WarrantyFilter.ALL.name
        categoryId = -1L
        currencyCode = ""
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Search & filters", onBack = onBack)
        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            label = { Text("Name, brand, model, serial, retailer, notes") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        if (activeFilterCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (warrantyFilter != WarrantyFilter.ALL) {
                    FilterChipView(label = warrantyFilter.label) {
                        warrantyName = WarrantyFilter.ALL.name
                    }
                }
                if (categoryId != -1L) {
                    FilterChipView(label = selectedCategoryName) { categoryId = -1L }
                }
                if (currencyCode.isNotBlank()) {
                    FilterChipView(label = currencyCode) { currencyCode = "" }
                }
                TextButton(onClick = { clearAllFilters() }) {
                    Text("Clear all")
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { showFilterSheet = true }) {
                Text(
                    if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters"
                )
            }
            Spacer(Modifier.weight(1f))
            Box {
                TextButton(onClick = { sortExpanded = true }) {
                    Text("Sort: ${sort.label}")
                }
                DropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = { sortExpanded = false }
                ) {
                    AssetSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                sortName = option.name
                                sortExpanded = false
                            }
                        )
                    }
                }
            }
        }
        Text(
            text = "${filteredAssets.size} matching assets",
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        when {
            assets == null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            filteredAssets.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "No matching assets",
                        body = "Try another search term or clear the active filters."
                    )
                }
            }
            else -> {
                AssetListContent(
                    assets = filteredAssets,
                    categories = categories,
                    displayCurrency = displayCurrency,
                    dateFormat = dateFormat,
                    onAssetClick = onAssetClick,
                    modifier = Modifier.weight(1f),
                    thumbnailPaths = thumbnailPaths
                )
            }
        }
    }

    if (showFilterSheet) {
        FilterSheet(
            initialWarranty = warrantyFilter,
            initialCategoryId = categoryId,
            initialCurrency = currencyCode,
            categories = categories,
            presentCurrencies = presentCurrencies,
            onDismiss = { showFilterSheet = false },
            onApply = { warranty, category, currency ->
                warrantyName = warranty.name
                categoryId = category
                currencyCode = currency
                showFilterSheet = false
            }
        )
    }
}

@Composable
private fun FilterChipView(label: String, onRemove: () -> Unit) {
    val tokens = LocalAssetGuardColors.current
    Surface(
        color = tokens.surfaceVariant,
        shape = RoundedCornerShape(AssetGuardSpacing.pill)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.labelMedium
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove filter $label",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(
    initialWarranty: WarrantyFilter,
    initialCategoryId: Long,
    initialCurrency: String,
    categories: List<Category>,
    presentCurrencies: List<String>,
    onDismiss: () -> Unit,
    onApply: (WarrantyFilter, Long, String) -> Unit
) {
    var draftWarranty by remember { mutableStateOf(initialWarranty) }
    var draftCategoryId by remember { mutableStateOf(initialCategoryId) }
    var draftCurrency by remember { mutableStateOf(initialCurrency) }
    val tokens = LocalAssetGuardColors.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text("Filters", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Warranty status",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.labelMedium
            )
            WarrantyFilter.entries.forEach { option ->
                FilterRadioRow(
                    label = option.label,
                    selected = draftWarranty == option,
                    onClick = { draftWarranty = option }
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Category",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.labelMedium
            )
            FilterRadioRow(
                label = "All categories",
                selected = draftCategoryId == -1L,
                onClick = { draftCategoryId = -1L }
            )
            categories.forEach { category ->
                FilterRadioRow(
                    label = category.name,
                    selected = draftCategoryId == category.id,
                    onClick = { draftCategoryId = category.id }
                )
            }
            if (presentCurrencies.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Currency",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.labelMedium
                )
                FilterRadioRow(
                    label = "All currencies",
                    selected = draftCurrency.isBlank(),
                    onClick = { draftCurrency = "" }
                )
                presentCurrencies.forEach { code ->
                    FilterRadioRow(
                        label = code,
                        selected = draftCurrency == code,
                        onClick = { draftCurrency = code }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        draftWarranty = WarrantyFilter.ALL
                        draftCategoryId = -1L
                        draftCurrency = ""
                    }
                ) {
                    Text("Reset")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onApply(draftWarranty, draftCategoryId, draftCurrency) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Apply filters")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FilterRadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
