package com.code7.wordoftheworld.domain

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.launchLocalDate
import com.code7.wordoftheworld.domain.quiz.Quiz
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.SeededQuizGenerator
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Daily word selection and seeded quiz generation moved from java.time to kotlinx-datetime. Every value below was
 * recorded with the java.time version against the bundled pack (launch 2027-01-01, 730 days), so a date keeps the
 * same word, calendar and quiz.
 *
 * The dates cover before launch, launch day, leap days, year boundaries, both ends and the wrap of the 730-day
 * schedule, and the US/EU DST change days. Calendar, past-words and quiz columns are `String.hashCode()`s of
 * their `toString()` (see [fingerprint]).
 *
 * Quiz hashes reflect the post-fix generator (draw random key once per candidate before sorting).
 * Calendar, past-words and selection columns are unchanged; quiz columns were updated after the fix.
 */
class DateParityTest {
    private val pack: Pack =
        Json { ignoreUnknownKeys = true }
            .decodeFromString(
                Pack.serializer(),
                File("src/commonMain/composeResources/files/content/pack.json").readText(),
            )

    private val generator = SeededQuizGenerator()

    @Test
    fun selectionAndQuizMatchTheJavaTimeImplementation() {
        val recorded =
            listOf(
                Row("1970-01-01", 351, "torschlusspanik-deu", 352, -1035382474, -682814891, 745593522, -625165629),
                Row("2000-02-29", 417, "duyen-vie", 418, 188229504, 1570681754, -165865778, 1420462610),
                Row("2024-02-29", 423, "cooee-xdk", 424, -297864170, 981148710, -1633571588, 1369509207),
                Row("2025-12-31", 364, "ahimsa-san", 365, -405475681, 1365016840, -96959418, -1433505048),
                Row("2026-01-01", 365, "choykhona-tgk", 366, 1278198764, 628590525, 1897569160, -405545335),
                Row("2026-03-08", 431, "geborgenheit-deu", 432, 302402980, -1831521509, 1826219363, 44306683),
                Row("2026-03-29", 452, "halito-cho", 453, -843959314, 377490427, -685035463, -1735399007),
                Row("2026-11-01", 669, "palusami-smo", 670, 1542959374, 554374203, -4278468, -1958357124),
                Row("2026-12-09", 707, "kahvalt-tur", 708, 272020975, 310209433, 1964049052, 582027253),
                Row("2026-12-31", 729, "yollotl-nci", 730, 1456594032, -1018856331, 1110845083, 1086627479),
                Row("2027-01-01", 0, "komorebi-jpn", 1, -640720445, -510727845, -836023254, -836023254),
                Row("2027-01-02", 1, "saudade-por", 2, 982314410, -426785734, 283404982, 1149178451),
                Row("2027-03-14", 72, "pabien-pap", 73, 723525503, 127040071, 484204649, 1006254267),
                Row("2027-03-28", 86, "injera-amh", 87, 2024671613, 2089014427, 1851277091, -2069493890),
                Row("2027-06-30", 180, "eish-arz", 181, 178462693, -1737916697, -1185479796, 2021937977),
                Row("2027-10-31", 303, "siesta-spa", 304, 697239534, 302199796, 28777366, -1429003827),
                Row("2027-11-07", 310, "tatau-smo", 311, -1210940309, -649764489, -1455074916, 1674364711),
                Row("2027-12-31", 364, "ahimsa-san", 365, 1376661025, 1365016840, 345829013, -410198998),
                Row("2028-01-01", 365, "choykhona-tgk", 366, 1253304428, 628590525, -1169953261, 590773320),
                Row("2028-02-28", 423, "cooee-xdk", 424, 1678406278, 981148710, -98459968, -1755195493),
                Row("2028-02-29", 424, "bura-hbs", 425, -1462830949, 1880417604, 1745071106, -1889445963),
                Row("2028-03-01", 425, "bun-lao", 426, 1969117410, 1431320328, -565377029, 1186743074),
                Row("2028-03-26", 450, "matariki-mri", 451, 349442233, -1612793200, -1965228233, -1153742674),
                Row("2028-10-29", 667, "lokum-tur", 668, 1419741196, 1193734592, 832280490, -1828295781),
                Row("2028-12-30", 729, "yollotl-nci", 730, 1456594032, -1018856331, -1614687175, 741446021),
                Row("2028-12-31", 0, "komorebi-jpn", 730, 1456594032, 511110261, 1918181147, 1918181147),
                Row("2029-01-01", 1, "saudade-por", 730, 1456594032, -69455933, -1629770553, -736569287),
                Row("2029-01-02", 2, "alheri-hau", 730, 1456594032, -832020029, 1298862110, 1407858203),
                Row("2030-06-15", 531, "pansori-kor", 730, 1456594032, -1939463165, 449412896, 706911605),
                Row("2032-02-29", 425, "bun-lao", 730, 1456594032, -1182596683, 2087116965, 566678993),
                Row("2100-03-01", 442, "cwtsh-cym", 730, 1456594032, -70681469, -791473742, -538047366),
            )
        recorded.forEach { expected ->
            assertEquals(expected.date, expected, fingerprint(LocalDate.parse(expected.date)))
        }
    }

    private fun fingerprint(date: LocalDate): Row {
        val word = DailyWordSelector.wordFor(pack, date)
        val calendar = DailyWordSelector.calendar(pack, date)
        return Row(
            date = date.toString(),
            index = DailyWordSelector.indexFor(pack.launchLocalDate, date, pack.schedule.size),
            wordId = word.id,
            unlocked = calendar.count { it.unlocked },
            calendarHash = calendar.joinToString { "${it.dayIndex}:${it.unlockDate}:${it.unlocked}" }.hashCode(),
            pastWordsHash = DailyWordSelector.pastWords(pack, date).joinToString { it.id }.hashCode(),
            dailyQuizHash = quizHash { generator.generate(word, pack, date, QuizMode.DAILY) },
            replayQuizHash = quizHash { generator.generate(pack.words[0], pack, date, QuizMode.REPLAY) },
        )
    }

    private fun quizHash(generate: () -> Quiz): Int = generate().rounds.toString().hashCode()

    private data class Row(
        val date: String,
        val index: Int,
        val wordId: String,
        val unlocked: Int,
        val calendarHash: Int,
        val pastWordsHash: Int,
        val dailyQuizHash: Int,
        val replayQuizHash: Int,
    )
}
