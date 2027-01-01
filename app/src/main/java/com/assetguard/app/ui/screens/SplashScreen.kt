package com.assetguard.app.ui.screens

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.LocalAssetGuardColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onRoutingComplete: () -> Unit) {
    val tokens = LocalAssetGuardColors.current
    LaunchedEffect(Unit) {
        delay(300L)
        onRoutingComplete()
    }
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(tokens.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "AG",
                color = tokens.primary,
                fontSize = 32.sp,
                style = MaterialTheme.typography.headlineSmall
            )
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
