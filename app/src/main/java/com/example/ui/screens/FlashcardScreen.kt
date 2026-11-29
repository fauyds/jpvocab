package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.DisplaySettings
import com.example.ui.components.LevelBadge
import com.example.ui.components.QuickSettingsBar
import com.example.ui.theme.ToriiRed
import com.example.ui.viewmodel.VocabViewModel
import com.example.util.TextFormatter

@Composable
fun FlashcardScreen(
    viewModel: VocabViewModel,
    settings: DisplaySettings,
    onSpeak: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val words by viewModel.filteredWords.collectAsState()
    var currentIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    // Reset index if out of bounds when filter changes
    LaunchedEffect(words.size) {
        if (currentIndex >= words.size && words.isNotEmpty()) {
            currentIndex = words.size - 1
        }
        isFlipped = false
    }

    val currentWord = words.getOrNull(currentIndex)

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 400),
        label = "cardFlip"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Quick customization toggles
        QuickSettingsBar(
            settings = settings,
            onToggleKanji = { viewModel.toggleHideKanji() },
            onToggleKana = { viewModel.toggleHideKana() },
            onToggleRussian = { viewModel.toggleHideRussian() }
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (words.isEmpty() || currentWord == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Нет карточек для повторения в выпадающем списке.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            return
        }

        // Progress Bar & Counter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Карточка ${currentIndex + 1} из ${words.size}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            LevelBadge(level = currentWord.jlptLevel)
        }

        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / words.size },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(6.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Flip Flashcard Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clickable {
                    isFlipped = !isFlipped
                    if (settings.autoSpeakOnCardFlip) {
                        val txt = if (currentWord.kanji.isNotBlank()) currentWord.kanji else currentWord.kana
                        onSpeak(txt, currentWord.russian)
                    }
                }
                .testTag("flashcard_box"),
            shape = MaterialTheme.shapes.large,
            border = if (settings.removeOutlines) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = if (settings.removeOutlines) CardDefaults.cardElevation(defaultElevation = 0.dp) else CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (rotation <= 90f) {
                    // Front Side
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            Text(
                                text = "ЛИЦЕВАЯ СТОРОНА",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        // Display depending on toggles
                        val fmtKanji = TextFormatter.formatText(currentWord.kanji, settings)
                        val fmtKana = TextFormatter.formatText(currentWord.kana, settings)
                        val fmtRussian = TextFormatter.formatText(currentWord.russian, settings)
                        val hasKanji = fmtKanji.isNotBlank()

                        if (!settings.hideKanji && hasKanji) {
                            if (settings.showFuriganaAboveKanji) {
                                Text(
                                    text = fmtKana,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = fmtKanji,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            if (!settings.showFuriganaAboveKanji && !settings.hideKana) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = fmtKana,
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (!settings.hideKana) {
                            Text(
                                text = fmtKana,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = "［Японский текст скрыт］",
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!settings.hideRussian) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = fmtRussian,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TouchApp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Нажмите для переворота",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // Back Side (Reverse Graphic Matrix to prevent mirror effect)
                    Column(
                        modifier = Modifier.graphicsLayer { rotationY = 180f },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            Text(
                                text = "ОБОРОТНАЯ СТОРОНА (ОТВЕТ)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        val backKanji = TextFormatter.formatText(currentWord.kanji, settings)
                        val backKana = TextFormatter.formatText(currentWord.kana, settings)
                        val backRussian = TextFormatter.formatText(currentWord.russian, settings)

                        if (backKanji.isNotBlank()) {
                            Text(
                                text = "Кандзи: $backKanji",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Text(
                            text = "Чтение: $backKana",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            Text(
                                text = "Перевод: $backRussian",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        if (currentWord.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Заметка: ${currentWord.notes}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Action Toolbar below card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous Card
            IconButton(
                onClick = {
                    if (currentIndex > 0) {
                        currentIndex--
                        isFlipped = false
                    }
                },
                enabled = currentIndex > 0,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("prev_card_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Предыдущее слово",
                    modifier = Modifier.size(28.dp)
                )
            }

            // Speak Audio
            IconButton(
                onClick = {
                    val txt = if (currentWord.kanji.isNotBlank()) currentWord.kanji else currentWord.kana
                    onSpeak(txt, currentWord.russian)
                },
                modifier = Modifier
                    .size(52.dp)
                    .testTag("flashcard_speak_button")
            ) {
                Icon(
                    imageVector = Icons.Default.VolumeUp,
                    contentDescription = "Произнести",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }

            // Favorite Button
            IconButton(
                onClick = { viewModel.toggleFavorite(currentWord) },
                modifier = Modifier
                    .size(52.dp)
                    .testTag("flashcard_favorite_button")
            ) {
                Icon(
                    imageVector = if (currentWord.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Избранное",
                    tint = if (currentWord.isFavorite) ToriiRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }



            // Next Card
            IconButton(
                onClick = {
                    if (currentIndex < words.size - 1) {
                        currentIndex++
                        isFlipped = false
                    }
                },
                enabled = currentIndex < words.size - 1,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("next_card_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Следующее слово",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
