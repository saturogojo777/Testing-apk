package com.assetguard.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

/**
 * Calm Fintech Vault status pill: the vivid semantic colour at 16% alpha
 * over the card surface with a high-contrast AA text/icon tint and a 1dp
 * tinted border. (Real-device polish, bug 5 — replaces the loud solid
 * containers.) Text tints are deliberately darker/lighter than the `*Content`
 * tokens where the 16% tint would drop below 4.5:1, verified pairs:
 * Light — `#166534` on `success@16%`/`#FFFFFF` 5.96:1 · `#92400E` on
 * `warning@16%` 6.25:1 · `#B91C1C` on `danger@16%` 5.02:1 · `#475569` on
 * `textSecondary@16%` 5.95:1. Dark — `#4ADE80` 5.90:1 · `#FBBF24` 6.58:1 ·
 * `#FCA5A5` on `danger@16%`/`#1E293B` 6.09:1 · `#CBD5E1` on neutral tint 7.40:1.
 * Outline icons only, pill shape.
 */
@Composable
fun StatusPill(
    status: WarrantyStatus,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAssetGuardColors.current
    val isDark = tokens.bg == DarkTokens.bg
    val (tint, content, label, icon) = when (status) {
        WarrantyStatus.UNDER_WARRANTY ->
            Quad(
                tokens.success,
                if (isDark) tokens.successContent else androidx.compose.ui.graphics.Color(0xFF166534),
                "Under warranty",
                Icons.Outlined.CheckCircle
            )
        WarrantyStatus.EXPIRING_SOON ->
            Quad(
                tokens.warning,
                if (isDark) tokens.warningContent else androidx.compose.ui.graphics.Color(0xFF92400E),
                "Expiring soon",
                Icons.Outlined.Warning
            )
        WarrantyStatus.EXPIRED ->
            Quad(
                tokens.danger,
                if (isDark) androidx.compose.ui.graphics.Color(0xFFFCA5A5) else androidx.compose.ui.graphics.Color(0xFFB91C1C),
                "Expired",
                Icons.Outlined.Error
            )
        WarrantyStatus.NO_WARRANTY ->
            Quad(
                tokens.textSecondary,
                if (isDark) androidx.compose.ui.graphics.Color(0xFFCBD5E1) else tokens.textSecondary,
                "No warranty",
                Icons.Outlined.HelpOutline
            )
    }
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.16f),
        contentColor = content,
        shape = RoundedCornerShape(AssetGuardSpacing.pill),
        border = BorderStroke(AssetGuardBorders.hairline, content.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = AssetGuardSpacing.space12,
                vertical = AssetGuardSpacing.space4
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(AssetGuardSpacing.space4))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

private data class Quad(
    val tint: androidx.compose.ui.graphics.Color,
    val content: androidx.compose.ui.graphics.Color,
    val label: String,
    val icon: ImageVector
)

/**
 * Clean vault empty state: 64dp Royal Blue icon in a primary-container
 * circle, Deep Navy headline, secondary body, single 48dp primary action.
 */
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
                .background(tokens.primaryContainer, CircleShape),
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
            color = tokens.textPrimary,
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
            Button(
                onClick = onAction,
                modifier = Modifier.heightIn(min = AssetGuardSizes.touchTarget),
                shape = RoundedCornerShape(AssetGuardSpacing.button),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.primary,
                    contentColor = tokens.onPrimary
                )
            ) {
                Text(actionLabel)
            }
        }
    }
}
