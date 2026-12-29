package com.sumanonline.sumanmovies.data.remote.aivideo

import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed class AiVideoEvent {
    object Joining : AiVideoEvent()
    data class Waiting(val rank: Int?, val etaSeconds: Int?) : AiVideoEvent()
    data class Generating(val message: String) : AiVideoEvent()
    data class Completed(val videoUrl: String) : AiVideoEvent()
    data class Failed(val message: String) : AiVideoEvent()
}

data class AiVideoRequest(
    val prompt: String,
    val imagePath: String? = null,
    val imageName: String? = null,
    val height: Int = 1472,
    val width: Int = 832,
    val durationSeconds: Float = 2.0f,
    val seed: Long = 42L,
    val decoder: String = "conv",
    val autoLength: Boolean = false,
    val randomizeSeed: Boolean = true,
    val enhancePrompt: Boolean = true
)

class AiVideoGeneratorClient(
    sharedClient: OkHttpClient? = null
) {
    private val http: OkHttpClient = (sharedClient?.newBuilder() ?: OkHttpClient.Builder())
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(240, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val configuredBaseUrl: String
        get() = ProviderDomainManager.getBaseUrl("AIVideoGenerator").trimEnd('/')

    suspend fun resolveBaseUrl(): String {
        val current = configuredBaseUrl
        if (current.isNotBlank()) return current
        ProviderDomainManager.syncIfNeeded(force = true)
        return configuredBaseUrl
    }

    suspend fun uploadImage(
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): String? = withContext(Dispatchers.IO) {
        val base = resolveBaseUrl()
        if (base.isBlank()) return@withContext null
        val safeMime = mimeType.ifBlank { "image/jpeg" }
        val safeName = fileName.ifBlank { "input.jpg" }
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "files",
                safeName,
                bytes.toRequestBody(safeMime.toMediaType())
            )
            .build()
        val req = Request.Builder()
            .url("$base/gradio_api/upload")
            .header("User-Agent", "SumanMovies/1.0")
            .post(body)
            .build()
        runCatching {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                val arr = JSONArray(raw)
                arr.optString(0).trim().takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private fun absoluteUrl(raw: String, base: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("/") -> "$base$trimmed"
            else -> "$base/gradio_api/file=$trimmed"
        }
    }

    private fun extractVideoUrl(outputObj: JSONObject?, base: String): String? {
        val dataArr = outputObj?.optJSONArray("data") ?: return null
        if (dataArr.length() == 0) return null
        val first = dataArr.opt(0) ?: return null
        return when (first) {
            is JSONObject -> {
                val videoObj = first.optJSONObject("video")
                val rawUrl = videoObj?.optString("url").orEmpty()
                    .ifBlank { first.optString("url") }
                    .ifBlank { videoObj?.optString("path").orEmpty() }
                    .ifBlank { first.optString("path") }
                rawUrl.takeIf { it.isNotBlank() && it != "null" }?.let { absoluteUrl(it, base) }
            }
            is String -> first.takeIf { it.isNotBlank() && it != "null" }?.let { absoluteUrl(it, base) }
            else -> null
        }
    }

    suspend fun generateVideo(
        request: AiVideoRequest,
        onEvent: (AiVideoEvent) -> Unit
    ) = withContext(Dispatchers.IO) {
        val base = resolveBaseUrl()
        if (base.isBlank()) {
            onEvent(AiVideoEvent.Failed("AIVideoGenerator URL is not configured on the backend API."))
            return@withContext
        }
        val sessionHash = UUID.randomUUID().toString().replace("-", "").take(12)
        val imageParam: Any = if (!request.imagePath.isNullOrBlank()) {
            val fileUrl = "$base/gradio_api/file=${request.imagePath}"
            JSONObject().apply {
                put("path", request.imagePath)
                put("url", fileUrl)
                put("orig_name", request.imageName ?: "input.jpg")
                put("meta", JSONObject().put("_type", "gradio.FileData"))
            }
        } else {
            JSONObject.NULL
        }

        val dataArray = JSONArray().apply {
            put(request.prompt.trim())
            put(imageParam)
            put(request.height)
            put(request.width)
            put(request.durationSeconds.toDouble())
            put(request.seed.toDouble())
            put(request.decoder)
            put(request.autoLength)
            put(request.randomizeSeed)
            put(request.enhancePrompt)
        }

        val joinPayload = JSONObject().apply {
            put("data", dataArray)
            put("event_data", JSONObject.NULL)
            put("fn_index", 2)
            put("session_hash", sessionHash)
        }

        onEvent(AiVideoEvent.Joining)
        val joinReq = Request.Builder()
            .url("$base/gradio_api/queue/join")
            .header("User-Agent", "SumanMovies/1.0")
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .post(joinPayload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val joined = runCatching {
            http.newCall(joinReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errBody = resp.body?.string().orEmpty().take(200)
                    onEvent(AiVideoEvent.Failed("Queue join failed (HTTP ${resp.code}): ${errBody.ifBlank { resp.message }}"))
                    false
                } else {
                    true
                }
            }
        }.getOrElse { e ->
            onEvent(AiVideoEvent.Failed(e.message ?: "Failed to connect to AI Video Generator"))
            false
        }
        if (!joined) return@withContext

        val sseReq = Request.Builder()
            .url("$base/gradio_api/queue/data?session_hash=$sessionHash")
            .header("User-Agent", "SumanMovies/1.0")
            .header("Accept", "text/event-stream")
            .get()
            .build()

        runCatching {
            http.newCall(sseReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    onEvent(AiVideoEvent.Failed("Stream failed (HTTP ${resp.code})"))
                    return@use
                }
                val stream = resp.body?.byteStream() ?: run {
                    onEvent(AiVideoEvent.Failed("Empty response stream"))
                    return@use
                }
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val payload = line.removePrefix("data:").trim()
                        if (payload.isBlank()) continue
                        val obj = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                        when (obj.optString("msg")) {
                            "estimation" -> {
                                val rank = if (obj.has("rank") && !obj.isNull("rank")) obj.optInt("rank") + 1 else null
                                val eta = if (obj.has("rank_eta") && !obj.isNull("rank_eta")) obj.optDouble("rank_eta").toInt().coerceAtLeast(1) else null
                                onEvent(AiVideoEvent.Waiting(rank, eta))
                            }
                            "process_starts" -> {
                                onEvent(AiVideoEvent.Generating("Generating video & audio..."))
                            }
                            "process_generating", "progress" -> {
                                val progressArr = obj.optJSONArray("progress_data")
                                val desc = progressArr?.optJSONObject(0)?.optString("desc").orEmpty()
                                onEvent(AiVideoEvent.Generating(desc.ifBlank { "Rendering frames..." }))
                            }
                            "process_completed" -> {
                                val success = obj.optBoolean("success", false)
                                val output = obj.optJSONObject("output")
                                if (!success) {
                                    val errMsg = output?.optString("error").orEmpty()
                                        .ifBlank { output?.optString("title").orEmpty() }
                                        .ifBlank { "Generation failed or ZeroGPU quota exceeded. Please try again later." }
                                    onEvent(AiVideoEvent.Failed(errMsg))
                                } else {
                                    val videoUrl = extractVideoUrl(output, base)
                                    if (videoUrl != null) {
                                        onEvent(AiVideoEvent.Completed(videoUrl))
                                    } else {
                                        onEvent(AiVideoEvent.Failed("Completed but no video URL was returned."))
                                    }
                                }
                                return@use
                            }
                            "close_stream" -> {
                                return@use
                            }
                            "unexpected_error" -> {
                                val err = obj.optString("message").ifBlank { "Server returned an unexpected error." }
                                onEvent(AiVideoEvent.Failed(err))
                                return@use
                            }
                        }
                    }
                }
            }
        }.onFailure { e ->
            currentCoroutineContext().ensureActive()
            onEvent(AiVideoEvent.Failed(e.message ?: "Connection lost while generating video"))
        }
    }

    fun buildDownloadClient(): OkHttpClient = http
}
