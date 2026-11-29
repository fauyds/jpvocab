package com.example.data.dao

import androidx.room.*
import com.example.data.model.WordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Query("SELECT * FROM words ORDER BY jlptLevel ASC, id ASC")
    fun getAllWords(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words ORDER BY jlptLevel ASC, id ASC")
    suspend fun getAllWordsList(): List<WordEntity>

    @Query("SELECT * FROM words WHERE jlptLevel = :level ORDER BY id ASC")
    fun getWordsByLevel(level: String): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE isFavorite = 1 ORDER BY id ASC")
    fun getFavoriteWords(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE isLearned = 1 ORDER BY id ASC")
    fun getLearnedWords(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE kanji LIKE '%' || :query || '%' OR kana LIKE '%' || :query || '%' OR russian LIKE '%' || :query || '%' ORDER BY id ASC")
    fun searchWords(query: String): Flow<List<WordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWord(word: WordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWords(words: List<WordEntity>)

    @Update
    suspend fun updateWord(word: WordEntity)

    @Update
    suspend fun updateWords(words: List<WordEntity>)

    @Delete
    suspend fun deleteWord(word: WordEntity)

    @Query("SELECT COUNT(*) FROM words")
    suspend fun getWordCount(): Int

    @Query("SELECT COUNT(*) FROM words WHERE isLearned = 1")
    suspend fun getLearnedCount(): Int

    @Query("SELECT COUNT(*) FROM words WHERE isFavorite = 1")
    suspend fun getFavoriteCount(): Int

    @Query("DELETE FROM words WHERE id NOT IN (SELECT MIN(id) FROM words GROUP BY kanji, kana, russian, jlptLevel)")
    suspend fun deleteDuplicates(): Int
}
