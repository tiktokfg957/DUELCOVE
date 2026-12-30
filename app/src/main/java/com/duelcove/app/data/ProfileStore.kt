package com.duelcove.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.duelcove.app.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.abs

private val Context.duelcoveDataStore by preferencesDataStore(name = "duelcove_profile")

/** Хранение профиля пользователя в DataStore. */
class ProfileStore(private val context: Context) {
    private val keyNickname = stringPreferencesKey("nickname")
    private val keyPlayerId = stringPreferencesKey("player_id")
    private val keyRegisteredAt = longPreferencesKey("registered_at")
    private val keyUserId = stringPreferencesKey("user_id")
    private val keyIsAdmin = booleanPreferencesKey("is_admin")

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
            // Профили, созданные до появления ролей, принадлежали локальному организатору.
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

    suspend fun save(profile: UserProfile) {
        context.duelcoveDataStore.edit { prefs ->
            prefs[keyNickname] = profile.nickname
            prefs[keyPlayerId] = profile.playerId
            prefs[keyRegisteredAt] = profile.registeredAt
            prefs[keyUserId] = profile.userId
            prefs[keyIsAdmin] = profile.isAdmin
        }
    }
}
