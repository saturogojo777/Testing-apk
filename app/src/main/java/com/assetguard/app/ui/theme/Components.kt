package com.assetguard.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.assetguard.app.util.WarrantyStatus

@Composable
fun StatusPill(
    status: WarrantyStatus,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAssetGuardColors.current
    val (container, content, label) = when (status) {
        WarrantyStatus.UNDER_WARRANTY ->
            Triple(tokens.successContainer, tokens.success, "Under warranty")
        WarrantyStatus.EXPIRING_SOON ->
            Triple(tokens.warningContainer, tokens.warning, "Expiring soon")
        WarrantyStatus.EXPIRED ->
            Triple(tokens.dangerContainer, tokens.danger, "Expired")
        WarrantyStatus.NO_WARRANTY ->
            Triple(tokens.surfaceVariant, tokens.textSecondary, "No warranty")
    }
    Surface(
        modifier = modifier,
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(AssetGuardSpacing.pill)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(
                horizontal = AssetGuardSpacing.space12,
                vertical = AssetGuardSpacing.space4
            ),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector = Icons.Outlined.Inventory2
) {
    val tokens = LocalAssetGuardColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(AssetGuardSpacing.space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(tokens.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = tokens.primary
            )
        }
        Spacer(Modifier.height(AssetGuardSpacing.space12))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(AssetGuardSpacing.space8))
        Text(
            text = body,
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(AssetGuardSpacing.space16))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
