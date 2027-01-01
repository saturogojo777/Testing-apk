package com.assetguard.app.data.local

data class CategoryDeleteResult(
    val assets: List<Asset>,
    val categories: List<Category>
)

/** Pure mirror of the transactional DAO rule, suitable for JVM unit tests. */
object CategoryOperations {
    fun canRename(category: Category): Boolean =
        !category.isSystem && category.id != DefaultData.UNCATEGORIZED_CATEGORY_ID

    fun deleteSafely(
        categoryId: Long,
        assets: List<Asset>,
        categories: List<Category>
    ): CategoryDeleteResult {
        val category = categories.firstOrNull { it.id == categoryId } ?: return CategoryDeleteResult(
            assets = assets,
            categories = categories
        )
        if (categoryId == DefaultData.UNCATEGORIZED_CATEGORY_ID || category.isSystem) {
            return CategoryDeleteResult(assets = assets, categories = categories)
        }
        return CategoryDeleteResult(
            assets = assets.map { asset ->
                if (asset.categoryId == categoryId) {
                    asset.copy(categoryId = DefaultData.UNCATEGORIZED_CATEGORY_ID)
                } else {
                    asset
                }
            },
            categories = categories.filterNot { it.id == categoryId }
        )
    }
}
