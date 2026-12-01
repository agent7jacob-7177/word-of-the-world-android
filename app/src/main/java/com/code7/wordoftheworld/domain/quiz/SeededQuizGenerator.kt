package com.code7.wordoftheworld.domain.quiz

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import java.time.LocalDate
import kotlin.random.Random

/**
 * Deterministic quiz generator seeded by word id and date.
 * Rounds follow the contract order: Meaning → WhereInWorld → FactOrFiction → BuildTheWord|LanguageFamily.
 */
class SeededQuizGenerator : QuizGenerator {
    private companion object {
        private const val FALSE_STATEMENT_TYPES = 3
        private const val MAX_OPTIONS = 4
        private const val SEED_MULTIPLIER = 31
    }

    override fun generate(
        word: Word,
        pack: Pack,
        date: LocalDate,
        mode: QuizMode,
    ): Quiz {
        val others = pack.words.filter { it.id != word.id }
        val seed = (word.id.hashCode() * SEED_MULTIPLIER + date.toEpochDay()).toLong()
        val rng = Random(seed)

        return Quiz(
            word = word,
            date = date,
            mode = mode,
            rounds =
                listOf(
                    generateMeaningRound(word, others, rng),
                    generateWhereRound(word, others, rng),
                    generateFactOrFictionRound(word, others, rng),
                    generateFourthRound(word, others, rng),
                ),
        )
    }

    // ── Meaning Round ──────────────────────────────────────────────────────

    private fun generateMeaningRound(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): QuizRound.Meaning {
        val candidates =
            others
                .sortedBy { w ->
                    val continentScore = if (w.continent != word.continent) 0 else 1
                    val randomScore = rng.nextFloat()
                    continentScore * 1f + randomScore
                }

        val options =
            buildList {
                add(word.meaning)
                for (candidate in candidates) {
                    if (size >= MAX_OPTIONS) break
                    val meaning = candidate.meaning
                    if (meaning != word.meaning && !contains(meaning)) {
                        add(meaning)
                    }
                }
            }

        val shuffled = options.shuffled(rng)
        val correctIndex = shuffled.indexOf(word.meaning)

        return QuizRound.Meaning(shuffled, correctIndex)
    }

    // ── WhereInWorld Round ─────────────────────────────────────────────────

    private fun generateWhereRound(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): QuizRound.WhereInWorld {
        val correctRegion = word.regions.first()

        val otherContinentRegions =
            others
                .filter { it.continent != word.continent }
                .flatMap { it.regions }
                .distinctBy { it.countryIso2 }

        val sameContinentRegions =
            others
                .filter { it.continent == word.continent }
                .flatMap { it.regions }
                .distinctBy { it.countryIso2 }

        val candidates = otherContinentRegions + sameContinentRegions

        val options =
            buildList {
                add(
                    CountryOption(correctRegion.countryIso2, correctRegion.name, correctRegion.lat, correctRegion.lon),
                )
                for (candidate in candidates) {
                    if (size >= MAX_OPTIONS) break
                    if (!any { it.countryIso2 == candidate.countryIso2 }) {
                        add(
                            CountryOption(candidate.countryIso2, candidate.name, candidate.lat, candidate.lon),
                        )
                    }
                }
            }

        val shuffled = options.shuffled(rng)
        val correctIndex = shuffled.indexOfFirst { it.countryIso2 == correctRegion.countryIso2 }

        return QuizRound.WhereInWorld(shuffled, correctIndex)
    }

    // ── FactOrFiction Round ────────────────────────────────────────────────

    private fun generateFactOrFictionRound(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): QuizRound.FactOrFiction {
        val isTrue = rng.nextBoolean()
        val statement =
            if (isTrue) {
                if (word.facts.isNotEmpty()) {
                    val fact = word.facts[rng.nextInt(word.facts.size)]
                    Statement.FromFact(fact.text, fact.sourceUrl)
                } else {
                    Statement.SpokenIn(word.language.name)
                }
            } else {
                generateFalseStatement(word, others, rng)
            }
        return QuizRound.FactOrFiction(statement, isTrue)
    }

    private fun generateFalseStatement(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): Statement {
        val type = rng.nextInt(FALSE_STATEMENT_TYPES)
        return when (type) {
            0 -> {
                val otherLangs =
                    others
                        .map { it.language.name }
                        .distinct()
                        .filter { it != word.language.name }
                val chosen =
                    if (otherLangs.isNotEmpty()) {
                        otherLangs[
                            rng.nextInt(
                                otherLangs.size,
                            ),
                        ]
                    } else {
                        "Unknown Language"
                    }
                Statement.SpokenIn(chosen)
            }

            1 -> {
                generateFalseBelongsToFamily(word, others, rng)
            }

            else -> {
                generateFalseUsedIn(word, others, rng)
            }
        }
    }

    private fun generateFalseBelongsToFamily(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): Statement {
        val otherFamilies =
            others
                .flatMap { it.language.familyPath }
                .distinct()
                .filter { it !in word.language.familyPath }
        val chosen =
            if (otherFamilies.isNotEmpty()) {
                otherFamilies[
                    rng.nextInt(
                        otherFamilies.size,
                    ),
                ]
            } else {
                "Unknown Family"
            }
        return Statement.BelongsToFamily(chosen)
    }

    private fun generateFalseUsedIn(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): Statement {
        val otherCountries =
            others
                .filter { it.continent != word.continent }
                .flatMap { it.regions }
                .distinctBy { it.name }
                .filter { it.name !in word.regions.map { r -> r.name } }
        val chosen =
            if (otherCountries.isNotEmpty()) {
                otherCountries[
                    rng.nextInt(
                        otherCountries.size,
                    ),
                ].name
            } else {
                "Unknown Country"
            }
        return Statement.UsedIn(chosen)
    }

    // ── Fourth Round ───────────────────────────────────────────────────────

    private fun generateFourthRound(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): QuizRound =
        if (word.etymology.size >= 2) {
            generateBuildTheWordRound(word, rng)
        } else {
            generateLanguageFamilyRound(word, others, rng)
        }

    private fun generateBuildTheWordRound(
        word: Word,
        rng: Random,
    ): QuizRound.BuildTheWord {
        val pieces =
            word.etymology
                .sortedBy { it.stage }
                .map { WordPiece(it.form, it.language, it.era) }

        val indices = pieces.indices.toList()
        var shuffled = indices.shuffled(rng)
        while (shuffled == indices) {
            shuffled = indices.shuffled(rng)
        }

        return QuizRound.BuildTheWord(pieces, shuffled)
    }

    private fun generateLanguageFamilyRound(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): QuizRound.LanguageFamily {
        val correctFamily = word.language.familyPath.first()

        val otherFamilies =
            others
                .flatMap { it.language.familyPath }
                .distinct()
                .filter { it != correctFamily }

        val options =
            buildList {
                add(correctFamily)
                for (family in otherFamilies) {
                    if (size >= MAX_OPTIONS) break
                    if (!contains(family)) {
                        add(family)
                    }
                }
            }

        val shuffled = options.shuffled(rng)
        val correctIndex = shuffled.indexOf(correctFamily)

        return QuizRound.LanguageFamily(shuffled, correctIndex)
    }
}
