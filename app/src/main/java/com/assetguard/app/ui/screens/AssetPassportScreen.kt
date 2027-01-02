package com.assetguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.assetguard.app.data.local.Asset
import com.assetguard.app.data.local.Category
import com.assetguard.app.data.local.Document
import com.assetguard.app.data.local.DocumentStore
import com.assetguard.app.data.local.Event
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.common.ThumbnailImage
import com.assetguard.app.ui.theme.AssetGuardBorders
import com.assetguard.app.ui.theme.AssetGuardSizes
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.DarkTokens
import com.assetguard.app.ui.theme.EmptyState
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.ui.theme.NumeralStyles
import com.assetguard.app.ui.theme.StatusPill
import com.assetguard.app.ui.theme.enterStagger
import com.assetguard.app.ui.theme.pressScale
import com.assetguard.app.ui.theme.rememberAnimatedProgress
import com.assetguard.app.ui.theme.rememberConfirmationHaptic
import com.assetguard.app.ui.theme.tnum
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.WarrantyStatus
import com.assetguard.app.util.WarrantyUtils
import java.time.LocalDate
import kotlinx.coroutines.delay

/**
 * Digital Ownership Passport (locked Light/Dark design): flat Royal Blue
 * header band, rounded-top vault canvas with bordered stat/serial/details
 * cards, documents strip, quiet on-device trust line and an anchored
 * Edit / Reminders / Export PDF / More action bar. All data comes from the
 * existing [Asset]/[Document] models via [WarrantyUtils], [FormatUtils] and
 * [DocumentStore] — no schema or business-logic changes.
 */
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.bg)
        ) {
            ScreenHeader(title = "Asset passport", onBack = onBack)
            EmptyState(
                title = "Asset unavailable",
                body = "It may have been deleted or is still loading."
            )
        }
        return
    }

    val context = LocalContext.current
    val store = remember { DocumentStore(context) }
    var showDeleteDialog by remember(asset.id) { mutableStateOf(false) }
    val evaluation = WarrantyUtils.evaluate(
        FormatUtils.fromEpoch(asset.warrantyEnd),
        LocalDate.now()
    )
    val categoryName = categories.firstOrNull { it.id == asset.categoryId }?.name
        ?: "Uncategorized"
    val assetCurrency = DisplayCurrency.fromCode(asset.currency) ?: displayCurrency
    val isDark = tokens.bg == DarkTokens.bg
    val headerColor = if (isDark) Color(0xFF1E40AF) else tokens.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(headerColor)
    ) {
        PassportHeader(
            asset = asset,
            categoryName = categoryName,
            status = evaluation.status,
            headerColor = headerColor,
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(
                    RoundedCornerShape(
                        topStart = AssetGuardSpacing.sheetTop,
                        topEnd = AssetGuardSpacing.sheetTop
                    )
                )
                .background(tokens.bg)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AssetGuardSpacing.space16)
                    .padding(top = AssetGuardSpacing.space16, bottom = AssetGuardSpacing.space8)
            ) {
                HeroStatCard(
                    asset = asset,
                    entryCurrency = assetCurrency,
                    dateFormat = dateFormat,
                    status = evaluation.status,
                    daysRemaining = evaluation.daysRemaining,
                    modifier = Modifier.enterStagger(0)
                )
                Spacer(Modifier.height(AssetGuardSpacing.space12))
                SerialNumberBox(
                    serialNumber = asset.serialNumber,
                    onEdit = onEdit,
                    modifier = Modifier.enterStagger(1)
                )
                val detailRows = buildList {
                    asset.brand.trim().takeIf { it.isNotEmpty() }?.let { add("Brand" to it) }
                    asset.model.trim().takeIf { it.isNotEmpty() }?.let { add("Model" to it) }
                    asset.retailer.trim().takeIf { it.isNotEmpty() }?.let { add("Retailer" to it) }
                    asset.warrantyProvider.trim().takeIf { it.isNotEmpty() }?.let { add("Provider" to it) }
                    asset.warrantyTerms.trim().takeIf { it.isNotEmpty() }?.let { add("Terms" to it) }
                    asset.notes.trim().takeIf { it.isNotEmpty() }?.let { add("Notes" to it) }
                }
                if (detailRows.isNotEmpty()) {
                    Spacer(Modifier.height(AssetGuardSpacing.space12))
                    PassportDetailsCard(
                        rows = detailRows,
                        modifier = Modifier.enterStagger(2)
                    )
                }
                Spacer(Modifier.height(AssetGuardSpacing.space20))
                Column(modifier = Modifier.enterStagger(3)) {
                    Text(
                        text = "Documents",
                        color = tokens.textPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(AssetGuardSpacing.space12))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(AssetGuardSpacing.space8)
                    ) {
                        documents.forEach { document ->
                            DocumentTile(
                                document = document,
                                thumbnailPath = store.thumbnailFor(document.uri)
                                    ?: document.uri.takeIf { store.isImage(it) },
                                onClick = onDocuments
                            )
                        }
                        AddDocumentTile(onClick = onDocuments)
                    }
                }
            }
            Spacer(Modifier.height(AssetGuardSpacing.space20))
            TrustMicroLine()
            Spacer(Modifier.height(AssetGuardSpacing.space16))
        }
        PassportBottomBar(
            onEdit = onEdit,
            onReminders = onWarranty,
            onExport = onExport,
            onDeleteRequest = { showDeleteDialog = true },
            onWarrantyDetails = onWarranty
        )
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
                    Text("Delete", color = tokens.dangerContent)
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
private fun PassportHeader(
    asset: Asset,
    categoryName: String,
    status: WarrantyStatus,
    headerColor: Color,
    onBack: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    val isDark = tokens.bg == DarkTokens.bg
    val subtitle = listOfNotNull(
        asset.retailer.trim().takeIf { it.isNotEmpty() },
        categoryName.trim().takeIf { it.isNotEmpty() }
    ).joinToString(" · ")
    // StatusPill tints at 16% alpha are tuned for card surfaces; backing it
    // with white (light) / surface (dark) keeps its text WCAG AA on the
    // Royal Blue band.
    val pillBacking = if (isDark) tokens.surface else Color.White
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerColor)
            .padding(horizontal = AssetGuardSpacing.space16)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(AssetGuardSizes.touchTarget)
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = "ASSETGUARD PASSPORT",
                modifier = Modifier.weight(1f),
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp
                ),
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier.size(AssetGuardSizes.touchTarget),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = asset.name.ifBlank { "Untitled asset" },
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle.isNotEmpty()) {
            Spacer(Modifier.height(AssetGuardSpacing.space4))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(AssetGuardSpacing.space12))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(AssetGuardSpacing.pill))
                .background(pillBacking)
        ) {
            StatusPill(status = status)
        }
        Spacer(Modifier.height(AssetGuardSpacing.space20))
    }
}

