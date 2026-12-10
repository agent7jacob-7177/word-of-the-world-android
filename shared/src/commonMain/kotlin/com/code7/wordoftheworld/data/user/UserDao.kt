package com.code7.wordoftheworld.data.user

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT word_id FROM favorites")
    fun favoriteIds(): Flow<List<String>>

    @Query("SELECT word_id FROM learned")
    fun learnedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLearned(entity: LearnedEntity)

    @Delete
    suspend fun deleteFavorite(entity: FavoriteEntity)

    @Delete
    suspend fun deleteLearned(entity: LearnedEntity)

    @Query("SELECT COUNT(*) > 0 FROM favorites WHERE word_id = :wordId")
    fun isFavorite(wordId: String): Flow<Boolean>

    @Query("SELECT COUNT(*) > 0 FROM learned WHERE word_id = :wordId")
    fun isLearned(wordId: String): Flow<Boolean>
}
