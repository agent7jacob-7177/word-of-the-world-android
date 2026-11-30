package com.code7.wordoftheworld.data.progress

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Insert
    suspend fun insert(entity: QuizResultEntity)

    @Query("SELECT * FROM quiz_results ORDER BY id ASC")
    fun allResults(): Flow<List<QuizResultEntity>>

    @Query("SELECT COUNT(*) FROM quiz_results WHERE mode = 'DAILY' AND date = :date")
    fun dailyCountForDate(date: String): Flow<Int>
}
