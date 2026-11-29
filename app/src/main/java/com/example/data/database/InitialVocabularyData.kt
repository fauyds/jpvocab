package com.example.data.database

import com.example.data.model.WordEntity

object InitialVocabularyData {
    val initialWords = listOf(
        WordEntity(kanji = "会う", kana = "あう", russian = "встречаться, видеться", jlptLevel = "N5"),
        WordEntity(kanji = "青い", kana = "あおい", russian = "синий, голубой, зеленый", jlptLevel = "N5"),
        WordEntity(kanji = "赤い", kana = "あかい", russian = "красный", jlptLevel = "N5"),
        WordEntity(kanji = "明るい", kana = "あかるい", russian = "светлый, радостный, счастливый", jlptLevel = "N5"),
        WordEntity(kanji = "秋", kana = "あき", russian = "осень", jlptLevel = "N5"),
        WordEntity(kanji = "開く", kana = "あく", russian = "открываться, раскрываться", jlptLevel = "N5"),
        WordEntity(kanji = "開ける", kana = "あける", russian = "открывать", jlptLevel = "N5"),
        WordEntity(kanji = "上げる", kana = "あげる", russian = "дарить, давать, поднимать", jlptLevel = "N5"),
        WordEntity(kanji = "朝", kana = "あさ", russian = "утро", jlptLevel = "N5"),
        WordEntity(kanji = "朝御飯", kana = "あさごはん", russian = "завтрак", jlptLevel = "N5")
    )
}
