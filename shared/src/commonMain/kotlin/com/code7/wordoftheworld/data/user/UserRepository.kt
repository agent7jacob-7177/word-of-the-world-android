package com.code7.wordoftheworld.data.user

import com.code7.wordoftheworld.platform.currentTimeMillis
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class UserRepository(
    private val userDao: UserDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { currentTimeMillis() },
) {
    val favorites: Flow<Set<String>> = userDao.favoriteIds().map { it.toSet() }

    val learned: Flow<Set<String>> = userDao.learnedIds().map { it.toSet() }

    suspend fun toggleFavorite(id: String) {
        val isFav: Boolean =
            withContext(io) {
                userDao.isFavorite(id).first()
            }
        if (isFav) {
            withContext(io) {
                userDao.deleteFavorite(FavoriteEntity(id, 0))
            }
        } else {
            withContext(io) {
                userDao.insertFavorite(FavoriteEntity(id, clock()))
            }
        }
    }

    suspend fun markLearned(id: String) {
        withContext(io) {
            userDao.insertLearned(LearnedEntity(id, clock()))
        }
    }
}
