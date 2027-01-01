package com.assetguard.app.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING_1 = "onboarding_1"
    const val ONBOARDING_2 = "onboarding_2"
    const val DASHBOARD = "dashboard"
    const val ASSETS = "assets"
    const val ASSET_DETAIL = "asset_detail"
    const val ASSET_ADD = "asset_add"
    const val ASSET_EDIT = "asset_edit"
    const val SEARCH = "search"
    const val CATEGORIES = "categories"
    const val SETTINGS = "settings"
    const val APPEARANCE = "appearance"
    const val CURRENCY = "currency"
    const val COMING_SOON = "coming_soon"

    fun assetDetail(assetId: Long): String = "$ASSET_DETAIL/$assetId"
    fun assetEdit(assetId: Long): String = "$ASSET_EDIT/$assetId"
    fun comingSoon(phase: Int, key: String): String = "$COMING_SOON/$phase/$key"
}
