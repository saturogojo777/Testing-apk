package com.assetguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Category
import com.assetguard.app.data.local.Document
import com.assetguard.app.data.local.Event
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.common.ThumbnailImage
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.ui.theme.StatusPill
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.WarrantyUtils
import java.time.LocalDate

@Composable
fun AssetPassportScreen(
    asset: Asset?,
    events: List<Event>,
    categories: List<Category>,
    displayCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (Long) -> Unit,
    documents: List<Document> = emptyList(),
    heroImagePath: String? = null,
    onDocuments: () -> Unit = {},
    onWarranty: () -> Unit = {},
    onExport: () -> Unit = {}
) {
    val tokens = LocalAssetGuardColors.current
    if (asset == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(title = "Asset passport", onBack = onBack)
            EmptyState(
                title = "Asset unavailable",
                body = "It may have been deleted or is still loading."
            )
        }
        return
    }

    var showDeleteDialog by remember(asset.id) { mutableStateOf(false) }
    val evaluation = WarrantyUtils.evaluate(
        FormatUtils.fromEpoch(asset.warrantyEnd),
        LocalDate.now()
    )
    val categoryName = categories.firstOrNull { it.id == asset.categoryId }?.name
        ?: "Uncategorized"
    val assetCurrency = DisplayCurrency.fromCode(asset.currency) ?: displayCurrency

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = asset.name, onBack = onBack)
        if (heroImagePath != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.surfaceVariant)
            ) {
                ThumbnailImage(
                    path = heroImagePath,
                    targetPx = 640,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                StatusPill(status = evaluation.status)
                Spacer(Modifier.weight(1f))
                Text(
                    text = evaluation.daysRemaining?.let { "${it} days remaining" }
                        ?: "No warranty end",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            InfoRow(label = "Category", value = categoryName)
            InfoRow(label = "Brand", value = asset.brand.ifBlank { "—" })
            InfoRow(label = "Model", value = asset.model.ifBlank { "—" })
            InfoRow(label = "Serial number", value = asset.serialNumber.ifBlank { "—" })
            InfoRow(label = "Retailer", value = asset.retailer.ifBlank { "—" })
            InfoRow(
                label = "Purchase date",
                value = FormatUtils.formatDate(asset.purchaseDate, dateFormat)
            )
            InfoRow(
                label = "Value (${assetCurrency.code})",
                value = FormatUtils.formatMoney(asset.purchasePrice, assetCurrency)
            )
            if (!asset.currency.isNullOrBlank()) {
                InfoRow(label = "Entry currency", value = asset.currency.orEmpty())
            }
            InfoRow(
                label = "Warranty start",
                value = FormatUtils.formatDate(asset.warrantyStart, dateFormat)
            )
            InfoRow(
                label = "Warranty end",
                value = FormatUtils.formatDate(asset.warrantyEnd, dateFormat)
            )
            InfoRow(label = "Warranty provider", value = asset.warrantyProvider.ifBlank { "—" })
            InfoRow(label = "Warranty terms", value = asset.warrantyTerms.ifBlank { "—" })
            InfoRow(label = "Notes", value = asset.notes.ifBlank { "No notes" })

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Edit")
                }
                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Delete")
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onDocuments, modifier = Modifier.weight(1f)) {
                    Text("Documents (${documents.size})")
                }
                TextButton(onClick = onWarranty, modifier = Modifier.weight(1f)) {
                    Text("Warranty")
                }
                TextButton(onClick = onExport, modifier = Modifier.weight(1f)) {
                    Text("Export")
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "Timeline",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
            if (events.isEmpty()) {
                Text(
                    text = "No timeline events yet.",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                events.forEach { event ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "${event.type} · ${FormatUtils.formatDate(event.createdAt, dateFormat)}",
                            color = tokens.primary,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = event.message,
                            color = tokens.textPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete asset?") },
            text = {
                Text("This removes the asset and its related records. You can Undo for 5 seconds.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(asset.id)
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    val tokens = LocalAssetGuardColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = value,
            color = tokens.textPrimary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
