package com.code7.wordoftheworld.screenshots

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.bundled
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.explore.ExploreScreen
import com.code7.wordoftheworld.ui.explore.ExploreViewModel
import com.code7.wordoftheworld.ui.map.MapRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Goldens for the Explore map (E3, PLAN.md section 10) drawn from the bundled pack, on the mockups'
 * demo dates: Thu 11 Feb 2027 (day 42, today is Ethiopia) and the first day, Fri 1 Jan 2027 (only Japan is lit).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExploreMapScreenshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so ViewModels are cleared before their files go away.
    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val database =
        Room
            .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @After
    fun tearDown() {
        // Stop the ViewModel's database collectors before the database closes.
        viewModels.clearViewModels()
        database.close()
        setAnimatorScale(1f)
    }

    @Test
    fun exploreMap() = render("explore_map", DAY_42, darkTheme = false)

    @Test
    fun exploreMapDark() = render("explore_map_dark", DAY_42, darkTheme = true)

    /** Rendered with reduce motion on and no time passed: the pins are already in place and nothing pulses. */
    @Test
    fun exploreFirstDay() {
        setAnimatorScale(0f)
        composeTestRule.mainClock.autoAdvance = false
        render("explore_first_day", FIRST_DAY, darkTheme = false, entranceMs = 0L, settings = unseenCoach())
    }

    /** The CI emulator's size at the largest font: the legend stacks instead of wrapping letter by letter. */
    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi", fontScale = 2f)
    fun exploreSmallLargeFont() {
        setAnimatorScale(0f)
        composeTestRule.mainClock.autoAdvance = false
        render("explore_small_large_font", DAY_42, darkTheme = false, entranceMs = 0L)
    }

    private fun unseenCoach() =
        SettingsRepository(
            PreferenceDataStoreFactory.create { File(tmp.root, "coach.preferences_pb") },
            Dispatchers.Unconfined,
        )

    private fun render(
        name: String,
        today: LocalDate,
        darkTheme: Boolean,
        entranceMs: Long = ENTRANCE_MS,
        settings: SettingsRepository? = null,
    ) {
        val pack =
            PackRepository(
                bundled = PackSource.bundled(),
                cacheFile = Path(File(tmp.root, "pack.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking {
            pack.load()
            // Parse the outlines up front so the land is there on the first frame.
            MapRepository().load()
        }
        val viewModel =
            viewModels.track(
                ExploreViewModel(pack, UserRepository(database.userDao(), Dispatchers.Unconfined), clock = { today }),
            )
        // Read before the first frame, so a golden never races the preferences file.
        settings?.let { runBlocking { it.exploreCoachSeen.first() } }
        composeTestRule.setScreenshotContent(darkTheme) {
            ExploreScreen(onOpen = {}, viewModel = viewModel, settings = settings)
        }
        repeat(SETTLE_FRAMES) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(entranceMs)
        composeTestRule.capture(name)
    }

    private fun setAnimatorScale(scale: Float) {
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
    }

    private companion object {
        val DAY_42: LocalDate = LocalDate(2027, 2, 11)
        val FIRST_DAY: LocalDate = LocalDate(2027, 1, 1)
        const val ENTRANCE_MS = 3_000L
        const val SETTLE_FRAMES = 3
    }
}
