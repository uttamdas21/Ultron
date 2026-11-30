package com.ultron.assistant.data.remote

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class ElevenLabsClient(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
) {
    private var mediaPlayer: MediaPlayer? = null
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    // Default voice: Adam / Deep Sci-Fi Voice ID
    private val defaultVoiceId = "pNInz6obpgDQGcFmaJgB"

    suspend fun speak(
        text: String,
        apiKey: String,
        onComplete: () -> Unit = {}
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (apiKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("ElevenLabs API key is empty.")
                )
            }

            val url = "https://api.elevenlabs.io/v1/text-to-speech/$defaultVoiceId"

            val bodyJson = buildJsonObject {
                put("text", text)
                put("model_id", "eleven_multilingual_v2") // Supports English and Bengali
                put("voice_settings", buildJsonObject {
                    put("stability", 0.5)
                    put("similarity_boost", 0.8)
                })
            }

            val request = Request.Builder()
                .url(url)
                .header("xi-api-key", apiKey)
                .header("Accept", "audio/mpeg")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    RuntimeException("ElevenLabs error ${response.code}: ${response.message}")
                )
            }

            val audioBytes = response.body?.bytes()
                ?: return@withContext Result.failure(IllegalStateException("Empty audio body"))

            val tempAudioFile = File(context.cacheDir, "ultron_tts_temp.mp3")
            FileOutputStream(tempAudioFile).use { it.write(audioBytes) }

            withContext(Dispatchers.Main) {
                stop()
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(tempAudioFile.absolutePath)
                    setOnCompletionListener {
                        onComplete()
                    }
                    prepare()
                    start()
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ElevenLabsClient", "TTS playback failed", e)
            Result.failure(e)
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (_: Exception) {}
    }
}
