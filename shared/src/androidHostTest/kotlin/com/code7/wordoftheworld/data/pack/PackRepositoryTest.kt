package com.code7.wordoftheworld.data.pack

import com.code7.wordoftheworld.testing.MainDispatcherRule
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File

class PackRepositoryTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tmpDir: File

    @get:Rule
    val main = MainDispatcherRule(StandardTestDispatcher())

    private val bundledJson =
        """
        {
          "pack_version": 1,
          "generated_at": "2026-11-30T00:00:00Z",
          "launch_date": "2027-01-01",
          "license": "CC BY-SA 4.0",
          "attribution": "bundled",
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

    private val newerJson =
        """
        {
          "pack_version": 2,
          "generated_at": "2026-12-01T00:00:00Z",
          "launch_date": "2027-01-01",
          "license": "CC BY-SA 4.0",
          "attribution": "newer",
          "schedule": ["b"],
          "words": [
            {
              "id": "b",
              "word": "b",
              "transliteration": "b",
              "ipa": null,
              "part_of_speech": "noun",
              "meaning": "b",
              "literal_meaning": null,
              "example": null,
              "language": {"name": "B", "native_name": "B", "iso639_3": "bbb", "family_path": ["Y"], "script": "Latn", "speakers_approx": "2"},
              "regions": [{"country_iso2": "GB", "name": "GB", "lat": 0.0, "lon": 0.0}],
              "continent": "Europe",
              "category": "everyday",
              "etymology": [{"stage": 1, "form": "b", "language": "B", "era": "now", "note": ""}],
              "culture": "b",
              "facts": [],
              "related_english": [],
              "sources": [{"title": "b", "url": "http://b", "license": "CC BY-SA 4.0", "revid": 2}],
              "review": {"status": "draft"}
            }
          ]
        }
        """.trimIndent()

    private val olderJson = bundledJson

    private val garbageJson = "not json at all {{{"

    @Before
    fun setUp() {
        tmpDir =
            java.io.File
                .createTempFile("repo_test_", "")
                .apply { delete() }
                .also { it.mkdir() }
    }

    @After
    fun tearDown() {
        tmpDir.deleteRecursively()
    }

    private fun cacheFile(): File = File(tmpDir, "pack.json")

    private fun newRepo(bundled: PackSource): PackRepository =
        PackRepository(bundled, Path(cacheFile().path), json, StandardTestDispatcher())

    @Test
    fun `bundled only`() =
        runTest {
            val repo = newRepo(PackSource { bundledJson })
            repo.load()
            val pack = repo.pack.value
            assertNotNull(pack)
            assertEquals(1, pack!!.packVersion)
            assertEquals("bundled", pack!!.attribution)
            assertTrue(cacheFile().exists())
        }

    @Test
    fun `newer cache wins`() =
        runTest {
            cacheFile().writeText(newerJson)
            val repo = newRepo(PackSource { bundledJson })
            repo.load()
            val pack = repo.pack.value
            assertNotNull(pack)
            assertEquals(2, pack!!.packVersion)
            assertEquals("newer", pack!!.attribution)
        }

    @Test
    fun `older cache ignored`() =
        runTest {
            cacheFile().writeText(olderJson)
            val repo = newRepo(PackSource { bundledJson })
            repo.load()
            val pack = repo.pack.value
            assertNotNull(pack)
            assertEquals(1, pack!!.packVersion)
            assertEquals("bundled", pack!!.attribution)
        }

    @Test
    fun `corrupt cache ignored`() =
        runTest {
            cacheFile().writeText(garbageJson)
            val repo = newRepo(PackSource { bundledJson })
            repo.load()
            val pack = repo.pack.value
            assertNotNull(pack)
            assertEquals(1, pack!!.packVersion)
            assertEquals("bundled", pack!!.attribution)
        }

    @Test
    fun `install higher version returns true`() =
        runTest {
            val repo = newRepo(PackSource { bundledJson })
            repo.load()
            val result = repo.install(newerJson)
            assertTrue(result)
            val pack = repo.pack.value
            assertNotNull(pack)
            assertEquals(2, pack!!.packVersion)
            assertEquals("newer", pack!!.attribution)
            assertTrue(cacheFile().exists())
            val written = cacheFile().readText()
            val parsed = json.decodeFromString(Pack.serializer(), written)
            assertEquals(2, parsed.packVersion)
        }

    @Test
    fun `install same version returns false`() =
        runTest {
            val repo = newRepo(PackSource { bundledJson })
            repo.load()
            val result = repo.install(bundledJson)
            assertFalse(result)
            val pack = repo.pack.value
            assertNotNull(pack)
            assertEquals(1, pack!!.packVersion)
        }

    @Test
    fun `install lower version returns false`() =
        runTest {
            val repo = newRepo(PackSource { bundledJson })
            repo.load()
            val result = repo.install(newerJson)
            assertTrue(result)
            val result2 = repo.install(bundledJson)
            assertFalse(result2)
        }

    @Test
    fun `install garbage returns false`() =
        runTest {
            val repo = newRepo(PackSource { bundledJson })
            repo.load()
            val result = repo.install(garbageJson)
            assertFalse(result)
            val pack = repo.pack.value
            assertNotNull(pack)
            assertEquals(1, pack!!.packVersion)
        }
}
