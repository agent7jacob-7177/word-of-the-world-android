package com.code7.wordoftheworld.domain.quiz

import com.code7.wordoftheworld.data.pack.Category
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.EtymologyStage
import com.code7.wordoftheworld.data.pack.Example
import com.code7.wordoftheworld.data.pack.Fact
import com.code7.wordoftheworld.data.pack.Language
import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.PartOfSpeech
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.data.pack.Review
import com.code7.wordoftheworld.data.pack.ReviewStatus
import com.code7.wordoftheworld.data.pack.Source
import com.code7.wordoftheworld.data.pack.Word
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests for SeededQuizGenerator covering all generator rules.
 */
class SeededQuizGeneratorTest {
    private lateinit var generator: SeededQuizGenerator
    private lateinit var pack: Pack
    private val testDate = LocalDate(2027, 1, 15)

    @Before
    fun setUp() {
        generator = SeededQuizGenerator()
        pack =
            Pack(
                packVersion = 1,
                generatedAt = "2026-11-30T12:00:00Z",
                launchDate = "2027-01-01",
                license = "CC BY-SA 4.0",
                attribution = "Test",
                schedule = listOf("a", "b"),
                words = buildFixtureWords(),
            )
    }

    // ── Fixture helpers ──────────────────────────────────────────────────────

    private fun baseReview(): Review = Review(status = ReviewStatus.APPROVED)

    private fun baseSources(): List<Source> = listOf(Source("T", "u", "CC BY-SA 4.0", 1))

    private fun baseExample(): Example = Example("ex", "tx")

    private fun buildFixtureWords(): List<Word> =
        listOf(
            wordAlpha(),
            wordBeta(),
            wordUbuntu(),
            wordSaudade(),
            wordKomorebi(),
            wordTupuna(),
        )

    private fun wordAlpha(): Word =
        Word(
            id = "word-a",
            word = "Alpha",
            transliteration = "alpha",
            partOfSpeech = PartOfSpeech.NOUN,
            meaning = "A first step or beginning",
            example = baseExample(),
            language =
                Language(
                    name = "Greek",
                    nativeName = "Ελληνικά",
                    iso6393 = "ell",
                    familyPath = listOf("Indo-European", "Hellenic"),
                    script = "Greek",
                    speakersApprox = "about 10 million",
                ),
            regions = listOf(Region("GR", "Greece", 39.0, 22.0)),
            continent = Continent.EUROPE,
            category = Category.EVERYDAY,
            etymology =
                listOf(
                    EtymologyStage(1, "αλφα", "Greek", "Ancient", "First letter"),
                    EtymologyStage(2, "alpha (Latin)", "Latin", "Classical", "Borrowed"),
                ),
            culture = "Alpha is the first letter of the Greek alphabet.",
            facts = listOf(Fact("Alpha is the first letter of the Greek alphabet.", "https://example.com")),
            relatedEnglish = listOf("first"),
            sources = baseSources(),
            review = baseReview(),
        )

    private fun wordBeta(): Word =
        Word(
            id = "word-b",
            word = "Beta",
            transliteration = "beta",
            partOfSpeech = PartOfSpeech.NOUN,
            meaning = "A second stage or version",
            example = baseExample(),
            language =
                Language(
                    name = "Greek",
                    nativeName = "Ελληνικά",
                    iso6393 = "ell",
                    familyPath = listOf("Indo-European", "Hellenic"),
                    script = "Greek",
                    speakersApprox = "about 10 million",
                ),
            regions = listOf(Region("GR", "Greece", 39.0, 22.0)),
            continent = Continent.EUROPE,
            category = Category.EVERYDAY,
            etymology =
                listOf(
                    EtymologyStage(1, "βετα", "Greek", "Ancient", "Second letter"),
                    EtymologyStage(2, "beta (Latin)", "Latin", "Classical", "Borrowed"),
                ),
            culture = "Beta is the second letter.",
            facts = listOf(Fact("Beta is the second letter of the Greek alphabet.", "https://example.com")),
            relatedEnglish = listOf("second"),
            sources = baseSources(),
            review = baseReview(),
        )

