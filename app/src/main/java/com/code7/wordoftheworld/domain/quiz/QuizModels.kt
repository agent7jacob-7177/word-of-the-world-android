package com.code7.wordoftheworld.domain.quiz

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import kotlinx.datetime.LocalDate

/** DAILY = today's word (earns a stamp + extends the streak); REPLAY = any past word (XP only). */
enum class QuizMode { DAILY, REPLAY }

/** A country shown as an answer in the "Where in the world?" round. */
data class CountryOption(
    val countryIso2: String,
    val name: String,
    val lat: Double,
    val lon: Double,
)

/**
 * A fact-or-fiction statement. The UI turns each kind into text with string resources
 * (`strings_quiz.xml`), so nothing user-visible is hard-coded in the domain layer.
 */
sealed interface Statement {
    /** A fact from the pack, shown verbatim. Always true. */
    data class FromFact(
        val text: String,
        val sourceUrl: String,
    ) : Statement

    /** "<word> comes from the <languageName> language." */
    data class SpokenIn(
        val languageName: String,
    ) : Statement

    /** "<word> belongs to the <family> language family." */
    data class BelongsToFamily(
        val family: String,
    ) : Statement

    /** "<word> is mainly used in <countryName>." */
    data class UsedIn(
        val countryName: String,
    ) : Statement
}

/** One piece of the word's history for the "Build the word" round. */
data class WordPiece(
    val form: String,
    val language: String,
    val era: String,
) {
    /** "Old Japanese, 800s", or just the language when the pack has no era for this stage. */
    val origin: String
        get() = if (era.isBlank() || era.equals("unknown", ignoreCase = true)) language else "$language, $era"
}

sealed interface QuizRound {
    /** Pick the meaning. `options` has 4 entries, `correctIndex` points at the word's own meaning. */
    data class Meaning(
        val options: List<String>,
        val correctIndex: Int,
    ) : QuizRound

    /** Pick the country. 4 options, pins drawn at each option's lat/lon. */
    data class WhereInWorld(
        val options: List<CountryOption>,
        val correctIndex: Int,
    ) : QuizRound

    /** Swipe right (true) or left (false). */
    data class FactOrFiction(
        val statement: Statement,
        val isTrue: Boolean,
    ) : QuizRound

    /**
     * Put the history in order. `pieces` is in the CORRECT order (oldest first);
     * `shuffled` is a permutation of indices into `pieces` that the UI shows initially (never the identity).
     */
    data class BuildTheWord(
        val pieces: List<WordPiece>,
        val shuffled: List<Int>,
    ) : QuizRound

    /** Fallback for round 4 when the word has fewer than 2 etymology stages. */
    data class LanguageFamily(
        val options: List<String>,
        val correctIndex: Int,
    ) : QuizRound
}

data class Quiz(
    val word: Word,
    val date: LocalDate,
    val mode: QuizMode,
    /** Always 4 rounds in the order Meaning, WhereInWorld, FactOrFiction, BuildTheWord|LanguageFamily. */
    val rounds: List<QuizRound>,
)

/** What the user achieved; handed to [ProgressRepository.record]. */
data class QuizOutcome(
    val wordId: String,
    val countryIso2: String,
    val date: LocalDate,
    val mode: QuizMode,
    val correct: Int,
    val total: Int,
)

fun interface QuizGenerator {
    /** Deterministic for the same (word, pack, date, mode). Must not throw for a pack with only 1 word. */
    fun generate(
        word: Word,
        pack: Pack,
        date: LocalDate,
        mode: QuizMode,
    ): Quiz
}

object XpRules {
    const val PER_CORRECT = 10
    const val PERFECT_BONUS = 10
    const val LEVEL_SIZE = 100

    fun xpFor(
        correct: Int,
        total: Int,
    ): Int = correct * PER_CORRECT + if (total > 0 && correct == total) PERFECT_BONUS else 0

    /** Level 1 starts at 0 XP; every [LEVEL_SIZE] XP is one level. */
    fun levelFor(xp: Int): Int = xp.coerceAtLeast(0) / LEVEL_SIZE + 1

    /** Progress through the current level, 0f until 1f. */
    fun levelProgress(xp: Int): Float = (xp.coerceAtLeast(0) % LEVEL_SIZE) / LEVEL_SIZE.toFloat()
}
