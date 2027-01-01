package com.assetguard.app.ui.screens

import android.net.Uri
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.backup.BackupInspection
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.FormatUtils
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * S-SET-02 local backup. The ZIP is written only to a SAF destination the
 * user picks; Android Auto Backup remains disabled in the manifest.
 */
@Composable
fun BackupScreen(
    assetCount: Int?,
    documentCount: Int?,
    lastBackupAtEpochMillis: Long,
    dateFormat: DateFormat,
    busy: Boolean,
    message: String?,
    onBack: () -> Unit,
    onRestoreClick: () -> Unit,
    onExport: (Uri, Boolean) -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    var includeImages by remember { mutableStateOf(true) }
    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExport(uri, includeImages)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(title = "Backup", onBack = onBack)
        Column(
            modifier = Modifier.padding(horizontal = AssetGuardSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Create one offline ZIP backup containing all assets, " +
                    "reminders and (optionally) attached document files, plus a " +
                    "manifest with SHA-256 checksums. Nothing leaves this device " +
                    "unless you share the file yourself.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Assets: ${assetCount?.toString() ?: "…"} · Documents: ${documentCount?.toString() ?: "…"}",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = if (lastBackupAtEpochMillis > 0L) {
                    "Last backup: ${FormatUtils.formatDate(lastBackupAtEpochMillis, dateFormat)}"
                } else {
                    "Last backup: never"
                },
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Include document files",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Receipts, photos and manuals inside the ZIP",
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(checked = includeImages, onCheckedChange = { includeImages = it })
            }
            Button(
                onClick = {
                    val stamp = LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                    createDocumentLauncher.launch("assetguard-backup-$stamp.zip")
                },
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Back up now")
            }
            if (busy) CircularProgressIndicator()
            message?.let { text ->
                Text(
                    text = text,
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            TextButton(
                onClick = onRestoreClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Restore from a backup")
            }
            Spacer(Modifier.height(AssetGuardSpacing.space16))
        }
    }
}

/**
 * S-SET-03 restore. The chosen file is fully verified (manifest checksum,
 * schema, record structure, per-file SHA-256) before the confirm dialog can
 * open; invalid files are rejected without touching existing data.
 */
@Composable
fun RestoreScreen(
    dateFormat: DateFormat,
    inspection: BackupInspection?,
    busy: Boolean,
    message: String?,
    errorMessage: String?,
    onBack: () -> Unit,
    onPickResult: (Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onCancelInspection: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    var showConfirm by remember { mutableStateOf(false) }
    val openDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickResult(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(title = "Restore", onBack = onBack)
        Column(
            modifier = Modifier.padding(horizontal = AssetGuardSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Choose an AssetGuard backup ZIP. Its manifest and every " +
                    "file checksum are verified before anything changes. Restoring " +
                    "updates records with the same ids and keeps everything else, " +
                    "so repeating a restore never creates duplicates.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = {
                    openDocumentLauncher.launch(
                        arrayOf("application/zip", "application/octet-stream")
                    )
                },
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Choose backup file")
            }
            if (busy) CircularProgressIndicator()
            errorMessage?.let { text ->
                Text(
                    text = text,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            message?.let { text ->
                Text(
                    text = text,
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            val currentInspection = inspection
            if (currentInspection != null) {
                val manifest = currentInspection.manifest
                Spacer(Modifier.height(AssetGuardSpacing.space8))
                Text(
                    text = "Backup verified ✓",
                    color = tokens.primary,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Created ${FormatUtils.formatDate(manifest.createdAt, dateFormat)} · " +
                        "schema v${manifest.schemaVersion}",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${manifest.assetCount} assets · ${manifest.documentCount} documents · " +
                        "${manifest.reminderCount} reminders · ${manifest.eventCount} events",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = if (manifest.includesFiles) {
                        "Includes attached document files (checksums verified)."
                    } else {
                        "Records only — attached files were not included in this backup."
                    },
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(AssetGuardSpacing.space8))
                Button(
                    onClick = { showConfirm = true },
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Review restore")
                }
                TextButton(
                    onClick = onCancelInspection,
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
            Spacer(Modifier.height(AssetGuardSpacing.space16))
        }
    }

    if (showConfirm && inspection != null) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Restore this backup?") },
            text = {
                Text(
                    "Records with the same ids will be updated to the backup versions " +
                        "and missing records will be added. Records that are not in the " +
                        "backup are kept. Restoring the same backup again is safe and " +
                        "will not duplicate anything."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                        onConfirmRestore()
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
