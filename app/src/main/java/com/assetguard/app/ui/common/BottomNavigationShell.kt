@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.assetguard.app.ui.common

import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import com.assetguard.app.ui.theme.AssetGuardSizes
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import com.assetguard.app.ui.theme.defaultSpatial
import com.assetguard.app.ui.theme.enterStagger
import com.assetguard.app.ui.theme.fastSpatialDp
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
                NavigationBar(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = tokens.surface,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ) {
                    NavigationBarItem(
                        selected = selectedRoute == Routes.DASHBOARD,
                        onClick = onDashboard,
                        icon = {
                            VaultNavIcon(
                                selected = selectedRoute == Routes.DASHBOARD,
                                icon = Icons.Outlined.Home,
                                description = "Dashboard"
                            )
                        },
                        label = { BottomNavigationLabel("Dashboard") },
                        colors = vaultNavColors(tokens)
                    )
                    NavigationBarItem(
                        selected = selectedRoute == Routes.ASSETS,
                        onClick = onAssets,
                        icon = {
                            VaultNavIcon(
                                selected = selectedRoute == Routes.ASSETS,
                                icon = Icons.Outlined.Inventory2,
                                description = "Assets"
                            )
                        },
                        label = { BottomNavigationLabel("Assets") },
                        colors = vaultNavColors(tokens)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    NavigationBarItem(
                        selected = selectedRoute == Routes.REMINDERS,
                        onClick = onReminders,
                        icon = {
                            VaultNavIcon(
                                selected = selectedRoute == Routes.REMINDERS,
                                icon = Icons.Outlined.Notifications,
                                description = "Reminders"
                            )
                        },
                        label = { BottomNavigationLabel("Reminders") },
                        colors = vaultNavColors(tokens)
                    )
                    NavigationBarItem(
                        selected = selectedRoute == Routes.SETTINGS,
                        onClick = onSettings,
                        icon = {
                            VaultNavIcon(
                                selected = selectedRoute == Routes.SETTINGS,
                                icon = Icons.Outlined.Settings,
                                description = "Settings"
                            )
                        },
                        label = { BottomNavigationLabel("Settings") },
                        colors = vaultNavColors(tokens)
                    )
                }
            }
            val fabInteractionSource = remember { MutableInteractionSource() }
            val fabPressed by fabInteractionSource.collectIsPressedAsState()
            val fabCorner by animateDpAsState(
                targetValue = if (fabPressed) 20.dp else 16.dp,
                animationSpec = fastSpatialDp,
                label = "fabMorph"
            )
            FloatingActionButton(
                onClick = { addSheetVisible = true },
                interactionSource = fabInteractionSource,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-24).dp)
                    .size(AssetGuardSizes.fab)
                    .pressScale(fabPressed),
                shape = RoundedCornerShape(fabCorner),
                containerColor = tokens.primary,
                contentColor = tokens.onPrimary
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
private fun vaultNavColors(
    tokens: com.assetguard.app.ui.theme.AssetGuardColorTokens
) = NavigationBarItemDefaults.colors(
    selectedIconColor = tokens.primary,
    selectedTextColor = tokens.primary,
    unselectedIconColor = tokens.textSecondary,
    unselectedTextColor = tokens.textSecondary,
    // Custom animated pill in VaultNavIcon; suppress the built-in indicator.
    indicatorColor = androidx.compose.ui.graphics.Color.Transparent
)

@Composable
private fun VaultNavIcon(selected: Boolean, icon: ImageVector, description: String) {
    val tokens = LocalAssetGuardColors.current
    val alpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = defaultSpatial,
        label = "activeIndicatorAlpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.85f,
        animationSpec = defaultSpatial,
        label = "activeIndicatorScale"
    )
    Box(
        modifier = Modifier
            .size(
                width = AssetGuardSizes.activeIndicatorWidth,
                height = AssetGuardSizes.activeIndicatorHeight
            )
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            }
            .background(tokens.primaryContainer, RoundedCornerShape(AssetGuardSpacing.pill)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (selected) tokens.primary else tokens.textSecondary
        )
    }
}

@Composable
private fun BottomNavigationLabel(text: String) {
    Text(
        text = text,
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
