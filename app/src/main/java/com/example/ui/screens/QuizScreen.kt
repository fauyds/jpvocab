package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LevelBadge
import com.example.ui.theme.ToriiRed
import com.example.ui.viewmodel.QuizType
import com.example.ui.viewmodel.VocabViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    viewModel: VocabViewModel,
    onSpeak: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val questions by viewModel.currentQuizQuestions.collectAsState()
    val currentIndex by viewModel.currentQuizIndex.collectAsState()
    val score by viewModel.quizScore.collectAsState()
    val isFinished by viewModel.isQuizFinished.collectAsState()

    var selectedType by remember { mutableStateOf(QuizType.JP_TO_RU) }
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }
    var isAnswerSubmitted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (questions.isEmpty()) {
            viewModel.startNewQuiz(selectedType)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .padding(bottom = 70.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Title & Quiz Type selector
        Text(
            text = "Викторина и Тренажер",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Quiz Mode Selection Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuizType.entries.forEach { type ->
                FilterChip(
                    selected = (selectedType == type),
                    onClick = {
                        selectedType = type
                        selectedOptionIndex = null
                        isAnswerSubmitted = false
                        viewModel.startNewQuiz(type)
                    },
                    label = { Text(type.title, fontSize = 11.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quiz_type_${type.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isFinished) {
            // Finished Quiz Screen
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Отлично!",
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Тест завершен!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Ваш результат: $score из ${questions.size}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            selectedOptionIndex = null
                            isAnswerSubmitted = false
                            viewModel.startNewQuiz(selectedType)
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restart_quiz_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Начать заново")
                    }
                }
            }
        } else if (questions.isNotEmpty() && currentIndex < questions.size) {
            val q = questions[currentIndex]

            // Progress Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Вопрос ${currentIndex + 1} / ${questions.size}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                LevelBadge(level = q.word.jlptLevel)
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / questions.size },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Question Box
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Как переводится / читается:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val promptText = when (q.questionType) {
                        QuizType.JP_TO_RU -> if (q.word.kanji.isNotBlank()) q.word.kanji else q.word.kana
                        QuizType.RU_TO_JP -> q.word.russian
                        QuizType.KANA_TO_KANJI -> q.word.kana
                    }

                    Text(
                        text = promptText,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (q.questionType == QuizType.JP_TO_RU && q.word.kanji.isNotBlank()) {
                        Text(
                            text = q.word.kana,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 4 Options
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                q.options.forEachIndexed { index, optionText ->
                    val isSelected = (selectedOptionIndex == index)
                    val isCorrect = (index == q.correctIndex)

                    val containerColor = when {
                        isAnswerSubmitted && isCorrect -> Color(0xFFC8E6C9)
                        isAnswerSubmitted && isSelected && !isCorrect -> Color(0xFFFFCDD2)
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    }

                    val contentColor = when {
                        isAnswerSubmitted && isCorrect -> Color(0xFF1B5E20)
                        isAnswerSubmitted && isSelected && !isCorrect -> Color(0xFFB71C1C)
                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_option_$index")
                            .clickable(enabled = !isAnswerSubmitted) {
                                selectedOptionIndex = index
                            },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = containerColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}.",
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                modifier = Modifier.width(28.dp)
                            )
                            Text(
                                text = optionText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = contentColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Submit / Next Button
            if (!isAnswerSubmitted) {
                Button(
                    onClick = {
                        if (selectedOptionIndex != null) {
                            isAnswerSubmitted = true
                        }
                    },
                    enabled = selectedOptionIndex != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_answer_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text("Проверить ответ", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        val sel = selectedOptionIndex ?: -1
                        selectedOptionIndex = null
                        isAnswerSubmitted = false
                        viewModel.submitQuizAnswer(sel)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("next_question_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text("Следующий вопрос ➔", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