@Composable
private fun HeroStatCard(
    asset: Asset,
    entryCurrency: DisplayCurrency,
    dateFormat: DateFormat,
    status: WarrantyStatus,
    daysRemaining: Long?,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAssetGuardColors.current
    val microLabel = MaterialTheme.typography.labelMedium.copy(
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )
    val warrantyStart = FormatUtils.fromEpoch(asset.warrantyStart)
        ?: FormatUtils.fromEpoch(asset.purchaseDate)
    val warrantyEnd = FormatUtils.fromEpoch(asset.warrantyEnd)
    val totalDays = if (warrantyStart != null && warrantyEnd != null) {
        WarrantyUtils.daysBetween(warrantyStart, warrantyEnd)
    } else {
        0L
    }
    val remainingFraction = if (totalDays > 0L && daysRemaining != null) {
        (daysRemaining.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedFraction = rememberAnimatedProgress(remainingFraction)
    val progressColor = when (status) {
        WarrantyStatus.UNDER_WARRANTY -> tokens.success
        WarrantyStatus.EXPIRING_SOON -> tokens.warning
        WarrantyStatus.EXPIRED -> tokens.danger
        WarrantyStatus.NO_WARRANTY -> tokens.warning
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tokens.surface,
        shape = RoundedCornerShape(AssetGuardSpacing.card),
        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
    ) {
        Column(modifier = Modifier.padding(AssetGuardSpacing.space16)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WARRANTY LEFT",
                        color = tokens.textSecondary,
                        style = microLabel
                    )
                    Spacer(Modifier.height(AssetGuardSpacing.space4))
                    when (status) {
                        WarrantyStatus.UNDER_WARRANTY,
                        WarrantyStatus.EXPIRING_SOON -> Row(
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = daysRemaining?.toString() ?: "—",
                                color = tokens.primary,
                                style = NumeralStyles.large
                            )
                            Spacer(Modifier.width(AssetGuardSpacing.space4))
                            Text(
                                text = if (daysRemaining == 1L) "day" else "days",
                                color = tokens.textSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        WarrantyStatus.EXPIRED -> Text(
                            text = "Expired",
                            color = tokens.dangerContent,
                            style = NumeralStyles.medium.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                        WarrantyStatus.NO_WARRANTY -> Text(
                            text = "—",
                            color = tokens.textSecondary,
                            style = NumeralStyles.large
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(AssetGuardBorders.divider)
                        .height(48.dp)
                        .background(tokens.outline)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = AssetGuardSpacing.space16)
                ) {
                    Text(
                        text = "PURCHASE VALUE",
                        color = tokens.textSecondary,
                        style = microLabel
                    )
                    Spacer(Modifier.height(AssetGuardSpacing.space4))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = FormatUtils.formatMoney(asset.purchasePrice, entryCurrency),
                            color = tokens.textPrimary,
                            style = MaterialTheme.typography.titleMedium.tnum()
                                .copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(AssetGuardSpacing.space4))
                        Text(
                            text = entryCurrency.code,
                            color = tokens.textSecondary,
                            style = NumeralStyles.caption,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Spacer(Modifier.height(AssetGuardSpacing.space4))
                    Text(
                        text = if (asset.purchasePrice != null) "Entry currency" else "Not recorded",
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Spacer(Modifier.height(AssetGuardSpacing.space12))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(AssetGuardSpacing.pill))
                    .background(tokens.ringTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .background(progressColor)
                )
            }
            Spacer(Modifier.height(AssetGuardSpacing.space8))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = FormatUtils.formatDate(asset.purchaseDate, dateFormat),
                    color = tokens.textSecondary,
                    style = NumeralStyles.caption
                )
                Text(
                    text = FormatUtils.formatDate(asset.warrantyEnd, dateFormat),
                    color = tokens.textSecondary,
                    style = NumeralStyles.caption
                )
            }
        }
    }
}

@Composable
private fun SerialNumberBox(
    serialNumber: String,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAssetGuardColors.current
    val clipboardManager = LocalClipboardManager.current
    val confirmHaptic = rememberConfirmationHaptic()
    val serial = serialNumber.trim()
    var copied by remember(serial) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1600L)
            copied = false
        }
    }
    val microLabel = MaterialTheme.typography.labelMedium.copy(
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tokens.surface,
        shape = RoundedCornerShape(AssetGuardSpacing.card),
        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = AssetGuardSpacing.space16,
                vertical = AssetGuardSpacing.space8
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SERIAL NUMBER",
                    color = tokens.textSecondary,
                    style = microLabel
                )
                Spacer(Modifier.height(AssetGuardSpacing.space4))
                if (serial.isNotEmpty()) {
                    Text(
                        text = serial,
                        color = tokens.textPrimary,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Not recorded",
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if (serial.isNotEmpty()) {
                IconButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(serial))
                        copied = true
                        confirmHaptic()
                    },
                    modifier = Modifier.size(AssetGuardSizes.touchTarget)
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = if (copied) "Copied" else "Copy serial number",
                        tint = if (copied) tokens.successContent else tokens.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.heightIn(min = AssetGuardSizes.touchTarget)
                ) {
                    Text("Add")
                }
            }
        }
    }
}

