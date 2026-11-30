package com.code7.wordoftheworld.domain.quiz

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import java.time.LocalDate

/**
 * PLACEHOLDER (replaced by #121): a minimal quiz so the UI tasks can run before the real generator lands.
 * Rounds follow the contract order; content is deliberately simple.
 */
class SeededQuizGenerator : QuizGenerator {
    private companion object {
        const val OPTIONS = 4
    }

    override fun generate(
        word: Word,
        pack: Pack,
        date: LocalDate,
        mode: QuizMode,
    ): Quiz {
        val others = pack.words.filter { it.id != word.id }
        val meanings = (listOf(word.meaning) + others.map { it.meaning }).distinct().take(OPTIONS)
        val region = word.regions.first()
        val countries =
            (listOf(region) + others.flatMap { it.regions })
                .distinctBy { it.countryIso2 }
                .take(OPTIONS)
                .map { CountryOption(it.countryIso2, it.name, it.lat, it.lon) }
        val fourth =
            if (word.etymology.size >= 2) {
                val pieces = word.etymology.sortedBy { it.stage }.map { WordPiece(it.form, it.language, it.era) }
                QuizRound.BuildTheWord(pieces, pieces.indices.reversed().toList())
            } else {
                QuizRound.LanguageFamily(listOf(word.language.familyPath.first()), 0)
            }
        return Quiz(
            word = word,
            date = date,
            mode = mode,
            rounds =
                listOf(
                    QuizRound.Meaning(meanings, 0),
                    QuizRound.WhereInWorld(countries, 0),
                    QuizRound.FactOrFiction(Statement.SpokenIn(word.language.name), true),
                    fourth,
                ),
        )
    }
}
