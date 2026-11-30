package com.code7.wordoftheworld.ui.today

import com.code7.wordoftheworld.data.user.FavoriteEntity
import com.code7.wordoftheworld.data.user.LearnedEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first

class FakeUserDao : com.code7.wordoftheworld.data.user.UserDao {
    private val favoritesFlow = MutableSharedFlow<List<String>>(extraBufferCapacity = 1)
    private val learnedFlow = MutableSharedFlow<List<String>>(extraBufferCapacity = 1)
    private var isFavoriteResult = false
    private var isLearnedResult = false

    init {
        favoritesFlow.tryEmit(emptyList())
        learnedFlow.tryEmit(emptyList())
    }

    override fun favoriteIds(): Flow<List<String>> = favoritesFlow.asSharedFlow()

    override fun learnedIds(): Flow<List<String>> = learnedFlow.asSharedFlow()

    override suspend fun insertFavorite(entity: FavoriteEntity) {
        favoritesFlow.tryEmit(listOf(entity.wordId))
    }

    override suspend fun insertLearned(entity: LearnedEntity) {
        learnedFlow.tryEmit(listOf(entity.wordId))
    }

    override suspend fun deleteFavorite(entity: FavoriteEntity) {
        favoritesFlow.tryEmit(emptyList())
    }

    override suspend fun deleteLearned(entity: LearnedEntity) {
        learnedFlow.tryEmit(emptyList())
    }

    override fun isFavorite(wordId: String): Flow<Boolean> =
        if (isFavoriteResult) {
            kotlinx.coroutines.flow.flow { emit(true) }
        } else {
            kotlinx.coroutines.flow.flow { emit(false) }
        }

    override fun isLearned(wordId: String): Flow<Boolean> =
        if (isLearnedResult) {
            kotlinx.coroutines.flow.flow { emit(true) }
        } else {
            kotlinx.coroutines.flow.flow { emit(false) }
        }

    fun setFavoriteResult(isFav: Boolean) {
        isFavoriteResult = isFav
    }

    fun setLearnedResult(isLearned: Boolean) {
        isLearnedResult = isLearned
    }
}
