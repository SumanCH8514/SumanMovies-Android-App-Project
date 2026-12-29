package com.sumanonline.sumanmovies.ui.screens.downloader

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.remote.aivideo.AiVideoEvent
import com.sumanonline.sumanmovies.data.remote.aivideo.AiVideoGeneratorClient
import com.sumanonline.sumanmovies.data.remote.aivideo.AiVideoRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

enum class AiVideoMode(val label: String) {
    TEXT_TO_VIDEO("Text to Video"),
    IMAGE_TO_VIDEO("Image to Video")
}

enum class AiVideoAspect(val label: String, val width: Int, val height: Int) {
    PORTRAIT("9:16", 832, 1472),
    LANDSCAPE("16:9", 1472, 832),
    SQUARE("1:1", 1024, 1024)
}

data class AiVideoGeneratorUiState(
    val mode: AiVideoMode = AiVideoMode.TEXT_TO_VIDEO,
    val prompt: String = "",
    val selectedImageUri: Uri? = null,
    val selectedImageName: String? = null,
    val aspect: AiVideoAspect = AiVideoAspect.PORTRAIT,
    val durationSeconds: Float = 2.0f,
    val autoLength: Boolean = false,
    val enhancePrompt: Boolean = true,
    val decoder: String = "conv",
    val randomizeSeed: Boolean = true,
    val seedText: String = "42",
    val isGenerating: Boolean = false,
    val statusText: String = "",
    val queuePosition: Int? = null,
    val etaSeconds: Int? = null,
    val elapsedSeconds: Int = 0,
    val resultVideoUrl: String? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val saveMessage: String? = null
)

class AiVideoGeneratorViewModel(application: Application) : AndroidViewModel(application) {
    private val client = AiVideoGeneratorClient()
    private val _uiState = MutableStateFlow(AiVideoGeneratorUiState())
    val uiState: StateFlow<AiVideoGeneratorUiState> = _uiState.asStateFlow()

    private var generateJob: Job? = null
    private var timerJob: Job? = null

    fun setMode(mode: AiVideoMode) {
        _uiState.update { it.copy(mode = mode, errorMessage = null) }
    }

    fun updatePrompt(value: String) {
        _uiState.update { it.copy(prompt = value, errorMessage = null) }
    }

    fun setImage(uri: Uri?) {
        if (uri == null) {
            _uiState.update { it.copy(selectedImageUri = null, selectedImageName = null) }
            return
        }
        val name = resolveDisplayName(getApplication(), uri) ?: "input_image.jpg"
        _uiState.update {
            it.copy(
                selectedImageUri = uri,
                selectedImageName = name,
                mode = AiVideoMode.IMAGE_TO_VIDEO,
                errorMessage = null
            )
        }
    }

    fun setAspect(aspect: AiVideoAspect) {
        _uiState.update { it.copy(aspect = aspect) }
    }

    fun setDuration(seconds: Float) {
        val snapped = (seconds * 2f).toInt() / 2f
        _uiState.update { it.copy(durationSeconds = snapped.coerceIn(1.0f, 5.0f)) }
    }

    fun setAutoLength(enabled: Boolean) {
        _uiState.update { it.copy(autoLength = enabled) }
    }

    fun setEnhancePrompt(enabled: Boolean) {
        _uiState.update { it.copy(enhancePrompt = enabled) }
    }

    fun setDecoder(decoder: String) {
        _uiState.update { it.copy(decoder = decoder) }
    }

    fun setRandomizeSeed(enabled: Boolean) {
        _uiState.update { it.copy(randomizeSeed = enabled) }
    }

    fun updateSeedText(value: String) {
        val digits = value.filter { it.isDigit() }.take(10)
        _uiState.update { it.copy(seedText = digits) }
    }

    fun clearSaveMessage() {
        _uiState.update { it.copy(saveMessage = null) }
    }

