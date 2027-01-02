package com.assetguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.assetguard.app.ui.theme.AssetGuardBorders
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.DarkTokens
import com.assetguard.app.ui.theme.LocalAssetGuardColors

@Composable
fun SplashScreen(onRoutingComplete: () -> Unit) {
    val tokens = LocalAssetGuardColors.current
    LaunchedEffect(Unit) {
        onRoutingComplete()
    }
    // AG monogram synced to the launcher: Royal Blue on Deep Navy.
    // Light: #60A5FA on #0F172A (7.02:1). Dark: #60A5FA on #1E293B (5.75:1).
    val isDark = tokens.bg == DarkTokens.bg
    val monogramBackground = if (isDark) tokens.surface else Color(0xFF0F172A)
    val monogramForeground = Color(0xFF60A5FA)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(88.dp),
            color = monogramBackground,
            shape = CircleShape,
            border = if (isDark) {
                BorderStroke(AssetGuardBorders.card, tokens.cardBorder)
            } else {
                null
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "AG",
                    color = monogramForeground,
                    fontSize = 32.sp,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }
        Spacer(Modifier.height(AssetGuardSpacing.space16))
        Text(
            text = "AssetGuard",
            color = tokens.textPrimary,
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(Modifier.height(AssetGuardSpacing.space8))
        Text(
            text = "Every asset. Every warranty. One passport.",
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(AssetGuardSpacing.space32))
        CircularProgressIndicator(color = tokens.primary)
    }
}
