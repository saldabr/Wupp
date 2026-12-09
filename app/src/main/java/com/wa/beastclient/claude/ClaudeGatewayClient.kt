package com.wa.beastclient.claude

import android.content.Context
import com.wa.beastclient.core.network.WuppHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class ClaudeGatewayClient(private val context: Context) {
    data class Reply(val text: String, val requestId: String? = null)

    suspend fun send(conversationId: String, message: String): Result<Reply> = withContext(Dispatchers.IO) {
        runCatching {
            val config = ClaudeGatewayStore.load(context)
            require(config.isConfigured) { "Configure uma conexão em Settings > Claude." }
            if (config.mode == ClaudeGatewayStore.Mode.API) sendToApi(config, message) else sendToGateway(config, conversationId, message)
        }
    }

    private fun sendToGateway(config: ClaudeGatewayStore.Config, conversationId: String, message: String): Reply {
        val json = JSONObject().put("conversationId", conversationId).put("message", message)
        val builder = Request.Builder().url(config.endpoint.trimEnd('/') + "/v1/chat")
            .post(json.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        if (config.gatewayToken.isNotBlank()) builder.header("Authorization", "Bearer ${config.gatewayToken}")
        WuppHttpClient.shared.newCall(builder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            require(response.isSuccessful) { "Gateway HTTP ${response.code}: ${body.take(240)}" }
            val parsed = JSONObject(body)
            return Reply(parsed.optString("reply"), parsed.optString("requestId").ifBlank { null })
                .also { require(it.text.isNotBlank()) { "O gateway retornou uma resposta vazia." } }
        }
    }

    private fun sendToApi(config: ClaudeGatewayStore.Config, message: String): Reply {
        val body = JSONObject()
            .put("model", config.model)
            .put("max_tokens", 4096)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", message)))
        val request = Request.Builder().url("https://api.anthropic.com/v1/messages")
            .header("x-api-key", config.apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType())).build()
        WuppHttpClient.shared.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            require(response.isSuccessful) { "Anthropic HTTP ${response.code}: ${raw.take(240)}" }
            val parsed = JSONObject(raw)
            val content = parsed.optJSONArray("content") ?: JSONArray()
            val text = (0 until content.length()).joinToString("") { content.optJSONObject(it)?.optString("text").orEmpty() }
            return Reply(text, parsed.optString("id").ifBlank { null }).also { require(it.text.isNotBlank()) { "A API retornou uma resposta vazia." } }
        }
    }

    suspend fun ping(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val config = ClaudeGatewayStore.load(context)
            require(config.isConfigured) { "Configure uma conexão primeiro." }
            if (config.mode == ClaudeGatewayStore.Mode.API) {
                require(config.apiKey.startsWith("sk-ant-")) { "A chave não parece ser uma chave Anthropic válida." }
            } else {
                val builder = Request.Builder().url(config.endpoint.trimEnd('/') + "/health")
                if (config.gatewayToken.isNotBlank()) builder.header("Authorization", "Bearer ${config.gatewayToken}")
                WuppHttpClient.shared.newCall(builder.build()).execute().use { response -> require(response.isSuccessful) { "Gateway HTTP ${response.code}" } }
            }
        }
    }
}
