package com.assetguard.app.data.local

import androidx.room.withTransaction
import com.assetguard.app.util.BackupPayload
import com.assetguard.app.util.ExistingReminderRef
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.ReminderEngine
import com.assetguard.app.util.ReminderSettings
import com.assetguard.app.util.ReminderSyncPlan
import com.assetguard.app.util.WarrantyReminderCandidate
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

data class AssetSnapshot(
    val asset: Asset,
    val documents: List<Document>,
    val reminders: List<Reminder>,
    val events: List<Event>
)

interface AssetGuardRepository {
    val assets: Flow<List<Asset>>
    val categories: Flow<List<Category>>
    val allReminders: Flow<List<Reminder>>
    val allDocuments: Flow<List<Document>>

    fun assetForId(assetId: Long): Flow<Asset?>
    fun documentsForAsset(assetId: Long): Flow<List<Document>>
    fun documentForId(documentId: Long): Flow<Document?>
    fun remindersForAsset(assetId: Long): Flow<List<Reminder>>
    fun eventsForAsset(assetId: Long): Flow<List<Event>>

    suspend fun listAssets(): List<Asset>
    suspend fun listCategories(): List<Category>
    suspend fun listAllDocuments(): List<Document>
    suspend fun listAllReminders(): List<Reminder>
    suspend fun listAllEvents(): List<Event>

    /** Regenerates pending auto warranty reminders from current assets + rules. */
    suspend fun syncAutoReminders(
        settings: ReminderSettings,
        today: LocalDate
    ): ReminderSyncPlan

    /**
     * Applies a verified backup payload by stable-id upsert inside one
     * transaction. Re-running the same restore updates rows in place instead
     * of duplicating them; rows absent from the backup are kept.
     */
    suspend fun restoreBackup(
        payload: BackupPayload,
        documentUris: Map<Long, String>
    )

    suspend fun insertAsset(asset: Asset): Long
    suspend fun updateAsset(asset: Asset)
    suspend fun deleteAsset(assetId: Long)
    suspend fun deleteAssetWithSnapshot(assetId: Long): AssetSnapshot?
    suspend fun restoreAssetSnapshot(snapshot: AssetSnapshot)
    suspend fun insertCategory(category: Category): Long
    suspend fun renameCategory(category: Category)
    suspend fun deleteCategorySafely(categoryId: Long)
    suspend fun insertDocument(document: Document): Long
    suspend fun deleteDocument(documentId: Long): Document?
    suspend fun insertReminder(reminder: Reminder): Long
    suspend fun updateReminder(reminder: Reminder)
    suspend fun deleteReminder(reminderId: Long)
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
    override val allReminders: Flow<List<Reminder>> get() = reminderDao.observeAll()
    override val allDocuments: Flow<List<Document>> get() = documentDao.observeAll()

    override suspend fun listAssets(): List<Asset> = assetDao.findAll()
    override suspend fun listCategories(): List<Category> = categoryDao.findAll()
    override suspend fun listAllDocuments(): List<Document> = documentDao.findAll()
    override suspend fun listAllReminders(): List<Reminder> = reminderDao.findAll()
    override suspend fun listAllEvents(): List<Event> = eventDao.findAll()

