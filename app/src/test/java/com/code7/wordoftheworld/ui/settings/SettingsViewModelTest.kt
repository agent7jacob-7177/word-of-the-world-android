@file:Suppress("TooManyFunctions")

package com.code7.wordoftheworld.ui.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.code7.wordoftheworld.data.pack.FilePackSource
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.ThemeMode
import com.code7.wordoftheworld.domain.DailyWordSelector
import com.code7.wordoftheworld.domain.quiz.InMemoryProgressRepository
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.io.files.Path
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.time.Clock

class SettingsViewModelTest {
    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so the ViewModel is cleared before its DataStore file is deleted.
    @get:Rule(order = 1)
    val main = MainDispatcherRule()

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var progressRepository: InMemoryProgressRepository
    private lateinit var packRepository: PackRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        val settingsFile = File(tmp.root, "settings.preferences_pb")
        settingsRepository =
            SettingsRepository(
                PreferenceDataStoreFactory.create(produceFile = { settingsFile }),
            )
        progressRepository = InMemoryProgressRepository()
        val packFile = File(tmp.root, "pack.json")
        packRepository =
            PackRepository(
                bundled = FilePackSource(Path(packFile.path)),
                cacheFile = Path(File(tmp.root, "pack-cache.json").path),
                json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true },
                io = kotlinx.coroutines.Dispatchers.IO,
            )
        viewModel =
            main.track(
                SettingsViewModel(
                    settingsRepository,
                    progressRepository,
                    packRepository,
                ),
            )
    }

    @Test
    fun setters_persist_through_repository() =
        runBlocking {
            viewModel.setThemeMode(ThemeMode.DARK)
            viewModel.setNotificationsEnabled(true)
            viewModel.setNotificationTime(LocalTime(7, 30))
            assertEquals(ThemeMode.DARK, settingsRepository.themeMode.first { it == ThemeMode.DARK })
            assertTrue(settingsRepository.notificationsEnabled.first { it })
            assertEquals(LocalTime(7, 30), settingsRepository.notificationTime.first { it == LocalTime(7, 30) })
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
                    Clock.System.todayIn(TimeZone.currentSystemDefault()),
                )
            assertEquals(expected.id, word!!.id)
        }
}
