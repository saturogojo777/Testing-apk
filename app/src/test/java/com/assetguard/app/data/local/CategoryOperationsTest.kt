package com.assetguard.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryOperationsTest {
    private val uncategorized = Category(
        id = DefaultData.UNCATEGORIZED_CATEGORY_ID,
        name = "Uncategorized",
        isSystem = true
    )
    private val custom = Category(id = 2, name = "Electronics")

    @Test
    fun `deleting custom category reassigns only linked assets`() {
        val other = Category(id = 3, name = "Vehicles")
        val assets = listOf(
            Asset(id = 1, categoryId = custom.id),
            Asset(id = 2, categoryId = other.id)
        )

        val result = CategoryOperations.deleteSafely(
            custom.id,
            assets,
            listOf(uncategorized, custom, other)
        )

        assertEquals(DefaultData.UNCATEGORIZED_CATEGORY_ID, result.assets[0].categoryId)
        assertEquals(other.id, result.assets[1].categoryId)
        assertFalse(result.categories.any { it.id == custom.id })
    }

    @Test
    fun `system category cannot be deleted or renamed`() {
        val assets = listOf(Asset(id = 1, categoryId = uncategorized.id))
        val result = CategoryOperations.deleteSafely(
            uncategorized.id,
            assets,
            listOf(uncategorized, custom)
        )

        assertEquals(assets, result.assets)
        assertEquals(2, result.categories.size)
        assertFalse(CategoryOperations.canRename(uncategorized))
        assertTrue(CategoryOperations.canRename(custom))
    }
}
