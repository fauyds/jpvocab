package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AppBottomNavigation
import com.example.ui.components.NavTab
import com.example.ui.screens.DictionaryScreen
import com.example.ui.screens.FlashcardScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.VocabViewModel
import com.example.util.TextToSpeechHelper

class MainActivity : ComponentActivity() {
    private var ttsHelper: TextToSpeechHelper? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ttsHelper = TextToSpeechHelper(this)

        setContent {
            val viewModel: VocabViewModel = viewModel()
            val displaySettings by viewModel.displaySettings.collectAsState()

            MyApplicationTheme(squaredUi = displaySettings.squaredUi) {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    DictionaryScreen(
                        viewModel = viewModel,
                        settings = displaySettings,
                        onSpeak = { jp, ru -> ttsHelper?.speak(jp, ru, displaySettings.speakMode.name) }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        ttsHelper?.shutdown()
        ttsHelper = null
        super.onDestroy()
    }
}
