package com.example.data.preferences

enum class TextSizeOption(val label: String, val scale: Float) {
    NORMAL("Обычный", 1.0f),
    LARGE("Крупный", 1.25f),
    EXTRA_LARGE("Очень крупный", 1.5f)
}

enum class SpeakModeOption(val label: String) {
    JAPANESE("Японский"),
    TRANSLATION("Русский"),
    BOTH("Оба")
}

data class DisplaySettings(
    val hideKanji: Boolean = false,
    val hideKana: Boolean = false,
    val hideRussian: Boolean = false,
    val showFuriganaAboveKanji: Boolean = true,
    val textSize: TextSizeOption = TextSizeOption.NORMAL,
    val autoSpeakOnCardFlip: Boolean = false,
    val speakMode: SpeakModeOption = SpeakModeOption.JAPANESE,
    val kanjiWidthWeight: Float = 0.35f,
    val kanaWidthWeight: Float = 0.25f,
    val russianWidthWeight: Float = 0.40f,
    val searchBarAtBottom: Boolean = false,
    val disableHorizontalScrolling: Boolean = false,
    val squaredUi: Boolean = false,
    val ignoreBrackets: Boolean = false,
    val removeNumberedLists: Boolean = false,
    val removeOutlines: Boolean = false,
    val keepSearchOutline: Boolean = false,
    val keepSearchBottomOutline: Boolean = false,
    val experimentalWordCategorization: Boolean = false
)
