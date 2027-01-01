package com.assetguard.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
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

val AssetGuardShapes = Shapes(
    extraSmall = RoundedCornerShape(AssetGuardSpacing.input),
    small = RoundedCornerShape(AssetGuardSpacing.button),
    medium = RoundedCornerShape(AssetGuardSpacing.card),
    large = RoundedCornerShape(AssetGuardSpacing.sheetTop),
    extraLarge = RoundedCornerShape(AssetGuardSpacing.sheetTop)
)
