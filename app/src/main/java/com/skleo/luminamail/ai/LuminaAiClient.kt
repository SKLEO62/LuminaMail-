package com.skleo.luminamail.ai

import com.skleo.luminamail.security.AiSecureConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** OpenAI-compatible chat-completions client. No message content or API key is logged. */
class LuminaAiClient(
    private val config: AiSecureConfig,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(75, TimeUnit.SECONDS)
        .build()
) {
    fun reply(history: List<ChatTurn>): String {
        require(config.endpoint.startsWith("https://", true)) { "Адрес ИИ-сервера должен использовать HTTPS" }
        require(config.model.isNotBlank()) { "Укажите модель ИИ" }
        require(history.isNotEmpty()) { "Введите сообщение" }
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", "Ты Lumina, полезный ИИ-помощник внутри почтового клиента. Отвечай по-русски, кратко и безопасно. Не утверждай, что отправила или изменила письма, если это не было выполнено приложением."))
        history.takeLast(20).forEach { turn ->
            messages.put(JSONObject().put("role", turn.role).put("content", turn.content.take(12000)))
        }
        val payload = JSONObject()
            .put("model", config.model)
            .put("messages", messages)
            .put("temperature", 0.4)
        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val requestBuilder = Request.Builder().url(config.endpoint).post(body)
            .header("Content-Type", "application/json")
        if (config.apiKey.isNotBlank()) requestBuilder.header("Authorization", "Bearer ${config.apiKey}")
        return client.newCall(requestBuilder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching { JSONObject(raw).optString("error").take(180) }.getOrDefault("")
                throw IllegalStateException("ИИ-сервис вернул HTTP ${response.code}. ${message.ifBlank { "Проверьте адрес, модель и ключ." }}")
            }
            val json = JSONObject(raw)
            val content = json.optJSONArray("choices")?.optJSONObject(0)
                ?.optJSONObject("message")?.optString("content").orEmpty().trim()
            if (content.isBlank()) throw IllegalStateException("ИИ-сервис вернул пустой ответ")
            content.take(12000)
        }
    }
}

data class ChatTurn(val role: String, val content: String) {
    init { require(role == "user" || role == "assistant") }
}
