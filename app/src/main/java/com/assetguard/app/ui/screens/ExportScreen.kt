package com.assetguard.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Document
import com.assetguard.app.data.local.Category
import com.assetguard.app.data.local.PassportPdfExporter
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.util.AssetExport
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    PDF("pdf", "application/pdf", "Asset passport (PDF — this asset)"),
    JSON("json", "application/json", "Assets list (JSON — all assets)"),
    CSV("csv", "text/csv", "Assets list (CSV — all assets)")
}

/**
 * S-AST-10 basic export. Files are written only to a user-chosen SAF
 * destination (ACTION_CREATE_DOCUMENT); no storage permission is needed.
 * PDF uses the framework PdfDocument API, JSON/CSV use [AssetExport].
 */
@Composable
fun ExportScreen(
    asset: Asset?,
    allAssets: List<Asset>,
    documents: List<Document>,
    categories: List<Category>,
    displayCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    onBack: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf(ExportFormat.PDF) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun suggestedName(selected: ExportFormat): String {
        val base = asset?.name?.replace(Regex("[^A-Za-z0-9._-]"), "_")
            ?.trim('_')
            ?.take(40)
            ?.ifBlank { "asset" } ?: "assets"
        return when (selected) {
            ExportFormat.PDF -> "assetguard-$base-passport.pdf"
            ExportFormat.JSON -> "assetguard-assets.json"
            ExportFormat.CSV -> "assetguard-assets.csv"
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (uri == null) {
            message = "Export cancelled. Nothing was written."
            busy = false
            return@rememberLauncherForActivityResult
        }
        val selectedFormat = format
        val currentAsset = asset
        if (selectedFormat != ExportFormat.PDF && allAssets.isEmpty()) {
            message = "There are no assets to export yet."
            busy = false
            return@rememberLauncherForActivityResult
        }
        busy = true
        scope.launch {
            try {
                val count = withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openOutputStream(uri, "wt")
                        ?: throw IllegalStateException("Unable to open the chosen destination")
                    stream.use { output ->
                        when (selectedFormat) {
                            ExportFormat.PDF -> {
                                val target = currentAsset
                                    ?: throw IllegalStateException("Asset unavailable")
                                val categoryName = categories.firstOrNull {
                                    it.id == target.categoryId
                                }?.name ?: "Uncategorized"
                                PassportPdfExporter.write(
                                    asset = target,
                                    documents = documents,
                                    categoryName = categoryName,
                                    displayCurrency = displayCurrency,
                                    dateFormat = dateFormat,
                                    output = output
                                )
                                1
                            }
                            ExportFormat.JSON -> {
                                val names = categories.associate { it.id to it.name }
                                output.write(
                                    AssetExport.toJson(allAssets, names)
                                        .toByteArray(Charsets.UTF_8)
                                )
                                allAssets.size
                            }
                            ExportFormat.CSV -> {
                                val names = categories.associate { it.id to it.name }
                                output.write(
                                    AssetExport.toCsv(allAssets, names)
                                        .toByteArray(Charsets.UTF_8)
                                )
                                allAssets.size
                            }
                        }
                    }
                }
                message = when (selectedFormat) {
                    ExportFormat.PDF -> "Passport PDF exported (${documents.size} attached document(s) listed)."
                    else -> "Exported $count asset(s) to the file you chose."
                }
            } catch (exception: Exception) {
                message = "Export failed: ${exception.message ?: "unable to write file"}. Nothing was saved."
            } finally {
                busy = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Basic export", onBack = onBack)
        if (asset == null) {
            EmptyState(
                title = "Asset unavailable",
                body = "It may have been deleted or is still loading."
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = asset.name,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "PDF exports this asset passport (with its receipt image " +
                    "when attached). JSON and CSV export the full assets list. " +
                    "Files are written only where you choose in the system picker.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(4.dp))
            ExportFormat.entries.forEach { option ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = { format = option },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = option.label,
                            color = if (option == format) {
                                tokens.primary
                            } else {
                                tokens.textSecondary
                            }
                        )
                    }
                    if (option == format) {
                        Text(
                            text = "Selected",
                            color = tokens.primary,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(top = 14.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    message = null
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = format.mimeType
                        putExtra(Intent.EXTRA_TITLE, suggestedName(format))
                    }
                    createDocumentLauncher.launch(intent)
                },
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Export")
            }
            if (busy) {
                CircularProgressIndicator()
            }
            message?.let { text ->
                Text(
                    text = text,
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(
                text = "Full claim packets are post-MVP and are not generated here.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
