package com.duelcove.app.data.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Состояние онлайн-подключения для интерфейса. */
data class OnlineState(
    val configured: Boolean = false,
    val connected: Boolean = false,
    val message: String = "",
    val lastSyncAt: Long = 0,
    val syncing: Boolean = false
)

data class SupabaseConfig(
    val url: String,
    val anonKey: String
) {
    val enabled: Boolean get() = url.isNotBlank() && anonKey.isNotBlank()
    val baseUrl: String get() = url.trimEnd('/')
}

data class OnlineSession(
    val accessToken: String,
    val userId: String
)

class OnlineException(message: String) : Exception(message)

/**
 * HTTP-клиент Supabase: анонимная авторизация, PostgREST (таблицы и RPC) и Storage.
 * Приложение не содержит серверных секретов: используется только публичный anon-ключ.
 * Все изменения данных выполняются серверными RPC-функциями с проверкой прав (см. supabase/schema.sql).
 */
class SupabaseService(private val config: SupabaseConfig) {
    val configured: Boolean get() = config.enabled

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val jpegType = "image/jpeg".toMediaType()

    private suspend fun execute(request: Request): String = withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw OnlineException("Сервер вернул ошибку ${response.code}: ${body.take(300)}")
            }
            body
        }
    }

    suspend fun signInAnonymously(): OnlineSession {
        val request = Request.Builder()
            .url("${config.baseUrl}/auth/v1/signup")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.anonKey}")
            .post("{}".toRequestBody(jsonType))
            .build()
        val body = execute(request)
        val json = runCatching { JSONObject(body) }.getOrElse { throw OnlineException("Некорректный ответ авторизации") }
        val token = json.optString("access_token").ifBlank {
            json.optString("session").takeIf { it.startsWith("{") }
                ?.let { runCatching { JSONObject(it).optString("access_token") }.getOrDefault("") }
                .orEmpty()
        }
        val userId = json.optJSONObject("user")?.optString("id").orEmpty()
        if (token.isBlank() || userId.isBlank()) {
            throw OnlineException("Анонимный вход не включён в проекте Supabase или не задан anon-ключ")
        }
        return OnlineSession(token, userId)
    }

    /** Вызов RPC-функции. Возвращает тело ответа как строку (JSON). */
    suspend fun rpc(name: String, params: JSONObject, token: String): String {
        val request = Request.Builder()
            .url("${config.baseUrl}/rest/v1/rpc/$name")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .post(params.toString().toRequestBody(jsonType))
            .build()
        return execute(request)
    }

    suspend fun selectAll(table: String, token: String): JSONArray {
        val request = Request.Builder()
            .url("${config.baseUrl}/rest/v1/$table?select=*&limit=5000")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get()
            .build()
        val body = execute(request)
        return runCatching { JSONArray(body) }.getOrElse { JSONArray() }
    }

    /** Загружает скриншот результата в публичный бакет match-proofs и возвращает URL. */
    suspend fun uploadProof(token: String, objectName: String, bytes: ByteArray): String {
        val path = objectName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val request = Request.Builder()
            .url("${config.baseUrl}/storage/v1/object/match-proofs/$path")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer $token")
            .header("x-upsert", "true")
            .header("Content-Type", "image/jpeg")
            .post(bytes.toRequestBody(jpegType))
            .build()
        execute(request)
        return "${config.baseUrl}/storage/v1/object/public/match-proofs/$path"
    }

    companion object {
        fun parseObject(raw: String?): JSONObject? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim()
            return runCatching {
                if (trimmed.startsWith("[")) JSONArray(trimmed).optJSONObject(0)
                else JSONObject(trimmed)
            }.getOrNull()
        }

        fun parseBoolean(raw: String?): Boolean =
            raw?.trim()?.lowercase() in setOf("true", "t", "1", "\"true\"")
    }
}
