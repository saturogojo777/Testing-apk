package com.assetguard.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Asset::class, Category::class, Document::class, Reminder::class, Event::class],
    version = 1,
    exportSchema = true
)
abstract class AssetGuardDatabase : RoomDatabase() {
    abstract fun assetDao(): AssetDao
    abstract fun categoryDao(): CategoryDao
    abstract fun documentDao(): DocumentDao
    abstract fun reminderDao(): ReminderDao
    abstract fun eventDao(): EventDao

    companion object {
        @Volatile
        private var instance: AssetGuardDatabase? = null

        fun getInstance(context: Context): AssetGuardDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AssetGuardDatabase::class.java,
                    "assetguard-phase1.db"
                ).addCallback(
                    object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            DefaultData.defaultCategories.forEach { category ->
                                val system = if (category.isSystem) 1L else 0L
                                db.execSQL(
                                    "INSERT OR IGNORE INTO categories " +
                                        "(id, name, isSystem, createdAt) VALUES (?, ?, ?, ?)",
                                    arrayOf<Any>(
                                        category.id,
                                        category.name,
                                        system,
                                        category.createdAt
                                    )
                                )
                            }
                        }
                    }
                ).build().also { instance = it }
            }
        }
    }
}
