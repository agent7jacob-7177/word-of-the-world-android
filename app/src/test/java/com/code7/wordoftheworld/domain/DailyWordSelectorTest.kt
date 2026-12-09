package com.code7.wordoftheworld.domain

import com.code7.wordoftheworld.data.pack.Category
import com.code7.wordoftheworld.data.pack.Continent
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
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyWordSelectorTest {
    // ── helpers ──────────────────────────────────────────────────────────────

    private fun makeWord(id: String): Word =
        Word(
            id = id,
            word = id,
            transliteration = id,
            ipa = null,
            partOfSpeech = PartOfSpeech.NOUN,
            meaning = "$id meaning",
            literalMeaning = null,
            example = null,
            language =
                Language(
                    name = "Lang",
                    nativeName = "Lang",
                    iso6393 = "xyz",
                    familyPath = emptyList(),
                    script = "Latn",
                    speakersApprox = "1",
                ),
            regions = listOf(Region("US", "US", 0.0, 0.0)),
            continent = Continent.NORTH_AMERICA,
            category = Category.EVERYDAY,
            etymology = emptyList(),
            culture = "",
            facts = emptyList(),
            relatedEnglish = emptyList(),
            sources = emptyList(),
            review = Review(ReviewStatus.APPROVED),
        )

    private fun makePack(
        schedule: List<String>,
        words: List<Word>,
        launchDate: String = "2027-01-01",
    ): Pack =
        Pack(
            packVersion = 1,
            generatedAt = "2026-11-30T00:00:00Z",
            launchDate = launchDate,
            license = "CC BY-SA 4.0",
            attribution = "test",
            schedule = schedule,
            words = words,
        )

    // ── indexFor ─────────────────────────────────────────────────────────────

    @Test
    fun `indexFor launch day returns 0`() {
        val launch = LocalDate(2027, 1, 1)
        assertEquals(0, DailyWordSelector.indexFor(launch, launch, 3))
    }

    @Test
    fun `indexFor day 1 returns 1`() {
        val launch = LocalDate(2027, 1, 1)
        val day1 = launch.plus(1, DateTimeUnit.DAY)
        assertEquals(1, DailyWordSelector.indexFor(launch, day1, 3))
    }

    @Test
    fun `indexFor day size wraps around (day 3 = index 0 for size 3)`() {
        val launch = LocalDate(2027, 1, 1)
        val day3 = launch.plus(3, DateTimeUnit.DAY)
        assertEquals(0, DailyWordSelector.indexFor(launch, day3, 3))
    }

    @Test
    fun `indexFor 1 day before launch gives size-1 (floorMod)`() {
        val launch = LocalDate(2027, 1, 1)
        val dayBefore = launch.minus(1, DateTimeUnit.DAY)
        assertEquals(2, DailyWordSelector.indexFor(launch, dayBefore, 3))
    }

    @Test
    fun `indexFor wraps across 29 Feb 2028`() {
        // Leap year: 2028-02-29 is day 59 from 2028-01-01
        val launch = LocalDate(2028, 2, 28)
        val leapDay = LocalDate(2028, 2, 29)
        assertEquals(1, DailyWordSelector.indexFor(launch, leapDay, 3))
        val dayAfter = LocalDate(2028, 3, 1)
        assertEquals(2, DailyWordSelector.indexFor(launch, dayAfter, 3))
        val dayAfter2 = LocalDate(2028, 3, 2)
        assertEquals(0, DailyWordSelector.indexFor(launch, dayAfter2, 3))
    }

    // ── wordFor ──────────────────────────────────────────────────────────────

    @Test
    fun `wordFor returns schedule element resolved by id`() {
        val words = listOf(makeWord("a"), makeWord("b"), makeWord("c"))
        val pack = makePack(listOf("a", "b", "c"), words)
        val launch = LocalDate(2027, 1, 1)

        assertEquals("a", DailyWordSelector.wordFor(pack, launch).id)
        assertEquals("b", DailyWordSelector.wordFor(pack, launch.plus(1, DateTimeUnit.DAY)).id)
        assertEquals("c", DailyWordSelector.wordFor(pack, launch.plus(2, DateTimeUnit.DAY)).id)
        assertEquals("a", DailyWordSelector.wordFor(pack, launch.plus(3, DateTimeUnit.DAY)).id)
    }

    // ── pastWords ────────────────────────────────────────────────────────────

    @Test
    fun `pastWords on day 2 returns day2 day1 day0 newest first`() {
        val words = listOf(makeWord("d0"), makeWord("d1"), makeWord("d2"))
        val pack = makePack(listOf("d0", "d1", "d2"), words)
        val launch = LocalDate(2027, 1, 1)
        val day2 = launch.plus(2, DateTimeUnit.DAY)

        val past = DailyWordSelector.pastWords(pack, day2)
        assertEquals(3, past.size)
        assertEquals("d2", past[0].id)
        assertEquals("d1", past[1].id)
        assertEquals("d0", past[2].id)
    }

    @Test
    fun `pastWords capped at size after a full cycle`() {
        val words = listOf(makeWord("a"), makeWord("b"), makeWord("c"))
        val pack = makePack(listOf("a", "b", "c"), words)
        val launch = LocalDate(2027, 1, 1)
        val day6 = launch.plus(6, DateTimeUnit.DAY) // 6 days after launch, size=3

        val past = DailyWordSelector.pastWords(pack, day6)
        assertEquals(3, past.size)
        // day6: index = floorMod(6,3) = 0 → "a"
        // past should be [a (day6), c (day5), b (day4)] newest first
        assertEquals("a", past[0].id)
        assertEquals("c", past[1].id)
        assertEquals("b", past[2].id)
    }

    @Test
    fun `pastWords before launch returns today's word back to day 1`() {
        val words = listOf(makeWord("a"), makeWord("b"), makeWord("c"))
        val pack = makePack(listOf("a", "b", "c"), words)
        val launch = LocalDate(2027, 1, 1)

        // Two days before launch: floorMod(-2, 3) = 1 → today's word is "b"
        assertEquals(
            listOf("b", "a"),
            DailyWordSelector.pastWords(pack, launch.minus(2, DateTimeUnit.DAY)).map { it.id },
        )
        // The day before launch: floorMod(-1, 3) = 2 → "c", so all three are unlocked
        assertEquals(
            listOf("c", "b", "a"),
            DailyWordSelector.pastWords(pack, launch.minus(1, DateTimeUnit.DAY)).map { it.id },
        )
    }

    @Test
    fun `pastWords on launch day returns one word`() {
        val words = listOf(makeWord("a"), makeWord("b"), makeWord("c"))
        val pack = makePack(listOf("a", "b", "c"), words)
        val launch = LocalDate(2027, 1, 1)

        val past = DailyWordSelector.pastWords(pack, launch)
        assertEquals(1, past.size)
        assertEquals("a", past[0].id)
    }

    @Test
    fun `pastWords on day 1 returns two words`() {
        val words = listOf(makeWord("a"), makeWord("b"), makeWord("c"))
        val pack = makePack(listOf("a", "b", "c"), words)
        val launch = LocalDate(2027, 1, 1)

        val past = DailyWordSelector.pastWords(pack, launch.plus(1, DateTimeUnit.DAY))
        assertEquals(2, past.size)
        assertEquals("b", past[0].id)
        assertEquals("a", past[1].id)
    }

    @Test
    fun `pastWords size=1 always returns one word`() {
        val words = listOf(makeWord("x"))
        val pack = makePack(listOf("x"), words)
        val launch = LocalDate(2027, 1, 1)

        val past = DailyWordSelector.pastWords(pack, launch.plus(100, DateTimeUnit.DAY))
        assertEquals(1, past.size)
        assertEquals("x", past[0].id)
    }

    // ── calendar ─────────────────────────────────────────────────────────────

    @Test
    fun `calendar returns all schedule entries in order`() {
        val words = listOf(makeWord("a"), makeWord("b"), makeWord("c"))
        val pack = makePack(listOf("a", "b", "c"), words)
        val launch = LocalDate(2027, 1, 1)

        val cal = DailyWordSelector.calendar(pack, launch)
        assertEquals(3, cal.size)
        assertEquals("a", cal[0].word.id)
        assertEquals("b", cal[1].word.id)
        assertEquals("c", cal[2].word.id)
        assertEquals(0, cal[0].dayIndex)
        assertEquals(1, cal[1].dayIndex)
        assertEquals(2, cal[2].dayIndex)
    }

    @Test
    fun `calendar day 1 (one word unlocked, rest locked)`() {
        val words = listOf(makeWord("a"), makeWord("b"), makeWord("c"))
        val pack = makePack(listOf("a", "b", "c"), words)
        val launch = LocalDate(2027, 1, 1)
        val day1 = launch.plus(1, DateTimeUnit.DAY)

        val cal = DailyWordSelector.calendar(pack, day1)
        assertEquals(3, cal.size)

        // Day 0 (Jan 1): unlocked on Jan 1, today is Jan 2 → unlocked
        assertTrue("day 0 should be unlocked on day 1", cal[0].unlocked)
        assertEquals(LocalDate(2027, 1, 1), cal[0].unlockDate)

        // Day 1 (Jan 2): unlocked on Jan 2, today is Jan 2 → unlocked
        assertTrue("day 1 should be unlocked on day 1", cal[1].unlocked)
        assertEquals(LocalDate(2027, 1, 2), cal[1].unlockDate)

        // Day 2 (Jan 3): unlocked on Jan 3, today is Jan 2 → locked
        assertTrue("cal[2].unlocked should be false", cal[2].unlocked == false)
        assertEquals(LocalDate(2027, 1, 3), cal[2].unlockDate)
    }

    @Test
    fun `calendar day 42 (42 unlocked, rest locked)`() {
        // Create a pack with 50 words
        val words = (0 until 50).map { makeWord("w${it.toString().padStart(2, '0')}") }
        val schedule = words.map { it.id }
        val pack = makePack(schedule, words)
        val launch = LocalDate(2027, 1, 1)
        val day42 = launch.plus(42, DateTimeUnit.DAY)

        val cal = DailyWordSelector.calendar(pack, day42)
        assertEquals(50, cal.size)

        // Days 0-42: all unlocked (unlockDate <= day42)
        for (i in 0 until 43) {
            assertTrue("day $i should be unlocked on day 42", cal[i].unlocked)
        }

        // Days 43-49: locked (unlockDate > day42)
        for (i in 43 until 50) {
            assertTrue("day $i should be locked on day 42", cal[i].unlocked == false)
        }

        // Verify unlock dates are correct
        for (i in 0 until 50) {
            assertEquals(launch.plus(i, DateTimeUnit.DAY), cal[i].unlockDate)
            assertEquals(i, cal[i].dayIndex)
        }
    }

    @Test
    fun `calendar pre-launch unlocks day 1 up to today's word`() {
        val words = (0 until 10).map { makeWord("w$it") }
        val pack = makePack(words.map { it.id }, words)
        val launch = LocalDate(2027, 1, 1)
        val preLaunch = launch.minus(4, DateTimeUnit.DAY)

        val cal = DailyWordSelector.calendar(pack, preLaunch)

        // Task 551: floorMod(-4, 10) = 6, so days 0..6 are unlocked and today's word (the one Today shows) is the last.
        val todayIdx = DailyWordSelector.indexFor(launch, preLaunch, 10)
        assertEquals(6, todayIdx)
        assertEquals((0..6).toList(), cal.filter { it.unlocked }.map { it.dayIndex })
        assertEquals(DailyWordSelector.wordFor(pack, preLaunch), cal.last { it.unlocked }.word)
        // A locked word unlocks the day Today shows it: day 7 tomorrow, day 9 in three days.
        assertEquals(preLaunch.plus(1, DateTimeUnit.DAY), cal[7].unlockDate)
        assertEquals(preLaunch.plus(3, DateTimeUnit.DAY), cal[9].unlockDate)
    }

    @Test
    fun `calendar unlock range follows today's word on every day`() {
        val words = (0 until 10).map { makeWord("w$it") }
        val pack = makePack(words.map { it.id }, words)
        val launch = LocalDate(2027, 1, 1)

        for (offset in -25L..25L) {
            val today = launch.plus(offset, DateTimeUnit.DAY)
            val cal = DailyWordSelector.calendar(pack, today)
            val todayWord = DailyWordSelector.wordFor(pack, today)
            val todayIdx = cal.single { it.word == todayWord }.dayIndex
            val expected = if (offset >= 10) (0 until 10).toList() else (0..todayIdx).toList()
            assertEquals("offset $offset", expected, cal.filter { it.unlocked }.map { it.dayIndex })
            assertEquals("offset $offset", expected.size, DailyWordSelector.pastWords(pack, today).size)
            assertEquals("offset $offset", todayWord, DailyWordSelector.pastWords(pack, today).first())
        }
    }

    @Test
    fun `calendar day 365 to 366 boundary in a two-year pack`() {
        val words = (0 until 730).map { makeWord("w${it.toString().padStart(3, '0')}") }
        val pack = makePack(words.map { it.id }, words)
        val launch = LocalDate(2027, 1, 1)
        val day365 = launch.plus(364, DateTimeUnit.DAY) // 31 Dec 2027, the last year-1 word
        val day366 = launch.plus(365, DateTimeUnit.DAY) // 1 Jan 2028, the first year-2 word

        val cal365 = DailyWordSelector.calendar(pack, day365)
        assertEquals((0 until 365).toList(), cal365.filter { it.unlocked }.map { it.dayIndex })
        assertEquals(LocalDate(2028, 1, 1), cal365[365].unlockDate)
        assertEquals("w364", DailyWordSelector.wordFor(pack, day365).id)

        val cal366 = DailyWordSelector.calendar(pack, day366)
        assertEquals((0 until 366).toList(), cal366.filter { it.unlocked }.map { it.dayIndex })
        assertEquals("w365", DailyWordSelector.wordFor(pack, day366).id)
        assertEquals("w365", DailyWordSelector.pastWords(pack, day366).first().id)
        assertEquals(366, DailyWordSelector.pastWords(pack, day366).size)

        // Day 730 unlocks the last word; afterwards every word stays unlocked.
        assertTrue(DailyWordSelector.calendar(pack, launch.plus(729, DateTimeUnit.DAY)).all { it.unlocked })
        assertTrue(DailyWordSelector.calendar(pack, launch.plus(800, DateTimeUnit.DAY)).all { it.unlocked })
    }

    @Test
    fun `calendar day 365_plus all unlocked`() {
        // Create a pack with 365 words
        val words = (0 until 365).map { makeWord("w${it.toString().padStart(3, '0')}") }
        val schedule = words.map { it.id }
        val pack = makePack(schedule, words)
        val launch = LocalDate(2027, 1, 1)
        val day365 = launch.plus(365, DateTimeUnit.DAY)
        val day400 = launch.plus(400, DateTimeUnit.DAY)

        val cal365 = DailyWordSelector.calendar(pack, day365)
        val cal400 = DailyWordSelector.calendar(pack, day400)

        // All unlocked at day 365
        for (sw in cal365) {
            assertTrue("day 365: ${sw.dayIndex} should be unlocked", sw.unlocked)
        }

        // All unlocked at day 400
        for (sw in cal400) {
            assertTrue("day 400: ${sw.dayIndex} should be unlocked", sw.unlocked)
        }
    }

    @Test
    fun `calendar pack update (later launch date)`() {
        // Simulate a pack update: same words, but launch is later
        val words = listOf(makeWord("a"), makeWord("b"), makeWord("c"))
        val pack = makePack(listOf("a", "b", "c"), words, launchDate = "2027-03-01")
        val launch = LocalDate(2027, 3, 1)
        val today = launch.plus(1, DateTimeUnit.DAY) // March 2

        val cal = DailyWordSelector.calendar(pack, today)
        assertEquals(3, cal.size)

        // Day 0 (Mar 1): unlocked on Mar 1, today is Mar 2 → unlocked
        assertTrue("day 0 should be unlocked", cal[0].unlocked)
        assertEquals(launch, cal[0].unlockDate)

        // Day 1 (Mar 2): unlocked on Mar 2, today is Mar 2 → unlocked
        assertTrue("day 1 should be unlocked", cal[1].unlocked)
        assertEquals(launch.plus(1, DateTimeUnit.DAY), cal[1].unlockDate)

        // Day 2 (Mar 3): unlocked on Mar 3, today is Mar 2 → locked
        assertTrue("day 2 should be locked", cal[2].unlocked == false)
        assertEquals(launch.plus(2, DateTimeUnit.DAY), cal[2].unlockDate)
    }

    @Test
    fun `calendar launch day (only first word unlocked)`() {
        val words = listOf(makeWord("a"), makeWord("b"), makeWord("c"))
        val pack = makePack(listOf("a", "b", "c"), words)
        val launch = LocalDate(2027, 1, 1)

        val cal = DailyWordSelector.calendar(pack, launch)
        assertEquals(3, cal.size)

        // Only day 0 is unlocked (unlockDate == today)
        assertTrue("day 0 should be unlocked on launch day", cal[0].unlocked)
        assertTrue("day 1 should be locked on launch day", cal[1].unlocked == false)
        assertTrue("day 2 should be locked on launch day", cal[2].unlocked == false)

        // Verify unlock dates
        assertEquals(launch, cal[0].unlockDate)
        assertEquals(launch.plus(1, DateTimeUnit.DAY), cal[1].unlockDate)
        assertEquals(launch.plus(2, DateTimeUnit.DAY), cal[2].unlockDate)
    }

    @Test
    fun `calendar size=1 (single word, always unlocked after launch)`() {
        val words = listOf(makeWord("x"))
        val pack = makePack(listOf("x"), words)
        val launch = LocalDate(2027, 1, 1)

        // Pre-launch: the only word is today's word, so it is unlocked (task 551)
        val calPre = DailyWordSelector.calendar(pack, launch.minus(1, DateTimeUnit.DAY))
        assertTrue("single word pre-launch is today's word", calPre[0].unlocked)

        // Launch day: unlocked
        val calLaunch = DailyWordSelector.calendar(pack, launch)
        assertTrue("single word on launch should be unlocked", calLaunch[0].unlocked)

        // After launch: unlocked
        val calLater = DailyWordSelector.calendar(pack, launch.plus(100, DateTimeUnit.DAY))
        assertTrue("single word after launch should be unlocked", calLater[0].unlocked)
    }

    @Test
    fun `calendar preserves word data`() {
        val word = makeWord("test-word")
        val pack = makePack(listOf("test-word"), listOf(word))
        val launch = LocalDate(2027, 1, 1)

        val cal = DailyWordSelector.calendar(pack, launch)
        assertEquals("test-word", cal[0].word.id)
        assertEquals("test-word meaning", cal[0].word.meaning)
    }

    @Test
    fun `calendar order is by dayIndex ascending`() {
        val words = listOf(makeWord("c"), makeWord("a"), makeWord("b"))
        val pack = makePack(listOf("a", "b", "c"), words)
        val launch = LocalDate(2027, 1, 1)

        val cal = DailyWordSelector.calendar(pack, launch)
        assertEquals("a", cal[0].word.id)
        assertEquals("b", cal[1].word.id)
        assertEquals("c", cal[2].word.id)
    }

    @Test
    fun `calendar day exactly on unlock date is unlocked`() {
        val words = listOf(makeWord("a"), makeWord("b"))
        val pack = makePack(listOf("a", "b"), words)
        val launch = LocalDate(2027, 1, 1)
        val unlockDay = launch.plus(1, DateTimeUnit.DAY) // day 1 unlocks on Jan 2

        val cal = DailyWordSelector.calendar(pack, unlockDay)
        assertTrue("day 0 should be unlocked", cal[0].unlocked)
        assertTrue("day 1 should be unlocked on its unlock date", cal[1].unlocked)
    }
}
