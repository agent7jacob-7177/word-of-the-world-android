package com.code7.wordoftheworld.data.user

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UserRepositoryTest {
    private lateinit var database: WotwDatabase
    private lateinit var repository: UserRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database =
            Room
                .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        var tick = 0L
        repository =
            UserRepository(
                userDao = database.userDao(),
                io = kotlinx.coroutines.Dispatchers.Unconfined,
                clock = { ++tick * 1000L },
            )
    }

    @Test
    fun toggleFavorite_addsThenRemoves() =
        runTest {
            val id = "test_word"

            // Initially not favorite
            assertFalse(repository.favorites.first().contains(id))

            // Toggle on
            repository.toggleFavorite(id)
            assertTrue(repository.favorites.first().contains(id))

            // Toggle off
            repository.toggleFavorite(id)
            assertFalse(repository.favorites.first().contains(id))
        }

    @Test
    fun learned_isIdempotent() =
        runTest {
            val id = "learned_word"

            repository.markLearned(id)
            assertTrue(repository.learned.first().contains(id))

            // Marking again should be idempotent
            repository.markLearned(id)
            assertTrue(repository.learned.first().contains(id))

            // Should still be exactly one entry
            assertEquals(1, repository.learned.first().size)
        }

    @Test
    fun flows_emit_sets() =
        runTest {
            val id1 = "word_a"
            val id2 = "word_b"

            // Empty initially
            assertTrue(repository.favorites.first().isEmpty())
            assertTrue(repository.learned.first().isEmpty())

            // Add favorites
            repository.toggleFavorite(id1)
            repository.toggleFavorite(id2)
            assertEquals(setOf(id1, id2), repository.favorites.first())

            // Add learned
            repository.markLearned(id1)
            assertEquals(setOf(id1), repository.learned.first())
        }
}
