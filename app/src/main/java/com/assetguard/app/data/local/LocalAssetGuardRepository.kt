package com.assetguard.app.data.local

import kotlinx.coroutines.flow.Flow

interface AssetGuardRepository {
    val assets: Flow<List<Asset>>
    val categories: Flow<List<Category>>

    fun documentsForAsset(assetId: Long): Flow<List<Document>>
    fun remindersForAsset(assetId: Long): Flow<List<Reminder>>
    fun eventsForAsset(assetId: Long): Flow<List<Event>>

    suspend fun insertAsset(asset: Asset): Long
    suspend fun updateAsset(asset: Asset)
    suspend fun deleteAsset(assetId: Long)
    suspend fun insertCategory(category: Category): Long
    suspend fun deleteCategorySafely(categoryId: Long)
    suspend fun insertDocument(document: Document): Long
    suspend fun insertReminder(reminder: Reminder): Long
    suspend fun updateReminder(reminder: Reminder)
    suspend fun insertEvent(event: Event): Long
}

class LocalAssetGuardRepository(
    private val database: AssetGuardDatabase
) : AssetGuardRepository {
    private val assetDao = database.assetDao()
    private val categoryDao = database.categoryDao()
    private val documentDao = database.documentDao()
    private val reminderDao = database.reminderDao()
    private val eventDao = database.eventDao()

    override val assets: Flow<List<Asset>> get() = assetDao.observeAll()
    override val categories: Flow<List<Category>> get() = categoryDao.observeAll()

    override fun documentsForAsset(assetId: Long): Flow<List<Document>> =
        documentDao.observeForAsset(assetId)

    override fun remindersForAsset(assetId: Long): Flow<List<Reminder>> =
        reminderDao.observeForAsset(assetId)

    override fun eventsForAsset(assetId: Long): Flow<List<Event>> =
        eventDao.observeForAsset(assetId)

    override suspend fun insertAsset(asset: Asset): Long = assetDao.insert(asset)
    override suspend fun updateAsset(asset: Asset) = assetDao.update(asset)
    override suspend fun deleteAsset(assetId: Long) = assetDao.deleteById(assetId)
    override suspend fun insertCategory(category: Category): Long = categoryDao.insert(category)
    override suspend fun deleteCategorySafely(categoryId: Long) =
        categoryDao.deleteCategorySafely(categoryId)
    override suspend fun insertDocument(document: Document): Long = documentDao.insert(document)
    override suspend fun insertReminder(reminder: Reminder): Long = reminderDao.insert(reminder)
    override suspend fun updateReminder(reminder: Reminder) = reminderDao.update(reminder)
    override suspend fun insertEvent(event: Event): Long = eventDao.insert(event)
}
