package com.code7.wordoftheworld.data.progress

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quiz_results")
data class QuizResultEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "word_id")
    val wordId: String,
    @ColumnInfo(name = "country_iso2")
    val countryIso2: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "mode")
    val mode: String,
    @ColumnInfo(name = "correct")
    val correct: Int,
    @ColumnInfo(name = "total")
    val total: Int,
    @ColumnInfo(name = "xp")
    val xp: Int,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long,
)
