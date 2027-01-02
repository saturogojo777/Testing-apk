package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.util.AssetQuery
import com.assetguard.app.util.AssetQueryUtils
import com.assetguard.app.util.AssetSort
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.WarrantyFilter
import java.time.LocalDate

@Composable
fun AssetSearchScreen(
    assets: List<Asset>?,
    categories: List<Category>,
    displayCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    onBack: () -> Unit,
    onAssetClick: (Long) -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    var searchText by rememberSaveable { mutableStateOf("") }
    var warrantyName by rememberSaveable { mutableStateOf(WarrantyFilter.ALL.name) }
    var categoryId by rememberSaveable { mutableStateOf(-1L) }
    var sortName by rememberSaveable { mutableStateOf(AssetSort.NEWEST.name) }
    var warrantyExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }

    val warrantyFilter = WarrantyFilter.entries.firstOrNull { it.name == warrantyName }
        ?: WarrantyFilter.ALL
    val sort = AssetSort.entries.firstOrNull { it.name == sortName } ?: AssetSort.NEWEST
    val categoryOptions = listOf<Long?>(null) + categories.map { it.id }
    val selectedCategoryName = if (categoryId == -1L) {
        "All categories"
    } else {
        categories.firstOrNull { it.id == categoryId }?.name ?: "Unknown category"
    }
    val filteredAssets = remember(assets, searchText, warrantyFilter, categoryId, sort) {
        AssetQueryUtils.apply(
            assets.orEmpty(),
            AssetQuery(
                search = searchText,
                warrantyFilter = warrantyFilter,
                categoryId = if (categoryId == -1L) null else categoryId,
                sort = sort
            ),
            LocalDate.now()
        )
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
        FilterDropdown(
            label = "Warranty",
            selectedLabel = warrantyFilter.label,
            expanded = warrantyExpanded,
            onExpandedChange = { warrantyExpanded = it },
            options = WarrantyFilter.entries,
            optionLabel = { it.label },
            onOptionSelected = { warrantyName = it.name }
        )
        FilterDropdown(
            label = "Category",
            selectedLabel = selectedCategoryName,
            expanded = categoryExpanded,
            onExpandedChange = { categoryExpanded = it },
            options = categoryOptions,
            optionLabel = { id ->
                if (id == null) "All categories" else {
                    categories.firstOrNull { it.id == id }?.name ?: "Unknown category"
                }
            },
            onOptionSelected = { categoryId = it ?: -1L }
        )
        FilterDropdown(
            label = "Sort",
            selectedLabel = sort.label,
            expanded = sortExpanded,
            onExpandedChange = { sortExpanded = it },
            options = AssetSort.entries,
            optionLabel = { it.label },
            onOptionSelected = { sortName = it.name }
        )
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
                        body = "Try another search term or clear the warranty/category filters."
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
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun <T> FilterDropdown(
    label: String,
    selectedLabel: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    options: List<T>,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        TextButton(
            onClick = { onExpandedChange(true) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("$label: $selectedLabel")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onOptionSelected(option)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}
