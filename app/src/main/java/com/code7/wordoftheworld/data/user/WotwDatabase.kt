package com.code7.wordoftheworld.data.user

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.code7.wordoftheworld.data.progress.ProgressDao
import com.code7.wordoftheworld.data.progress.QuizResultEntity

@Database(
    entities = [FavoriteEntity::class, LearnedEntity::class, QuizResultEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class WotwDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    abstract fun progressDao(): ProgressDao

    companion object {
        internal val MIGRATION_1_2 =
            object : Migration(1, 2) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(
                        """
                        CREATE TABLE quiz_results (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            word_id TEXT NOT NULL,
                            country_iso2 TEXT NOT NULL,
                            date TEXT NOT NULL,
                            mode TEXT NOT NULL,
                            correct INTEGER NOT NULL,
                            total INTEGER NOT NULL,
                            xp INTEGER NOT NULL,
                            completed_at INTEGER NOT NULL
                        )
                        """.trimIndent(),
                    )
                }
            }

        fun create(context: Context): WotwDatabase =
            Room
                .databaseBuilder(
                    context,
                    WotwDatabase::class.java,
                    "wotw.db",
                ).addMigrations(MIGRATION_1_2)
                .build()
    }
}
