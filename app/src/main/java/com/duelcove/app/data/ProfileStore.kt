package com.duelcove.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.duelcove.app.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.math.abs

private val Context.duelcoveDataStore by preferencesDataStore(name = "duelcove_profile")

/** Сохранённая сессия Supabase Auth (только токены, пароль никогда не хранится). */
data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val expiresAt: Long
)

/** Хранение профиля и безопасной сессии в DataStore. */
class ProfileStore(private val context: Context) {
    private val keyNickname = stringPreferencesKey("nickname")
    private val keyPlayerId = stringPreferencesKey("player_id")
    private val keyRegisteredAt = longPreferencesKey("registered_at")
    private val keyUserId = stringPreferencesKey("user_id")
    private val keyIsAdmin = booleanPreferencesKey("is_admin")

    private val keyAccessToken = stringPreferencesKey("auth_access_token")
    private val keyRefreshToken = stringPreferencesKey("auth_refresh_token")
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
                isAdmin = isAdmin
            )
        }
    }

    /** Сохранённая сессия существует только при включённом «Запомнить меня». */
    val rememberedSession: Flow<StoredSession?> = context.duelcoveDataStore.data.map { prefs ->
        val access = prefs[keyAccessToken]
        val refresh = prefs[keyRefreshToken]
        val userId = prefs[keyAuthUserId]
        if (access.isNullOrBlank() || refresh.isNullOrBlank() || userId.isNullOrBlank()) null
        else StoredSession(access, refresh, userId, prefs[keyAuthExpiresAt] ?: 0L)
    }

    suspend fun save(profile: UserProfile) {
        context.duelcoveDataStore.edit { prefs ->
            prefs[keyNickname] = profile.nickname
            prefs[keyPlayerId] = profile.playerId
            prefs[keyRegisteredAt] = profile.registeredAt
            prefs[keyUserId] = profile.userId
            prefs[keyIsAdmin] = profile.isAdmin
        }
    }

    suspend fun clearProfile() {
        context.duelcoveDataStore.edit { prefs ->
            prefs.remove(keyNickname)
            prefs.remove(keyPlayerId)
            prefs.remove(keyRegisteredAt)
            prefs.remove(keyUserId)
            prefs.remove(keyIsAdmin)
        }
    }

    suspend fun saveSession(session: StoredSession, remember: Boolean) {
        context.duelcoveDataStore.edit { prefs ->
            if (remember) {
                prefs[keyAccessToken] = session.accessToken
                prefs[keyRefreshToken] = session.refreshToken
                prefs[keyAuthUserId] = session.userId
                prefs[keyAuthExpiresAt] = session.expiresAt
                prefs[keyRemember] = true
            } else {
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
