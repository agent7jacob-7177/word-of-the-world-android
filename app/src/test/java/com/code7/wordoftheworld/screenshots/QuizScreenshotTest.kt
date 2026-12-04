package com.code7.wordoftheworld.screenshots

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.user.FavoriteEntity
import com.code7.wordoftheworld.data.user.LearnedEntity
import com.code7.wordoftheworld.data.user.UserDao
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.favorites.FavoritesScreen
import com.code7.wordoftheworld.ui.favorites.FavoritesViewModel
import com.code7.wordoftheworld.ui.map.MapRepository
import com.code7.wordoftheworld.ui.passport.PassportContent
import com.code7.wordoftheworld.ui.passport.readyState
import com.code7.wordoftheworld.ui.quiz.Answer
import com.code7.wordoftheworld.ui.quiz.BuildFixture
import com.code7.wordoftheworld.ui.quiz.FactFixture
import com.code7.wordoftheworld.ui.quiz.FamilyFixture
import com.code7.wordoftheworld.ui.quiz.MeaningFixture
import com.code7.wordoftheworld.ui.quiz.QuizContent
import com.code7.wordoftheworld.ui.quiz.WhereFixture
import com.code7.wordoftheworld.ui.quiz.fixturePackRepository
import com.code7.wordoftheworld.ui.quiz.playing
import com.code7.wordoftheworld.ui.quiz.turnAnimationsOff
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Goldens for the quiz rounds and the Favorites tab of the passport (#127). Animations are off, so every
 * capture is an end state; the quiz is a fixture, so neither the clock nor a seed plays a part.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class QuizScreenshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so ViewModels are cleared before their files go away.
    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    @Before
    fun settle() {
        turnAnimationsOff()
        // Parsed once up front, so the map is there from the first frame.
        runBlocking { MapRepository().load(ApplicationProvider.getApplicationContext<Context>().assets) }
    }

    @Test
    fun meaning() = round("quiz_meaning", MeaningFixture)

    @Test
    fun meaningDark() = round("quiz_meaning_dark", MeaningFixture, darkTheme = true)

    @Test
    fun meaningCorrect() = round("quiz_meaning_correct", MeaningFixture, Right)

    @Test
    fun meaningCorrectDark() = round("quiz_meaning_correct_dark", MeaningFixture, Right, darkTheme = true)

    @Test
    fun meaningWrong() = round("quiz_meaning_wrong", MeaningFixture, Wrong)

    @Test
    fun meaningWrongDark() = round("quiz_meaning_wrong_dark", MeaningFixture, Wrong, darkTheme = true)

    @Test
    fun where() = round("quiz_where", WhereFixture)

    @Test
    fun whereDark() = round("quiz_where_dark", WhereFixture, darkTheme = true)

    @Test
    fun fact() = round("quiz_fact", FactFixture)

    @Test
    fun factDark() = round("quiz_fact_dark", FactFixture, darkTheme = true)

    @Test
    fun build() = round("quiz_build", BuildFixture)

    @Test
    fun buildDark() = round("quiz_build_dark", BuildFixture, darkTheme = true)

    @Test
    fun buildComplete() = round("quiz_build_complete", BuildFixture, InOrder)

    @Test
    fun buildCompleteDark() = round("quiz_build_complete_dark", BuildFixture, InOrder, darkTheme = true)

    @Test
    fun family() = round("quiz_family", FamilyFixture)

    @Test
    fun familyDark() = round("quiz_family_dark", FamilyFixture, darkTheme = true)

    @Test
    fun passportFavorites() = favorites("passport_favorites", darkTheme = false)

    @Test
    fun passportFavoritesDark() = favorites("passport_favorites_dark", darkTheme = true)

    private fun round(
        name: String,
        round: QuizRound,
        answer: Answer? = null,
        darkTheme: Boolean = false,
    ) {
        composeTestRule.setScreenshotContent(darkTheme) {
            QuizContent(playing(round, answer), onAnswer = {}, onNext = {}, onClose = {}, onOpenPassport = {})
        }
        composeTestRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeTestRule.capture(name)
    }

    private fun favorites(
        name: String,
        darkTheme: Boolean,
    ) {
        val packs = fixturePackRepository(tmp.root, Dispatchers.Unconfined)
        runBlocking { packs.load() }
        val viewModel = favoritesViewModel(packs)
        composeTestRule.setScreenshotContent(darkTheme) {
            PassportContent(
                readyState(),
                onOpenWord = {},
                favorites = { FavoritesScreen(onOpenWord = {}, viewModel = viewModel, showTitle = false) },
            )
        }
        // Not a touch: that would leave the tab's ripple half way in the capture.
        composeTestRule.onNodeWithText("Favorites").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeTestRule.capture(name)
    }

    private fun favoritesViewModel(packs: PackRepository) =
        viewModels.track(
            FavoritesViewModel(packs, UserRepository(FixedFavorites(listOf("komorebi-jpn", "ubuntu-zul")))),
        )

    /** Two saved words, without a database whose background queries a capture would have to wait for. */
    private class FixedFavorites(
        private val ids: List<String>,
    ) : UserDao {
        override fun favoriteIds(): Flow<List<String>> = flowOf(ids)

        override fun learnedIds(): Flow<List<String>> = flowOf(emptyList())

        override suspend fun insertFavorite(entity: FavoriteEntity) = Unit

        override suspend fun insertLearned(entity: LearnedEntity) = Unit

        override suspend fun deleteFavorite(entity: FavoriteEntity) = Unit

        override suspend fun deleteLearned(entity: LearnedEntity) = Unit

        override fun isFavorite(wordId: String): Flow<Boolean> = flowOf(wordId in ids)

        override fun isLearned(wordId: String): Flow<Boolean> = flowOf(false)
    }

    private companion object {
        const val SETTLE_MS = 4_000L
        val Right = Answer.Option(MeaningFixture.correctIndex)
        val Wrong = Answer.Option(0)
        val InOrder = Answer.Order(BuildFixture.pieces.indices.toList())
    }
}