    private fun wordUbuntu(): Word =
        Word(
            id = "word-c",
            word = "Ubuntu",
            transliteration = "ubuntu",
            partOfSpeech = PartOfSpeech.NOUN,
            meaning = "A quality of being compassionate and generous",
            example = baseExample(),
            language =
                Language(
                    name = "Zulu",
                    nativeName = "isiZulu",
                    iso6393 = "zul",
                    familyPath = listOf("Niger-Congo", "Bantu", "Nguni"),
                    script = "Latin",
                    speakersApprox = "about 12 million",
                ),
            regions = listOf(Region("ZA", "South Africa", -29.0, 31.0)),
            continent = Continent.AFRICA,
            category = Category.PHILOSOPHY,
            etymology =
                listOf(
                    EtymologyStage(1, "umuntu + ubuntu", "Zulu", "Traditional", "Derived"),
                ),
            culture = "Ubuntu is a philosophy.",
            facts = listOf(Fact("Ubuntu is a Nguni Bantu concept.", "https://example.com")),
            relatedEnglish = listOf("kindness"),
            sources = baseSources(),
            review = baseReview(),
        )

    private fun wordSaudade(): Word =
        Word(
            id = "word-d",
            word = "Saudade",
            transliteration = "saudade",
            partOfSpeech = PartOfSpeech.NOUN,
            meaning = "A deep emotional state of longing",
            example = baseExample(),
            language =
                Language(
                    name = "Portuguese",
                    nativeName = "Português",
                    iso6393 = "por",
                    familyPath = listOf("Indo-European", "Romance"),
                    script = "Latin",
                    speakersApprox = "about 260 million",
                ),
            regions = listOf(Region("PT", "Portugal", 39.0, -8.0)),
            continent = Continent.EUROPE,
            category = Category.EMOTION,
            etymology =
                listOf(
                    EtymologyStage(1, "saudade ← sedere", "Portuguese", "Medieval", "From Latin"),
                ),
            culture = "Saudade is central to Portuguese culture.",
            facts = listOf(Fact("Saudade is a Portuguese word.", "https://example.com")),
            relatedEnglish = listOf("longing"),
            sources = baseSources(),
            review = baseReview(),
        )

    private fun wordKomorebi(): Word =
        Word(
            id = "word-e",
            word = "Komorebi",
            transliteration = "komorebi",
            partOfSpeech = PartOfSpeech.NOUN,
            meaning = "Sunlight filtering through tree leaves",
            example = baseExample(),
            language =
                Language(
                    name = "Japanese",
                    nativeName = "日本語",
                    iso6393 = "jpn",
                    familyPath = listOf("Japonic", "Altaic"),
                    script = "Hiragana, Kanji",
                    speakersApprox = "about 125 million",
                ),
            regions = listOf(Region("JP", "Japan", 36.0, 138.0)),
            continent = Continent.ASIA,
            category = Category.NATURE,
            etymology =
                listOf(
                    EtymologyStage(1, "木 + 漏れ + 日", "Japanese", "Edo", "Compound"),
                    EtymologyStage(2, "komorebi (modern)", "Japanese", "Modern", "Extended"),
                ),
            culture = "Komorebi captures dappled sunlight.",
            facts = listOf(Fact("Komorebi is a Japanese word.", "https://example.com")),
            relatedEnglish = listOf("dappled sunlight"),
            sources = baseSources(),
            review = baseReview(),
        )

    private fun wordTupuna(): Word =
        Word(
            id = "word-f",
            word = "Tupuna",
            transliteration = "tupuna",
            partOfSpeech = PartOfSpeech.NOUN,
            meaning = "An ancestor or grandparent",
            example = baseExample(),
            language =
                Language(
                    name = "Māori",
                    nativeName = "Te Reo Māori",
                    iso6393 = "mri",
                    familyPath = listOf("Austronesian", "Malayo-Polynesian"),
                    script = "Latin",
                    speakersApprox = "about 150,000",
                ),
            regions = listOf(Region("NZ", "New Zealand", -41.0, 174.0)),
            continent = Continent.OCEANIA,
            category = Category.FAMILY,
            etymology =
                listOf(
                    EtymologyStage(1, "tupuna", "Māori", "Traditional", "Native"),
                ),
            culture = "Tupuna are ancestors in Māori culture.",
            facts = listOf(Fact("Tupuna means ancestor in Māori.", "https://example.com")),
            relatedEnglish = listOf("ancestor"),
            sources = baseSources(),
            review = baseReview(),
        )

