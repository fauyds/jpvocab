package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWordDialog(
    onDismiss: () -> Unit,
    onAddWord: (kanji: String, kana: String, russian: String, level: String, notes: String) -> Unit
) {
    var kanji by remember { mutableStateOf("") }
    var kana by remember { mutableStateOf("") }
    var russian by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("N5") }
    var notes by remember { mutableStateOf("") }

    val levels = listOf("N5", "N4", "N3", "N2", "CUSTOM")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Добавить новое слово",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = kanji,
                    onValueChange = { kanji = it },
                    label = { Text("Кандзи (например: 会う)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_word_kanji_input")
                )

                OutlinedTextField(
                    value = kana,
                    onValueChange = { kana = it },
                    label = { Text("Кана / Азбука * (например: あう)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_word_kana_input")
                )

                OutlinedTextField(
                    value = russian,
                    onValueChange = { russian = it },
                    label = { Text("Перевод на русский * (например: встречаться)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_word_russian_input")
                )

                Text(
                    text = "Уровень / Категория:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    levels.forEach { lvl ->
                        FilterChip(
                            selected = (level == lvl),
                            onClick = { level = lvl },
                            label = { Text(lvl, fontSize = 11.sp) },
                            shape = MaterialTheme.shapes.small
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Заметка / Запоминалка (опционально)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (kana.isNotBlank() && russian.isNotBlank()) {
                        onAddWord(kanji, kana, russian, level, notes)
                        onDismiss()
                    }
                },
                enabled = kana.isNotBlank() && russian.isNotBlank(),
                modifier = Modifier.testTag("save_word_button"),
                shape = MaterialTheme.shapes.small
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                Text("Отмена")
            }
        }
    )
}
