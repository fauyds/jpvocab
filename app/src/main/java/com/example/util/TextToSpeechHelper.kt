package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class TextToSpeechHelper(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false
    private var pendingTranslation: String? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setLanguage(Locale.JAPANESE)
            isInitialized = true

            // Set up listener for sequential speech when "Both" is selected
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    if (utteranceId == "JpWordSpeechBoth" && !pendingTranslation.isNullOrBlank()) {
                        val textToSpeak = pendingTranslation
                        pendingTranslation = null
                        // We must speak the translation in Russian.
                        // Since onDone runs on a background thread, we can call tts? speak here
                        tts?.setLanguage(Locale("ru"))
                        tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "RuWordSpeechBoth")
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {}
                override fun onError(utteranceId: String?, errorCode: Int) {
                    super.onError(utteranceId, errorCode)
                }
            })
        } else {
            Log.e("TTS", "Initialization failed")
        }
    }

    fun speak(japaneseText: String, russianText: String, mode: String) {
        if (!isInitialized) return

        tts?.stop() // Stop any current speech
        pendingTranslation = null

        when (mode) {
            "TRANSLATION" -> {
                tts?.setLanguage(Locale("ru"))
                tts?.speak(russianText, TextToSpeech.QUEUE_FLUSH, null, "RuWordSpeech")
            }
            "BOTH" -> {
                if (japaneseText.isNotBlank() && russianText.isNotBlank()) {
                    pendingTranslation = russianText
                    tts?.setLanguage(Locale.JAPANESE)
                    tts?.speak(japaneseText, TextToSpeech.QUEUE_FLUSH, null, "JpWordSpeechBoth")
                } else if (japaneseText.isNotBlank()) {
                    tts?.setLanguage(Locale.JAPANESE)
                    tts?.speak(japaneseText, TextToSpeech.QUEUE_FLUSH, null, "JpWordSpeech")
                } else if (russianText.isNotBlank()) {
                    tts?.setLanguage(Locale("ru"))
                    tts?.speak(russianText, TextToSpeech.QUEUE_FLUSH, null, "RuWordSpeech")
                }
            }
            else -> { // JAPANESE or default
                tts?.setLanguage(Locale.JAPANESE)
                tts?.speak(japaneseText, TextToSpeech.QUEUE_FLUSH, null, "JpWordSpeech")
            }
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
