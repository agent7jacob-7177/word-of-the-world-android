package com.code7.wordoftheworld.data.user

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.progress.QuizResultEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Opens a real version-1 database file (schema from app/schemas/.../1.json) and migrates it to version 2. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WotwDatabaseMigrationTest {
    @Test
    fun migratesV1KeepingFavouritesAndAddsQuizResults() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val file = context.getDatabasePath("migration-test.db")
            file.parentFile?.mkdirs()
            file.delete()
            SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorites` (`word_id` TEXT NOT NULL, `added_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`word_id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `learned` (`word_id` TEXT NOT NULL, `learned_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`word_id`))",
                )
                db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                db.execSQL(
                    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                        "VALUES(42, '65a2d432c361c1029765879425fc889e')",
                )
                db.execSQL("INSERT INTO favorites (word_id, added_at) VALUES ('komorebi-jpn', 1)")
                db.version = 1
            }

            val migrated =
                Room
                    .databaseBuilder(context, WotwDatabase::class.java, file.absolutePath)
                    .addMigrations(WotwDatabase.MIGRATION_1_2)
                    .allowMainThreadQueries()
                    .build()
            try {
                assertEquals(listOf("komorebi-jpn"), migrated.userDao().favoriteIds().first())
                migrated.progressDao().insert(
                    QuizResultEntity(
                        wordId = "komorebi-jpn",
                        countryIso2 = "JP",
                        date = "2026-12-01",
                        mode = "DAILY",
                        correct = 4,
                        total = 4,
                        xp = 50,
                        completedAt = 0,
                    ),
                )
                assertEquals(
                    1,
                    migrated
                        .progressDao()
                        .allResults()
                        .first()
                        .size,
                )
            } finally {
                migrated.close()
                file.delete()
            }
        }
}
