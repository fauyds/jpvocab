package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.InitialVocabularyData
import com.example.data.model.WordEntity
import com.example.data.preferences.DisplaySettings
import com.example.data.preferences.TextSizeOption
import com.example.data.preferences.SpeakModeOption
import com.example.data.repository.WordRepository
import com.example.util.WordCategorizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class FilterCategory(val label: String) {
    ALL("Все слова"),
    N5("JLPT N5"),
    N4("JLPT N4"),
    N3("JLPT N3"),
    N2("JLPT N2"),
    FAVORITES("Избранное")
}

data class QuizQuestion(
    val word: WordEntity,
    val options: List<String>,
    val correctIndex: Int,
    val questionType: QuizType
)

enum class QuizType(val title: String) {
    JP_TO_RU("Японский ➔ Русский"),
    RU_TO_JP("Русский ➔ Японский"),
    KANA_TO_KANJI("Кана ➔ Кандзи")
}

class VocabViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: WordRepository
    private val prefs = application.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    private fun loadSettings(): DisplaySettings {
        return DisplaySettings(
            hideKanji = prefs.getBoolean("hideKanji", false),
            hideKana = prefs.getBoolean("hideKana", false),
            hideRussian = prefs.getBoolean("hideRussian", false),
            showFuriganaAboveKanji = prefs.getBoolean("showFuriganaAboveKanji", true),
            textSize = try {
                TextSizeOption.valueOf(prefs.getString("textSize", "NORMAL") ?: "NORMAL")
            } catch (e: Exception) {
                TextSizeOption.NORMAL
            },
            autoSpeakOnCardFlip = prefs.getBoolean("autoSpeakOnCardFlip", false),
            speakMode = try {
                SpeakModeOption.valueOf(prefs.getString("speakMode", "JAPANESE") ?: "JAPANESE")
            } catch (e: Exception) {
                SpeakModeOption.JAPANESE
            },
            kanjiWidthWeight = prefs.getFloat("kanjiWidthWeight", 0.35f),
            kanaWidthWeight = prefs.getFloat("kanaWidthWeight", 0.25f),
            russianWidthWeight = prefs.getFloat("russianWidthWeight", 0.40f),
            searchBarAtBottom = prefs.getBoolean("searchBarAtBottom", false),
            disableHorizontalScrolling = prefs.getBoolean("disableHorizontalScrolling", false),
            squaredUi = prefs.getBoolean("squaredUi", false),
            ignoreBrackets = prefs.getBoolean("ignoreBrackets", false),
            removeNumberedLists = prefs.getBoolean("removeNumberedLists", false),
            removeOutlines = prefs.getBoolean("removeOutlines", false),
            keepSearchOutline = prefs.getBoolean("keepSearchOutline", false),
            keepSearchBottomOutline = prefs.getBoolean("keepSearchBottomOutline", false),
            experimentalWordCategorization = prefs.getBoolean("experimentalWordCategorization", false)
        )
    }

    private fun updateAndSaveSettings(transform: (DisplaySettings) -> DisplaySettings) {
        val newSettings = transform(_displaySettings.value)
        _displaySettings.value = newSettings

        prefs.edit()
            .putBoolean("hideKanji", newSettings.hideKanji)
            .putBoolean("hideKana", newSettings.hideKana)
            .putBoolean("hideRussian", newSettings.hideRussian)
            .putBoolean("showFuriganaAboveKanji", newSettings.showFuriganaAboveKanji)
            .putString("textSize", newSettings.textSize.name)
            .putBoolean("autoSpeakOnCardFlip", newSettings.autoSpeakOnCardFlip)
            .putString("speakMode", newSettings.speakMode.name)
            .putFloat("kanjiWidthWeight", newSettings.kanjiWidthWeight)
            .putFloat("kanaWidthWeight", newSettings.kanaWidthWeight)
            .putFloat("russianWidthWeight", newSettings.russianWidthWeight)
            .putBoolean("searchBarAtBottom", newSettings.searchBarAtBottom)
            .putBoolean("disableHorizontalScrolling", newSettings.disableHorizontalScrolling)
            .putBoolean("squaredUi", newSettings.squaredUi)
            .putBoolean("ignoreBrackets", newSettings.ignoreBrackets)
            .putBoolean("removeNumberedLists", newSettings.removeNumberedLists)
            .putBoolean("removeOutlines", newSettings.removeOutlines)
            .putBoolean("keepSearchOutline", newSettings.keepSearchOutline)
            .putBoolean("keepSearchBottomOutline", newSettings.keepSearchBottomOutline)
            .putBoolean("experimentalWordCategorization", newSettings.experimentalWordCategorization)
            .apply()
    }

    init {
        val db = AppDatabase.getInstance(application)
        repository = WordRepository(db.wordDao())
    }

    // Settings
    private val _displaySettings = MutableStateFlow(loadSettings())
    val displaySettings: StateFlow<DisplaySettings> = _displaySettings.asStateFlow()

    // Filter and Search
    private val _selectedFilter = MutableStateFlow(FilterCategory.ALL)
    val selectedFilter: StateFlow<FilterCategory> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Reactive list of words
    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredWords: StateFlow<List<WordEntity>> = combine(
        _selectedFilter,
        _searchQuery,
        _displaySettings,
        repository.getAllWords()
    ) { filter, query, settings, allWords ->
        var list = when (filter) {
            FilterCategory.ALL -> allWords
            FilterCategory.N5 -> allWords.filter { it.jlptLevel == "N5" }
            FilterCategory.N4 -> allWords.filter { it.jlptLevel == "N4" }
            FilterCategory.N3 -> allWords.filter { it.jlptLevel == "N3" }
            FilterCategory.N2 -> allWords.filter { it.jlptLevel == "N2" }
            FilterCategory.FAVORITES -> allWords.filter { it.isFavorite }
        }

        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter {
                it.kanji.lowercase().contains(q) ||
                it.kana.lowercase().contains(q) ||
                it.russian.lowercase().contains(q)
            }
        }
        
        if (settings.experimentalWordCategorization) {
            list = list.sortedWith(
                compareBy(
                    { WordCategorizer.getCategoryIndex(it) },
                    { it.kanji.ifBlank { it.kana } },
                    { it.kana },
                    { it.russian }
                )
            )
        }
        
        list
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Counters
    val totalCount: StateFlow<Int> = repository.getAllWords()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val learnedCount: StateFlow<Int> = repository.getLearnedWords()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val favoriteCount: StateFlow<Int> = repository.getFavoriteWords()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Quiz State
    private val _currentQuizQuestions = MutableStateFlow<List<QuizQuestion>>(emptyList())
    val currentQuizQuestions: StateFlow<List<QuizQuestion>> = _currentQuizQuestions.asStateFlow()

    private val _currentQuizIndex = MutableStateFlow(0)
    val currentQuizIndex: StateFlow<Int> = _currentQuizIndex.asStateFlow()

    private val _quizScore = MutableStateFlow(0)
    val quizScore: StateFlow<Int> = _quizScore.asStateFlow()

    private val _isQuizFinished = MutableStateFlow(false)
    val isQuizFinished: StateFlow<Boolean> = _isQuizFinished.asStateFlow()

    // --- Actions ---

    fun setFilter(filter: FilterCategory) {
        _selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleHideKanji() {
        updateAndSaveSettings { it.copy(hideKanji = !it.hideKanji) }
    }

    fun toggleHideKana() {
        updateAndSaveSettings { it.copy(hideKana = !it.hideKana) }
    }

    fun toggleHideRussian() {
        updateAndSaveSettings { it.copy(hideRussian = !it.hideRussian) }
    }

    fun toggleFuriganaAboveKanji() {
        updateAndSaveSettings { it.copy(showFuriganaAboveKanji = !it.showFuriganaAboveKanji) }
    }

    fun setTextSize(option: TextSizeOption) {
        updateAndSaveSettings { it.copy(textSize = option) }
    }

    fun toggleAutoSpeak() {
        updateAndSaveSettings { it.copy(autoSpeakOnCardFlip = !it.autoSpeakOnCardFlip) }
    }

    fun setSpeakMode(option: SpeakModeOption) {
        updateAndSaveSettings { it.copy(speakMode = option) }
    }

    fun toggleSearchBarAtBottom() {
        updateAndSaveSettings { it.copy(searchBarAtBottom = !it.searchBarAtBottom) }
    }

    fun toggleDisableHorizontalScrolling() {
        updateAndSaveSettings { it.copy(disableHorizontalScrolling = !it.disableHorizontalScrolling) }
    }

    fun toggleSquaredUi() {
        updateAndSaveSettings { it.copy(squaredUi = !it.squaredUi) }
    }

    fun toggleIgnoreBrackets() {
        updateAndSaveSettings { it.copy(ignoreBrackets = !it.ignoreBrackets) }
    }

    fun toggleRemoveNumberedLists() {
        updateAndSaveSettings { it.copy(removeNumberedLists = !it.removeNumberedLists) }
    }

    fun toggleRemoveOutlines() {
        updateAndSaveSettings { it.copy(removeOutlines = !it.removeOutlines) }
    }

    fun toggleKeepSearchOutline() {
        updateAndSaveSettings { it.copy(keepSearchOutline = !it.keepSearchOutline) }
    }

    fun toggleKeepSearchBottomOutline() {
        updateAndSaveSettings { it.copy(keepSearchBottomOutline = !it.keepSearchBottomOutline) }
    }

    fun toggleExperimentalWordCategorization() {
        updateAndSaveSettings { it.copy(experimentalWordCategorization = !it.experimentalWordCategorization) }
    }

    fun setKanjiWidthWeight(weight: Float) {
        updateAndSaveSettings { it.copy(kanjiWidthWeight = weight.coerceIn(0.10f, 1.00f)) }
    }

    fun setKanaWidthWeight(weight: Float) {
        updateAndSaveSettings { it.copy(kanaWidthWeight = weight.coerceIn(0.10f, 1.00f)) }
    }

    fun setRussianWidthWeight(weight: Float) {
        updateAndSaveSettings { it.copy(russianWidthWeight = weight.coerceIn(0.10f, 1.00f)) }
    }

    fun toggleFavorite(word: WordEntity) {
        viewModelScope.launch {
            repository.updateWord(word.copy(isFavorite = !word.isFavorite))
        }
    }

    fun toggleLearned(word: WordEntity) {
        viewModelScope.launch {
            repository.updateWord(word.copy(isLearned = !word.isLearned))
        }
    }

    fun addCustomWord(kanji: String, kana: String, russian: String, level: String, notes: String) {
        viewModelScope.launch {
            val newWord = WordEntity(
                kanji = kanji.trim(),
                kana = kana.trim(),
                russian = russian.trim(),
                jlptLevel = if (level.isBlank()) "CUSTOM" else level.trim(),
                notes = notes.trim()
            )
            repository.insertWord(newWord)
        }
    }

    fun deleteWord(word: WordEntity) {
        viewModelScope.launch {
            repository.deleteWord(word)
        }
    }

    // --- Quiz Generation ---
    fun startNewQuiz(type: QuizType = QuizType.JP_TO_RU, count: Int = 10) {
        val currentList = filteredWords.value.ifEmpty { InitialVocabularyData.initialWords }
        if (currentList.size < 4) return

        val shuffled = currentList.shuffled().take(count)
        val questions = shuffled.map { word ->
            val wrongOptions = currentList.filter { it.id != word.id }.shuffled().take(3)
            val allChoices = (wrongOptions + word).shuffled()
            val correctIdx = allChoices.indexOf(word)

            val optionLabels = allChoices.map { choice ->
                when (type) {
                    QuizType.JP_TO_RU -> choice.russian
                    QuizType.RU_TO_JP -> if (choice.kanji.isNotBlank()) "${choice.kanji} (${choice.kana})" else choice.kana
                    QuizType.KANA_TO_KANJI -> if (choice.kanji.isNotBlank()) choice.kanji else choice.kana
                }
            }

            QuizQuestion(
                word = word,
                options = optionLabels,
                correctIndex = correctIdx,
                questionType = type
            )
        }

        _currentQuizQuestions.value = questions
        _currentQuizIndex.value = 0
        _quizScore.value = 0
        _isQuizFinished.value = false
    }

    fun submitQuizAnswer(selectedIndex: Int) {
        val questions = _currentQuizQuestions.value
        val currentIndex = _currentQuizIndex.value

        if (currentIndex < questions.size) {
            if (selectedIndex == questions[currentIndex].correctIndex) {
                _quizScore.value += 1
                // mark as learned or increase score
            }
            if (currentIndex + 1 < questions.size) {
                _currentQuizIndex.value += 1
            } else {
                _isQuizFinished.value = true
            }
        }
    }
}
