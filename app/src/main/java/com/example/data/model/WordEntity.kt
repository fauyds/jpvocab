package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "words")
data class WordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val kanji: String,
    val kana: String,
    val russian: String,
    val jlptLevel: String = "N5", // "N5", "N4", "N3", "N2", "CUSTOM"
    val isFavorite: Boolean = false,
    val isLearned: Boolean = false,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
