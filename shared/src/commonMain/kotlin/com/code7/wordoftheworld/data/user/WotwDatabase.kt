package com.code7.wordoftheworld.data.user

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.code7.wordoftheworld.data.progress.ProgressDao
import com.code7.wordoftheworld.data.progress.QuizResultEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [FavoriteEntity::class, LearnedEntity::class, QuizResultEntity::class],
    version = 2,
    exportSchema = true,
)
@ConstructedBy(WotwDatabaseConstructor::class)
abstract class WotwDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    abstract fun progressDao(): ProgressDao

    companion object {
        /** File name of the database; existing Android installs keep theirs. */
        const val NAME = "wotw.db"

        internal val MIGRATION_1_2 =
            object : Migration(1, 2) {
                override fun migrate(connection: SQLiteConnection) {
                    connection.execSQL(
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

        /** Finishes a platform builder (see `databaseBuilder` in androidMain/iosMain) with the shared setup. */
        fun build(builder: Builder<WotwDatabase>): WotwDatabase =
            builder
                .addMigrations(MIGRATION_1_2)
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
    }
}

// Room's compiler generates the actual objects.
expect object WotwDatabaseConstructor : RoomDatabaseConstructor<WotwDatabase> {
    override fun initialize(): WotwDatabase
}
