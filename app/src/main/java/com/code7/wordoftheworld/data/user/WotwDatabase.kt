package com.code7.wordoftheworld.data.user

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FavoriteEntity::class, LearnedEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class WotwDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    companion object {
        fun create(context: Context): WotwDatabase =
            Room
                .databaseBuilder(
                    context,
                    WotwDatabase::class.java,
                    "wotw.db",
                ).build()
    }
}
