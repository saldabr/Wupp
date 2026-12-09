package com.wa.beastclient.claude

import android.content.Context
import android.util.Base64
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Stores gateway/API settings locally; secrets are encrypted with Android Keystore. */
object ClaudeGatewayStore {
    private const val PREFS = "wupp_claude_gateway"
    private const val KEY_MODE = "mode"
    private const val KEY_ENDPOINT = "endpoint"
    private const val KEY_GATEWAY_TOKEN = "gateway_token"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_ALIAS = "wupp_claude_gateway_key"

    enum class Mode { GATEWAY, API }

    data class Config(
        val mode: Mode = Mode.GATEWAY,
        val endpoint: String = "",
        val gatewayToken: String = "",
        val apiKey: String = "",
        val model: String = "claude-3-5-sonnet-latest"
    ) {
        val isConfigured: Boolean
            get() = if (mode == Mode.API) apiKey.isNotBlank() else
                endpoint.startsWith("https://") || endpoint.startsWith("http://10.") || endpoint.startsWith("http://192.168.") || endpoint.startsWith("http://172.")
    }

    fun load(context: Context): Config {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Config(
            mode = runCatching { Mode.valueOf(prefs.getString(KEY_MODE, Mode.GATEWAY.name).orEmpty()) }.getOrDefault(Mode.GATEWAY),
            endpoint = prefs.getString(KEY_ENDPOINT, "").orEmpty(),
            gatewayToken = decrypt(prefs.getString(KEY_GATEWAY_TOKEN, "").orEmpty()),
            apiKey = decrypt(prefs.getString(KEY_API_KEY, "").orEmpty()),
            model = prefs.getString(KEY_MODEL, "claude-3-5-sonnet-latest").orEmpty()
        )
    }

    fun saveGateway(context: Context, endpoint: String, token: String) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_MODE, Mode.GATEWAY.name)
            .putString(KEY_ENDPOINT, endpoint.trim().trimEnd('/'))
            .putString(KEY_GATEWAY_TOKEN, encrypt(token.trim()))
            .apply()
    }

    fun saveApi(context: Context, apiKey: String, model: String) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_MODE, Mode.API.name)
            .putString(KEY_API_KEY, encrypt(apiKey.trim()))
            .putString(KEY_MODEL, model.trim().ifBlank { "claude-3-5-sonnet-latest" })
            .apply()
    }

    fun clear(context: Context) { context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply() }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance("AES", "AndroidKeyStore").apply {
            init(android.security.keystore.KeyGenParameterSpec.Builder(KEY_ALIAS, android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }

    private fun encrypt(value: String): String {
        if (value.isBlank()) return ""
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val encrypted = cipher.doFinal(value.toByteArray())
        return Base64.encodeToString(ByteBuffer.allocate(4 + cipher.iv.size + encrypted.size).putInt(cipher.iv.size).put(cipher.iv).put(encrypted).array(), Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String = if (value.isBlank()) "" else runCatching {
        val raw = ByteBuffer.wrap(Base64.decode(value, Base64.NO_WRAP))
        val iv = ByteArray(raw.int).also(raw::get)
        val encrypted = ByteArray(raw.remaining()).also(raw::get)
        Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv)) }.doFinal(encrypted).toString(Charsets.UTF_8)
    }.getOrDefault("")
}