    // ── Test: Every round type present and in order ──────────────────────────

    @Test
    fun `every round type present and in order`() {
        val quiz = generator.generate(pack.words[0], pack, testDate, QuizMode.DAILY)
        assertEquals(4, quiz.rounds.size)
        assertTrue(quiz.rounds[0] is QuizRound.Meaning)
        assertTrue(quiz.rounds[1] is QuizRound.WhereInWorld)
        assertTrue(quiz.rounds[2] is QuizRound.FactOrFiction)
        val fourth = quiz.rounds[3]
        assertTrue(fourth is QuizRound.BuildTheWord || fourth is QuizRound.LanguageFamily)
    }

    // ── Test: Determinism ────────────────────────────────────────────────────

    @Test
    fun `same inputs produce identical quiz`() {
        val q1 = generator.generate(pack.words[0], pack, testDate, QuizMode.DAILY)
        val q2 = generator.generate(pack.words[0], pack, testDate, QuizMode.DAILY)
        assertEquals(q1.rounds.size, q2.rounds.size)
        for (i in q1.rounds.indices) {
            assertRoundEquals(q1.rounds[i], q2.rounds[i], "Round $i")
        }
    }

    private fun assertRoundEquals(
        r1: QuizRound,
        r2: QuizRound,
        label: String,
    ) {
        when (r1) {
            is QuizRound.Meaning -> {
                assertTrue(r2 is QuizRound.Meaning)
                val m2 = r2 as QuizRound.Meaning
                assertEquals("$label options", r1.options, m2.options)
                assertEquals("$label correctIndex", r1.correctIndex, m2.correctIndex)
            }

            is QuizRound.WhereInWorld -> {
                assertTrue(r2 is QuizRound.WhereInWorld)
                val m2 = r2 as QuizRound.WhereInWorld
                assertEquals("$label options", r1.options.map { it.countryIso2 }, m2.options.map { it.countryIso2 })
                assertEquals("$label correctIndex", r1.correctIndex, m2.correctIndex)
            }

            is QuizRound.FactOrFiction -> {
                assertTrue(r2 is QuizRound.FactOrFiction)
                val m2 = r2 as QuizRound.FactOrFiction
                assertEquals("$label statement", r1.statement, m2.statement)
                assertEquals("$label isTrue", r1.isTrue, m2.isTrue)
            }

            is QuizRound.BuildTheWord -> {
                assertTrue(r2 is QuizRound.BuildTheWord)
                val m2 = r2 as QuizRound.BuildTheWord
                assertEquals("$label pieces", r1.pieces, m2.pieces)
                assertEquals("$label shuffled", r1.shuffled, m2.shuffled)
            }

            is QuizRound.LanguageFamily -> {
                assertTrue(r2 is QuizRound.LanguageFamily)
                val m2 = r2 as QuizRound.LanguageFamily
                assertEquals("$label options", r1.options, m2.options)
                assertEquals("$label correctIndex", r1.correctIndex, m2.correctIndex)
            }
        }
    }

    // ── Test: Different date → different option order ────────────────────────

    @Test
    fun `different date produces different option order`() {
        val q1 = generator.generate(pack.words[0], pack, testDate, QuizMode.DAILY)
        val q2 = generator.generate(pack.words[0], pack, testDate.plus(1, DateTimeUnit.DAY), QuizMode.DAILY)
        var different = false
        for (i in q1.rounds.indices) {
            when (val r1 = q1.rounds[i]) {
                is QuizRound.Meaning -> {
                    val r2 = q2.rounds[i] as QuizRound.Meaning
                    if (r1.options != r2.options) different = true
                }

                is QuizRound.WhereInWorld -> {
                    val r2 = q2.rounds[i] as QuizRound.WhereInWorld
                    if (r1.options.map { it.countryIso2 } != r2.options.map { it.countryIso2 }) different = true
                }

                is QuizRound.FactOrFiction -> {
                    val r2 = q2.rounds[i] as QuizRound.FactOrFiction
                    if (r1.statement != r2.statement || r1.isTrue != r2.isTrue) different = true
                }

                is QuizRound.BuildTheWord -> {
                    val r2 = q2.rounds[i] as QuizRound.BuildTheWord
                    if (r1.shuffled != r2.shuffled) different = true
                }

                is QuizRound.LanguageFamily -> {
                    val r2 = q2.rounds[i] as QuizRound.LanguageFamily
                    if (r1.options != r2.options) different = true
                }
            }
        }
        assertTrue("Different date should produce different option ordering", different)
    }

