package com.code7.wordoftheworld.data.user

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.code7.wordoftheworld.platform.IosPaths

/** The app database in Application Support, on the bundled SQLite driver (Room KMP on iOS). */
fun WotwDatabase.Companion.create(): WotwDatabase =
    WotwDatabase.build(
        Room
            .databaseBuilder<WotwDatabase>(name = "${IosPaths.filesDir}/${WotwDatabase.NAME}")
            .setDriver(BundledSQLiteDriver()),
    )
