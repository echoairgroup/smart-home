package com.echoairgroup.haven.integrations

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class HaEntity(
    val entityId: String,
    val name: String,
    val state: String,
    val domain: String,
    val unit: String? = null,
    val currentTemperature: Double? = null,
    val targetTemperature: Double? = null
)
data class HaCredentials(val url: String, val token: String)

object HomeAssistantApi {
    suspend fun test(url: String, token: String) = request(url, token, "/api/", "GET", null)
    suspend fun states(url: String, token: String): List<HaEntity> = withContext(Dispatchers.IO) {
        val array = JSONArray(requestBlocking(url, token, "/api/states", "GET", null))
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val id = item.optString("entity_id")
                if (!id.contains('.')) continue
                val attributes = item.optJSONObject("attributes") ?: JSONObject()
                add(HaEntity(
                    entityId = id,
                    name = attributes.optString("friendly_name", id.substringAfter('.')),
                    state = item.optString("state"),
                    domain = id.substringBefore('.'),
                    unit = attributes.optString("unit_of_measurement").takeIf { it.isNotBlank() },
                    currentTemperature = attributes.optDouble("current_temperature").takeIf { attributes.has("current_temperature") },
                    targetTemperature = attributes.optDouble("temperature").takeIf { attributes.has("temperature") }
                ))
            }
        }
    }
    suspend fun service(
        url: String,
        token: String,
        domain: String,
        action: String,
        entityId: String,
        extra: JSONObject = JSONObject()
    ) {
        val payload = JSONObject(extra.toString()).put("entity_id", entityId)
        request(url, token, "/api/services/" + domain + "/" + action, "POST", payload.toString())
    }
    private suspend fun request(url: String, token: String, path: String, method: String, body: String?): String =
        withContext(Dispatchers.IO) { requestBlocking(url, token, path, method, body) }
    private fun requestBlocking(url: String, token: String, path: String, method: String, body: String?): String {
        val base = url.trim().trimEnd('/')
        require(base.startsWith("http://") || base.startsWith("https://")) { "Enter a full Home Assistant address." }
        val connection = URL(base + path).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 7000
        connection.readTimeout = 10000
        connection.setRequestProperty("Authorization", "Bearer " + token)
        connection.setRequestProperty("Accept", "application/json")
        if (body != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("Home Assistant HTTP " + code + ": " + text.take(180))
            return text
        } finally { connection.disconnect() }
    }
}

object TokenVault {
    private const val PREFS = "haven_ha_credentials"
    private const val ALIAS = "haven_ha_key_v1"
    fun save(context: Context, url: String, token: String) {
        val plain = JSONObject().put("url", url.trim().trimEnd('/')).put("token", token.trim()).toString().toByteArray(StandardCharsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val data = cipher.doFinal(plain)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("data", Base64.encodeToString(data, Base64.NO_WRAP)).apply()
    }
    fun read(context: Context): HaCredentials? = runCatching {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val iv = Base64.decode(prefs.getString("iv", null) ?: return null, Base64.NO_WRAP)
        val data = Base64.decode(prefs.getString("data", null) ?: return null, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        val json = JSONObject(String(cipher.doFinal(data), StandardCharsets.UTF_8))
        HaCredentials(json.getString("url"), json.getString("token"))
    }.getOrNull()
    fun clear(context: Context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply() }
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return gen.generateKey()
    }
}