    // ── Test: Correct answers point to word's own data ───────────────────────

    @Test
    fun `correct answers point to word data`() {
        val word = pack.words[0]
        val quiz = generator.generate(word, pack, testDate, QuizMode.DAILY)
        verifyMeaningCorrect(quiz.rounds[0] as QuizRound.Meaning, word)
        verifyWhereCorrect(quiz.rounds[1] as QuizRound.WhereInWorld, word)
        verifyFactCorrect(quiz.rounds[2] as QuizRound.FactOrFiction, word)
        if (quiz.rounds[3] is QuizRound.BuildTheWord) {
            verifyBuildCorrect(quiz.rounds[3] as QuizRound.BuildTheWord, word)
        }
    }

    private fun verifyMeaningCorrect(
        meaning: QuizRound.Meaning,
        word: Word,
    ) {
        assertTrue("Meaning options must contain word meaning", meaning.options.contains(word.meaning))
        assertEquals(
            "Meaning correctIndex must point to word meaning",
            word.meaning,
            meaning.options[meaning.correctIndex],
        )
    }

    private fun verifyWhereCorrect(
        where: QuizRound.WhereInWorld,
        word: Word,
    ) {
        val correctIso = word.regions.first().countryIso2
        assertTrue("Where options must contain correct ISO", where.options.any { it.countryIso2 == correctIso })
        assertEquals(
            "Where correctIndex must point to correct region",
            correctIso,
            where.options[where.correctIndex].countryIso2,
        )
    }

    private fun verifyFactCorrect(
        fact: QuizRound.FactOrFiction,
        word: Word,
    ) {
        if (fact.isTrue) {
            when (val stmt = fact.statement) {
                is Statement.FromFact -> {
                    assertTrue("True FromFact must match word facts", word.facts.any { it.text == stmt.text })
                }

                is Statement.SpokenIn -> {
                    assertEquals(word.language.name, stmt.languageName)
                }

                is Statement.BelongsToFamily -> {
                    assertTrue(word.language.familyPath.contains(stmt.family))
                }

                is Statement.UsedIn -> {
                    assertTrue(word.regions.any { it.name == stmt.countryName })
                }
            }
        }
    }

    private fun verifyBuildCorrect(
        bt: QuizRound.BuildTheWord,
        word: Word,
    ) {
        val expectedForms = word.etymology.sortedBy { it.stage }.map { it.form }
        assertEquals("BuildTheWord pieces must match etymology", expectedForms, bt.pieces.map { it.form })
    }

    // ── Test: No duplicate options ───────────────────────────────────────────

    @Test
    fun `no duplicate options in any round`() {
        val word = pack.words[2]
        val quiz = generator.generate(word, pack, testDate, QuizMode.DAILY)
        val meaning = quiz.rounds[0] as QuizRound.Meaning
        assertEquals("Meaning has no duplicates", meaning.options.distinct().size, meaning.options.size)
        val where = quiz.rounds[1] as QuizRound.WhereInWorld
        assertEquals(
            "Where has no duplicate ISOs",
            where.options
                .map { it.countryIso2 }
                .distinct()
                .size,
            where.options.size,
        )
        val lang = quiz.rounds[3] as QuizRound.LanguageFamily
        assertEquals("LanguageFamily has no duplicates", lang.options.distinct().size, lang.options.size)
    }

    // ── Test: No false statement accidentally true ───────────────────────────

    @Test
    fun `no false statement accidentally true`() {
        val word = pack.words[2]
        for (i in 0 until 50) {
            val quiz = generator.generate(word, pack, testDate.plus(i, DateTimeUnit.DAY), QuizMode.DAILY)
            val fact = quiz.rounds[2] as QuizRound.FactOrFiction
            if (!fact.isTrue) {
                assertFalseIsAccidentallyTrue(fact.statement, word)
            }
        }
    }

