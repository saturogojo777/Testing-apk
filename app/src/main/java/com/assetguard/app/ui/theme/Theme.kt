package com.assetguard.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

@Composable
fun AssetGuardTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val tokens = if (darkTheme) DarkTokens else LightTokens
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondary = tokens.secondary,
            onSecondary = tokens.bg,
            secondaryContainer = tokens.primaryContainer,
            onSecondaryContainer = tokens.onPrimaryContainer,
            tertiary = tokens.accent,
            onTertiary = Color(0xFF0F172A),
            background = tokens.bg,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceVariant,
            onSurfaceVariant = tokens.textSecondary,
            surfaceContainerLowest = tokens.bg,
            surfaceContainerLow = tokens.surface,
            surfaceContainer = tokens.surface,
            surfaceContainerHigh = tokens.surfaceElevated,
            surfaceContainerHighest = tokens.surfaceVariant,
            outline = tokens.outline,
            outlineVariant = tokens.cardBorder,
            error = tokens.danger,
            onError = Color(0xFF450A0A),
            errorContainer = tokens.dangerContainer,
            onErrorContainer = tokens.dangerContent
        )
    } else {
        lightColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondary = tokens.secondary,
            onSecondary = Color.White,
            secondaryContainer = tokens.primaryContainer,
            onSecondaryContainer = tokens.onPrimaryContainer,
            tertiary = tokens.accent,
            onTertiary = Color(0xFF0F172A),
            background = tokens.bg,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceVariant,
            onSurfaceVariant = tokens.textSecondary,
            surfaceContainerLowest = tokens.surface,
            surfaceContainerLow = tokens.bg,
            surfaceContainer = tokens.surface,
            surfaceContainerHigh = tokens.surfaceElevated,
            surfaceContainerHighest = tokens.surfaceVariant,
            outline = tokens.outline,
            outlineVariant = tokens.cardBorder,
            error = tokens.danger,
            onError = Color.White,
            errorContainer = tokens.dangerContainer,
            onErrorContainer = tokens.dangerContent
        )
    }

    CompositionLocalProvider(LocalAssetGuardColors provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AssetGuardTypography,
            shapes = AssetGuardShapes,
            content = content
        )
    }
}
