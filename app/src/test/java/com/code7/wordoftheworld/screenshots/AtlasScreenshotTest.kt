package com.code7.wordoftheworld.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.testing.MainDispatcherRule
import com.code7.wordoftheworld.ui.explore.AtlasScreen
import com.code7.wordoftheworld.ui.explore.ExploreViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Goldens of "Your atlas" (task 384) from the bundled pack on the mockups' day 42. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AtlasScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    @get:Rule(order = 1)
    val main = MainDispatcherRule()

    private lateinit var database: WotwDatabase

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), WotwDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun tearDown() {
        // Stop the ViewModel's database collectors before the database closes.
        main.clearViewModels()
        database.close()
    }

    @Test
    fun atlas() = render("atlas", darkTheme = false)

    @Test
    fun atlasDark() = render("atlas_dark", darkTheme = true)

    private fun render(
        name: String,
        darkTheme: Boolean,
    ) {
        val pack =
            PackRepository(
                bundled =
                    PackSource {
                        File(
                            "../shared/src/commonMain/composeResources/files/content/pack.json",
                        ).readText()
                    },
                cacheFile = Path(File("build/tmp/atlas-no-cache.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { pack.load() }
        val viewModel =
            main.track(
                ExploreViewModel(pack, UserRepository(database.userDao(), Dispatchers.Unconfined), clock = { DAY_42 }),
            )
        val state = viewModel.uiState.value
        rule.setScreenshotContent(darkTheme) { AtlasScreen(state, onBack = {}) }
        rule.capture(name)
    }

    private companion object {
        val DAY_42: LocalDate = LocalDate(2027, 2, 11)
    }
}
