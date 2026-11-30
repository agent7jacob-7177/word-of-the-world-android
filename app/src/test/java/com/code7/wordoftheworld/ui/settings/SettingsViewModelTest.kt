package com.code7.wordoftheworld.ui.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var repository: SettingsRepository
    private val store = ViewModelStore()

    private fun newViewModel(): SettingsViewModel =
        ViewModelProvider.create(store, settingsViewModelFactory(repository))[SettingsViewModel::class]

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val file = File(tmp.root, "s.preferences_pb")
        repository = SettingsRepository(PreferenceDataStoreFactory.create(produceFile = { file }))
    }

    @After
    fun tearDown() {
        // Cancel viewModelScope collectors before restoring Main, or they resume on a reset dispatcher.
        store.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun setters_persist_through_repository() =
        runBlocking {
            val vm = newViewModel()
            vm.setThemeMode(ThemeMode.DARK)
            vm.setNotificationsEnabled(true)
            vm.setNotificationTime(LocalTime.of(7, 30))
            assertEquals(ThemeMode.DARK, repository.themeMode.first { it == ThemeMode.DARK })
            assertTrue(repository.notificationsEnabled.first { it })
            assertEquals(LocalTime.of(7, 30), repository.notificationTime.first { it == LocalTime.of(7, 30) })
        }

    @Test
    fun defaults_before_any_change() =
        runBlocking {
            val vm = newViewModel()
            assertEquals(ThemeMode.SYSTEM, vm.themeMode.value)
            assertEquals(false, vm.notificationsEnabled.value)
        }
}
