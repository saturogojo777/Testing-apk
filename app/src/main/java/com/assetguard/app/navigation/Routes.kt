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
    const val RECEIPT_CAPTURE = "receipt_capture"
    const val RECEIPT_REVIEW = "receipt_review"
    const val BARCODE_SCAN = "barcode_scan"
    const val ASSET_DOCUMENTS = "asset_documents"
    const val DOCUMENT_VIEWER = "document_viewer"

    fun assetDetail(assetId: Long): String = "$ASSET_DETAIL/$assetId"
    fun assetEdit(assetId: Long): String = "$ASSET_EDIT/$assetId"
    fun assetDocuments(assetId: Long): String = "$ASSET_DOCUMENTS/$assetId"
    fun documentViewer(assetId: Long, documentId: Long): String =
        "$DOCUMENT_VIEWER/$assetId/$documentId"
    fun comingSoon(phase: Int, key: String): String = "$COMING_SOON/$phase/$key"
}
