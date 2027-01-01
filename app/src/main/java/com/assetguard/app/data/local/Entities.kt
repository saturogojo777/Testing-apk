package com.assetguard.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "assets",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [Index(value = ["categoryId"])]
)
data class Asset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    val brand: String = "",
    val model: String = "",
    val serialNumber: String = "",
    val sku: String = "",
    val categoryId: Long = DefaultData.UNCATEGORIZED_CATEGORY_ID,
    val purchaseDate: Long? = null,
    val purchasePrice: Double? = null,
    val currency: String? = null,
    val retailer: String = "",
    val quantity: Int = 1,
    val warrantyStart: Long? = null,
    val warrantyEnd: Long? = null,
    val warrantyProvider: String = "",
    val warrantyTerms: String = "",
    val notes: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    val isSystem: Boolean = false,
    val createdAt: Long = 0
)

@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(
            entity = Asset::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["assetId"])]
)
data class Document(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long = 0,
    val type: String = "OTHER",
    val uri: String = "",
    val label: String = "",
    val createdAt: Long = 0
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = Asset::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["assetId"])]
)
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long = 0,
    val title: String = "",
    val dueAt: Long = 0,
    val rule: String = "",
    val status: String = "PENDING",
    val channel: String = "LOCAL",
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = Asset::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["assetId"])]
)
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long = 0,
    val type: String = "NOTE",
    val message: String = "",
    val createdAt: Long = 0
)
