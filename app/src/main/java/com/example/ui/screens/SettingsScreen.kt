package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.DisplaySettings
import com.example.data.preferences.TextSizeOption
import com.example.data.preferences.SpeakModeOption
import com.example.ui.viewmodel.VocabViewModel

@Composable
fun SettingsScreen(
    viewModel: VocabViewModel,
    settings: DisplaySettings,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 80.dp)
    ) {
        if (onBack != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onBack() }
                    .padding(vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Назад",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Назад",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Text(
            text = "Настройки",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Customization Section Header
        Text(
            text = "Кастомизация отображения",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            SettingSwitchRow(
                title = "Скрыть кандзи (漢字)",
                subtitle = "Показывать только кану (для начинающих)",
                checked = settings.hideKanji,
                onCheckedChange = { viewModel.toggleHideKanji() },
                tag = "setting_hide_kanji"
            )

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Скрыть кану (かな)",
                subtitle = "Прятать чтение для проверки памяти кандзи",
                checked = settings.hideKana,
                onCheckedChange = { viewModel.toggleHideKana() },
                tag = "setting_hide_kana"
            )

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Скрыть русский перевод (🇷🇺)",
                subtitle = "Прятать перевод за размытием/нажатием",
                checked = settings.hideRussian,
                onCheckedChange = { viewModel.toggleHideRussian() },
                tag = "setting_hide_russian"
            )

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Фуригана над кандзи",
                subtitle = "Показывать чтение над иероглифами",
                checked = settings.showFuriganaAboveKanji,
                onCheckedChange = { viewModel.toggleFuriganaAboveKanji() },
                tag = "setting_furigana"
            )

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Авто-озвучка при перевороте",
                subtitle = "Произносить слово при открытии карточки",
                checked = settings.autoSpeakOnCardFlip,
                onCheckedChange = { viewModel.toggleAutoSpeak() },
                tag = "setting_auto_speak"
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Режим озвучки (TTS)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeakModeOption.entries.forEach { option ->
                    FilterChip(
                        selected = (settings.speakMode == option),
                        onClick = { viewModel.setSpeakMode(option) },
                        label = { Text(option.label, fontSize = 11.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("speak_mode_${option.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Поиск внизу экрана",
                subtitle = "Отображать строку поиска под основным списком",
                checked = settings.searchBarAtBottom,
                onCheckedChange = { viewModel.toggleSearchBarAtBottom() },
                tag = "setting_search_bottom"
            )

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Отключить горизонтальную прокрутку",
                subtitle = "Умещать таблицу по ширине экрана",
                checked = settings.disableHorizontalScrolling,
                onCheckedChange = { viewModel.toggleDisableHorizontalScrolling() },
                tag = "setting_disable_horizontal_scrolling"
            )

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Квадратный интерфейс",
                subtitle = "Сделать элементы интерфейса угловатыми",
                checked = settings.squaredUi,
                onCheckedChange = { viewModel.toggleSquaredUi() },
                tag = "setting_squared_ui"
            )

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Игнорировать слова в скобках",
                subtitle = "Скрывать пояснения и текст внутри скобок (...), （...）",
                checked = settings.ignoreBrackets,
                onCheckedChange = { viewModel.toggleIgnoreBrackets() },
                tag = "setting_ignore_brackets"
            )

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Удалять нумерацию списков",
                subtitle = "Скрывать нумерацию вида (1), (2), (3.), 1., 2. в текстах",
                checked = settings.removeNumberedLists,
                onCheckedChange = { viewModel.toggleRemoveNumberedLists() },
                tag = "setting_remove_numbered_lists"
            )

            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            SettingSwitchRow(
                title = "Удалить контуры (Outlines)",
                subtitle = "Скрывать внешние рамки, контуры карточек и линий",
                checked = settings.removeOutlines,
                onCheckedChange = { viewModel.toggleRemoveOutlines() },
                tag = "setting_remove_outlines"
            )

            if (settings.removeOutlines) {
                HorizontalDivider(color = Color.Transparent)

                SettingSwitchRow(
                    title = "Оставить контур поиска",
                    subtitle = "Отображать контур строки поиска при отключенных контурах",
                    checked = settings.keepSearchOutline,
                    onCheckedChange = { viewModel.toggleKeepSearchOutline() },
                    tag = "setting_keep_search_outline"
                )

                HorizontalDivider(color = Color.Transparent)

                SettingSwitchRow(
                    title = "Оставить линию под поиском",
                    subtitle = "Отображать разделительную линию под строкой поиска при отключенных контурах",
                    checked = settings.keepSearchBottomOutline,
                    onCheckedChange = { viewModel.toggleKeepSearchBottomOutline() },
                    tag = "setting_keep_search_bottom_outline"
                )
            }
            HorizontalDivider(color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)
            SettingSwitchRow(
                title = "Группировка слов по темам (экспериментально)",
                subtitle = "Сортировать слова в базе по тематическим категориям",
                checked = settings.experimentalWordCategorization,
                onCheckedChange = { viewModel.toggleExperimentalWordCategorization() },
                tag = "setting_experimental_word_categorization"
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Text Size Settings
        Text(
            text = "Размер текста",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextSizeOption.entries.forEach { option ->
                FilterChip(
                    selected = (settings.textSize == option),
                    onClick = { viewModel.setTextSize(option) },
                    label = { Text(option.label) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("text_size_${option.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Column Width Sliders Section
        Text(
            text = "Ширина колонок таблицы",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            // Slider 1: Имя (Кандзи)
            ColumnWidthSliderRow(
                label = "Ширина: Имя (Кандзи)",
                value = settings.kanjiWidthWeight,
                onValueChange = { viewModel.setKanjiWidthWeight(it) },
                tag = "slider_kanji_width"
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            // Slider 2: Чтение (Кана)
            ColumnWidthSliderRow(
                label = "Ширина: Чтение (Кана)",
                value = settings.kanaWidthWeight,
                onValueChange = { viewModel.setKanaWidthWeight(it) },
                tag = "slider_kana_width"
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = if (settings.removeOutlines) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)

            // Slider 3: Перевод (Русский)
            ColumnWidthSliderRow(
                label = "Ширина: Перевод (Русский)",
                value = settings.russianWidthWeight,
                onValueChange = { viewModel.setRussianWidthWeight(it) },
                tag = "slider_russian_width"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Reset Button
            OutlinedButton(
                onClick = {
                    viewModel.setKanjiWidthWeight(0.35f)
                    viewModel.setKanaWidthWeight(0.25f)
                    viewModel.setRussianWidthWeight(0.40f)
                },
                border = ButtonDefaults.outlinedButtonBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_column_widths_button"),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Сбросить ширину колонок")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Info Section
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "О словаре JLPT",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Словарь скомпонован по уровням N5–N2 на основе японско-русских списков jvocab. Поддерживается регулярное добавление собственных слов с заметками.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun ColumnWidthSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    tag: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0.10f..1.00f,
            steps = 17,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
        )
    }
}
