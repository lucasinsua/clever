package com.clever.api

import com.clever.config.AnthropicConfig
import com.clever.data.model.ConversationMessage
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class AnthropicApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val jsonMediaType = "application/json".toMediaType()

    suspend fun complete(
        systemPrompt: String? = null,
        userPrompt: String,
        maxTokens: Int = AnthropicConfig.MAX_TOKENS
    ): String = withContext(Dispatchers.IO) {
        val messages = listOf(ApiMessage("user", userPrompt))
        makeRequest(systemPrompt, messages, maxTokens)
    }

    suspend fun completeWithHistory(
        systemPrompt: String,
        history: List<ConversationMessage>,
        userMessage: String,
        maxTokens: Int = AnthropicConfig.MAX_TOKENS
    ): String = withContext(Dispatchers.IO) {
        val messages = history.map { ApiMessage(it.role, it.content) } +
            ApiMessage("user", userMessage)
        makeRequest(systemPrompt, messages, maxTokens)
    }

    private fun makeRequest(
        systemPrompt: String?,
        messages: List<ApiMessage>,
        maxTokens: Int
    ): String {
        val body = ApiRequest(
            model = AnthropicConfig.MODEL,
            maxTokens = maxTokens,
            system = systemPrompt,
            messages = messages
        )

        val request = Request.Builder()
            .url("${AnthropicConfig.BASE_URL}/v1/messages")
            .addHeader("x-api-key", AnthropicConfig.API_KEY)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("content-type", "application/json")
            .post(gson.toJson(body).toRequestBody(jsonMediaType))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string() ?: throw Exception("Empty response")

        if (!response.isSuccessful) {
            throw Exception("Anthropic API error ${response.code}: $responseBody")
        }

        val apiResponse = gson.fromJson(responseBody, ApiResponse::class.java)
        return apiResponse.content.firstOrNull()?.text ?: ""
    }

    private data class ApiRequest(
        val model: String,
        @SerializedName("max_tokens") val maxTokens: Int,
        val system: String?,
        val messages: List<ApiMessage>
    )

    private data class ApiMessage(
        val role: String,
        val content: String
    )

    private data class ApiResponse(
        val content: List<ContentBlock>
    )

    private data class ContentBlock(
        val type: String,
        val text: String?
    )
}
