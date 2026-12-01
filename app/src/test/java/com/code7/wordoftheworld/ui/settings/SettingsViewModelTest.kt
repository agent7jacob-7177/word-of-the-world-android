@file:Suppress("TooManyFunctions")

package com.code7.wordoftheworld.ui.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.code7.wordoftheworld.data.pack.InMemoryPackSource
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.ThemeMode
import com.code7.wordoftheworld.domain.DailyWordSelector
import com.code7.wordoftheworld.domain.quiz.InMemoryProgressRepository
import com.code7.wordoftheworld.domain.quiz.Progress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var progressRepository: InMemoryProgressRepository
    private lateinit var packRepository: PackRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val settingsFile = File(tmp.root, "settings.preferences_pb")
        settingsRepository =
            SettingsRepository(
                PreferenceDataStoreFactory.create(produceFile = { settingsFile }),
            )
        progressRepository = InMemoryProgressRepository()
        val packFile = File(tmp.root, "pack.json")
        packRepository =
            PackRepository(
                bundled = InMemoryPackSource(packFile),
                cacheFile = File(tmp.root, "pack-cache.json"),
                json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true },
                io = kotlinx.coroutines.Dispatchers.IO,
            )
        viewModel =
            SettingsViewModel(
                settingsRepository,
                progressRepository,
                packRepository,
            )
    }

    @After
    fun tearDown() {
        // Clear any active flows before restoring Main dispatcher
        Dispatchers.resetMain()
    }

    @Test
    fun setters_persist_through_repository() =
        runBlocking {
            viewModel.setThemeMode(ThemeMode.DARK)
            viewModel.setNotificationsEnabled(true)
            viewModel.setNotificationTime(LocalTime.of(7, 30))
            assertEquals(ThemeMode.DARK, settingsRepository.themeMode.first { it == ThemeMode.DARK })
            assertTrue(settingsRepository.notificationsEnabled.first { it })
            assertEquals(LocalTime.of(7, 30), settingsRepository.notificationTime.first { it == LocalTime.of(7, 30) })
        }

    @Test
    fun defaults_before_any_change() =
        runBlocking {
            assertEquals(ThemeMode.SYSTEM, viewModel.themeMode.value)
            assertEquals(false, viewModel.notificationsEnabled.value)
        }

    @Test
    fun progress_exposes_stamps_and_level() =
        runBlocking {
            val initial = viewModel.progress.value
            assertEquals(1, initial.level)
            assertTrue(initial.stamps.isEmpty())
        }

    @Test
    fun today_word_returns_null_when_pack_not_loaded() =
        runBlocking {
            val word = viewModel.todayWord.value
            // Pack not loaded yet, should be null
            assertTrue(word == null)
        }

    @Test
    fun today_word_returns_word_after_pack_load() =
        runBlocking {
            val fixture =
                javaClass.classLoader
                    .getResource("pack-fixture.json")
                    ?.openStream()
                    ?.bufferedReader()
                    ?.readText()
            assertNotNull("Fixture resource should exist", fixture)
            // Write fixture to the pack file so load() can read it
            val packFile = File(tmp.root, "pack.json")
            packFile.writeText(fixture!!)
            packRepository.load()
            val word = viewModel.todayWord.value
            // Should return today's scheduled word
            assertNotNull("Today's word should not be null after pack load", word)
            // Verify it matches DailyWordSelector's expectation
            val expected =
                DailyWordSelector.wordFor(
                    packRepository.pack.value!!,
                    LocalDate.now(),
                )
            assertEquals(expected.id, word!!.id)
        }
}
