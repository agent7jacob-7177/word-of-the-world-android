package com.code7.wordoftheworld.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toOkioPath
import java.io.File

/**
 * One instance per process, at the file `preferencesDataStore(name = "settings")` used before the
 * port (`files/datastore/settings.preferences_pb`), so existing installs keep their settings.
 */
private var settingsStore: DataStore<Preferences>? = null

@Synchronized
private fun settingsDataStore(context: Context): DataStore<Preferences> =
    settingsStore ?: PreferenceDataStoreFactory
        .createWithPath {
            File(context.applicationContext.filesDir, "datastore/${SettingsRepository.FILE_NAME}").toOkioPath()
        }.also { settingsStore = it }

fun SettingsRepository.Companion.create(context: Context): SettingsRepository =
    SettingsRepository(settingsDataStore(context))
