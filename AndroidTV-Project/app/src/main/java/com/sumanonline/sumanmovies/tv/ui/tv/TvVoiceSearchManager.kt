package com.sumanonline.sumanmovies.tv.ui.tv

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TvVoiceSearchState(
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val finalTranscript: String = "",
    val rmsLevel: Float = 0f,
    val errorMessage: String? = null,
    val speechRecognitionAvailable: Boolean = true,
    val needsPermission: Boolean = false
)

class TvVoiceSearchManager(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(
        TvVoiceSearchState(
            speechRecognitionAvailable = runCatching {
                SpeechRecognizer.isRecognitionAvailable(appContext)
            }.getOrDefault(false) || canUseSystemVoiceOverlay()
        )
    )
    val state: StateFlow<TvVoiceSearchState> = _state.asStateFlow()

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasMicrophoneHardware(): Boolean {
        return appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
    }

    fun isTvDevice(): Boolean {
        return appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }

    fun canUseSystemVoiceOverlay(): Boolean {
        return runCatching {
            buildSystemVoiceIntent().resolveActivity(appContext.packageManager) != null
        }.getOrDefault(false)
    }

    fun setListeningUiState(listening: Boolean) {
        _state.value = _state.value.copy(
            isListening = listening,
            errorMessage = if (listening) null else _state.value.errorMessage,
            partialTranscript = if (listening) "" else _state.value.partialTranscript,
            rmsLevel = if (listening) 0.45f else 0f
        )
    }

    private fun findPreferredVoicePackage(): String? {
        val candidates = listOf(
            "com.google.android.katniss",
            "com.google.android.googlequicksearchbox"
        )
        for (pkg in candidates) {
            val probe = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).setPackage(pkg)
            if (runCatching { probe.resolveActivity(appContext.packageManager) != null }.getOrDefault(false)) {
                return pkg
            }
        }
        return null
    }

    private fun findPreferredRecognitionService(): ComponentName? {
        val intent = Intent("android.speech.RecognitionService")
        val services = runCatching {
            appContext.packageManager.queryIntentServices(intent, 0)
        }.getOrDefault(emptyList())
        val preferred = services.firstOrNull {
            val pkg = it.serviceInfo.packageName
            pkg == "com.google.android.katniss" || pkg == "com.google.android.googlequicksearchbox"
        } ?: services.firstOrNull()
        return preferred?.serviceInfo?.let { ComponentName(it.packageName, it.name) }
    }

    fun buildSystemVoiceIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            findPreferredVoicePackage()?.let { setPackage(it) }
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak movie, series, anime or channel name")
        }
    }

    fun onPermissionDenied() {
        _state.value = _state.value.copy(
            isListening = false,
            needsPermission = false,
            errorMessage = "Microphone permission denied. Use keyboard or on-screen search instead."
        )
    }

    fun onSystemVoiceResult(transcript: String?) {
        val cleaned = transcript?.trim().orEmpty()
        if (cleaned.isNotEmpty()) {
            _state.value = _state.value.copy(
                isListening = false,
                partialTranscript = cleaned,
                finalTranscript = cleaned,
                rmsLevel = 0f,
                errorMessage = null
            )
        } else {
            _state.value = _state.value.copy(
                isListening = false,
                rmsLevel = 0f,
                errorMessage = "No speech detected. Try again or type to search."
            )
        }
    }

    fun startListening(onUseSystemOverlayFallback: () -> Unit) {
        if (!hasRecordAudioPermission()) {
            _state.value = _state.value.copy(needsPermission = true, errorMessage = null)
            return
        }

        if (isTvDevice() && findPreferredVoicePackage() != null) {
            setListeningUiState(true)
            onUseSystemOverlayFallback()
            return
        }

        val recognitionAvailable = runCatching {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        }.getOrDefault(false)

        if (!recognitionAvailable) {
            _state.value = _state.value.copy(speechRecognitionAvailable = false)
            if (canUseSystemVoiceOverlay()) {
                setListeningUiState(true)
                onUseSystemOverlayFallback()
            } else {
                _state.value = _state.value.copy(
                    isListening = false,
                    errorMessage = "Voice recognition is not available on this device."
                )
            }
            return
        }

        val runStart = {
            stopListening()
            val serviceComponent = findPreferredRecognitionService()
            val recognizer = runCatching {
                if (serviceComponent != null) {
                    SpeechRecognizer.createSpeechRecognizer(appContext, serviceComponent)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(appContext)
                }
            }.getOrNull()
            if (recognizer == null) {
                if (canUseSystemVoiceOverlay()) {
                    setListeningUiState(true)
                    onUseSystemOverlayFallback()
                } else {
                    _state.value = _state.value.copy(
                        isListening = false,
                        errorMessage = "Voice recognition unavailable."
                    )
                }
            } else {
                speechRecognizer = recognizer
                setListeningUiState(true)

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.value = _state.value.copy(
                            isListening = true,
                            partialTranscript = "",
                            errorMessage = null,
                            needsPermission = false
                        )
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _state.value = _state.value.copy(rmsLevel = normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _state.value = _state.value.copy(rmsLevel = 0f)
                    }

                    override fun onError(error: Int) {
                        val shouldFallbackToOverlay = canUseSystemVoiceOverlay() && (
                            error == SpeechRecognizer.ERROR_NO_MATCH ||
                                error == SpeechRecognizer.ERROR_AUDIO ||
                                error == SpeechRecognizer.ERROR_CLIENT ||
                                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                            )
                        if (shouldFallbackToOverlay) {
                            stopListening()
                            setListeningUiState(true)
                            onUseSystemOverlayFallback()
                            return
                        }
                        val message = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Please try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice search."
                            else -> "Voice recognition unavailable."
                        }
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsLevel = 0f,
                            errorMessage = message
                        )
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull()?.trim().orEmpty()
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsLevel = 0f,
                            partialTranscript = best,
                            finalTranscript = best,
                            errorMessage = if (best.isEmpty()) "No speech recognized." else null
                        )
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val partial = matches?.firstOrNull()?.trim().orEmpty()
                        if (partial.isNotEmpty()) {
                            _state.value = _state.value.copy(partialTranscript = partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                runCatching {
                    recognizer.startListening(buildSystemVoiceIntent())
                }.onFailure {
                    stopListening()
                    if (canUseSystemVoiceOverlay()) {
                        setListeningUiState(true)
                        onUseSystemOverlayFallback()
                    } else {
                        _state.value = _state.value.copy(
                            isListening = false,
                            errorMessage = "Voice recognition unavailable."
                        )
                    }
                }
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            runStart()
        } else {
            mainHandler.post { runStart() }
        }
    }

    fun stopListening() {
        val destroyAction = {
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
            }
            speechRecognizer = null
            _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            destroyAction()
        } else {
            mainHandler.post { destroyAction() }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null, needsPermission = false)
    }

    fun consumeFinalTranscript() {
        _state.value = _state.value.copy(finalTranscript = "")
    }
}
