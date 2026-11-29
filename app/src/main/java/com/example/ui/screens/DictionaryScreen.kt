package com.example.ui.screens

import androidx.activity.compose.BackHandler

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.model.WordEntity
import com.example.data.preferences.DisplaySettings
import com.example.util.TextFormatter
import com.example.util.WordCategorizer
import com.example.util.MainCategoryInfo
import com.example.util.SubcategoryInfo
import com.example.ui.components.AddWordDialog
import com.example.ui.viewmodel.FilterCategory
import com.example.ui.viewmodel.VocabViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Navigation States resembling Windows Explorer directories
sealed class DirectoryState {
    object ROOT : DirectoryState()
    data class FOLDER(val category: FilterCategory) : DirectoryState()
    object SETTINGS : DirectoryState()
}

// Columns we can sort by
enum class SortField {
    KANJI, KANA, RUSSIAN, SIZE, STATUS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionaryScreen(
    viewModel: VocabViewModel,
    settings: DisplaySettings,
    onSpeak: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val words by viewModel.filteredWords.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    // Navigation and Selection state
    var currentDirectory by remember { mutableStateOf<DirectoryState>(DirectoryState.ROOT) }
    var selectedWord by remember { mutableStateOf<WordEntity?>(null) }
    
    // Properties and Add file dialog states
    var showPropertiesDialog by remember { mutableStateOf<WordEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    // Sorting State
    var currentSortField by remember { mutableStateOf(SortField.KANJI) }
    var isSortDescending by remember { mutableStateOf(false) }

    // Reset word selection if directory or search changes
    LaunchedEffect(currentDirectory, searchQuery) {
        selectedWord = null
    }

    // Dynamic Search Results folder override
    val activeDirectory = if (searchQuery.isNotBlank()) {
        DirectoryState.FOLDER(FilterCategory.ALL)
    } else {
        currentDirectory
    }

    // Sort the list dynamically off the UI main thread
    val sortedWords by produceState(
        initialValue = emptyList<WordEntity>(),
        key1 = words,
        key2 = currentSortField,
        key3 = isSortDescending
    ) {
        val inputWords = words
        val sortField = currentSortField
        val sortDesc = isSortDescending
        value = withContext(Dispatchers.Default) {
            val comparator = Comparator<WordEntity> { w1, w2 ->
                val primary = when (sortField) {
                    SortField.KANJI -> {
                        val k1 = w1.kanji.ifBlank { w1.kana }
                        val k2 = w2.kanji.ifBlank { w2.kana }
                        val c = k1.compareTo(k2, ignoreCase = true)
                        if (c != 0) c else w1.kana.compareTo(w2.kana, ignoreCase = true)
                    }
                    SortField.KANA -> {
                        val c = w1.kana.compareTo(w2.kana, ignoreCase = true)
                        if (c != 0) c else {
                            val k1 = w1.kanji.ifBlank { w1.kana }
                            val k2 = w2.kanji.ifBlank { w2.kana }
                            k1.compareTo(k2, ignoreCase = true)
                        }
                    }
                    SortField.RUSSIAN -> {
                        val c = w1.russian.compareTo(w2.russian, ignoreCase = true)
                        if (c != 0) c else {
                            val k1 = w1.kanji.ifBlank { w1.kana }
                            val k2 = w2.kanji.ifBlank { w2.kana }
                            k1.compareTo(k2, ignoreCase = true)
                        }
                    }
                    SortField.SIZE -> {
                        val s1 = w1.kanji.length + w1.kana.length + w1.russian.length
                        val s2 = w2.kanji.length + w2.kana.length + w2.russian.length
                        val c = s1.compareTo(s2)
                        if (c != 0) c else {
                            val k1 = w1.kanji.ifBlank { w1.kana }
                            val k2 = w2.kanji.ifBlank { w2.kana }
                            k1.compareTo(k2, ignoreCase = true)
                        }
                    }
                    SortField.STATUS -> {
                        val st1 = if (w1.isLearned) 1 else 0
                        val st2 = if (w2.isLearned) 1 else 0
                        val c = st1.compareTo(st2)
                        if (c != 0) c else {
                            val k1 = w1.kanji.ifBlank { w1.kana }
                            val k2 = w2.kanji.ifBlank { w2.kana }
                            k1.compareTo(k2, ignoreCase = true)
                        }
                    }
                }
                if (primary != 0) primary else w1.russian.compareTo(w2.russian, ignoreCase = true)
            }
            if (sortDesc) {
                inputWords.sortedWith(comparator.reversed())
            } else {
                inputWords.sortedWith(comparator)
            }
        }
    }

    // Expand/Collapse state for experimental word categorization
    val collapsedCategories = remember { mutableStateMapOf<String, Boolean>() }

    // Group sorted words into categories off the UI main thread
    val groupedCategories by produceState<Map<MainCategoryInfo, Map<SubcategoryInfo, List<WordEntity>>>>(
        initialValue = emptyMap(),
        key1 = sortedWords,
        key2 = settings.experimentalWordCategorization
    ) {
        if (settings.experimentalWordCategorization && sortedWords.isNotEmpty()) {
            val list = sortedWords
            value = withContext(Dispatchers.Default) {
                val map = LinkedHashMap<MainCategoryInfo, LinkedHashMap<SubcategoryInfo, MutableList<WordEntity>>>()
                for (word in list) {
                    val (mainCat, subCat) = WordCategorizer.categorizeWord(word)
                    val subMap = map.getOrPut(mainCat) { LinkedHashMap() }
                    val wordList = subMap.getOrPut(subCat) { mutableListOf() }
                    wordList.add(word)
                }
                map
            }
        } else {
            value = emptyMap()
        }
    }

    BackHandler(enabled = currentDirectory is DirectoryState.FOLDER || currentDirectory is DirectoryState.SETTINGS || searchQuery.isNotEmpty()) {
        if (searchQuery.isNotEmpty()) {
            viewModel.setSearchQuery("")
        } else if (currentDirectory is DirectoryState.FOLDER) {
            currentDirectory = DirectoryState.ROOT
        } else if (currentDirectory is DirectoryState.SETTINGS) {
            currentDirectory = DirectoryState.ROOT
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isFavoritesEmpty = activeDirectory is DirectoryState.FOLDER &&
                    activeDirectory.category == FilterCategory.FAVORITES &&
                    sortedWords.isEmpty()

            val showTopDivider = when {
                activeDirectory == DirectoryState.SETTINGS -> true
                !settings.searchBarAtBottom -> false
                else -> activeDirectory == DirectoryState.ROOT || isFavoritesEmpty
            }

            if (showTopDivider) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            if (activeDirectory != DirectoryState.SETTINGS && !settings.searchBarAtBottom) {
                SearchBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                    removeOutlines = settings.removeOutlines,
                    keepSearchOutline = settings.keepSearchOutline,
                    keepSearchBottomOutline = settings.keepSearchBottomOutline
                )
            }

            // 3. MAIN EXPLORER AREA (Folders Tree or List Details)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeDirectory) {
                    is DirectoryState.ROOT -> {
                        // Display 8 Categories as System Folders + Settings
                        val categories = FilterCategory.entries.toTypedArray()
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.Top,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(categories) { index, category ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.setFilter(category)
                                            currentDirectory = DirectoryState.FOLDER(category)
                                        }
                                        .padding(vertical = 12.dp, horizontal = 4.dp)
                                        .testTag("filter_chip_${category.name}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryIcon(
                                        category = category,
                                        removeOutlines = settings.removeOutlines,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column {
                                        Text(
                                            text = category.label,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = getCategorySubtitle(category),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                                if (!settings.removeOutlines) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }

                            // 9th Item: Settings Menu
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            currentDirectory = DirectoryState.SETTINGS
                                        }
                                        .padding(vertical = 12.dp, horizontal = 4.dp)
                                        .testTag("filter_chip_SETTINGS"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Настройки",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column {
                                        Text(
                                            text = "Настройки",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Параметры и ширина колонок",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }

                    is DirectoryState.SETTINGS -> {
                        SettingsScreen(
                            viewModel = viewModel,
                            settings = settings,
                            onBack = { currentDirectory = DirectoryState.ROOT }
                        )
                    }

                    is DirectoryState.FOLDER -> {
                        // Inside a folder: compact file list table
                        val horizontalScrollState = rememberScrollState()
                        val sumWeights = settings.kanjiWidthWeight + settings.kanaWidthWeight + settings.russianWidthWeight
                        val minTableWidth = (600.dp * sumWeights).coerceAtLeast(600.dp)
                        val disableScroll = settings.disableHorizontalScrolling || sortedWords.isEmpty()

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (disableScroll) {
                                        Modifier
                                    } else {
                                        Modifier.horizontalScroll(horizontalScrollState)
                                    }
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .then(
                                        if (disableScroll) {
                                            Modifier.fillMaxWidth()
                                        } else {
                                            Modifier.width(minTableWidth)
                                        }
                                    )
                                    .fillMaxHeight()
                            ) {
                            // Column Headers
                            if (sortedWords.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!settings.hideKanji) {
                                        TableHeaderCell(
                                            text = "Имя (Кандзи)",
                                            weight = settings.kanjiWidthWeight,
                                            sortField = SortField.KANJI,
                                            currentSortField = currentSortField,
                                            isSortDescending = isSortDescending,
                                            onClick = {
                                                if (currentSortField == SortField.KANJI) {
                                                    isSortDescending = !isSortDescending
                                                } else {
                                                    currentSortField = SortField.KANJI
                                                    isSortDescending = false
                                                }
                                            }
                                        )
                                    }

                                    if (!settings.removeOutlines && !settings.hideKanji && (!settings.hideKana || !settings.hideRussian)) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width(1.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }

                                    if (!settings.hideKana) {
                                        TableHeaderCell(
                                            text = "Чтение (Кана)",
                                            weight = settings.kanaWidthWeight,
                                            sortField = SortField.KANA,
                                            currentSortField = currentSortField,
                                            isSortDescending = isSortDescending,
                                            onClick = {
                                                if (currentSortField == SortField.KANA) {
                                                    isSortDescending = !isSortDescending
                                                } else {
                                                    currentSortField = SortField.KANA
                                                    isSortDescending = false
                                                }
                                            }
                                        )
                                    }

                                    if (!settings.removeOutlines && !settings.hideKana && !settings.hideRussian) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width(1.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }

                                    if (!settings.hideRussian) {
                                        TableHeaderCell(
                                            text = "Перевод (Русский)",
                                            weight = settings.russianWidthWeight,
                                            sortField = SortField.RUSSIAN,
                                            currentSortField = currentSortField,
                                            isSortDescending = isSortDescending,
                                            onClick = {
                                                if (currentSortField == SortField.RUSSIAN) {
                                                    isSortDescending = !isSortDescending
                                                } else {
                                                    currentSortField = SortField.RUSSIAN
                                                    isSortDescending = false
                                                }
                                            }
                                        )
                                    }
                                }

                                if (!settings.removeOutlines || settings.keepSearchBottomOutline) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }

                            if (sortedWords.isEmpty()) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Parent directory item (Up navigation)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                currentDirectory = DirectoryState.ROOT
                                                viewModel.setFilter(FilterCategory.ALL)
                                            }
                                            .padding(vertical = 10.dp, horizontal = 16.dp)
                                            .testTag("parent_directory_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowBack,
                                            contentDescription = "Назад",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Назад",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (!settings.removeOutlines || settings.keepSearchBottomOutline) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Default.Favorite,
                                                contentDescription = "Пусто",
                                                modifier = Modifier.size(48.dp),
                                                tint = MaterialTheme.colorScheme.outline
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Пусто",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                    verticalArrangement = Arrangement.Top
                                ) {
                                    // Parent directory item (Up navigation)
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    currentDirectory = DirectoryState.ROOT
                                                    viewModel.setFilter(FilterCategory.ALL)
                                                }
                                                .padding(vertical = 10.dp, horizontal = 16.dp)
                                                .testTag("parent_directory_item"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowBack,
                                                contentDescription = "Назад",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "Назад",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (!settings.removeOutlines) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        }
                                    }

                                    if (settings.experimentalWordCategorization) {
                                        WordCategorizer.ALL_CATEGORIES.forEach { mainCat ->
                                            val subMap = groupedCategories[mainCat]
                                            val totalMainWords = subMap?.values?.sumOf { it.size } ?: 0
                                            if (totalMainWords > 0) {
                                                val isMainCollapsed = collapsedCategories[mainCat.id] == true
                                                
                                                // Main Category Header Item
                                                item(key = "main_header_${mainCat.id}") {
                                                    Surface(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                collapsedCategories[mainCat.id] = !isMainCollapsed
                                                            },
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = if (!isMainCollapsed) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = "${mainCat.number}. ${mainCat.name}",
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            Spacer(modifier = Modifier.weight(1f))
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                                            ) {
                                                                Text(
                                                                    text = "$totalMainWords",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (!settings.removeOutlines) {
                                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                    }
                                                }

                                                if (!isMainCollapsed) {
                                                    val allSubcats = (mainCat.subcategories + (subMap?.keys ?: emptySet())).distinct()
                                                    allSubcats.forEach { subCat ->
                                                        val subWords = subMap?.get(subCat) ?: emptyList()
                                                        if (subWords.isNotEmpty()) {
                                                            val subCatKey = "${mainCat.id}_${subCat.id}"
                                                            val isSubCollapsed = collapsedCategories[subCatKey] == true

                                                            // Subcategory Header Item
                                                            item(key = "sub_header_$subCatKey") {
                                                                Surface(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .clickable {
                                                                            collapsedCategories[subCatKey] = !isSubCollapsed
                                                                        },
                                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .padding(start = 28.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = if (!isSubCollapsed) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                                                            contentDescription = null,
                                                                            tint = MaterialTheme.colorScheme.secondary,
                                                                            modifier = Modifier.size(18.dp)
                                                                        )
                                                                        Spacer(modifier = Modifier.width(6.dp))
                                                                        Column(modifier = Modifier.weight(1f)) {
                                                                            Text(
                                                                                text = subCat.name,
                                                                                style = MaterialTheme.typography.bodySmall,
                                                                                fontWeight = FontWeight.SemiBold,
                                                                                color = MaterialTheme.colorScheme.onSurface
                                                                            )
                                                                            if (subCat.description.isNotBlank()) {
                                                                                Text(
                                                                                    text = subCat.description,
                                                                                    style = MaterialTheme.typography.labelSmall,
                                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                                    fontSize = 11.sp
                                                                                )
                                                                            }
                                                                        }
                                                                        Surface(
                                                                            shape = CircleShape,
                                                                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                                                                        ) {
                                                                            Text(
                                                                                text = "${subWords.size}",
                                                                                style = MaterialTheme.typography.labelSmall,
                                                                                fontWeight = FontWeight.Bold,
                                                                                color = MaterialTheme.colorScheme.secondary,
                                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                                if (!settings.removeOutlines) {
                                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                                }
                                                            }

                                                            if (!isSubCollapsed) {
                                                                itemsIndexed(
                                                                    items = subWords,
                                                                    key = { _, word -> "cat_word_${subCatKey}_${word.id}" }
                                                                ) { _, word ->
                                                                    WordTableRow(
                                                                        word = word,
                                                                        isSelected = selectedWord?.id == word.id,
                                                                        settings = settings,
                                                                        onClick = { selectedWord = word }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        itemsIndexed(
                                            items = sortedWords,
                                            key = { _, word -> word.id }
                                        ) { _, word ->
                                            WordTableRow(
                                                word = word,
                                                isSelected = selectedWord?.id == word.id,
                                                settings = settings,
                                                onClick = { selectedWord = word }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

            // 4. SELECTED ELEMENT DETAILS PANE (COLLAPSIBLE FOOTER PANEL)
            AnimatedVisibility(
                visible = selectedWord != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                selectedWord?.let { word ->
                    DetailsPane(
                        word = word,
                        settings = settings,
                        onSpeak = onSpeak,
                        onFavoriteToggle = { viewModel.toggleFavorite(word) },
                        onLearnedToggle = { viewModel.toggleLearned(word) },
                        onOpenProperties = { showPropertiesDialog = word },
                        onClose = { selectedWord = null }
                    )
                }
            }

            if (activeDirectory != DirectoryState.SETTINGS && settings.searchBarAtBottom) {
                SearchBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                    removeOutlines = settings.removeOutlines,
                    keepSearchOutline = settings.keepSearchOutline,
                    keepSearchBottomOutline = settings.keepSearchBottomOutline,
                    atBottom = true
                )
            } else if (!settings.searchBarAtBottom) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }

    // Windows Properties Dialog
    showPropertiesDialog?.let { word ->
        PropertiesDialog(
            word = word,
            currentDirectory = activeDirectory,
            settings = settings,
            onDismiss = { showPropertiesDialog = null },
            onFavoriteToggle = { viewModel.toggleFavorite(word) },
            onLearnedToggle = { viewModel.toggleLearned(word) },
            onSpeak = onSpeak
        )
    }

    // Creating new file (Adding custom word)
    if (showAddDialog) {
        AddWordDialog(
            onDismiss = { showAddDialog = false },
            onAddWord = { kanji, kana, russian, level, notes ->
                viewModel.addCustomWord(kanji, kana, russian, level, notes)
            }
        )
    }
}

// Reusable card shape utility following the user constraints
fun getExplorerCardShape(index: Int, size: Int, squaredUi: Boolean): RoundedCornerShape {
    if (squaredUi) return RoundedCornerShape(2.dp)
    return if (size <= 1) {
        RoundedCornerShape(32.dp)
    } else if (index == 0) {
        RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    } else if (index == size - 1) {
        RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 32.dp, bottomEnd = 32.dp)
    } else {
        RoundedCornerShape(8.dp)
    }
}

// Clickable Column Header Table cell
@Composable
fun RowScope.TableHeaderCell(
    text: String,
    weight: Float,
    sortField: SortField,
    currentSortField: SortField,
    isSortDescending: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (currentSortField == sortField) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (currentSortField == sortField) {
                Icon(
                    imageVector = if (isSortDescending) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = null,
                    modifier = Modifier
                        .size(12.dp)
                        .padding(start = 2.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// Explorer Address Bar Component
@Composable
fun AddressBar(
    currentDirectory: DirectoryState,
    onNavigateUp: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Up navigation arrow
        IconButton(
            onClick = onNavigateUp,
            enabled = currentDirectory != DirectoryState.ROOT,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Назад",
                modifier = Modifier.size(20.dp),
                tint = if (currentDirectory != DirectoryState.ROOT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Address Breadcrumb Bar
        Row(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Computer,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Этот компьютер",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable { onNavigateUp() }
            )
            Text(text = " > ", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
            Text(
                text = "Словарь (C:)",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable { onNavigateUp() }
            )
            if (currentDirectory is DirectoryState.FOLDER) {
                Text(text = " > ", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                Text(
                    text = currentDirectory.category.label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Explorer-like Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Поиск", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(16.dp)) {
                        Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .width(140.dp)
                .height(34.dp)
                .testTag("search_input")
        )
    }
}

// Windows action toolbar below the address bar
@Composable
fun ToolbarActions(
    onNewFile: () -> Unit,
    selectedWord: WordEntity?,
    onOpenProperties: () -> Unit,
    onSpeakSelected: () -> Unit,
    onDeleteSelected: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Create Document button
        TextButton(onClick = onNewFile, contentPadding = PaddingValues(horizontal = 6.dp), shape = MaterialTheme.shapes.small) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Создать файл", fontSize = 12.sp)
        }

        // Speak Word Button
        TextButton(
            onClick = onSpeakSelected,
            enabled = selectedWord != null,
            contentPadding = PaddingValues(horizontal = 6.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Озвучить", fontSize = 12.sp)
        }

        // Properties Button
        TextButton(
            onClick = onOpenProperties,
            enabled = selectedWord != null,
            contentPadding = PaddingValues(horizontal = 6.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Свойства", fontSize = 12.sp)
        }

        // Delete word if CUSTOM
        if (selectedWord?.jlptLevel == "CUSTOM") {
            TextButton(
                onClick = onDeleteSelected,
                contentPadding = PaddingValues(horizontal = 6.dp),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Удалить", fontSize = 12.sp)
            }
        }
    }
}

// Collapsible Information Details Pane (Desktop Sidebar)
@Composable
fun DetailsPane(
    word: WordEntity,
    settings: DisplaySettings,
    onSpeak: (String, String) -> Unit,
    onFavoriteToggle: () -> Unit,
    onLearnedToggle: () -> Unit,
    onOpenProperties: () -> Unit,
    onClose: () -> Unit
) {
    val fontScale = settings.textSize.scale
    val fmtKanji = TextFormatter.formatText(word.kanji, settings)
    val fmtKana = TextFormatter.formatText(word.kana, settings)
    val fmtRussian = TextFormatter.formatText(word.russian, settings)
    val kanjiDisplay = if (settings.hideKanji) "―――" else fmtKanji.ifBlank { "—" }
    val kanaDisplay = fmtKana
    val russianDisplay = if (settings.hideRussian) "―――" else fmtRussian

    Column(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Японское слово (${word.jlptLevel})",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Закрыть",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Text previews
            Text(
                text = "Иероглиф: $kanjiDisplay",
                fontWeight = FontWeight.SemiBold,
                fontSize = (14 * fontScale).sp
            )
            Text(
                text = "Чтение: $kanaDisplay",
                fontSize = (14 * fontScale).sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Перевод: $russianDisplay",
                fontWeight = FontWeight.SemiBold,
                fontSize = (14 * fontScale).sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (word.notes.isNotBlank()) {
                Text(
                    text = "Заметка: ${word.notes}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive checkboxes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = { onSpeak(word.kanji.ifBlank { word.kana }, word.russian) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Произнести", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onFavoriteToggle,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        imageVector = if (word.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (word.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (word.isFavorite) "В Избранном" else "Избранное", fontSize = 12.sp)
                }


            }
        }
    }
}

// Windows Explorer bottom Status Bar
@Composable
fun StatusBar(
    itemCount: Int,
    selectedWord: WordEntity?,
    currentDirectory: DirectoryState
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val locationLabel = when (currentDirectory) {
                is DirectoryState.ROOT -> "Корневой каталог"
                is DirectoryState.FOLDER -> currentDirectory.category.label
                is DirectoryState.SETTINGS -> "Настройки"
            }
            Text(
                text = "Элементов: $itemCount | Текущая папка: $locationLabel",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (selectedWord != null) {
                Text(
                    text = "Выбран 1 элемент | Размер: ${(selectedWord.kanji.length + selectedWord.kana.length + selectedWord.russian.length) * 12} Б",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = "Свободно: 42.5 ГБ | Диск C:",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Classic Windows File Properties TabSheet Modal Dialog
@Composable
fun PropertiesDialog(
    word: WordEntity,
    currentDirectory: DirectoryState,
    settings: DisplaySettings,
    onDismiss: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onLearnedToggle: () -> Unit,
    onSpeak: (String, String) -> Unit
) {
    var activeTab by remember { mutableStateOf(0) } // 0: Общие, 1: Подробно
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()) }
    val dateString = remember(word.timestamp) { dateFormat.format(Date(word.timestamp)) }
    
    val sizeBytes = (word.kanji.length + word.kana.length + word.russian.length) * 12

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Свойства: ${word.kanji.ifBlank { word.kana }}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
            ) {
                // Classic Dialog Tabs Row (Общие / Подробно)
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = Color.Transparent,
                    divider = {
                        if (!settings.removeOutlines) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                ) {
                    Tab(
                        selected = (activeTab == 0),
                        onClick = { activeTab = 0 },
                        text = { Text("Общие", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = (activeTab == 1),
                        onClick = { activeTab = 1 },
                        text = { Text("Подробно", fontSize = 12.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (activeTab == 0) {
                    // TAB 1: GENERAL PROPERTIES
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = word.kanji.ifBlank { word.kana },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "Японское слово (.word)",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!settings.removeOutlines) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        PropertiesLabelValue(label = "Тип файла:", value = "Японский вокабуляр (.word)")
                        PropertiesLabelValue(label = "Приложение:", value = "JLPT Vocab Trainer")
                        
                        val path = when (currentDirectory) {
                            is DirectoryState.ROOT -> "C:\\Japanese\\Vocabulary"
                            is DirectoryState.FOLDER -> "C:\\Japanese\\Vocabulary\\${currentDirectory.category.name}"
                            is DirectoryState.SETTINGS -> "C:\\Japanese\\Vocabulary\\Settings"
                        }
                        PropertiesLabelValue(label = "Размещение:", value = path)
                        PropertiesLabelValue(label = "Размер:", value = "$sizeBytes Байт")
                        PropertiesLabelValue(label = "Создан:", value = dateString)

                        if (!settings.removeOutlines) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        Text(
                            text = "Атрибуты файла:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFavoriteToggle() }
                        ) {
                            Checkbox(
                                checked = word.isFavorite,
                                onCheckedChange = { onFavoriteToggle() },
                                modifier = Modifier.scale(0.85f)
                            )
                            Text("Избранное (Favorite)", fontSize = 13.sp)
                        }


                    }
                } else {
                    // TAB 2: DETAILS SHEET
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailRow(property = "ID записи", value = word.id.toString(), removeOutlines = settings.removeOutlines)
                        DetailRow(property = "Иероглиф (Kanji)", value = word.kanji.ifBlank { "—" }, removeOutlines = settings.removeOutlines)
                        DetailRow(property = "Чтение (Kana)", value = word.kana, removeOutlines = settings.removeOutlines)
                        DetailRow(property = "Перевод (Russian)", value = word.russian, removeOutlines = settings.removeOutlines)
                        DetailRow(property = "Уровень JLPT", value = word.jlptLevel, removeOutlines = settings.removeOutlines)
                        DetailRow(property = "Дата изменения", value = dateString, removeOutlines = settings.removeOutlines)
                        DetailRow(property = "Заметки", value = word.notes.ifBlank { "Нет примечаний" }, removeOutlines = settings.removeOutlines)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                Text("ОК")
            }
        },
        dismissButton = {
            TextButton(onClick = { onSpeak(word.kanji.ifBlank { word.kana }, word.russian) }, shape = MaterialTheme.shapes.small) {
                Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Проверить звук")
            }
        }
    )
}

@Composable
fun PropertiesLabelValue(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(90.dp)
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun DetailRow(property: String, value: String, removeOutlines: Boolean = false) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = property,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        if (!removeOutlines) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun SearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    removeOutlines: Boolean = false,
    keepSearchOutline: Boolean = false,
    keepSearchBottomOutline: Boolean = false,
    hideBottomOutline: Boolean = false,
    atBottom: Boolean = false
) {
    val showBorder = !removeOutlines || keepSearchOutline
    val showDivider = (!removeOutlines || keepSearchBottomOutline) && !hideBottomOutline

    Column(modifier = Modifier.fillMaxWidth()) {
        if (atBottom && showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .border(
                        if (showBorder) 1.dp else 0.dp,
                        if (showBorder) MaterialTheme.colorScheme.outline else Color.Transparent,
                        MaterialTheme.shapes.extraSmall
                    )
                    .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.extraSmall)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.weight(1f).testTag("search_input"),
                    textStyle = TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        if (searchQuery.isEmpty()) {
                            Text("Поиск", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        }
                        innerTextField()
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (!atBottom && showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun CategoryIcon(
    category: FilterCategory,
    removeOutlines: Boolean = false,
    modifier: Modifier = Modifier.size(38.dp)
) {
    when (category) {
        FilterCategory.ALL -> {
            Surface(
                modifier = modifier,
                shape = CircleShape,
                color = Color.White,
                border = if (removeOutlines) null else BorderStroke(1.dp, Color(0xFFE0E0E0))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(19.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFBC002D))
                    )
                }
            }
        }
        FilterCategory.N5 -> JlptBadge(level = "N5", modifier = modifier)
        FilterCategory.N4 -> JlptBadge(level = "N4", modifier = modifier)
        FilterCategory.N3 -> JlptBadge(level = "N3", modifier = modifier)
        FilterCategory.N2 -> JlptBadge(level = "N2", modifier = modifier)
        FilterCategory.FAVORITES -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Избранное",
                    tint = Color(0xFF8B0000), // Dark Red
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun JlptBadge(level: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = level,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun getCategorySubtitle(category: FilterCategory): String {
    return when (category) {
        FilterCategory.ALL -> "Все японские слова"
        FilterCategory.N5 -> "Слова уровня JLPT N5"
        FilterCategory.N4 -> "Слова уровня JLPT N4"
        FilterCategory.N3 -> "Слова уровня JLPT N3"
        FilterCategory.N2 -> "Слова уровня JLPT N2"
        FilterCategory.FAVORITES -> "Избранные слова"
    }
}

@Composable
private fun WordTableRow(
    word: WordEntity,
    isSelected: Boolean,
    settings: DisplaySettings,
    onClick: () -> Unit
) {
    val fontScale = settings.textSize.scale

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(
                if (isSelected) 
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else 
                    Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag("word_card_${word.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val fmtKanji = TextFormatter.formatText(word.kanji, settings)
        val fmtKana = TextFormatter.formatText(word.kana, settings)
        val fmtRussian = TextFormatter.formatText(word.russian, settings)

        // Column 1: Kanji (with Furigana if enabled)
        if (!settings.hideKanji) {
            Column(
                modifier = Modifier
                    .weight(settings.kanjiWidthWeight)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                if (settings.showFuriganaAboveKanji && fmtKanji.isNotBlank() && !settings.hideKanji) {
                    Text(
                        text = fmtKana,
                        fontSize = (10 * fontScale).sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = fmtKanji.ifBlank { fmtKana },
                    fontSize = (14 * fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (!settings.removeOutlines && !settings.hideKanji && (!settings.hideKana || !settings.hideRussian)) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        // Column 2: Reading (Kana)
        if (!settings.hideKana) {
            Box(
                modifier = Modifier
                    .weight(settings.kanaWidthWeight)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = fmtKana,
                    fontSize = (13 * fontScale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!settings.removeOutlines && !settings.hideKana && !settings.hideRussian) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        // Column 3: Translation (Russian)
        if (!settings.hideRussian) {
            Box(
                modifier = Modifier
                    .weight(settings.russianWidthWeight)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = fmtRussian,
                    fontSize = (14 * fontScale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
    if (!settings.removeOutlines) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

