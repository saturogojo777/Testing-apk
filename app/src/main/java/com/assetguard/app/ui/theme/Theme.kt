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
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.secondary,
            onSecondary = Color(0xFF04231B),
            secondaryContainer = tokens.primaryContainer,
            onSecondaryContainer = tokens.textPrimary,
            tertiary = tokens.accent,
            onTertiary = Color(0xFF101828),
            background = tokens.bg,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceVariant,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.outline,
            error = tokens.danger,
            onError = Color(0xFF450A0A),
            errorContainer = tokens.dangerContainer,
            onErrorContainer = tokens.danger
        )
    } else {
        lightColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.secondary,
            onSecondary = Color.White,
            secondaryContainer = tokens.primaryContainer,
            onSecondaryContainer = tokens.textPrimary,
            tertiary = tokens.accent,
            onTertiary = Color(0xFF101828),
            background = tokens.bg,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceVariant,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.outline,
            error = tokens.danger,
            onError = Color.White,
            errorContainer = tokens.dangerContainer,
            onErrorContainer = tokens.danger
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
