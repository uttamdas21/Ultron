package com.ultron.assistant.data.remote

import com.ultron.assistant.data.model.Message

data class LLMResponse(
    val replyText: String,
    val rawActionJson: String? = null
)

interface LLMClient {
    val providerName: String
    suspend fun generateResponse(
        prompt: String,
        history: List<Message>,
        systemInstruction: String,
        apiKey: String,
        modelName: String = ""
    ): Result<LLMResponse>
}
