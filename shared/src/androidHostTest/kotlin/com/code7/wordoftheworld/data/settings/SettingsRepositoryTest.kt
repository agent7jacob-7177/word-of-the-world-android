package com.code7.wordoftheworld.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.robolectric.annotation.Config
import java.io.File

@Config(sdk = [35])
class SettingsRepositoryTest {
    @Rule
    @JvmField
    val temporaryFolder = TemporaryFolder()

    @After
    fun tearDown() {
        temporaryFolder.delete()
    }

    private fun createDataStore(name: String): DataStore<Preferences> {
        val file = File(temporaryFolder.root, "$name.preferences_pb")
        return PreferenceDataStoreFactory.createWithPath(produceFile = { file.toOkioPath() })
    }

    @Test
    fun defaults_notificationsEnabled() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings1"))
            assertEquals(false, repository.notificationsEnabled.first())
        }

    @Test
    fun defaults_notificationTime() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings2"))
            assertEquals(LocalTime(8, 0), repository.notificationTime.first())
        }

    @Test
    fun defaults_themeMode() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings3"))
            assertEquals(ThemeMode.SYSTEM, repository.themeMode.first())
        }

    @Test
    fun defaults_packEtag() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings4"))
            assertNull(repository.packEtag.first())
        }

    @Test
    fun setNotificationsEnabled() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings5"))
            assertEquals(false, repository.notificationsEnabled.first())
            repository.setNotificationsEnabled(true)
            assertEquals(true, repository.notificationsEnabled.first())
            repository.setNotificationsEnabled(false)
            assertEquals(false, repository.notificationsEnabled.first())
        }

    @Test
    fun setNotificationTime() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings6"))
            assertEquals(LocalTime(8, 0), repository.notificationTime.first())
            repository.setNotificationTime(LocalTime(23, 59))
            assertEquals(LocalTime(23, 59), repository.notificationTime.first())
            repository.setNotificationTime(LocalTime(12, 30))
            assertEquals(LocalTime(12, 30), repository.notificationTime.first())
        }

    @Test
    fun setThemeMode() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings7"))
            assertEquals(ThemeMode.SYSTEM, repository.themeMode.first())
            repository.setThemeMode(ThemeMode.LIGHT)
            assertEquals(ThemeMode.LIGHT, repository.themeMode.first())
            repository.setThemeMode(ThemeMode.DARK)
            assertEquals(ThemeMode.DARK, repository.themeMode.first())
            repository.setThemeMode(ThemeMode.SYSTEM)
            assertEquals(ThemeMode.SYSTEM, repository.themeMode.first())
        }

    @Test
    fun setPackEtag() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings8"))
            assertNull(repository.packEtag.first())
            repository.setPackEtag("abc123")
            assertEquals("abc123", repository.packEtag.first())
            repository.setPackEtag("etag456")
            assertEquals("etag456", repository.packEtag.first())
            repository.setPackEtag(null)
            assertNull(repository.packEtag.first())
        }

    @Test
    fun welcomeSeen_defaultsToFalseThenTrueAfterSet() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings10"))
            assertEquals(false, repository.welcomeSeen.first())
            repository.setWelcomeSeen()
            assertEquals(true, repository.welcomeSeen.first())
        }

    @Test
    fun timeRoundtrip_23_59() =
        runTest {
            val repository = SettingsRepository(createDataStore("settings9"))
            val expected = LocalTime(23, 59)
            repository.setNotificationTime(expected)
            assertEquals(expected, repository.notificationTime.first())
        }

    @Test
    fun exploreCoachSeen_startsFalseAndPersists() =
        runTest {
            val store = createDataStore("settings11")
            val repository = SettingsRepository(store)
            assertEquals(false, repository.exploreCoachSeen.first())
            repository.setExploreCoachSeen()
            assertEquals(true, SettingsRepository(store).exploreCoachSeen.first())
        }
}