@Composable
private fun PassportDetailsCard(
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAssetGuardColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tokens.surface,
        shape = RoundedCornerShape(AssetGuardSpacing.card),
        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
    ) {
        Column {
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AssetGuardSpacing.space16)
                            .height(AssetGuardBorders.divider)
                            .background(tokens.outline)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = AssetGuardSpacing.space16,
                            vertical = AssetGuardSpacing.space12
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.width(104.dp)
                    )
                    Text(
                        text = value,
                        color = tokens.textPrimary,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.SansSerif
                        ),
                        textAlign = TextAlign.End,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentTile(
    document: Document,
    thumbnailPath: String?,
    onClick: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val label = when (document.type.uppercase()) {
        "RECEIPT" -> "Receipt"
        "WARRANTY" -> "Warranty card"
        "MANUAL" -> "Manual"
        else -> document.label.trim().ifBlank { "Document" }
    }
    val fallbackIcon = when (document.type.uppercase()) {
        "RECEIPT" -> Icons.Outlined.Receipt
        "WARRANTY" -> Icons.Outlined.VerifiedUser
        "MANUAL" -> Icons.Outlined.MenuBook
        else -> Icons.Outlined.Description
    }
    Surface(
        modifier = Modifier
            .width(76.dp)
            .height(92.dp)
            .pressScale(pressed)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        color = tokens.surface,
        shape = RoundedCornerShape(AssetGuardSpacing.card),
        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AssetGuardSpacing.space8),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(AssetGuardSpacing.input))
                    .background(tokens.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                ThumbnailImage(path = thumbnailPath, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = tokens.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.height(AssetGuardSpacing.space8))
            Text(
                text = label,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddDocumentTile(onClick: () -> Unit) {
    val tokens = LocalAssetGuardColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val dashColor = tokens.textSecondary.copy(alpha = 0.45f)
    val cornerRadius = AssetGuardSpacing.card
    Box(
        modifier = Modifier
            .width(76.dp)
            .height(92.dp)
            .clip(RoundedCornerShape(cornerRadius))
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    topLeft = Offset(1f, 1f),
                    size = Size(size.width - 2f, size.height - 2f),
                    cornerRadius = CornerRadius(cornerRadius.toPx() - 1f),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }
            .pressScale(pressed)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "Add document",
                tint = tokens.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(AssetGuardSpacing.space4))
            Text(
                text = "Add",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun TrustMicroLine() {
    val tokens = LocalAssetGuardColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AssetGuardBorders.divider)
                .background(tokens.outline)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AssetGuardSpacing.space12),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = tokens.textSecondary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(AssetGuardSpacing.space8))
            Text(
                text = "On-device only",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AssetGuardBorders.divider)
                .background(tokens.outline)
        )
    }
}

