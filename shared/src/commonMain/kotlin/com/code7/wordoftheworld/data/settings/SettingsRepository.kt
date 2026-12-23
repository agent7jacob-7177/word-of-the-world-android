package com.code7.wordoftheworld.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime

@Suppress("TooManyFunctions")
class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val io: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.IO,
) {
    companion object {
        /** DataStore file name; the platforms keep the Android path `files/datastore/settings.preferences_pb`. */
        const val FILE_NAME = "settings.preferences_pb"

        private const val HOUR_DEFAULT = 8
        private const val MINUTES_PER_HOUR = 60

        private val NOTIFICATIONS_ENABLED_KEY = booleanPreferencesKey("notifications_enabled")
        private val NOTIFICATION_TIME_KEY = intPreferencesKey("notification_time")
        private val THEME_MODE_KEY = intPreferencesKey("theme_mode")
        private val PACK_ETAG_KEY = stringPreferencesKey("pack_etag")
        private val WELCOME_SEEN_KEY = booleanPreferencesKey("welcome_seen")
        private val EXPLORE_COACH_SEEN_KEY = booleanPreferencesKey("explore_coach_seen")
        private val SOUNDS_KEY = booleanPreferencesKey("feedback_sounds")
        private val VIBRATION_KEY = booleanPreferencesKey("feedback_vibration")
        private val STAMP_FELT_KEY = stringPreferencesKey("feedback_stamp_felt")
    }

    val notificationsEnabled: Flow<Boolean> =
        dataStore.data.map { prefs ->
            prefs[NOTIFICATIONS_ENABLED_KEY] ?: false
        }

    val notificationTime: Flow<LocalTime> =
        dataStore.data.map { prefs ->
            prefs[NOTIFICATION_TIME_KEY]?.let { minutes ->
                LocalTime(minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
            } ?: LocalTime(HOUR_DEFAULT, 0)
        }

    val themeMode: Flow<ThemeMode> =
        dataStore.data.map { prefs ->
            prefs[THEME_MODE_KEY]?.let { value ->
                ThemeMode.entries.getOrNull(value) ?: ThemeMode.SYSTEM
            } ?: ThemeMode.SYSTEM
        }

    val packEtag: Flow<String?> =
        dataStore.data.map { prefs ->
            prefs[PACK_ETAG_KEY]
        }

    /** True once the first-launch welcome has been dismissed. */
    val welcomeSeen: Flow<Boolean> =
        dataStore.data.map { prefs ->
            prefs[WELCOME_SEEN_KEY] ?: false
        }

    suspend fun setWelcomeSeen() {
        withContext(io) {
            dataStore.updateData { prefs ->
                prefs.toMutablePreferences().also { mutable ->
                    mutable[WELCOME_SEEN_KEY] = true
                }
            }
        }
    }

    /** True once Explore's first-day coach mark has been dismissed with "Got it". */
    val exploreCoachSeen: Flow<Boolean> =
        dataStore.data.map { prefs ->
            prefs[EXPLORE_COACH_SEEN_KEY] ?: false
        }

    suspend fun setExploreCoachSeen() {
        withContext(io) {
            dataStore.updateData { prefs ->
                prefs.toMutablePreferences().also { mutable ->
                    mutable[EXPLORE_COACH_SEEN_KEY] = true
                }
            }
        }
    }

    /** Whether touch feedback plays sounds (docs/TOUCH_FEEDBACK.md); on by default. */
    val soundsOn: Flow<Boolean> = dataStore.data.map { prefs -> prefs[SOUNDS_KEY] ?: true }

    suspend fun setSoundsOn(on: Boolean) {
        withContext(io) { dataStore.edit { it[SOUNDS_KEY] = on } }
    }

    /** Whether touch feedback vibrates; on by default. */
    val vibrationOn: Flow<Boolean> = dataStore.data.map { prefs -> prefs[VIBRATION_KEY] ?: true }

    suspend fun setVibrationOn(on: Boolean) {
        withContext(io) { dataStore.edit { it[VIBRATION_KEY] = on } }
    }

    /** Word id of the newest passport stamp whose arrival was already felt; null before the first. */
    val stampFelt: Flow<String?> = dataStore.data.map { prefs -> prefs[STAMP_FELT_KEY] }

    suspend fun setStampFelt(wordId: String) {
        withContext(io) { dataStore.edit { it[STAMP_FELT_KEY] = wordId } }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        withContext(io) {
            dataStore.updateData { prefs ->
                prefs.toMutablePreferences().also { mutable ->
                    mutable[NOTIFICATIONS_ENABLED_KEY] = enabled
                }
            }
        }
    }

    suspend fun setNotificationTime(time: LocalTime) {
        val minutes = time.hour * MINUTES_PER_HOUR + time.minute
        withContext(io) {
            dataStore.updateData { prefs ->
                prefs.toMutablePreferences().also { mutable ->
                    mutable[NOTIFICATION_TIME_KEY] = minutes
                }
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        withContext(io) {
            dataStore.updateData { prefs ->
                prefs.toMutablePreferences().also { mutable ->
                    mutable[THEME_MODE_KEY] = mode.ordinal
                }
            }
        }
    }

    suspend fun setPackEtag(etag: String?) {
        withContext(io) {
            dataStore.updateData { prefs ->
                prefs.toMutablePreferences().also { mutable ->
                    if (etag != null) {
                        mutable[PACK_ETAG_KEY] = etag
                    } else {
                        mutable.remove(PACK_ETAG_KEY)
                    }
                }
            }
        }
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    /** Whether the app draws dark, given what the system currently asks for. */
    fun isDark(systemDark: Boolean): Boolean =
        when (this) {
            SYSTEM -> systemDark
            LIGHT -> false
            DARK -> true
        }
}
