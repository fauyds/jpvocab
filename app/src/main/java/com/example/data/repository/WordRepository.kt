package com.example.data.repository

import com.example.data.dao.WordDao
import com.example.data.model.WordEntity
import kotlinx.coroutines.flow.Flow

class WordRepository(private val wordDao: WordDao) {
    fun getAllWords(): Flow<List<WordEntity>> = wordDao.getAllWords()

    fun getWordsByLevel(level: String): Flow<List<WordEntity>> = wordDao.getWordsByLevel(level)

    fun getFavoriteWords(): Flow<List<WordEntity>> = wordDao.getFavoriteWords()

    fun getLearnedWords(): Flow<List<WordEntity>> = wordDao.getLearnedWords()

    fun searchWords(query: String): Flow<List<WordEntity>> = wordDao.searchWords(query)

    suspend fun insertWord(word: WordEntity) = wordDao.insertWord(word)

    suspend fun updateWord(word: WordEntity) = wordDao.updateWord(word)

    suspend fun deleteWord(word: WordEntity) = wordDao.deleteWord(word)

    suspend fun getWordCount(): Int = wordDao.getWordCount()

    suspend fun getLearnedCount(): Int = wordDao.getLearnedCount()

    suspend fun getFavoriteCount(): Int = wordDao.getFavoriteCount()
}
