package com.wa.beastclient.claude

import android.content.Context
import com.wa.beastclient.core.network.WuppHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class ClaudeGatewayClient(private val context: Context) {
    data class Reply(val text: String, val requestId: String? = null)

    suspend fun send(conversationId: String, message: String): Result<Reply> = withContext(Dispatchers.IO) {
        runCatching {
            val config = ClaudeGatewayStore.load(context)
            require(config.isConfigured) { "Configure o endereço do gateway em Settings > Claude." }
            val json = JSONObject()
                .put("conversationId", conversationId)
                .put("message", message)
            val builder = Request.Builder()
                .url(config.endpoint.trimEnd('/') + "/v1/chat")
                .post(json.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            if (config.accessToken.isNotBlank()) builder.header("Authorization", "Bearer ${config.accessToken}")
            WuppHttpClient.shared.newCall(builder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                require(response.isSuccessful) { "Gateway HTTP ${response.code}: ${body.take(240)}" }
                val parsed = JSONObject(body)
                Reply(parsed.optString("reply"), parsed.optString("requestId").ifBlank { null })
                    .also { require(it.text.isNotBlank()) { "O gateway retornou uma resposta vazia." } }
            }
        }
    }

    suspend fun ping(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val config = ClaudeGatewayStore.load(context)
            require(config.isConfigured) { "Configure o endereço do gateway primeiro." }
            val builder = Request.Builder().url(config.endpoint.trimEnd('/') + "/health")
            if (config.accessToken.isNotBlank()) builder.header("Authorization", "Bearer ${config.accessToken}")
            WuppHttpClient.shared.newCall(builder.build()).execute().use { response ->
                require(response.isSuccessful) { "Gateway HTTP ${response.code}" }
            }
        }
    }
}
