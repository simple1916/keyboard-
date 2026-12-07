package com.example.ime

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.example.model.KeyboardLanguage

enum class VoiceRecognitionLang(
    val code: String,
    val label: String,
    val bcp47: String
) {
    AMHARIC("am", "አማርኛ", "am-ET"),
    AFAN_OROMO("om", "Afaan Oromoo", "om-ET"),
    ENGLISH("en", "English", "en-US");

    companion object {
        fun fromKeyboardLanguage(lang: KeyboardLanguage): VoiceRecognitionLang = when (lang) {
            KeyboardLanguage.AMHARIC_PHONETIC, KeyboardLanguage.AMHARIC_FIDEL -> AMHARIC
            KeyboardLanguage.AFAN_OROMO -> AFAN_OROMO
            KeyboardLanguage.ENGLISH -> ENGLISH
        }
    }
}

class VoiceSpeechManager(
    private val context: Context,
    private val onStateChanged: (isListening: Boolean, partialText: String, error: String?, rmsLevel: Float) -> Unit,
    private val onFinalTranscript: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var isActiveListening = false
    private var manualStopRequested = false
    private var lastPartial = ""
    private var currentRms = 0f

    fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(lang: VoiceRecognitionLang) {
        if (!hasRecordAudioPermission()) {
            onStateChanged(false, "", "የማይክሮፎን ፈቃድ ያስፈልጋል", 0f)
            return
        }
        if (!isAvailable()) {
            onStateChanged(false, "", "በዚህ ስልክ ላይ የድምጽ ወደ ጽሑፍ አገልግሎት (Google Speech) አልተገኘም", 0f)
            return
        }

        stopInternal(notify = false)
        manualStopRequested = false
        lastPartial = ""
        currentRms = 0f

        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (sr == null) {
            onStateChanged(false, "", "የድምጽ አንባቢው መጀመር አልቻለም", 0f)
            return
        }
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isActiveListening = true
                onStateChanged(true, "", null, 0.2f)
            }

            override fun onBeginningOfSpeech() {
                isActiveListening = true
                onStateChanged(true, lastPartial, null, 0.45f)
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (isActiveListening) {
                    currentRms = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                    onStateChanged(true, lastPartial, null, currentRms)
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                isActiveListening = false
                onStateChanged(false, lastPartial, null, 0f)
            }

            override fun onError(error: Int) {
                isActiveListening = false
                if (manualStopRequested && error == SpeechRecognizer.ERROR_CLIENT) {
                    manualStopRequested = false
                    onStateChanged(false, "", null, 0f)
                    return
                }
                val message = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "የማይክሮፎን ድምጽ ችግር ተከስቷል"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ለድምጽ ትርጉም ኢንተርኔት ያስፈልጋል"
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "ምንም ንግግር አልተሰማም፤ እንደገና ይሞክሩ"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "የማይክሮፎን ፈቃድ ያስፈልጋል"
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                        "የ«${lang.label}» ድምጽ አንባቢ በስልኩ ላይ አልተጫነም፤ ኢንተርኔት ወይም ሌላ ቋንቋ ይሞክሩ"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "የድምጽ አንባቢው ተጠምዷል፤ ትንሽ ቆይተው ይሞክሩ"
                    else -> "የድምጽ ወደ ጽሑፍ ስህተት ($error)"
                }
                onStateChanged(false, lastPartial, message, 0f)
            }

            override fun onResults(results: Bundle?) {
                isActiveListening = false
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                val textToCommit = spoken.ifBlank { lastPartial.trim() }
                lastPartial = ""
                onStateChanged(false, "", null, 0f)
                if (textToCommit.isNotBlank()) {
                    onFinalTranscript(textToCommit)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    lastPartial = partial
                    onStateChanged(isActiveListening, partial, null, currentRms)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.bcp47)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang.bcp47)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }

        isActiveListening = true
        onStateChanged(true, "", null, 0.15f)
        runCatching {
            sr.startListening(intent)
        }.onFailure {
            isActiveListening = false
            onStateChanged(false, "", "የድምጽ አንባቢው መጀመር አልቻለም", 0f)
        }
    }

    fun stopListening() {
        manualStopRequested = true
        runCatching { recognizer?.stopListening() }
        isActiveListening = false
        onStateChanged(false, lastPartial, null, 0f)
    }

    private fun stopInternal(notify: Boolean) {
        manualStopRequested = true
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
        isActiveListening = false
        if (notify) {
            onStateChanged(false, "", null, 0f)
        }
    }

    fun destroy() {
        stopInternal(notify = false)
    }
}
