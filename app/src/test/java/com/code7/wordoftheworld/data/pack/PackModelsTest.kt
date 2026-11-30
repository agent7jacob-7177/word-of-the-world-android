package com.code7.wordoftheworld.data.pack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.time.LocalDate

class PackModelsTest {
    private val fixture: String by lazy {
        val resource =
            PackModelsTest::class.java.classLoader.getResource("pack-fixture.json")
                ?: error("pack-fixture.json not found on classpath")
        File(resource.file).readText()
    }

    private val json =
        kotlinx.serialization.json.Json {
            ignoreUnknownKeys = true
        }

    @OptIn(ExperimentalStdlibApi::class)
    @Test
    fun `pack parses with 3 words`() {
        val pack = json.decodeFromString(Pack.serializer(), fixture)
        assertEquals(3, pack.words.size)
        assertEquals(3, pack.schedule.size)
    }

    @Test
    fun `pack top-level fields`() {
        val pack = json.decodeFromString(Pack.serializer(), fixture)
        assertEquals(1, pack.pack_version)
        assertEquals("2026-11-30T12:00:00Z", pack.generated_at)
        assertEquals("2027-01-01", pack.launch_date)
        assertEquals("CC BY-SA 4.0", pack.license)
        assertNotNull(pack.attribution)
    }

    @Test
    fun `komorebi fields`() {
        val pack = json.decodeFromString(Pack.serializer(), fixture)
        val komorebi =
            pack.words.find { it.id == "komorebi-jpn" }
                ?: throw AssertionError("komorebi-jpn not found")

        assertEquals("木漏れ日", komorebi.word)
        assertEquals("komorebi", komorebi.transliteration)
        assertEquals("[ko.mo.ɾe.bi]", komorebi.ipa)
        assertEquals(PartOfSpeech.NOUN, komorebi.part_of_speech)
        assertEquals("Sunlight filtering through the leaves of trees on a summer day", komorebi.meaning)
        assertEquals("leaking sunlight", komorebi.literal_meaning)
        assertNotNull(komorebi.example)
        assertEquals("木漏れ日の道を歩くのが好きです。", komorebi.example!!.text)
        assertEquals("I like walking along the path in the dappled sunlight.", komorebi.example!!.translation)

        assertEquals("Japanese", komorebi.language.name)
        assertEquals("日本語", komorebi.language.native_name)
        assertEquals("jpn", komorebi.language.iso639_3)
        assertEquals(listOf("Japonic", "Altaic", "Indo-European"), komorebi.language.family_path)
        assertEquals("Hiragana, Kanji", komorebi.language.script)
        assertEquals("about 125 million", komorebi.language.speakers_approx)

        assertEquals(1, komorebi.regions.size)
        assertEquals("JP", komorebi.regions[0].country_iso2)

        assertEquals(Continent.ASIA, komorebi.continent)
        assertEquals(Category.NATURE, komorebi.category)
        assertEquals(1, komorebi.etymology.size)
        assertEquals("木 + 漏れ + 日", komorebi.etymology[0].form)
        assertEquals(2, komorebi.facts.size)
        assertEquals(3, komorebi.related_english.size)
        assertEquals(2, komorebi.sources.size)
        assertEquals(ReviewStatus.APPROVED, komorebi.review.status)
        assertEquals("agent07", komorebi.review.drafted_by)
    }

    @Test
    fun `nullable fields`() {
        val json =
            kotlinx.serialization.json.Json {
                ignoreUnknownKeys = true
            }
        val minimal =
            """
            {
              "pack_version": 1,
              "generated_at": "2026-12-01T00:00:00Z",
              "launch_date": "2027-01-01",
              "license": "CC BY-SA 4.0",
              "attribution": "test",
              "schedule": ["a"],
              "words": [
                {
                  "id": "a",
                  "word": "a",
                  "transliteration": "a",
                  "ipa": null,
                  "part_of_speech": "noun",
                  "meaning": "a",
                  "literal_meaning": null,
                  "example": null,
                  "language": {"name": "A", "native_name": "A", "iso639_3": "aaa", "family_path": ["X"], "script": "Latn", "speakers_approx": "1"},
                  "regions": [{"country_iso2": "US", "name": "US", "lat": 0.0, "lon": 0.0}],
                  "continent": "North America",
                  "category": "everyday",
                  "etymology": [{"stage": 1, "form": "a", "language": "A", "era": "now", "note": ""}],
                  "culture": "a",
                  "facts": [],
                  "related_english": [],
                  "sources": [{"title": "a", "url": "http://a", "license": "CC BY-SA 4.0", "revid": 1}],
                  "review": {"status": "draft"}
                }
              ]
            }
            """.trimIndent()
        val pack = json.decodeFromString(Pack.serializer(), minimal)
        assertNull(pack.words[0].ipa)
        assertNull(pack.words[0].literal_meaning)
        assertNull(pack.words[0].example)
        assertNull(pack.words[0].review.drafted_by)
    }

    @Test
    fun `launchLocalDate parses correctly`() {
        val pack = json.decodeFromString(Pack.serializer(), fixture)
        val date = pack.launchLocalDate
        assertEquals(LocalDate.of(2027, 1, 1), date)
    }
}
