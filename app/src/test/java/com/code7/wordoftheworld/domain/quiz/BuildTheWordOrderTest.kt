package com.code7.wordoftheworld.domain.quiz

import com.code7.wordoftheworld.data.pack.EtymologyStage
import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.word.SampleKomorebi
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Put the history in order" is only asked when the stage order can be trusted (#150). */
class BuildTheWordOrderTest {
    private val pack = Pack(1, "2026-11-30T12:00:00Z", "2027-01-01", "L", "A", listOf("x"), listOf(SampleKomorebi))

    private fun hygge(flags: List<String>): Word {
        fun stage(
            number: Int,
            language: String,
            form: String,
        ) = EtymologyStage(number, form, language, if (number == 4) "19th century" else "unknown", "")
        return SampleKomorebi.copy(
            id = "hygge-dan",
            word = "hygge",
            etymology =
                listOf(
                    stage(1, "Proto-Germanic", "*hugjaną"),
                    stage(2, "Old Norse", "hyggja"),
                    stage(3, "Old Danish", "hyggiæ"),
                    stage(4, "Danish", "hygge"),
                ),
            review = SampleKomorebi.review.copy(flags = flags),
        )
    }

    private fun fourthRound(word: Word): QuizRound =
        SeededQuizGenerator().generate(word, pack, LocalDate(2027, 1, 15), QuizMode.DAILY).rounds[3]

    @Test
    fun `a verified order is asked oldest first`() {
        val round = fourthRound(hygge(listOf("etymology-order-verified"))) as QuizRound.BuildTheWord
        assertEquals(
            listOf("Proto-Germanic", "Old Norse", "Old Danish", "Danish"),
            round.pieces.map { it.language },
        )
    }

    @Test
    fun `an unverified order with unknown eras is never asked`() {
        assertTrue(fourthRound(hygge(emptyList())) is QuizRound.LanguageFamily)
        assertTrue(fourthRound(hygge(listOf("unsupported: culture: x"))) is QuizRound.LanguageFamily)
    }

    @Test
    fun `known eras on every stage are enough, one blank era is not`() {
        val dated = hygge(emptyList()).let { w -> w.copy(etymology = w.etymology.map { it.copy(era = "Era") }) }
        assertTrue(fourthRound(dated) is QuizRound.BuildTheWord)
        val blank = dated.copy(etymology = dated.etymology.map { if (it.stage == 2) it.copy(era = " ") else it })
        assertTrue(fourthRound(blank) is QuizRound.LanguageFamily)
    }

    @Test
    fun `one verified stage is still too few`() {
        val single = hygge(listOf("etymology-order-verified")).let { it.copy(etymology = it.etymology.take(1)) }
        assertTrue(fourthRound(single) is QuizRound.LanguageFamily)
    }
}
