@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.assetguard.app.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.assetguard.app.navigation.Routes
import com.assetguard.app.ui.theme.AssetGuardBorders
import com.assetguard.app.ui.theme.AssetGuardElevation
import com.assetguard.app.ui.theme.AssetGuardSizes
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.ui.theme.defaultSpatial
import com.assetguard.app.ui.theme.enterStagger
import com.assetguard.app.ui.theme.pressScale

@Composable
fun BottomNavigationShell(
    selectedRoute: String,
    onDashboard: () -> Unit,
    onAssets: () -> Unit,
    onAddOption: (phase: Int, key: String) -> Unit,
    onReminders: () -> Unit,
    onSettings: () -> Unit,
    content: @Composable () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    var addSheetVisible by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AssetGuardBorders.divider)
                        .background(tokens.outline)
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.surface,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AssetGuardSizes.bottomNavHeight)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VaultNavTab(
                            selected = selectedRoute == Routes.DASHBOARD,
                            onClick = onDashboard,
                            icon = Icons.Outlined.Home,
                            label = "Dashboard",
                            modifier = Modifier.weight(1f)
                        )
                        VaultNavTab(
                            selected = selectedRoute == Routes.ASSETS,
                            onClick = onAssets,
                            icon = Icons.Outlined.Inventory2,
                            label = "Assets",
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        VaultNavTab(
                            selected = selectedRoute == Routes.REMINDERS,
                            onClick = onReminders,
                            icon = Icons.Outlined.Notifications,
                            label = "Reminders",
                            modifier = Modifier.weight(1f)
                        )
                        VaultNavTab(
                            selected = selectedRoute == Routes.SETTINGS,
                            onClick = onSettings,
                            icon = Icons.Outlined.Settings,
                            label = "Settings",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            val fabInteractionSource = remember { MutableInteractionSource() }
            val fabPressed by fabInteractionSource.collectIsPressedAsState()
            FloatingActionButton(
                onClick = { addSheetVisible = true },
                interactionSource = fabInteractionSource,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-24).dp)
                    .size(AssetGuardSizes.fab)
                    .pressScale(fabPressed),
                shape = CircleShape,
                containerColor = tokens.primary,
                contentColor = tokens.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = AssetGuardElevation.fab
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
    if (addSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { addSheetVisible = false },
            containerColor = tokens.surface,
            tonalElevation = 3.dp,
            shape = RoundedCornerShape(
                topStart = AssetGuardSpacing.sheetTop,
                topEnd = AssetGuardSpacing.sheetTop
            ),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = AssetGuardSpacing.space8)
                        .size(
                            width = AssetGuardSizes.sheetHandleWidth,
                            height = AssetGuardSizes.sheetHandleHeight
                        )
                        .clip(CircleShape)
                        .background(tokens.surfaceVariant)
                )
            }
        ) {
            AddOptionsSheet(
                onDismiss = { addSheetVisible = false },
                onOptionSelected = { phase, key ->
                    addSheetVisible = false
                    onAddOption(phase, key)
                }
            )
        }
    }
}

@Composable
private fun VaultNavTab(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAssetGuardColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .height(AssetGuardSizes.bottomNavHeight)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        VaultNavIcon(selected = selected, icon = icon, description = label)
        BottomNavigationLabel(
            text = label,
            color = if (selected) tokens.primary else tokens.textSecondary
        )
    }
}

@Composable
private fun VaultNavIcon(selected: Boolean, icon: ImageVector, description: String) {
    val tokens = LocalAssetGuardColors.current
    // No alpha crossfade: the outgoing pill snaps off instantly and only the
    // incoming pill scales in, so tab switches never smudge a translucent
    // oval across the inactive tabs. (Real-device video, bug 2.)
    val alpha = if (selected) 1f else 0f
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.85f,
        animationSpec = defaultSpatial,
        label = "activeIndicatorScale"
    )
    Box(
        modifier = Modifier.size(
            width = AssetGuardSizes.activeIndicatorWidth,
            height = AssetGuardSizes.activeIndicatorHeight
        ),
        contentAlignment = Alignment.Center
    ) {
        // The fade/scale applies ONLY to the pill highlight layer. The icon
        // below must never inherit it: wrapping the icon in alpha=0 made
        // every unselected tab icon invisible (real-device bug).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                }
                .background(tokens.primaryContainer, RoundedCornerShape(AssetGuardSpacing.pill))
        )
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (selected) tokens.primary else tokens.textSecondary,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun BottomNavigationLabel(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = text,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 10.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.sp
        )
    )
}

@Composable
private fun AddOptionsSheet(
    onDismiss: () -> Unit,
    onOptionSelected: (phase: Int, key: String) -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AssetGuardSpacing.space24, vertical = AssetGuardSpacing.space16)
    ) {
        Text(
            text = "Add",
            color = tokens.textPrimary,
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(AssetGuardSpacing.space4))
        Text(
            text = "Choose how to add an asset",
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(AssetGuardSpacing.space16))
        AddOptionRow(
            label = "Add manually",
            icon = Icons.Outlined.Edit,
            index = 0,
            onClick = { onOptionSelected(2, "add") }
        )
        AddOptionRow(
            label = "Scan receipt",
            icon = Icons.Outlined.Receipt,
            index = 1,
            onClick = { onOptionSelected(3, "scan_receipt") }
        )
        AddOptionRow(
            label = "Scan barcode/QR",
            icon = Icons.Outlined.QrCodeScanner,
            index = 2,
            onClick = { onOptionSelected(3, "barcode") }
        )
        AddOptionRow(
            label = "Restore backup",
            icon = Icons.Outlined.Backup,
            index = 3,
            onClick = { onOptionSelected(4, "backup") }
        )
        TextButton(
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AssetGuardSizes.touchTarget)
        ) {
            Text("Cancel")
        }
    }
}

@Composable
private fun AddOptionRow(
    label: String,
    icon: ImageVector,
    index: Int,
    onClick: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AssetGuardSpacing.space4)
            .enterStagger(index)
            .pressScale(pressed)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        color = tokens.surface,
        shape = RoundedCornerShape(AssetGuardSpacing.card),
        border = BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = AssetGuardSizes.touchTarget)
                .padding(horizontal = AssetGuardSpacing.space16),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(tokens.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(AssetGuardSpacing.space12))
            Text(
                text = label,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = tokens.textSecondary
            )
        }
    }
}
