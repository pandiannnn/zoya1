package com.example.data.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.domain.model.AppLanguage
import com.example.domain.model.VoiceGender
import com.example.domain.model.VoiceOrbState
import com.example.domain.model.VoiceStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Manages real Android SpeechRecognizer and TextToSpeech with honest capability reporting,
 * RMS audio amplitude for the animated circular visualizer, interruption support, and
 * optional foreground wake-phrase detection ("Hey ZOYA").
 */
class VoiceEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var ttsReady = false

    private val _orbState = MutableStateFlow(VoiceOrbState.IDLE)
    val orbState: StateFlow<VoiceOrbState> = _orbState.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceStatusMessage = MutableStateFlow("Ready for voice or text")
    val voiceStatusMessage: StateFlow<String> = _voiceStatusMessage.asStateFlow()

    private val _ttsAvailable = MutableStateFlow(false)
    val ttsAvailable: StateFlow<Boolean> = _ttsAvailable.asStateFlow()

    private val _availableVoiceCount = MutableStateFlow(0)
    val availableVoiceCount: StateFlow<Int> = _availableVoiceCount.asStateFlow()

    private val _speechRecognitionAvailable = MutableStateFlow(false)
    val speechRecognitionAvailable: StateFlow<Boolean> = _speechRecognitionAvailable.asStateFlow()

    private var onFinalTranscript: ((String) -> Unit)? = null
    private var activeWakeLoop = false
    private var currentLanguage: AppLanguage = AppLanguage.ENGLISH

    init {
        _speechRecognitionAvailable.value = SpeechRecognizer.isRecognitionAvailable(context)
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                _ttsAvailable.value = ttsReady
                if (ttsReady) {
                    val count = try { tts?.voices?.size ?: 0 } catch (_: Exception) { 0 }
                    _availableVoiceCount.value = count
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _orbState.value = VoiceOrbState.SPEAKING
                            _voiceStatusMessage.value = "Speaking..."
                        }

                        override fun onDone(utteranceId: String?) {
                            if (_orbState.value == VoiceOrbState.SPEAKING) {
                                _orbState.value = VoiceOrbState.IDLE
                                _voiceStatusMessage.value = "Ready"
                            }
                        }

                        override fun onStop(utteranceId: String?, interrupted: Boolean) {
                            if (_orbState.value == VoiceOrbState.SPEAKING) {
                                _orbState.value = VoiceOrbState.IDLE
                                _voiceStatusMessage.value = if (interrupted) "Voice interrupted" else "Ready"
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _orbState.value = VoiceOrbState.ERROR
                            _voiceStatusMessage.value = "Voice playback unavailable on this device."
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _orbState.value = VoiceOrbState.ERROR
                            _voiceStatusMessage.value = "Voice playback unavailable on this device."
                        }
                    })
                } else {
                    _voiceStatusMessage.value = "Device TTS engine unavailable."
                }
            }
        } catch (_: Exception) {
            _ttsAvailable.value = false
            _voiceStatusMessage.value = "TTS initialization failed on this device."
        }
    }

    fun startListening(
        language: AppLanguage,
        wakePhraseMode: Boolean = false,
        onResult: (String) -> Unit,
    ) {
        if (!_speechRecognitionAvailable.value) {
            _orbState.value = VoiceOrbState.ERROR
            _voiceStatusMessage.value = "Speech recognition service is not installed on this device. Use manual text input."
            return
        }
        stopSpeaking()
        onFinalTranscript = onResult
        activeWakeLoop = wakePhraseMode
        currentLanguage = language
        _partialTranscript.value = ""

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _orbState.value = VoiceOrbState.LISTENING
                        _voiceStatusMessage.value = if (wakePhraseMode) "Listening for \"Hey ZOYA\"..." else "Listening..."
                    }

                    override fun onBeginningOfSpeech() {
                        _orbState.value = VoiceOrbState.LISTENING
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _rmsLevel.value = 0f
                        _orbState.value = VoiceOrbState.THINKING
                        _voiceStatusMessage.value = "Processing speech..."
                    }

                    override fun onError(error: Int) {
                        _rmsLevel.value = 0f
                        if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                            try {
                                speechRecognizer?.destroy()
                            } catch (_: Exception) {
                            }
                            speechRecognizer = null
                        }
                        if (activeWakeLoop && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                            _orbState.value = VoiceOrbState.IDLE
                            _voiceStatusMessage.value = "Waiting for \"Hey ZOYA\" (tap mic anytime)"
                            return
                        }
                        _orbState.value = VoiceOrbState.ERROR
                        _voiceStatusMessage.value = mapSpeechError(error)
                    }

                    override fun onResults(results: Bundle?) {
                        _rmsLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty().trim()
                        _partialTranscript.value = ""
                        if (text.isNotBlank()) {
                            if (activeWakeLoop) {
                                val lower = text.lowercase()
                                val wakeIdx = lower.indexOf("hey zoya").takeIf { it >= 0 }
                                    ?: lower.indexOf("zoya").takeIf { it >= 0 }
                                if (wakeIdx != null) {
                                    val phraseLen = if (lower.startsWith("hey zoya", wakeIdx)) 8 else 4
                                    val stripped = text
                                        .substring((wakeIdx + phraseLen).coerceAtMost(text.length))
                                        .trimStart(',', '.', '!', '?', ':', ';', '-', ' ')
                                        .trim()
                                    _orbState.value = VoiceOrbState.IDLE
                                    _voiceStatusMessage.value = "Wake phrase detected!"
                                    onFinalTranscript?.invoke(stripped.ifBlank { "Hello ZOYA" })
                                } else {
                                    _orbState.value = VoiceOrbState.IDLE
                                    _voiceStatusMessage.value = "Say \"Hey ZOYA\" or tap the mic"
                                }
                            } else {
                                _orbState.value = VoiceOrbState.IDLE
                                _voiceStatusMessage.value = "Heard: $text"
                                onFinalTranscript?.invoke(text)
                            }
                        } else {
                            _orbState.value = VoiceOrbState.IDLE
                            _voiceStatusMessage.value = "No speech detected. Try again."
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        _partialTranscript.value = partial
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            _orbState.value = VoiceOrbState.ERROR
            _voiceStatusMessage.value = "Could not start microphone listening."
        }
    }

    fun stopListening() {
        activeWakeLoop = false
        _rmsLevel.value = 0f
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        if (_orbState.value == VoiceOrbState.LISTENING) {
            _orbState.value = VoiceOrbState.IDLE
            _voiceStatusMessage.value = "Ready"
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        voiceStyle: VoiceStyle,
        speed: Float,
        pitch: Float,
    ) {
        val engine = tts
        if (!ttsReady || engine == null) {
            _voiceStatusMessage.value = "TTS voice engine is unavailable on this device."
            return
        }
        stopListening()
        val locale = Locale.forLanguageTag(language.localeTag)
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }

        selectBestMatchingVoice(engine, locale, voiceStyle.gender)?.let { selected ->
            try { engine.voice = selected } catch (_: Exception) { }
        }

        engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
        engine.setSpeechRate(speed.coerceIn(0.6f, 1.6f))
        val cleanText = text.replace("[Sample AI Response — Firebase Required for Live Gemini]", "").trim()
        val utteranceId = UUID.randomUUID().toString()
        engine.speak(cleanText.take(1200), TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        if (_orbState.value == VoiceOrbState.SPEAKING) {
            _orbState.value = VoiceOrbState.IDLE
            _voiceStatusMessage.value = "Voice interrupted"
        }
    }

    fun setThinking() {
        _orbState.value = VoiceOrbState.THINKING
        _voiceStatusMessage.value = "Thinking..."
    }

    fun setIdle(message: String = "Ready") {
        _orbState.value = VoiceOrbState.IDLE
        _voiceStatusMessage.value = message
    }

    fun hasNativeVoiceForLanguage(language: AppLanguage): Boolean {
        val engine = tts ?: return false
        if (!ttsReady) return false
        return try {
            val target = Locale.forLanguageTag(language.localeTag)
            engine.voices?.any { it.locale.language == target.language } == true
        } catch (_: Exception) {
            false
        }
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (_: Exception) {
        }
    }

    private fun selectBestMatchingVoice(engine: TextToSpeech, locale: Locale, gender: VoiceGender): Voice? {
        return try {
            val voices = engine.voices.orEmpty()
            val byLang = voices.filter { it.locale.language == locale.language }
            val candidates = if (byLang.isNotEmpty()) byLang else voices.toList()
            candidates.firstOrNull { v ->
                val name = v.name.lowercase(Locale.ROOT)
                when (gender) {
                    VoiceGender.FEMALE -> "female" in name || "sfg" in name || "tpd" in name
                    VoiceGender.MALE -> "female" !in name && ("male" in name || "iom" in name || "iob" in name)
                }
            } ?: candidates.firstOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private fun mapSpeechError(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio recording error."
        SpeechRecognizer.ERROR_CLIENT -> "Speech client cancelled."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network unavailable for speech recognition."
        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Please try speaking clearly or type instead."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Wait a moment."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Tap the mic to try again."
        else -> "Speech recognition unavailable. Use manual text input."
    }
}
