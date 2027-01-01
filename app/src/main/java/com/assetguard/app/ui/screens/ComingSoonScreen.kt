package com.assetguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.assetguard.app.ui.common.ScreenHeader
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.LocalAssetGuardColors

@Composable
fun ComingSoonScreen(
    phase: Int,
    feature: String,
    onBack: () -> Unit
) {
    val tokens = LocalAssetGuardColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = feature, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AssetGuardSpacing.space24),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = tokens.primary,
                modifier = Modifier.padding(bottom = AssetGuardSpacing.space16)
            )
            Text(
                text = "Coming in Phase $phase",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(AssetGuardSpacing.space12))
            Text(
                text = "$feature is not implemented yet in this build. No data has been created or simulated.",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(AssetGuardSpacing.space24))
            Button(onClick = onBack) {
                Text("Back")
            }
        }
    }
}