@Composable
private fun PassportBottomBar(
    onEdit: () -> Unit,
    onReminders: () -> Unit,
    onExport: () -> Unit,
    onDeleteRequest: () -> Unit,
    onWarrantyDetails: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    var moreMenuExpanded by remember { mutableStateOf(false) }
    val editInteractionSource = remember { MutableInteractionSource() }
    val editPressed by editInteractionSource.collectIsPressedAsState()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = tokens.surface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AssetGuardBorders.divider)
                    .background(tokens.outline)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = AssetGuardSpacing.space16,
                        vertical = AssetGuardSpacing.space12
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AssetGuardSpacing.space8)
            ) {
                Button(
                    onClick = onEdit,
                    interactionSource = editInteractionSource,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = AssetGuardSizes.touchTarget)
                        .pressScale(editPressed),
                    shape = RoundedCornerShape(AssetGuardSpacing.button),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    )
                ) {
                    Text("Edit")
                }
                PassportBottomAction(
                    icon = Icons.Outlined.Notifications,
                    label = "Reminders",
                    onClick = onReminders
                )
                PassportBottomAction(
                    icon = Icons.Outlined.Share,
                    label = "Export PDF",
                    onClick = onExport
                )
                Box {
                    PassportBottomAction(
                        icon = Icons.Outlined.MoreHoriz,
                        label = "More",
                        onClick = { moreMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = moreMenuExpanded,
                        onDismissRequest = { moreMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Warranty details") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = tokens.primary
                                )
                            },
                            onClick = {
                                moreMenuExpanded = false
                                onWarrantyDetails()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = tokens.dangerContent) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = tokens.dangerContent
                                )
                            },
                            onClick = {
                                moreMenuExpanded = false
                                onDeleteRequest()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PassportBottomAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .width(62.dp)
            .heightIn(min = AssetGuardSizes.touchTarget)
            .clip(RoundedCornerShape(AssetGuardSpacing.input))
            .pressScale(pressed)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(vertical = AssetGuardSpacing.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tokens.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = tokens.textPrimary,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