    private fun assertFalseIsAccidentallyTrue(
        statement: Statement,
        word: Word,
    ) {
        when (statement) {
            is Statement.SpokenIn -> {
                assertNotEquals(word.language.name, statement.languageName)
            }

            is Statement.BelongsToFamily -> {
                assertTrue(!word.language.familyPath.contains(statement.family))
            }

            is Statement.UsedIn -> {
                assertTrue(!word.regions.any { it.name == statement.countryName })
            }

            is Statement.FromFact -> {}
        }
    }

    // ── Test: BuildTheWord shuffled != identity and is a permutation ─────────

    @Test
    fun `BuildTheWord shuffled is not identity and is a permutation`() {
        val word = pack.words[0]
        val quiz = generator.generate(word, pack, testDate, QuizMode.DAILY)
        val bt = quiz.rounds[3] as QuizRound.BuildTheWord
        assertTrue("shuffled must not be identity", bt.shuffled != bt.pieces.indices.toList())
        assertEquals(
            "shuffled must be a permutation",
            bt.pieces.indices
                .toList()
                .toSet(),
            bt.shuffled.toSet(),
        )
    }

    // ── Test: LanguageFamily fallback when etymology has 1 stage ─────────────

    @Test
    fun `LanguageFamily fallback when etymology has 1 stage`() {
        val word = pack.words[2]
        val quiz = generator.generate(word, pack, testDate, QuizMode.DAILY)
        assertTrue("Should use LanguageFamily for 1-stage word", quiz.rounds[3] is QuizRound.LanguageFamily)
        val lf = quiz.rounds[3] as QuizRound.LanguageFamily
        assertTrue("Must include word's family", lf.options.contains(word.language.familyPath.first()))
    }

    @Test
    fun `family distractors are never on the word's own family path`() {
        for (word in pack.words) {
            for (day in 0L..30L) {
                val round =
                    generator
                        .generate(
                            word,
                            pack,
                            testDate.plus(day, DateTimeUnit.DAY),
                            QuizMode.DAILY,
                        ).rounds[3]
                if (round is QuizRound.LanguageFamily) {
                    val wrong = round.options.filterIndexed { i, _ -> i != round.correctIndex }
                    assertTrue(wrong.none { it in word.language.familyPath })
                }
            }
        }
    }

    @Test
    fun `single-word pack makes a true statement instead of inventing a false one`() {
        val single = pack.copy(words = listOf(pack.words[0]))
        for (day in 0L..30L) {
            val round =
                generator
                    .generate(
                        single.words[0],
                        single,
                        testDate.plus(day, DateTimeUnit.DAY),
                        QuizMode.DAILY,
                    ).rounds[2]
                    as QuizRound.FactOrFiction
            assertTrue(round.isTrue)
        }
    }

    // ── Test: Single-word pack does not crash ────────────────────────────────

    @Test
    fun `single-word pack does not crash`() {
        val singleWordPack =
            Pack(
                packVersion = 1,
                generatedAt = "2026-11-30T12:00:00Z",
                launchDate = "2027-01-01",
                license = "CC BY-SA 4.0",
                attribution = "Test",
                schedule = listOf("word-a"),
                words = listOf(pack.words[0]),
            )
        val quiz = generator.generate(singleWordPack.words[0], singleWordPack, testDate, QuizMode.DAILY)
        assertEquals("Must produce 4 rounds even with single word", 4, quiz.rounds.size)
        assertTrue(quiz.rounds[0] is QuizRound.Meaning)
    }

    // ── Test: Minimum 2 options ──────────────────────────────────────────────

    @Test
    fun `minimum 2 options in all rounds`() {
        val minPack = buildMinimalPack()
        val quiz = generator.generate(minPack.words[0], minPack, testDate, QuizMode.DAILY)
        verifyMeaningMinOptions(quiz.rounds[0] as QuizRound.Meaning)
        verifyWhereMinOptions(quiz.rounds[1] as QuizRound.WhereInWorld)
        verifyLangFamilyMinOptions(quiz.rounds[3] as QuizRound.LanguageFamily)
    }

