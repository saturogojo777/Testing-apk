package com.assetguard.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<Asset>>

    @Query("SELECT * FROM assets WHERE id = :id")
    fun observeById(id: Long): Flow<Asset?>

    @Query("SELECT * FROM assets WHERE id = :id")
    suspend fun findById(id: Long): Asset?

    @Insert
    suspend fun insert(asset: Asset): Long

    @Update
    suspend fun update(asset: Asset)

    @Query("DELETE FROM assets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isSystem DESC, name ASC")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE id = :categoryId")
    suspend fun findById(categoryId: Long): Category?

    @Query("SELECT * FROM categories WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): Category?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: Category): Long

    @Query("UPDATE categories SET name = :name WHERE id = :categoryId AND isSystem = 0")
    suspend fun renameCustom(categoryId: Long, name: String): Int

    @Transaction
    suspend fun deleteCategorySafely(categoryId: Long) {
        val category = findById(categoryId) ?: return
        if (categoryId == DefaultData.UNCATEGORIZED_CATEGORY_ID || category.isSystem) return
        reassignAssetsToUncategorized(
            categoryId,
            DefaultData.UNCATEGORIZED_CATEGORY_ID
        )
        deleteCategory(categoryId, DefaultData.UNCATEGORIZED_CATEGORY_ID)
    }

    @Query(
        "UPDATE assets SET categoryId = :uncategorizedId WHERE categoryId = :categoryId"
    )
    suspend fun reassignAssetsToUncategorized(
        categoryId: Long,
        uncategorizedId: Long
    )

    @Query("DELETE FROM categories WHERE id = :categoryId AND id != :uncategorizedId AND isSystem = 0")
    suspend fun deleteCategory(
        categoryId: Long,
        uncategorizedId: Long
    )
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE assetId = :assetId ORDER BY createdAt DESC")
    fun observeForAsset(assetId: Long): Flow<List<Document>>

    @Query("SELECT * FROM documents WHERE id = :id")
    fun observeById(id: Long): Flow<Document?>

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun findById(id: Long): Document?

    @Query("SELECT * FROM documents WHERE assetId = :assetId")
    suspend fun findForAsset(assetId: Long): List<Document>

    @Insert
    suspend fun insert(document: Document): Long

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE assetId = :assetId ORDER BY dueAt ASC")
    fun observeForAsset(assetId: Long): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE assetId = :assetId")
    suspend fun findForAsset(assetId: Long): List<Reminder>

    @Insert
    suspend fun insert(reminder: Reminder): Long

    @Update
    suspend fun update(reminder: Reminder)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE assetId = :assetId ORDER BY createdAt DESC")
    fun observeForAsset(assetId: Long): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE assetId = :assetId")
    suspend fun findForAsset(assetId: Long): List<Event>

    @Insert
    suspend fun insert(event: Event): Long
}
