package com.aigymcoach.app.data.llm

import com.aigymcoach.app.domain.model.LlmSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class VisionNotSupportedException(message: String) : IOException(message)

class LlmApiException(message: String, val code: Int = -1) : IOException(message)

/**
 * OpenAI-compatible Chat Completions client (OpenRouter default).
 * Supports text + base64 Vision multimodal messages.
 * Strictly validates JSON responses with 1 automatic retry on schema/parse errors.
 */
class OpenRouterClient(
    private val json: Json,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun requestRawCompletion(
        settings: LlmSettings,
        systemPrompt: String,
        userPrompt: String,
        imageDataUrl: String? = null,
        temperature: Double = 0.55,
    ): String = withContext(Dispatchers.IO) {
        val apiKey = settings.apiKey.trim()
        if (apiKey.isEmpty()) {
            throw LlmApiException("API-ключ не задан в настройках")
        }

        val model = if (imageDataUrl != null) {
            settings.effectiveVisionModel
        } else {
            settings.modelId.trim()
        }
        if (model.isEmpty()) {
            throw LlmApiException("Не указан идентификатор модели")
        }

        val userContent = if (imageDataUrl != null) {
            JsonArray(
                listOf(
                    json.encodeToJsonElement(ContentPartText(text = userPrompt)),
                    json.encodeToJsonElement(
                        ContentPartImageUrl(imageUrl = ImageUrlPayload(url = imageDataUrl)),
                    ),
                ),
            )
        } else {
            JsonPrimitive(userPrompt)
        }

        val payload = ChatCompletionRequest(
            model = model,
            messages = listOf(
                ChatMessageDto(role = "system", content = JsonPrimitive(systemPrompt)),
                ChatMessageDto(role = "user", content = userContent),
            ),
            temperature = temperature,
            responseFormat = ResponseFormatDto(type = "json_object"),
        )

        val endpoint = normalizeChatEndpoint(settings.baseUrl)
        val bodyStr = json.encodeToString(ChatCompletionRequest.serializer(), payload)

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("HTTP-Referer", "https://aigymcoach.app")
            .addHeader("X-Title", "AI Gym Coach")
            .post(bodyStr.toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                if (imageDataUrl != null && looksLikeVisionUnsupported(response.code, rawBody)) {
                    throw VisionNotSupportedException(
                        "Выбранная модель не поддерживает изображения. Укажи Vision-модель в настройках."
                    )
                }
                throw LlmApiException(
                    extractErrorMessage(rawBody, response.code),
                    response.code,
                )
            }

            val parsed = json.decodeFromString(ChatCompletionResponse.serializer(), rawBody)
            val content = parsed.choices.firstOrNull()?.message?.content.orEmpty()
            if (content.isBlank()) {
                throw LlmApiException("Пустой ответ от нейросети")
            }
            content
        }
    }

    suspend inline fun <reified T> requestTypedJson(
        settings: LlmSettings,
        systemPrompt: String,
        userPrompt: String,
        imageDataUrl: String? = null,
        temperature: Double = 0.5,
        validator: (T) -> Unit = {},
    ): T {
        var lastError: Throwable? = null
        repeat(2) { attempt ->
            val effectiveUserPrompt = if (attempt == 0) {
                userPrompt
            } else {
                "$userPrompt\n\nВАЖНО: Предыдущий ответ не прошёл проверку JSON. Верни СТРОГО валидный JSON строго по схеме, без лишнего текста. Ошибка: ${lastError?.message}"
            }
            val raw = requestRawCompletion(
                settings = settings,
                systemPrompt = systemPrompt,
                userPrompt = effectiveUserPrompt,
                imageDataUrl = imageDataUrl,
                temperature = if (attempt == 0) temperature else 0.2,
            )
            val cleaned = extractJsonObject(raw)
            try {
                val decoded = jsonDecoder.decodeFromString<T>(cleaned)
                validator(decoded)
                return decoded
            } catch (e: SerializationException) {
                lastError = e
            } catch (e: IllegalArgumentException) {
                lastError = e
            }
        }
        throw LlmApiException("Не удалось разобрать JSON-ответ: ${lastError?.message}")
    }

    val jsonDecoder: Json get() = json

    fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start in 0 until end) {
            trimmed.substring(start, end + 1)
        } else {
            trimmed
        }
    }

    private fun normalizeChatEndpoint(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        return when {
            clean.endsWith("/chat/completions") -> clean
            clean.isEmpty() -> "${LlmSettings.DEFAULT_OPENROUTER_BASE_URL}/chat/completions"
            else -> "$clean/chat/completions"
        }
    }

    private fun looksLikeVisionUnsupported(code: Int, body: String): Boolean {
        val lower = body.lowercase()
        val keywords = listOf("image", "vision", "multimodal", "content type", "not support", "unsupported")
        return code in listOf(400, 404, 415, 422) && keywords.any { lower.contains(it) }
    }

    private fun extractErrorMessage(body: String, code: Int): String {
        val short = body.replace("\n", " ").take(180)
        return when (code) {
            401 -> "Неверный API-ключ"
            402 -> "Недостаточно средств на балансе провайдера"
            404 -> "Модель или адрес API не найдены"
            429 -> "Превышен лимит запросов, попробуй позже"
            else -> "Ошибка сервера $code: $short"
        }
    }
}