    private fun buildMinimalPack(): Pack {
        val minReview = Review(status = ReviewStatus.APPROVED)
        val minWordA =
            Word(
                id = "min-a",
                word = "MinA",
                transliteration = "mina",
                partOfSpeech = PartOfSpeech.NOUN,
                meaning = "Meaning A",
                example = Example("a", "a"),
                language = Language("LangA", "LangA", "lng", listOf("FamilyA"), "Lat", "100"),
                regions = listOf(Region("XA", "Country XA", 0.0, 0.0)),
                continent = Continent.EUROPE,
                category = Category.EVERYDAY,
                etymology = listOf(EtymologyStage(1, "form1", "LangA", "Era", "note")),
                culture = "c",
                facts = emptyList(),
                relatedEnglish = emptyList(),
                sources = emptyList(),
                review = minReview,
            )
        val minWordB =
            Word(
                id = "min-b",
                word = "MinB",
                transliteration = "minb",
                partOfSpeech = PartOfSpeech.NOUN,
                meaning = "Meaning B",
                example = Example("b", "b"),
                language = Language("LangB", "LangB", "lng", listOf("FamilyB"), "Lat", "100"),
                regions = listOf(Region("XB", "Country XB", 0.0, 0.0)),
                continent = Continent.AFRICA,
                category = Category.EVERYDAY,
                etymology = listOf(EtymologyStage(1, "form2", "LangB", "Era", "note")),
                culture = "c",
                facts = emptyList(),
                relatedEnglish = emptyList(),
                sources = emptyList(),
                review = minReview,
            )
        return Pack(
            packVersion = 1,
            generatedAt = "2026-11-30T12:00:00Z",
            launchDate = "2027-01-01",
            license = "CC BY-SA 4.0",
            attribution = "Test",
            schedule = listOf("min-a", "min-b"),
            words = listOf(minWordA, minWordB),
        )
    }

    private fun verifyMeaningMinOptions(meaning: QuizRound.Meaning) {
        assertTrue("Meaning has min 2 options, got ${meaning.options.size}", meaning.options.size >= 2)
    }

    private fun verifyWhereMinOptions(where: QuizRound.WhereInWorld) {
        assertTrue("Where has min 2 options, got ${where.options.size}", where.options.size >= 2)
    }

    private fun verifyLangFamilyMinOptions(lang: QuizRound.LanguageFamily) {
        assertTrue("LanguageFamily has min 2 options, got ${lang.options.size}", lang.options.size >= 2)
    }

    // ── Test: Meaning options don't include same text ────────────────────────

    @Test
    fun `meaning options never duplicate same text`() {
        val word = pack.words[0]
        val quiz = generator.generate(word, pack, testDate, QuizMode.DAILY)
        val meaning = quiz.rounds[0] as QuizRound.Meaning
        assertEquals("Meaning options must be unique", meaning.options.distinct().size, meaning.options.size)
        assertTrue("Must contain word's own meaning", meaning.options.contains(word.meaning))
    }

    // ── Test: WhereInWorld uses other continents when available ──────────────

    @Test
    fun `whereInWorld prefers other continents`() {
        val word = pack.words[0]
        val quiz = generator.generate(word, pack, testDate, QuizMode.DAILY)
        val where = quiz.rounds[1] as QuizRound.WhereInWorld
        val otherContinentCount =
            where.options.count { opt ->
                pack.words.any { w ->
                    w.regions.any { r -> r.countryIso2 == opt.countryIso2 && w.continent != word.continent }
                }
            }
        assertTrue("WhereInWorld should prefer other continents, got $otherContinentCount", otherContinentCount >= 1)
    }

    // ── Test: FactOrFiction with no facts uses SpokenIn ──────────────────────

    @Test
    fun `factOrFiction true with no facts uses SpokenIn`() {
        val word = pack.words[0]
        val noFactWord = word.copy(facts = emptyList())
        val noFactPack = pack.copy(words = pack.words + noFactWord)
        var foundSpokenIn = false
        for (i in 0 until 100) {
            val quiz = generator.generate(noFactWord, noFactPack, testDate.plus(i, DateTimeUnit.DAY), QuizMode.DAILY)
            val fact = quiz.rounds[2] as QuizRound.FactOrFiction
            if (fact.isTrue && fact.statement is Statement.SpokenIn) {
                foundSpokenIn = true
                break
            }
        }
        assertTrue("Must use SpokenIn when word has no facts and isTrue", foundSpokenIn)
    }
}
