package dev.paritylens.studio

import dev.paritylens.core.Difference
import dev.paritylens.core.DiffReport
import dev.paritylens.core.Hints
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** Anthropic Messages API. Desktop only, so the key never reaches the browser. */
class AiExplainer(
    private val apiKey: String,
    val model: String = DEFAULT_MODEL,
) {
    private val http = createHttpClient()

    suspend fun explain(report: DiffReport, focus: Difference?, answerLanguage: String = "English"): Result<String> = runCatching {
        val body = buildJsonObject {
            put("model", model)
            put("max_tokens", 700)
            putJsonArray("messages") {
                addJsonObject {
                    put("role", "user")
                    put("content", Hints.promptFor(report, focus, answerLanguage))
                }
            }
        }
        val response = http.post(API_URL) {
            timeout { requestTimeoutMillis = 60_000 }
            header("x-api-key", apiKey)
            header("anthropic-version", API_VERSION)
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
        val text = response.bodyAsText()
        check(response.status.isSuccess()) { "AI request failed (${response.status.value}): ${text.take(300)}" }
        Json.parseToJsonElement(text).jsonObject.getValue("content").jsonArray
            .map { it.jsonObject }
            .filter { it["type"]?.jsonPrimitive?.content == "text" }
            .joinToString("\n") { it.getValue("text").jsonPrimitive.content }
            .trim()
    }

    fun close() = http.close()

    companion object {
        const val DEFAULT_MODEL = "claude-sonnet-5-5"
        private const val API_URL = "https://api.anthropic.com/v1/messages"
        private const val API_VERSION = "2023-06-01"

    }
}
