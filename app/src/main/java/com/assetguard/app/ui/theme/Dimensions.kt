package com.assetguard.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AssetGuardSpacing {
    val space4 = 4.dp
    val space8 = 8.dp
    val space12 = 12.dp
    val space16 = 16.dp
    val space20 = 20.dp
    val space24 = 24.dp
    val space32 = 32.dp
    val space40 = 40.dp
    val space56 = 56.dp
    val input = 12.dp
    val button = 14.dp
    val card = 16.dp
    val sheetTop = 24.dp
    val pill = 999.dp
}

/**
 * Crisp 1dp border / surface hierarchy for Fintech Vault Minimalism.
 * Cards are flat white (or `#1E293B`) with a 1dp border; elevation is
 * reserved for the FAB and sheets only.
 */
object AssetGuardBorders {
    val hairline: Dp = 1.dp
    val card: Dp = 1.dp
    val sheet: Dp = 1.dp
    val divider: Dp = 1.dp
    val focusRing: Dp = 2.dp
}

/** Elevation is intentionally minimal: cards 0dp, FAB/sheets only. */
object AssetGuardElevation {
    val card: Dp = 0.dp
    val sheet: Dp = 3.dp
    val fab: Dp = 4.dp
    val dialog: Dp = 6.dp
}

/** Touch-target and shell sizes (48dp minimum per accessibility contract). */
object AssetGuardSizes {
    val touchTarget: Dp = 48.dp
    val bottomNavHeight: Dp = 64.dp
    val fab: Dp = 56.dp
    val thumbnail: Dp = 48.dp
    val coverageRing: Dp = 96.dp
    val coverageRingStroke: Dp = 8.dp
    val coverageRingHero: Dp = 160.dp
    val coverageRingStrokeHero: Dp = 12.dp
    val activeIndicatorWidth: Dp = 56.dp
    val activeIndicatorHeight: Dp = 28.dp
    val sheetHandleWidth: Dp = 32.dp
    val sheetHandleHeight: Dp = 4.dp
}

val AssetGuardShapes = Shapes(
    extraSmall = RoundedCornerShape(AssetGuardSpacing.input),
    small = RoundedCornerShape(AssetGuardSpacing.button),
    medium = RoundedCornerShape(AssetGuardSpacing.card),
    large = RoundedCornerShape(AssetGuardSpacing.sheetTop),
    extraLarge = RoundedCornerShape(AssetGuardSpacing.sheetTop)
)
