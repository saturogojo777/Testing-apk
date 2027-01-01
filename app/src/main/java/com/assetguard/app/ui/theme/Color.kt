package com.assetguard.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class AssetGuardColorTokens(
    val bg: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primary: Color,
    val primaryContainer: Color,
    val onPrimary: Color,
    val secondary: Color,
    val accent: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color
)

val LightTokens = AssetGuardColorTokens(
    bg = Color(0xFFF6F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEF1F5),
    outline = Color(0xFFD8DEE7),
    textPrimary = Color(0xFF101828),
    textSecondary = Color(0xFF5A6474),
    primary = Color(0xFF0E7C66),
    primaryContainer = Color(0xFFD7F0E8),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF1D4ED8),
    accent = Color(0xFFF59E0B),
    success = Color(0xFF15803D),
    successContainer = Color(0xFFDCFCE7),
    warning = Color(0xFFB45309),
    warningContainer = Color(0xFFFEF3C7),
    danger = Color(0xFFDC2626),
    dangerContainer = Color(0xFFFFF5F5),
    info = Color(0xFF0369A1)
)

val DarkTokens = AssetGuardColorTokens(
    bg = Color(0xFF0B1220),
    surface = Color(0xFF131C2E),
    surfaceVariant = Color(0xFF1C2740),
    outline = Color(0xFF2A3650),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF9AA6B8),
    primary = Color(0xFF34D399),
    primaryContainer = Color(0xFF0B3B32),
    onPrimary = Color(0xFF04231B),
    secondary = Color(0xFF7EA6FF),
    accent = Color(0xFFFBBF24),
    success = Color(0xFF4ADE80),
    successContainer = Color(0xFF14532D),
    warning = Color(0xFFF59E0B),
    warningContainer = Color(0xFF451A03),
    danger = Color(0xFFF87171),
    dangerContainer = Color(0xFF450A0A),
    info = Color(0xFF38BDF8)
)

val LocalAssetGuardColors = staticCompositionLocalOf<AssetGuardColorTokens> { LightTokens }
