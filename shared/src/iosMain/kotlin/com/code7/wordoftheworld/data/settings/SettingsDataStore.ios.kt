package com.code7.wordoftheworld.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.code7.wordoftheworld.platform.IosPaths
import okio.Path.Companion.toPath

/** Settings in Application Support; call once per process (the app container holds the instance). */
fun SettingsRepository.Companion.create(): SettingsRepository =
    SettingsRepository(
        PreferenceDataStoreFactory.createWithPath {
            "${IosPaths.filesDir}/datastore/${SettingsRepository.FILE_NAME}".toPath()
        },
    )
