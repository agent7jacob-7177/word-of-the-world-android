package com.code7.wordoftheworld.ui.quiz

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.CountryOption
import com.code7.wordoftheworld.domain.quiz.InMemoryProgressRepository
import com.code7.wordoftheworld.domain.quiz.ProgressRepository
import com.code7.wordoftheworld.domain.quiz.Quiz
import com.code7.wordoftheworld.domain.quiz.QuizGenerator
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizOutcome
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.domain.quiz.RecordResult
import com.code7.wordoftheworld.domain.quiz.Statement
import com.code7.wordoftheworld.domain.quiz.WordPiece
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

internal object FixtureIds {
    const val WORD_ID = "komorebi-jpn"
}

internal val Today: LocalDate = LocalDate.parse("2027-01-01")

internal val MeaningFixture = QuizRound.Meaning(listOf("Dusk sadness", "Light through leaves", "Rain smell"), 1)
internal val WhereFixture =
    QuizRound.WhereInWorld(
        listOf(
            CountryOption("BR", "Brazil", -14.2, -51.9),
            CountryOption("JP", "Japan", 36.2, 138.3),
            CountryOption("IN", "India", 20.6, 79.0),
            CountryOption("TR", "Turkey", 39.0, 35.2),
        ),
        1,
    )
internal val FactFixture = QuizRound.FactOrFiction(Statement.SpokenIn("Japanese"), true)
internal val BuildFixture =
    QuizRound.BuildTheWord(
        listOf(
            WordPiece("tree", "Old Japanese", "800s"),
            WordPiece("leak", "Middle Japanese", "1300s"),
            WordPiece("sun", "Japanese", "1700s"),
        ),
        listOf(2, 0, 1),
    )
internal val FamilyFixture = QuizRound.LanguageFamily(listOf("Japonic", "Bantu", "Uralic"), 0)

/** One right answer per round of [FakeQuizGenerator]'s default quiz. */
internal val RightAnswers =
    listOf(Answer.Option(1), Answer.Option(1), Answer.Fact(true), Answer.Order(listOf(0, 1, 2)))

internal class FakeQuizGenerator(
    private val rounds: List<QuizRound> = listOf(MeaningFixture, WhereFixture, FactFixture, BuildFixture),
) : QuizGenerator {
    override fun generate(
        word: Word,
        pack: Pack,
        date: LocalDate,
        mode: QuizMode,
    ): Quiz = Quiz(word, date, mode, rounds)
}

/** [InMemoryProgressRepository] that remembers what it was asked to record. */
internal class RecordingProgress(
    private val delegate: ProgressRepository = InMemoryProgressRepository(),
) : ProgressRepository by delegate {
    val outcomes = mutableListOf<QuizOutcome>()

    override suspend fun record(outcome: QuizOutcome): RecordResult {
        outcomes += outcome
        return delegate.record(outcome)
    }
}

internal fun fixturePackRepository(
    directory: File,
    io: CoroutineDispatcher,
): PackRepository {
    val fixture = checkNotNull(RecordingProgress::class.java.classLoader?.getResource("pack-fixture.json"))
    return PackRepository(
        PackSource { fixture.readText() },
        File(directory, "pack.json"),
        Json { ignoreUnknownKeys = true },
        io,
    )
}
