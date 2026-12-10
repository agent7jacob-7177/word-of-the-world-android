package com.code7.wordoftheworld.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.launchLocalDate
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.explore.ExploreScreen
import com.code7.wordoftheworld.ui.explore.ExploreViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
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

/** Golden for the redesigned Explore screen (#131), rendered from the 3-word test fixture. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExploreScreenshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so ViewModels are cleared before their files go away.
    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    private val database =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), WotwDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @After
    fun tearDown() {
        // Stop the ViewModel's database collectors before the database closes.
        viewModels.clearViewModels()
        database.close()
    }

    @Test
    fun explore() = render("explore_phone", darkTheme = false)

    @Test
    fun exploreDark() = render("explore_dark", darkTheme = true)

    private fun render(
        name: String,
        darkTheme: Boolean,
    ) {
        val fixture = javaClass.classLoader!!.getResource("pack-fixture.json")!!.readText()
        val pack =
            PackRepository(
                bundled = PackSource { fixture },
                cacheFile = Path(File(tmp.root, "pack.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { pack.load() }
        // A fixed date keeps the golden stable; with the real date the fixture word changes daily (task 377).
        val launch = checkNotNull(pack.pack.value).launchLocalDate
        val viewModel =
            viewModels.track(
                ExploreViewModel(pack, UserRepository(database.userDao(), Dispatchers.Unconfined), clock = { launch }),
            )
        composeTestRule.setScreenshotContent(
            darkTheme,
        ) { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) }
        composeTestRule.mainClock.advanceTimeBy(ENTRANCE_MS)
        composeTestRule.capture(name)
    }

    private companion object {
        const val ENTRANCE_MS = 3_000L
    }
}
