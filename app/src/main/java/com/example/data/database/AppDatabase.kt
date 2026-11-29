package com.example.data.database

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.WordDao
import com.example.data.model.WordEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [WordEntity::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "japanese_russian_vocab.db"
                )
                .fallbackToDestructiveMigration()
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        try {
                            db.execSQL("UPDATE words SET kanji = '対立' WHERE (kanji = 'Ͼ立' OR kanji LIKE 'C立%' OR kanji LIKE 'С立%') AND kana = 'たいりつ'")
                            db.execSQL("UPDATE words SET kanji = '罰', russian = 'наказание, штраф, крестик, промах' WHERE kanji = '×' AND kana = 'ばつ'")
                        } catch (e: Exception) {
                            Log.e("AppDatabase", "Error executing database repair SQL", e)
                        }

                        INSTANCE?.let { database ->
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    // Remove any duplicate entries if they exist
                                    database.wordDao().deleteDuplicates()
                                    
                                    val count = database.wordDao().getWordCount()
                                    if (count == 0) {
                                        val words = loadWordsFromAssets(context)
                                        if (words.isNotEmpty()) {
                                            database.wordDao().insertWords(words)
                                            Log.d("AppDatabase", "Loaded ${words.size} words from assets.")
                                        } else {
                                            database.wordDao().insertWords(InitialVocabularyData.initialWords)
                                            Log.d("AppDatabase", "Loaded fallback initial words.")
                                        }
                                    } else {
                                        // Update built-in words with updated translations and readings from TSV asset
                                        val assetWords = loadWordsFromAssets(context)
                                        val mapByKanjiKana = assetWords.associateBy { "${it.kanji}_${it.kana}" }
                                        val mapByKana = assetWords.associateBy { it.kana }
                                        val existingWords = database.wordDao().getAllWordsList()
                                        val wordsToUpdate = mutableListOf<WordEntity>()
                                        for (word in existingWords) {
                                            if (word.jlptLevel == "CUSTOM") continue
                                            val key = "${word.kanji}_${word.kana}"
                                            var match = mapByKanjiKana[key]
                                            if (match == null) {
                                                match = mapByKana[word.kana]
                                            }
                                            if (match != null) {
                                                if (word.kanji != match.kanji || word.kana != match.kana || word.russian != match.russian) {
                                                    wordsToUpdate.add(
                                                        word.copy(
                                                            kanji = match.kanji,
                                                            kana = match.kana,
                                                            russian = match.russian
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        if (wordsToUpdate.isNotEmpty()) {
                                            database.wordDao().updateWords(wordsToUpdate)
                                            Log.d("AppDatabase", "Updated ${wordsToUpdate.size} words with clean translations.")
                                        }
                                    }
                                } catch (e: Exception) {
                                    Log.e("AppDatabase", "Error during database onOpen", e)
                                }
                            }
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        private fun loadWordsFromAssets(context: Context): List<WordEntity> {
            return try {
                context.assets.open("vocabulary.tsv").bufferedReader().useLines { lines ->
                    lines.map { line ->
                        val parts = line.split('\t')
                        if (parts.size >= 4) {
                            WordEntity(
                                kanji = parts[0],
                                kana = parts[1],
                                russian = parts[2],
                                jlptLevel = parts[3]
                            )
                        } else null
                    }.filterNotNull().toList()
                }
            } catch (e: Exception) {
                Log.e("AppDatabase", "Error loading words from assets", e)
                emptyList()
            }
        }
    }
}
