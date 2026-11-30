package com.ultron.assistant.data.remote

import android.util.Log
import com.ultron.assistant.data.model.Message
import com.ultron.assistant.data.model.MessageSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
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

class GroqClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) : LLMClient {

    override val providerName: String = "Groq Llama 3"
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
                    IllegalStateException("Groq API key is not configured. Please add it to local.properties or settings.")
                )
            }

            val url = "https://api.groq.com/openai/v1/chat/completions"
            val activeModel = modelName.trim().ifBlank { "llama-3.1-8b-instant" }

            val messagesArray = buildJsonArray {
                // System instruction
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemInstruction)
                })

                // History
                for (msg in history.takeLast(6)) {
                    val role = if (msg.sender == MessageSender.USER) "user" else "assistant"
                    add(buildJsonObject {
                        put("role", role)
                        put("content", msg.text)
                    })
                }

                // New Prompt
                add(buildJsonObject {
                    put("role", "user")
                    put("content", prompt)
                })
            }

            val requestJson = buildJsonObject {
                put("model", activeModel)
                put("messages", messagesArray)
                put("temperature", 0.6)
                put("max_tokens", 800)
            }

            val requestBody = requestJson.toString().toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $apiKey")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e("GroqClient", "Groq API error: ${response.code} $responseBody")
                return@withContext Result.failure(
                    RuntimeException("Groq API error ${response.code}: $responseBody")
                )
            }

            val parsedJson = json.parseToJsonElement(responseBody).jsonObject
            val choices = parsedJson["choices"]?.jsonArray
            val firstChoice = choices?.firstOrNull()?.jsonObject
            val messageObj = firstChoice?.get("message")?.jsonObject
            val replyText = messageObj?.get("content")?.jsonPrimitive?.content ?: ""

            Result.success(LLMResponse(replyText = replyText.trim()))
        } catch (e: Exception) {
            Log.e("GroqClient", "Execution failure", e)
            Result.failure(e)
        }
    }
}
