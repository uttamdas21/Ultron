package com.ultron.assistant.data.remote

import android.util.Log
import com.ultron.assistant.data.model.Message
import com.ultron.assistant.data.model.MessageSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class GeminiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) : LLMClient {

    override val providerName: String = "Google Gemini"
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun generateResponse(
        prompt: String,
        history: List<Message>,
        systemInstruction: String,
        apiKey: String,
        modelName: String
    ): Result<LLMResponse> = withContext(Dispatchers.IO) {
        try {
            if (apiKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Gemini API key is not configured. Please add it to local.properties or settings.")
                )
            }

            val activeModel = modelName.trim().ifBlank { "gemini-2.5-flash" }
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$activeModel:generateContent?key=$apiKey"

            // Build request payload
            val contentsList = buildJsonArray {
                // Include recent history (last 6 messages)
                val recentHistory = history.takeLast(6)
                for (msg in recentHistory) {
                    val role = if (msg.sender == MessageSender.USER) "user" else "model"
                    add(buildJsonObject {
                        put("role", role)
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", msg.text) })
                        })
                    })
                }

                // Add current prompt
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", prompt) })
                    })
                })
            }

            val requestJson = buildJsonObject {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", systemInstruction) })
                    })
                })
                put("contents", contentsList)
                put("generationConfig", buildJsonObject {
                    put("temperature", 0.6)
                    put("maxOutputTokens", 800)
                })
            }

            val requestBody = requestJson.toString().toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e("GeminiClient", "API error: ${response.code} $responseBody")
                return@withContext Result.failure(
                    RuntimeException("Gemini API error ${response.code}: $responseBody")
                )
            }

            val parsedJson = json.parseToJsonElement(responseBody).jsonObject
            val candidates = parsedJson["candidates"]?.jsonArray
            val firstCandidate = candidates?.firstOrNull()?.jsonObject
            val content = firstCandidate?.get("content")?.jsonObject
            val parts = content?.get("parts")?.jsonArray
            val replyText = parts?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content ?: ""

            Result.success(LLMResponse(replyText = replyText.trim()))
        } catch (e: Exception) {
            Log.e("GeminiClient", "Execution failure", e)
            Result.failure(e)
        }
    }
}
