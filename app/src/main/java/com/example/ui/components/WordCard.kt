package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WordEntity
import com.example.data.preferences.DisplaySettings
import com.example.ui.theme.LearnedChip
import com.example.ui.theme.LearnedText
import com.example.ui.theme.ToriiRed
import com.example.util.TextFormatter

@Composable
fun WordCard(
    word: WordEntity,
    settings: DisplaySettings,
    onSpeak: (String, String) -> Unit,
    onFavoriteToggle: () -> Unit,
    onLearnedToggle: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var isRevealedManually by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(false) }

    val scaleMultiplier = settings.textSize.scale
    val mainJapaneseFontSize = (28 * scaleMultiplier).sp
    val kanaFontSize = (16 * scaleMultiplier).sp
    val russianFontSize = (16 * scaleMultiplier).sp

    val kanjiText = TextFormatter.formatText(word.kanji, settings)
    val kanaText = TextFormatter.formatText(word.kana, settings)
    val russianText = TextFormatter.formatText(word.russian, settings)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { isExpanded = !isExpanded }
            .testTag("word_card_${word.id}"),
        shape = MaterialTheme.shapes.large,
        border = if (settings.removeOutlines) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(
            containerColor = if (word.isLearned)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = if (settings.removeOutlines) CardDefaults.cardElevation(defaultElevation = 0.dp) else CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row: Level Badge + Learned Tag + Favorite & TTS Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LevelBadge(level = word.jlptLevel)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Audio TTS Button
                    IconButton(
                        onClick = {
                            val textToSpeak = if (word.kanji.isNotBlank()) word.kanji else word.kana
                            onSpeak(textToSpeak, word.russian)
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("speak_button_${word.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Озвучить слово",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Favorite Button
                    IconButton(
                        onClick = onFavoriteToggle,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("favorite_button_${word.id}")
                    ) {
                        Icon(
                            imageVector = if (word.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Избранное",
                            tint = if (word.isFavorite) ToriiRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Japanese Content Box
            val hasKanji = kanjiText.isNotBlank()

            Column(modifier = Modifier.fillMaxWidth()) {
                if (!settings.hideKanji && hasKanji) {
                    // Kana above Kanji (Furigana Mode)
                    if (settings.showFuriganaAboveKanji) {
                        Text(
                            text = kanaText,
                            fontSize = (13 * scaleMultiplier).sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = kanjiText,
                        fontSize = mainJapaneseFontSize,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Kana below if Furigana mode is off
                    if (!settings.showFuriganaAboveKanji && !settings.hideKana) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = kanaText,
                            fontSize = kanaFontSize,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    // Kanji is hidden or empty: Show Kana as main text
                    if (!settings.hideKana) {
                        Text(
                            text = kanaText,
                            fontSize = mainJapaneseFontSize,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (settings.hideKanji && settings.hideKana) {
                        // Both Japanese elements hidden!
                        Text(
                            text = "［Японский текст скрыт］",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Light,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Russian Translation Section
            val showRussian = !settings.hideRussian || isRevealedManually

            if (showRussian) {
                Text(
                    text = russianText,
                    fontSize = russianFontSize,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Surface(
                    onClick = { isRevealedManually = true },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "Показать перевод",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Нажмите, чтобы открыть перевод 🇷🇺",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Expanded Details (Notes, Full Info, Delete if custom)
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    if (!settings.removeOutlines) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Полный просмотр:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Кандзи: ${if (kanjiText.isNotBlank()) kanjiText else "—"}",
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Кана: $kanaText",
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Перевод: $russianText",
                        fontSize = 13.sp
                    )

                    if (word.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Заметка: ${word.notes}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (onDelete != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onDelete,
                            border = ButtonDefaults.outlinedButtonBorder,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.align(Alignment.End),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Удалить")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Удалить", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LevelBadge(level: String) {
    val bgColor = when (level) {
        "N5" -> Color(0xFF4CAF50)
        "N4" -> Color(0xFF2196F3)
        "N3" -> Color(0xFFFF9800)
        "N2" -> Color(0xFFE91E63)
        else -> Color(0xFF9C27B0)
    }

    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = level,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
