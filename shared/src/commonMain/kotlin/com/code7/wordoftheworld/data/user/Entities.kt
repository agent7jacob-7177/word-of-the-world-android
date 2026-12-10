package com.code7.wordoftheworld.data.user

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey
    @ColumnInfo(name = "word_id")
    val wordId: String,
    @ColumnInfo(name = "added_at")
    val addedAt: Long,
)

@Entity(tableName = "learned")
data class LearnedEntity(
    @PrimaryKey
    @ColumnInfo(name = "word_id")
    val wordId: String,
    @ColumnInfo(name = "learned_at")
    val learnedAt: Long,
)
