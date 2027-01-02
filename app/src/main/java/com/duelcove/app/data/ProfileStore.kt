package com.duelcove.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.duelcove.app.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.math.abs

private val Context.duelcoveDataStore by preferencesDataStore(name = "duelcove_profile")

/** Сохранённая сессия Supabase Auth (только токены, пароль никогда не хранится). */
data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val expiresAt: Long
)

/**
 * Шифрование токенов сессии через Android Keystore (AES-256-GCM).
 * Ключ создаётся в защищённом хранилище устройства и не покидает его.
 * В DataStore попадают только зашифрованные значения.
 */
private object SessionCipher {
    private const val KEY_ALIAS = "duelcove_session_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun encrypt(plain: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
    }.getOrNull()

    fun decrypt(encoded: String): String? = runCatching {
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        if (raw.size <= IV_BYTES) return null
        val iv = raw.copyOfRange(0, IV_BYTES)
        val data = raw.copyOfRange(IV_BYTES, raw.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
        String(cipher.doFinal(data), Charsets.UTF_8)
    }.getOrNull()
}

/** Хранение профиля и безопасной сессии в DataStore. */
class ProfileStore(private val context: Context) {
    private val keyNickname = stringPreferencesKey("nickname")
    private val keyPlayerId = stringPreferencesKey("player_id")
    private val keyRegisteredAt = longPreferencesKey("registered_at")
    private val keyUserId = stringPreferencesKey("user_id")
    private val keyIsAdmin = booleanPreferencesKey("is_admin")
    private val keyStatikCode = stringPreferencesKey("statik_code")
    private val keyAvatarUrl = stringPreferencesKey("avatar_url")

    private val keyAccessToken = stringPreferencesKey("auth_access_token_enc")
    private val keyRefreshToken = stringPreferencesKey("auth_refresh_token_enc")
    private val keyAuthUserId = stringPreferencesKey("auth_user_id")
    private val keyAuthExpiresAt = longPreferencesKey("auth_expires_at")
    private val keyRemember = booleanPreferencesKey("auth_remember")

    val profile: Flow<UserProfile?> = context.duelcoveDataStore.data.map { prefs ->
        val nickname = prefs[keyNickname]
        val playerId = prefs[keyPlayerId]
        val registeredAt = prefs[keyRegisteredAt]
        if (nickname.isNullOrBlank() || playerId.isNullOrBlank() || registeredAt == null) {
            null
        } else {
            val storedId = prefs[keyUserId]
            // Стабильный локальный идентификатор для профилей, созданных до версии 0.2.0.
            val userId: String = storedId?.takeIf { it.isNotBlank() }
                ?: ("local-" + abs("$nickname|$playerId|$registeredAt".hashCode()))
            // В локальном режиме профиль организатора создаётся вручную; в онлайн-режиме
            // роль администратора определяется только сервером (dc_admin_account).
            val isAdmin = prefs[keyIsAdmin] ?: (storedId == null)
            UserProfile(
                nickname = nickname,
                playerId = playerId,
                registeredAt = registeredAt,
                userId = userId,
                isAdmin = isAdmin,
                statikCode = prefs[keyStatikCode].orEmpty(),
                avatarUrl = prefs[keyAvatarUrl].orEmpty()
            )
        }
    }

    /** Сохранённая сессия существует только при включённом «Запомнить меня». */
    val rememberedSession: Flow<StoredSession?> = context.duelcoveDataStore.data.map { prefs ->
        val encAccess = prefs[keyAccessToken]
        val encRefresh = prefs[keyRefreshToken]
        val userId = prefs[keyAuthUserId]
        if (encAccess.isNullOrBlank() || encRefresh.isNullOrBlank() || userId.isNullOrBlank()) {
            null
        } else {
            val access = SessionCipher.decrypt(encAccess)
            val refresh = SessionCipher.decrypt(encRefresh)
            if (access.isNullOrBlank() || refresh.isNullOrBlank()) null
            else StoredSession(access, refresh, userId, prefs[keyAuthExpiresAt] ?: 0L)
        }
    }

    suspend fun save(profile: UserProfile) {
        context.duelcoveDataStore.edit { prefs ->
            prefs[keyNickname] = profile.nickname
            prefs[keyPlayerId] = profile.playerId
            prefs[keyRegisteredAt] = profile.registeredAt
            prefs[keyUserId] = profile.userId
            prefs[keyIsAdmin] = profile.isAdmin
            prefs[keyStatikCode] = profile.statikCode
            prefs[keyAvatarUrl] = profile.avatarUrl
        }
    }

    suspend fun clearProfile() {
        context.duelcoveDataStore.edit { prefs ->
            prefs.remove(keyNickname)
            prefs.remove(keyPlayerId)
            prefs.remove(keyRegisteredAt)
            prefs.remove(keyUserId)
            prefs.remove(keyIsAdmin)
            prefs.remove(keyStatikCode)
            prefs.remove(keyAvatarUrl)
        }
    }

    suspend fun saveSession(session: StoredSession, remember: Boolean) {
        if (!remember) {
            clearSession()
            return
        }
        val encAccess = SessionCipher.encrypt(session.accessToken)
        val encRefresh = SessionCipher.encrypt(session.refreshToken)
        context.duelcoveDataStore.edit { prefs ->
            if (encAccess != null && encRefresh != null) {
                prefs[keyAccessToken] = encAccess
                prefs[keyRefreshToken] = encRefresh
                prefs[keyAuthUserId] = session.userId
                prefs[keyAuthExpiresAt] = session.expiresAt
                prefs[keyRemember] = true
            } else {
                // Не удалось зашифровать — токены не сохраняем, сессия останется временной.
                prefs.remove(keyAccessToken)
                prefs.remove(keyRefreshToken)
                prefs.remove(keyAuthUserId)
                prefs.remove(keyAuthExpiresAt)
                prefs[keyRemember] = false
            }
        }
    }

    suspend fun clearSession() {
        context.duelcoveDataStore.edit { prefs ->
            prefs.remove(keyAccessToken)
            prefs.remove(keyRefreshToken)
            prefs.remove(keyAuthUserId)
            prefs.remove(keyAuthExpiresAt)
            prefs[keyRemember] = false
        }
    }

    suspend fun currentRememberedSession(): StoredSession? = rememberedSession.first()
}
