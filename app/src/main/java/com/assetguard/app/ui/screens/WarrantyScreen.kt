package com.assetguard.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Reminder
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.ui.theme.StatusPill
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.WarrantyStatus
import com.assetguard.app.util.WarrantyUtils
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * S-AST-09 basic warranty tracking: coverage state, days remaining,
 * provider/terms, linked reminders, and jump-offs to edit/export.
 * Maintenance & service records are post-MVP and intentionally absent.
 */
@Composable
fun WarrantyScreen(
    asset: Asset?,
    reminders: List<Reminder>,
    dateFormat: DateFormat,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onAddReminder: () -> Unit,
    onOpenReminder: (Long) -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Warranty", onBack = onBack)
        if (asset == null) {
            EmptyState(
                title = "Asset unavailable",
                body = "It may have been deleted or is still loading."
            )
            return@Column
        }

        val today = LocalDate.now()
        val evaluation = WarrantyUtils.evaluate(
            FormatUtils.fromEpoch(asset.warrantyEnd),
            today
        )
        val progress = warrantyProgress(asset, today)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = asset.name,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusPill(status = evaluation.status)
                Text(
                    text = when (evaluation.status) {
                        WarrantyStatus.NO_WARRANTY -> "No end date set"
                        WarrantyStatus.EXPIRED ->
                            "Expired ${-(evaluation.daysRemaining ?: 0L)} days ago"
                        else -> "${evaluation.daysRemaining} days remaining"
                    },
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (progress != null) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(8.dp)
                )
                Text(
                    text = "${(progress * 100).toInt()}% of the warranty period has passed",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(8.dp))
            InfoRow(
                label = "Warranty start",
                value = FormatUtils.formatDate(asset.warrantyStart, dateFormat)
            )
            InfoRow(
                label = "Warranty end",
                value = FormatUtils.formatDate(asset.warrantyEnd, dateFormat)
            )
            InfoRow(
                label = "Warranty provider",
                value = asset.warrantyProvider.ifBlank { "—" }
            )
            InfoRow(
                label = "Warranty terms",
                value = asset.warrantyTerms.ifBlank { "—" }
            )

            if (evaluation.status == WarrantyStatus.NO_WARRANTY) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "No warranty dates yet. Add a warranty end date in Edit to start reminders.",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Edit warranty")
                }
                TextButton(
                    onClick = onExport,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Basic export")
                }
            }
            TextButton(
                onClick = onAddReminder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 48.dp)
            ) {
                Text("Add reminder")
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Linked reminders",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
            if (reminders.isEmpty()) {
                Text(
                    text = "No reminders yet. Enabled 30/7/1-day rules generate warranty reminders automatically.",
                    color = tokens.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                reminders.forEach { reminder ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable { onOpenReminder(reminder.id) },
                        color = tokens.surface,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = reminder.title.ifBlank { "Reminder" },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Due ${FormatUtils.formatDate(reminder.dueAt, dateFormat)} · ${reminder.status}",
                                color = tokens.textSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun warrantyProgress(asset: Asset, today: LocalDate): Float? {
    val start = FormatUtils.fromEpoch(asset.warrantyStart) ?: return null
    val end = FormatUtils.fromEpoch(asset.warrantyEnd) ?: return null
    val total = ChronoUnit.DAYS.between(start, end)
    if (total <= 0L) return null
    val elapsed = ChronoUnit.DAYS.between(start, today).coerceIn(0L, total)
    return elapsed.toFloat() / total.toFloat()
}
