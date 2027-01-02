package com.assetguard.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Fintech Vault Minimalism tokens — Royal Blue on Deep Navy.
 *
 * Light: Royal Blue `#2563EB` on soft `#F4F7FB` with pure-white cards and a
 * crisp 1dp `#E2E8F0` border. Dark: accessible Royal Blue `#60A5FA` on Deep
 * Navy `#0F172A` canvas with `#1E293B` surfaces and a 1dp `#334155` border.
 *
 * Semantic fills use the vivid brief colours (`#16A34A` / `#F59E0B` /
 * `#DC2626`) for graphics and rings, while `*Content` tokens carry the
 * WCAG-AA text variants (`#15803D` / `#B45309`) for pill labels — vivid
 * `#16A34A` on white is only 3.30:1 and `#F59E0B` on `#FEF3C7` is 1.93:1,
 * so they must never be used as small text.
 *
 * Verified pairs (WCAG 2.1, normal text ≥ 4.5:1):
 * Light — `#2563EB` on `#FFFFFF` 5.17:1 · `#FFFFFF` on `#2563EB` 5.17:1 ·
 * `#0F172A` on `#F4F7FB` 16.61:1 · `#475569` on `#F4F7FB` 7.05:1 ·
 * `#15803D` on `#DCFCE7` 4.57:1 · `#B45309` on `#FEF3C7` 4.51:1 ·
 * `#DC2626` on `#FFF5F5` 4.51:1 · `#1E3A8A` on `#DBEAFE` 8.49:1.
 * Dark — `#60A5FA` on `#0F172A` 7.02:1 · `#0F172A` on `#60A5FA` 7.02:1 ·
 * `#F1F5F9` on `#0F172A` 16.30:1 · `#94A3B8` on `#0F172A` 6.96:1 ·
 * `#4ADE80` on `#14532D` 5.23:1 · `#F59E0B` on `#451A03` 6.97:1 ·
 * `#F87171` on `#450A0A` 5.84:1 · `#DBEAFE` on `#1E3A8A` 8.49:1.
 */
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
    val onPrimaryContainer: Color,
    val secondary: Color,
    val accent: Color,
    val success: Color,
    val successContainer: Color,
    val successContent: Color,
    val warning: Color,
    val warningContainer: Color,
    val warningContent: Color,
    val danger: Color,
    val dangerContainer: Color,
    val dangerContent: Color,
    val info: Color,
    val cardBorder: Color,
    val surfaceElevated: Color,
    val ringTrack: Color
)

val LightTokens = AssetGuardColorTokens(
    bg = Color(0xFFF4F7FB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE9EFF7),
    outline = Color(0xFFE2E8F0),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    primary = Color(0xFF2563EB),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimary = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF1D4ED8),
    accent = Color(0xFFF59E0B),
    success = Color(0xFF16A34A),
    successContainer = Color(0xFFDCFCE7),
    successContent = Color(0xFF15803D),
    warning = Color(0xFFF59E0B),
    warningContainer = Color(0xFFFEF3C7),
    warningContent = Color(0xFFB45309),
    danger = Color(0xFFDC2626),
    dangerContainer = Color(0xFFFFF5F5),
    dangerContent = Color(0xFFDC2626),
    info = Color(0xFF0369A1),
    cardBorder = Color(0xFFE2E8F0),
    surfaceElevated = Color(0xFFFFFFFF),
    ringTrack = Color(0xFFE2E8F0)
)

val DarkTokens = AssetGuardColorTokens(
    bg = Color(0xFF0F172A),
    surface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFF2A3A52),
    outline = Color(0xFF334155),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    primary = Color(0xFF60A5FA),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimary = Color(0xFF0F172A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF93C5FD),
    accent = Color(0xFFFBBF24),
    success = Color(0xFF4ADE80),
    successContainer = Color(0xFF14532D),
    successContent = Color(0xFF4ADE80),
    warning = Color(0xFFF59E0B),
    warningContainer = Color(0xFF451A03),
    warningContent = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    dangerContainer = Color(0xFF450A0A),
    dangerContent = Color(0xFFF87171),
    info = Color(0xFF38BDF8),
    cardBorder = Color(0xFF334155),
    surfaceElevated = Color(0xFF24344E),
    ringTrack = Color(0xFF334155)
)

val LocalAssetGuardColors = staticCompositionLocalOf<AssetGuardColorTokens> { LightTokens }