    override suspend fun syncAutoReminders(
        settings: ReminderSettings,
        today: LocalDate
    ): ReminderSyncPlan = database.withTransaction {
        val zone = ZoneId.systemDefault()
        val candidates = assetDao.findAll().mapNotNull { asset ->
            val warrantyEnd = FormatUtils.fromEpoch(asset.warrantyEnd, zone)
                ?: return@mapNotNull null
            WarrantyReminderCandidate(
                assetId = asset.id,
                assetName = asset.name,
                warrantyEnd = warrantyEnd
            )
        }
        val existing = reminderDao.findAll().map { reminder ->
            ExistingReminderRef(
                id = reminder.id,
                assetId = reminder.assetId,
                rule = reminder.rule,
                status = reminder.status
            )
        }
        val plan = ReminderEngine.planAutoReminderSync(candidates, existing, settings, today)
        val now = System.currentTimeMillis()
        plan.toInsert.forEach { planned ->
            reminderDao.insert(
                Reminder(
                    assetId = planned.assetId,
                    title = planned.title,
                    dueAt = FormatUtils.toEpoch(planned.triggerDate, zone) ?: now,
                    rule = planned.rule,
                    status = ReminderEngine.STATUS_PENDING,
                    channel = "LOCAL",
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        plan.pendingReminderIdsToDelete.forEach { reminderId ->
            reminderDao.deleteById(reminderId)
        }
        plan
    }

    override suspend fun restoreBackup(
        payload: BackupPayload,
        documentUris: Map<Long, String>
    ) {
        database.withTransaction {
            payload.categories.forEach { categoryDao.upsert(it) }
            payload.assets.forEach { assetDao.upsert(it) }
            payload.documents.forEach { backupDocument ->
                documentDao.upsert(
                    Document(
                        id = backupDocument.id,
                        assetId = backupDocument.assetId,
                        type = backupDocument.type,
                        uri = documentUris[backupDocument.id].orEmpty(),
                        label = backupDocument.label,
                        createdAt = backupDocument.createdAt
                    )
                )
            }
            payload.reminders.forEach { reminderDao.upsert(it) }
            payload.events.forEach { eventDao.upsert(it) }
        }
    }

    override fun assetForId(assetId: Long): Flow<Asset?> = assetDao.observeById(assetId)

    override fun documentsForAsset(assetId: Long): Flow<List<Document>> =
        documentDao.observeForAsset(assetId)

    override fun documentForId(documentId: Long): Flow<Document?> =
        documentDao.observeById(documentId)

    override fun remindersForAsset(assetId: Long): Flow<List<Reminder>> =
        reminderDao.observeForAsset(assetId)

    override fun eventsForAsset(assetId: Long): Flow<List<Event>> =
        eventDao.observeForAsset(assetId)

    override suspend fun insertAsset(asset: Asset): Long = database.withTransaction {
        val id = assetDao.insert(asset)
        eventDao.insert(
            Event(
                assetId = id,
                type = "CREATE",
                message = "Asset created",
                createdAt = System.currentTimeMillis()
            )
        )
        id
    }

    override suspend fun updateAsset(asset: Asset) {
        database.withTransaction {
            assetDao.update(asset)
            eventDao.insert(
                Event(
                    assetId = asset.id,
                    type = "EDIT",
                    message = "Asset details updated",
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun deleteAsset(assetId: Long) = assetDao.deleteById(assetId)

    override suspend fun deleteAssetWithSnapshot(assetId: Long): AssetSnapshot? {
        return database.withTransaction {
            val asset = assetDao.findById(assetId) ?: return@withTransaction null
            val snapshot = AssetSnapshot(
                asset = asset,
                documents = documentDao.findForAsset(assetId),
                reminders = reminderDao.findForAsset(assetId),
                events = eventDao.findForAsset(assetId)
            )
            assetDao.deleteById(assetId)
            snapshot
        }
    }

    override suspend fun restoreAssetSnapshot(snapshot: AssetSnapshot) {
        database.withTransaction {
            assetDao.insert(snapshot.asset)
            snapshot.documents.forEach { documentDao.insert(it) }
            snapshot.reminders.forEach { reminderDao.insert(it) }
            snapshot.events.forEach { eventDao.insert(it) }
        }
    }

    override suspend fun insertCategory(category: Category): Long =
        categoryDao.insert(category)

    override suspend fun renameCategory(category: Category) {
        categoryDao.renameCustom(category.id, category.name.trim())
    }

    override suspend fun deleteCategorySafely(categoryId: Long) =
        categoryDao.deleteCategorySafely(categoryId)

    override suspend fun insertDocument(document: Document): Long = documentDao.insert(document)

    override suspend fun deleteDocument(documentId: Long): Document? = database.withTransaction {
        val document = documentDao.findById(documentId) ?: return@withTransaction null
        if (documentDao.deleteById(documentId) > 0) document else null
    }

    override suspend fun insertReminder(reminder: Reminder): Long = reminderDao.insert(reminder)
    override suspend fun updateReminder(reminder: Reminder) = reminderDao.update(reminder)
    override suspend fun deleteReminder(reminderId: Long) {
        reminderDao.deleteById(reminderId)
    }
    override suspend fun insertEvent(event: Event): Long = eventDao.insert(event)
}
