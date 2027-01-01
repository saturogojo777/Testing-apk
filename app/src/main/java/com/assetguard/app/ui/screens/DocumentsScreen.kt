package com.assetguard.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Document
import com.assetguard.app.data.local.DocumentStore
import com.assetguard.app.ui.common.PrivateImagePreview
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.LocalAssetGuardColors

@Composable
fun DocumentsScreen(
    asset: Asset?,
    documents: List<Document>?,
    onBack: () -> Unit,
    onAttachCamera: () -> Unit,
    onAttachGallery: (uri: Uri, type: String) -> Unit,
    onAttachFile: (uri: Uri, type: String) -> Unit,
    onDelete: (Document) -> Unit,
    onOpenDocument: (Document) -> Unit
) {
    val context = LocalContext.current
    val store = remember { DocumentStore(context) }
    var selectedType by remember { mutableStateOf("RECEIPT") }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Document?>(null) }
    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { onAttachGallery(it, selectedType) } }
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { onAttachFile(it, selectedType) } }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Documents", onBack = onBack)
        if (asset == null || documents == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                text = asset.name,
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(onClick = { typeMenuExpanded = true }) {
                Text("Attachment type: $selectedType")
            }
            DropdownMenu(
                expanded = typeMenuExpanded,
                onDismissRequest = { typeMenuExpanded = false }
            ) {
                listOf("RECEIPT", "WARRANTY", "MANUAL", "OTHER").forEach { type ->
                    DropdownMenuItem(
                        text = { Text(type) },
                        onClick = {
                            selectedType = type
                            typeMenuExpanded = false
                        }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = onAttachCamera, modifier = Modifier.weight(1f)) {
                    Text("Camera")
                }
                TextButton(
                    onClick = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Gallery") }
                TextButton(
                    onClick = { filePicker.launch(arrayOf("image/*", "application/pdf")) },
                    modifier = Modifier.weight(1f)
                ) { Text("File") }
            }
        }
        if (documents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No documents yet. Attach a receipt, warranty, manual, or other file.",
                    color = LocalAssetGuardColors.current.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(documents, key = { it.id }) { document ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        val previewUri = store.thumbnailFor(document.uri) ?: document.uri
                        if (store.isImage(document.uri)) {
                            PrivateImagePreview(
                                uri = previewUri,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentDescription = document.label
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("PDF / file", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Text(
                            text = document.type,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = document.label.ifBlank { "Document" },
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row {
                            TextButton(onClick = { onOpenDocument(document) }) { Text("View") }
                            TextButton(onClick = { pendingDelete = document }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { document ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete document?") },
            text = { Text("The asset will remain. Its private attachment file will be removed safely.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(document)
                        pendingDelete = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}
