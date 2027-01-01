package com.assetguard.app.data.local

object DefaultData {
    const val UNCATEGORIZED_CATEGORY_ID: Long = 1L

    val defaultCategories: List<Category> = listOf(
        Category(
            id = UNCATEGORIZED_CATEGORY_ID,
            name = "Uncategorized",
            isSystem = true,
            createdAt = 0L
        ),
        Category(id = 2L, name = "Electronics", createdAt = 0L),
        Category(id = 3L, name = "Home & Garden", createdAt = 0L),
        Category(id = 4L, name = "Vehicles", createdAt = 0L),
        Category(id = 5L, name = "Other", createdAt = 0L)
    )
}
