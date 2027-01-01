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
    val refreshToken: String = "",
    val userId: String,
    val expiresAt: Long = 0,
    val isAdminSession: Boolean = false,
    val adminName: String = ""
)

class OnlineException(message: String) : Exception(message)

data class SignUpOutcome(
    val needsOtp: Boolean,
    val session: OnlineSession?
)

/**
 * HTTP-клиент Supabase: Supabase Auth (email + пароль + OTP), PostgREST (RPC),
 * Edge Function dc-auth и Storage. В приложении используется только публичный anon-ключ.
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

    private suspend fun executeRaw(request: Request): Pair<Int, String> = withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
            response.code to response.body?.string().orEmpty()
        }
    }

    private fun errorText(code: Int, body: String): String {
        val json = runCatching { JSONObject(body) }.getOrNull()
        val raw = json?.optString("error_description").orEmpty()
            .ifBlank { json?.optString("msg").orEmpty() }
            .ifBlank { json?.optString("message").orEmpty() }
            .ifBlank { json?.optString("error").orEmpty() }
        val lower = raw.lowercase()
        return when {
            raw.any { it.code in 0x0400..0x04FF } -> raw
            code == 429 || lower.contains("rate limit") || lower.contains("too many") || lower.contains("security purposes") ->
                "Слишком много запросов. Повторите через минуту."
            lower.contains("invalid login credentials") -> "Неверный игровой ник или пароль"
            lower.contains("email not confirmed") -> "Электронная почта не подтверждена. Введите код из письма."
            lower.contains("already registered") || lower.contains("already been registered") ->
                "Эта электронная почта уже зарегистрирована. Войдите или восстановите пароль."
            lower.contains("password should be") || lower.contains("password is too") ->
                "Пароль слишком простой: минимум 8 символов, буквы и цифры"
            lower.contains("expired") && lower.contains("invalid") ->
                "Неверный или просроченный код. Запросите новый код."
            lower.contains("expired") -> "Код подтверждения просрочен. Запросите новый код."
            lower.contains("invalid") && (lower.contains("token") || lower.contains("otp") || lower.contains("code")) ->
                "Неверный код подтверждения"
            lower.contains("unable to validate email") || lower.contains("invalid email") -> "Некорректный адрес электронной почты"
            code == 401 -> "Сессия истекла. Войдите снова."
            code == 403 -> "Доступ запрещён"
            code == 404 -> "Сервер не настроен или функция недоступна"
            else -> "Ошибка сервера (код $code)"
        }
    }

    private suspend fun execute(request: Request): String {
        val (code, body) = executeRaw(request)
        if (code !in 200..299) throw OnlineException(errorText(code, body))
        return body
    }

    // ------------------------------------------------------------ Supabase Auth

    suspend fun signUpWithEmail(
        email: String,
        password: String,
        nickname: String,
        playerId: String
    ): SignUpOutcome {
        val payload = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("data", JSONObject().put("nickname", nickname).put("player_id", playerId))
        val request = Request.Builder()
            .url("${config.baseUrl}/auth/v1/signup")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.anonKey}")
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        val (code, body) = executeRaw(request)
        if (code !in 200..299) throw OnlineException(errorText(code, body))
        val json = runCatching { JSONObject(body) }.getOrElse { JSONObject() }
        val session = parseSession(json.optJSONObject("session")) ?: parseSession(json)
        return SignUpOutcome(needsOtp = session == null, session = session)
    }

    /** Проверка кода подтверждения Supabase OTP. type: signup | recovery | email. */
    suspend fun verifyOtp(type: String, email: String, token: String): OnlineSession {
        val payload = JSONObject()
            .put("type", type)
            .put("email", email)
            .put("token", token.trim())
        val request = Request.Builder()
            .url("${config.baseUrl}/auth/v1/verify")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.anonKey}")
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        val (code, body) = executeRaw(request)
        if (code !in 200..299) {
            val text = errorText(code, body)
            val json = runCatching { JSONObject(body) }.getOrNull()
            val raw = (json?.optString("error_description").orEmpty() + " " + json?.optString("msg").orEmpty() +
                " " + json?.optString("error_code").orEmpty()).lowercase()
            throw OnlineException(
                when {
                    raw.contains("used") -> "Код уже использован. Запросите новый код."
                    else -> text
                }
            )
        }
        val json = runCatching { JSONObject(body) }.getOrElse { throw OnlineException("Некорректный ответ сервера") }
        return parseSession(json) ?: throw OnlineException("Не удалось подтвердить код. Запросите новый.")
    }

    suspend fun resendOtp(type: String, email: String) {
        val payload = JSONObject().put("type", type).put("email", email)
        val request = Request.Builder()
            .url("${config.baseUrl}/auth/v1/resend")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.anonKey}")
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        val (code, body) = executeRaw(request)
        if (code !in 200..299) throw OnlineException(errorText(code, body))
    }

    suspend fun refreshSession(refreshToken: String): OnlineSession {
        val payload = JSONObject().put("refresh_token", refreshToken)
        val request = Request.Builder()
            .url("${config.baseUrl}/auth/v1/token?grant_type=refresh_token")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.anonKey}")
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        val (code, body) = executeRaw(request)
        if (code !in 200..299) throw OnlineException("Сессия истекла. Войдите снова.")
        val json = runCatching { JSONObject(body) }.getOrElse { throw OnlineException("Сессия истекла. Войдите снова.") }
        return parseSession(json) ?: throw OnlineException("Сессия истекла. Войдите снова.")
    }

    suspend fun updatePassword(accessToken: String, newPassword: String) {
        val payload = JSONObject().put("password", newPassword)
        val request = Request.Builder()
            .url("${config.baseUrl}/auth/v1/user")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer $accessToken")
            .put(payload.toString().toRequestBody(jsonType))
            .build()
        val (code, body) = executeRaw(request)
        if (code !in 200..299) throw OnlineException(errorText(code, body))
    }

    suspend fun signOut(accessToken: String) {
        runCatching {
            val request = Request.Builder()
                .url("${config.baseUrl}/auth/v1/logout")
                .header("apikey", config.anonKey)
                .header("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonType))
                .build()
            executeRaw(request)
        }
    }

    /** Вызов Edge Function dc-auth. Возвращает JSON-ответ или бросает OnlineException с русским текстом. */
    suspend fun invokeAuth(action: String, params: JSONObject = JSONObject(), userToken: String? = null): JSONObject {
        val payload = JSONObject(params.toString()).put("action", action)
        val token = userToken?.takeIf { it.isNotBlank() } ?: config.anonKey
        val request = Request.Builder()
            .url("${config.baseUrl}/functions/v1/dc-auth")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer $token")
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        val (code, body) = executeRaw(request)
        val json = runCatching { JSONObject(body) }.getOrNull()
            ?: throw OnlineException(if (code == 404) "Сервер авторизации не развёрнут" else "Ошибка сервера авторизации")
        if (code !in 200..299 || json.has("error")) {
            val message = json.optString("error").ifBlank { errorText(code, body) }
            throw OnlineException(message)
        }
        return json
    }

    fun parseAuthSession(json: JSONObject, isAdmin: Boolean = false, adminName: String = ""): OnlineSession {
        val sessionObj = json.optJSONObject("session") ?: json
        val parsed = parseSession(sessionObj) ?: throw OnlineException("Сервер не вернул сессию")
        return parsed.copy(isAdminSession = isAdmin, adminName = adminName)
    }

    private fun parseSession(json: JSONObject?): OnlineSession? {
        if (json == null) return null
        val token = json.optString("access_token")
        val userId = json.optJSONObject("user")?.optString("id").orEmpty().ifBlank { json.optString("user_id") }
        if (token.isBlank() || userId.isBlank()) return null
        val expiresAt = json.optLong("expires_at") * 1000L
            .let { if (it > 0) it else System.currentTimeMillis() + json.optLong("expires_in", 3600L) * 1000L }
        return OnlineSession(
            accessToken = token,
            refreshToken = json.optString("refresh_token"),
            userId = userId,
            expiresAt = expiresAt
        )
    }

    // ------------------------------------------------------------ PostgREST / Storage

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

    /** Публичный вызов RPC без входа (например, проверка уникальности ника и игрового ID). */
    suspend fun rpcPublic(name: String, params: JSONObject): String =
        rpc(name, params, config.anonKey)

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
