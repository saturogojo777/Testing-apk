package com.assetguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.assetguard.app.ui.theme.AssetGuardSpacing
import com.assetguard.app.ui.theme.LocalAssetGuardColors

@Composable
fun OnboardingScreen(
    slide: Int,
    onPrimaryAction: () -> Unit,
    onSkip: () -> Unit
) {
    require(slide == 1 || slide == 2)
    val tokens = LocalAssetGuardColors.current
    val headline = if (slide == 1) {
        "Every asset. One passport."
    } else {
        "Your records stay on this device."
    }
    val bullets = if (slide == 1) {
        listOf(
            "Keep purchase and warranty details together.",
            "Find the right record when you need it."
        )
    } else {
        listOf(
            "AssetGuard is local-first and works offline.",
            "Backup is a later Settings choice, not an onboarding step."
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AssetGuardSpacing.space24)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$slide / 2",
                color = tokens.textSecondary,
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.weight(1f))
            TextButton(
                onClick = onSkip,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Skip")
            }
        }
        Spacer(Modifier.height(AssetGuardSpacing.space32))
        Box(
            modifier = Modifier
                .size(144.dp)
                .background(tokens.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (slide == 1) Icons.Filled.Check else Icons.Filled.Info,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = tokens.primary
            )
        }
        Spacer(Modifier.height(AssetGuardSpacing.space24))
        Text(
            text = headline,
            color = tokens.textPrimary,
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(AssetGuardSpacing.space16))
        Column(verticalArrangement = Arrangement.spacedBy(AssetGuardSpacing.space12)) {
            bullets.forEach { bullet ->
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = "•",
                        color = tokens.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.size(AssetGuardSpacing.space8))
                    Text(
                        text = bullet,
                        color = tokens.textSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Spacer(Modifier.height(AssetGuardSpacing.space32))
        Button(
            onClick = onPrimaryAction,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(if (slide == 1) "Get started" else "Open dashboard")
        }
        Text(
            text = "No camera or notification permission is requested.",
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AssetGuardSpacing.space12)
        )
    }
}
