package com.code7.wordoftheworld.domain.quiz

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import kotlinx.datetime.LocalDate
import kotlin.random.Random

/**
 * Deterministic quiz generator seeded by word id and date.
 * Rounds follow the contract order: Meaning → WhereInWorld → FactOrFiction → BuildTheWord|LanguageFamily.
 */
class SeededQuizGenerator : QuizGenerator {
    private companion object {
        private const val MAX_OPTIONS = 4
        private const val SEED_MULTIPLIER = 31L
    }

    override fun generate(
        word: Word,
        pack: Pack,
        date: LocalDate,
        mode: QuizMode,
    ): Quiz {
        val others = pack.words.filter { it.id != word.id }
        val seed = word.id.hashCode() * SEED_MULTIPLIER + date.toEpochDays()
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
                .map { w ->
                    val continentScore = if (w.continent != word.continent) 0 else 1
                    val randomScore = rng.nextFloat()
                    w to (continentScore * 1f + randomScore)
                }.sortedBy { it.second }
                .map { it.first }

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
        val wantFalse = !rng.nextBoolean()
        val falseStatement = if (wantFalse) falseStatement(word, others, rng) else null
        return if (falseStatement != null) {
            QuizRound.FactOrFiction(falseStatement, false)
        } else {
            QuizRound.FactOrFiction(trueStatement(word, rng), true)
        }
    }

    private fun trueStatement(
        word: Word,
        rng: Random,
    ): Statement =
        if (word.facts.isNotEmpty()) {
            val fact = word.facts[rng.nextInt(word.facts.size)]
            Statement.FromFact(fact.text, fact.sourceUrl)
        } else {
            Statement.SpokenIn(word.language.name)
        }

    /** A statement that is false for [word], or null when the pack offers no safe candidate. */
    private fun falseStatement(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): Statement? {
        val ownCountries = word.regions.map { it.countryIso2 }.toSet()
        val languages =
            others
                .map { it.language.name }
                .distinct()
                .filter { it != word.language.name }
                .map { Statement.SpokenIn(it) }
        val families =
            others
                .flatMap { it.language.familyPath }
                .distinct()
                .filter { it !in word.language.familyPath }
                .map { Statement.BelongsToFamily(it) }
        val countries =
            others
                .filter { it.continent != word.continent }
                .flatMap { it.regions }
                .filter { it.countryIso2 !in ownCountries }
                .distinctBy { it.countryIso2 }
                .map { Statement.UsedIn(it.name) }
        val kinds = listOf(languages, families, countries).filter { it.isNotEmpty() }
        if (kinds.isEmpty()) return null
        val kind = kinds[rng.nextInt(kinds.size)]
        return kind[rng.nextInt(kind.size)]
    }

    // ── Fourth Round ───────────────────────────────────────────────────────

    private fun generateFourthRound(
        word: Word,
        others: List<Word>,
        rng: Random,
    ): QuizRound =
        if (hasTrustedOrder(word)) {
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
                .mapNotNull { it.language.familyPath.firstOrNull() }
                .distinct()
                .filter { it !in word.language.familyPath }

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

private object StageOrder {
    /** `review.flags` entry the content pipeline sets when the stages are known to be oldest first. */
    const val VERIFIED_FLAG = "etymology-order-verified"
    const val UNKNOWN_ERA = "unknown"
}

/**
 * The stage order is only an answer to "oldest first" when the pipeline verified it or every stage
 * names its era (docs/CONTENT_FORMAT.md, "Etymology order").
 */
private fun hasTrustedOrder(word: Word): Boolean =
    word.etymology.size >= 2 &&
        (StageOrder.VERIFIED_FLAG in word.review.flags || word.etymology.all { isKnownEra(it.era) })

private fun isKnownEra(era: String): Boolean =
    era.isNotBlank() && !era.trim().equals(StageOrder.UNKNOWN_ERA, ignoreCase = true)
