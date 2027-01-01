package com.assetguard.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AssetGuardDatabaseMigrationTest {
    private val testDatabase = "assetguard-migration-test"
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation,
        AssetGuardDatabase::class.java.canonicalName,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun v1SchemaCanBeCreatedValidatedAndRead() {
        helper.createDatabase(testDatabase, 1).apply {
            execSQL(
                "INSERT INTO categories (id, name, isSystem, createdAt) VALUES (?, ?, ?, ?)",
                arrayOf<Any>(1L, "Uncategorized", 1L, 0L)
            )
            close()
        }

        val database = helper.runMigrationsAndValidate(testDatabase, 1, true)
        database.query("SELECT name FROM categories WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Uncategorized", cursor.getString(0))
        }
        database.close()
    }

    // Future v2 work: create v1 fixture data above, then call
    // helper.runMigrationsAndValidate(testDatabase, 2, true, MIGRATION_1_2)
    // and assert every original row, relation, index, and value survives.
}