    fun generate() {
        val st = _uiState.value
        if (st.isGenerating) return
        val cleanPrompt = st.prompt.trim()
        if (cleanPrompt.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter a prompt describing the video.") }
            return
        }
        if (st.mode == AiVideoMode.IMAGE_TO_VIDEO && st.selectedImageUri == null) {
            _uiState.update { it.copy(errorMessage = "Please upload an image for Image-to-Video mode.") }
            return
        }

        generateJob?.cancel()
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                isGenerating = true,
                statusText = if (st.mode == AiVideoMode.IMAGE_TO_VIDEO) "Uploading image..." else "Connecting to queue...",
                queuePosition = null,
                etaSeconds = null,
                elapsedSeconds = 0,
                resultVideoUrl = null,
                errorMessage = null,
                saveMessage = null
            )
        }

        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }

        generateJob = viewModelScope.launch {
            val app = getApplication<Application>()
            var uploadedPath: String? = null
            var uploadedName: String? = null
            if (st.mode == AiVideoMode.IMAGE_TO_VIDEO && st.selectedImageUri != null) {
                val uploadData = withContext(Dispatchers.IO) {
                    runCatching {
                        val mime = app.contentResolver.getType(st.selectedImageUri) ?: "image/jpeg"
                        val bytes = app.contentResolver.openInputStream(st.selectedImageUri)?.use { it.readBytes() }
                        if (bytes != null) Triple(bytes, st.selectedImageName ?: "input.jpg", mime) else null
                    }.getOrNull()
                }
                if (uploadData == null) {
                    stopTimer()
                    _uiState.update {
                        it.copy(isGenerating = false, errorMessage = "Failed to read the selected image.")
                    }
                    return@launch
                }
                uploadedName = uploadData.second
                uploadedPath = client.uploadImage(uploadData.first, uploadData.second, uploadData.third)
                if (uploadedPath.isNullOrBlank()) {
                    stopTimer()
                    _uiState.update {
                        it.copy(isGenerating = false, errorMessage = "Failed to upload image. Check network or API URL.")
                    }
                    return@launch
                }
            }

            val seedVal = st.seedText.toLongOrNull()?.coerceIn(0L, 2147483647L) ?: 42L
            client.generateVideo(
                AiVideoRequest(
                    prompt = cleanPrompt,
                    imagePath = uploadedPath,
                    imageName = uploadedName,
                    height = st.aspect.height,
                    width = st.aspect.width,
                    durationSeconds = st.durationSeconds,
                    seed = seedVal,
                    decoder = st.decoder,
                    autoLength = st.autoLength,
                    randomizeSeed = st.randomizeSeed,
                    enhancePrompt = st.enhancePrompt
                )
            ) { event ->
                when (event) {
                    AiVideoEvent.Joining -> {
                        _uiState.update { it.copy(statusText = "Joining generation queue...") }
                    }
                    is AiVideoEvent.Waiting -> {
                        val msg = if (event.rank != null) "In queue · Position #${event.rank}" else "Waiting in queue..."
                        _uiState.update {
                            it.copy(
                                statusText = msg,
                                queuePosition = event.rank,
                                etaSeconds = event.etaSeconds
                            )
                        }
                    }
                    is AiVideoEvent.Generating -> {
                        _uiState.update {
                            it.copy(
                                statusText = event.message,
                                queuePosition = null
                            )
                        }
                    }
                    is AiVideoEvent.Completed -> {
                        stopTimer()
                        _uiState.update {
                            it.copy(
                                isGenerating = false,
                                statusText = "Completed",
                                resultVideoUrl = event.videoUrl,
                                queuePosition = null,
                                etaSeconds = null
                            )
                        }
                    }
                    is AiVideoEvent.Failed -> {
                        stopTimer()
                        _uiState.update {
                            it.copy(
                                isGenerating = false,
                                statusText = "",
                                queuePosition = null,
                                etaSeconds = null,
                                errorMessage = event.message
                            )
                        }
                    }
                }
            }
            stopTimer()
        }
    }

    fun cancelGeneration() {
        generateJob?.cancel()
        generateJob = null
        stopTimer()
        _uiState.update {
            it.copy(
                isGenerating = false,
                statusText = "",
                queuePosition = null,
                etaSeconds = null
            )
        }
    }

    fun saveVideoToGallery(context: Context) {
        val url = _uiState.value.resultVideoUrl ?: return
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, saveMessage = null) }
        viewModelScope.launch {
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = "SumanMovies_AI_${System.currentTimeMillis()}.mp4"
                    val req = Request.Builder().url(url).header("User-Agent", "SumanMovies/1.0").build()
                    client.buildDownloadClient().newCall(req).execute().use { resp ->
                        check(resp.isSuccessful) { "Download failed (HTTP ${resp.code})" }
                        val body = checkNotNull(resp.body) { "Empty video body" }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val values = ContentValues().apply {
                                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/SumanMovies")
                                put(MediaStore.Video.Media.IS_PENDING, 1)
                            }
                            val resolver = context.contentResolver
                            val uri = checkNotNull(resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values))
                            resolver.openOutputStream(uri)?.use { out ->
                                body.byteStream().copyTo(out)
                            } ?: error("Cannot write to gallery")
                            values.clear()
                            values.put(MediaStore.Video.Media.IS_PENDING, 0)
                            resolver.update(uri, values, null, null)
                        } else {
                            val dir = File(
                                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                                "SumanMovies"
                            )
                            dir.mkdirs()
                            val dest = File(dir, fileName)
                            dest.outputStream().use { out ->
                                body.byteStream().copyTo(out)
                            }
                        }
                    }
                    "Saved to Movies/SumanMovies"
                }.getOrElse { e ->
                    "Save failed: ${e.message ?: "unknown error"}"
                }
            }
            _uiState.update { it.copy(isSaving = false, saveMessage = message) }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    override fun onCleared() {
        super.onCleared()
        generateJob?.cancel()
        timerJob?.cancel()
    }
}
