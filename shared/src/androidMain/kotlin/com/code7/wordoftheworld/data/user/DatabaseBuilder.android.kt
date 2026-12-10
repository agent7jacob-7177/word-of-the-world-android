package com.code7.wordoftheworld.data.user

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver

/** The app database at its existing path (`databases/wotw.db`), on the platform's own SQLite. */
fun WotwDatabase.Companion.create(
    context: Context,
    path: String = context.applicationContext.getDatabasePath(WotwDatabase.NAME).absolutePath,
): WotwDatabase =
    WotwDatabase.build(
        Room
            .databaseBuilder<WotwDatabase>(context.applicationContext, path)
            .setDriver(AndroidSQLiteDriver()),
    )
