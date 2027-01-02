package com.duelcove.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import androidx.room.withTransaction
import com.duelcove.app.BuildConfig
import com.duelcove.app.data.db.AchievementDao
import com.duelcove.app.data.db.AchievementEntity
import com.duelcove.app.data.db.AdminTicketEntity
import com.duelcove.app.data.db.AppDatabase
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.MatchDao
import com.duelcove.app.data.db.MatchMessageEntity
import com.duelcove.app.data.db.MatchRoomDao
import com.duelcove.app.data.db.NotificationDao
import com.duelcove.app.data.db.NotificationEntity
import com.duelcove.app.data.db.ParticipantEntity
import com.duelcove.app.data.db.TeamDao
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.data.db.TeamMemberEntity
import com.duelcove.app.data.db.TicketMessageEntity
import com.duelcove.app.data.db.TournamentDao
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.data.db.UserMatchEntity
import com.duelcove.app.data.db.VetoActionEntity
import com.duelcove.app.data.db.VetoDao
import com.duelcove.app.data.db.VetoSessionEntity
import com.duelcove.app.data.online.OnlineException
import com.duelcove.app.data.online.OnlineSession
import com.duelcove.app.data.online.OnlineState
import com.duelcove.app.data.online.SupabaseConfig
import com.duelcove.app.data.online.SupabaseService
import com.duelcove.app.domain.AchievementInput
import com.duelcove.app.domain.Achievements
import com.duelcove.app.domain.BracketEngine
import com.duelcove.app.domain.BracketMatch
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.FriendRelation
import com.duelcove.app.domain.FriendRequest
import com.duelcove.app.domain.FriendSearchResult
import com.duelcove.app.domain.FriendUser
import com.duelcove.app.domain.GameFormat
import com.duelcove.app.domain.MapPool
import com.duelcove.app.domain.MapScore
import com.duelcove.app.domain.MapScoresCodec
import com.duelcove.app.domain.MatchOutcome
import com.duelcove.app.domain.MatchStatus
import com.duelcove.app.domain.MessageKind
import com.duelcove.app.domain.MessageRole
import com.duelcove.app.domain.NotificationType
import com.duelcove.app.domain.ParticipantStatus
import com.duelcove.app.domain.ResultRule
import com.duelcove.app.domain.StatsCalculator
import com.duelcove.app.domain.SupportRules
import com.duelcove.app.domain.TeamRules
import com.duelcove.app.domain.TicketStatus
import com.duelcove.app.domain.TournamentStage
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.domain.UserMatchRecord
import com.duelcove.app.domain.UserProfile
import com.duelcove.app.domain.Validation
import com.duelcove.app.domain.VetoActionType
import com.duelcove.app.domain.VetoEngine
import com.duelcove.app.domain.VetoFormat
import com.duelcove.app.domain.VetoSide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.WebSocket
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.random.Random

/** Полное состояние приложения для интерфейса (локальный кэш Room + состояние онлайна). */
data class AdminUserTeam(val id: Long, val name: String, val wins: Int, val matches: Int, val isDeleted: Boolean = false)

data class AdminBanEntry(
    val id: Long,
    val reason: String,
    val bannedAt: Long,
    val expiresAt: Long,
    val liftedAt: Long,
    val adminName: String
)

data class AdminUserInfo(
    val userId: String,
    val statik: Long = 0,
    val statikCode: String = "",
    val nickname: String,
    val playerId: String,
    val createdAt: Long,
    val isBlocked: Boolean,
    val blockedReason: String,
    val blockedUntil: Long = 0,
    val teams: List<AdminUserTeam>,
    val bans: List<AdminBanEntry> = emptyList(),
    val avatarUrl: String = "",
    val creatorStatus: String = "NONE",
    val creatorBadgeColor: String = "",
    val teamBadge: String = "NONE"
)

/** Публичные данные профиля для показа аватара и галочек у ника. */
data class PublicProfile(
    val userId: String,
    val nickname: String = "",
    val playerId: String = "",
    val avatarUrl: String = "",
    val creatorStatus: String = "NONE",
    val creatorBadgeColor: String = "",
    val teamBadge: String = "NONE"
)

data class StoreItem(
    val id: Long,
    val category: String,
    val name: String,
    val description: String,
    val price: String,
    val imageUrl: String,
    val sortOrder: Int
)

data class CreatorApplication(
    val id: Long,
    val userId: String,
    val platform: String,
    val subscriberCount: Long,
    val status: String,
    val appliedAt: Long,
    val adminNotes: String
)

data class AdminLogEntry(
    val id: Long,
    val adminName: String,
    val actionType: String,
    val objectType: String,
    val objectId: String,
    val details: String,
    val createdAt: Long
)

/** Экран потока авторизации DUELCOVE. */
sealed class AuthScreen {
    object Login : AuthScreen()
    object Register : AuthScreen()
    object AdminLogin : AuthScreen()
}

/** Состояние экрана друзей: список, заявки и поиск. */
data class FriendsUiData(
    val friends: List<FriendUser> = emptyList(),
    val incoming: List<FriendRequest> = emptyList(),
    val outgoing: List<FriendRequest> = emptyList(),
    val search: FriendSearchResult? = null,
    val searching: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null
)

private data class AuthUiData(
    val authReady: Boolean = false,
    val sessionUserId: String? = null,
    val adminSessionActive: Boolean = false,
    val screen: AuthScreen = AuthScreen.Login,
    val message: String? = null,
    val busy: Boolean = false,
    val userMessage: String? = null
)

private data class AdminData(
    val isAdmin: Boolean = false,
    val adminName: String = "",
    val users: List<AdminUserInfo> = emptyList(),
    val log: List<AdminLogEntry> = emptyList(),
    val foundUser: AdminUserInfo? = null,
    val publicProfiles: Map<String, PublicProfile> = emptyMap(),
    val storeItems: List<StoreItem> = emptyList(),
    val creatorApplications: List<CreatorApplication> = emptyList()
)

data class AppSnapshot(
    val profile: UserProfile? = null,
    val tournaments: List<TournamentEntity> = emptyList(),
    val participants: List<ParticipantEntity> = emptyList(),
    val bracketMatches: List<BracketMatchEntity> = emptyList(),
    val teams: List<TeamEntity> = emptyList(),
    val teamMembers: List<TeamMemberEntity> = emptyList(),
    val userMatches: List<UserMatchEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val friends: List<FriendUser> = emptyList(),
    val friendRequestsIncoming: List<FriendRequest> = emptyList(),
    val friendRequestsOutgoing: List<FriendRequest> = emptyList(),
    val friendSearch: FriendSearchResult? = null,
    val friendSearching: Boolean = false,
    val friendsBusy: Boolean = false,
    val friendsMessage: String? = null,
    val vetoSessions: List<VetoSessionEntity> = emptyList(),
    val vetoActions: List<VetoActionEntity> = emptyList(),
    val matchMessages: List<MatchMessageEntity> = emptyList(),
    val tickets: List<AdminTicketEntity> = emptyList(),
    val ticketMessages: List<TicketMessageEntity> = emptyList(),
    val online: OnlineState = OnlineState(),
    val serverIsAdmin: Boolean = false,
    val adminName: String = "",
    val adminUsers: List<AdminUserInfo> = emptyList(),
    val adminLog: List<AdminLogEntry> = emptyList(),
    val adminFoundUser: AdminUserInfo? = null,
    val publicProfiles: Map<String, PublicProfile> = emptyMap(),
    val storeItems: List<StoreItem> = emptyList(),
    val creatorApplications: List<CreatorApplication> = emptyList(),
    val authReady: Boolean = false,
    val loggedIn: Boolean = false,
    val adminSessionActive: Boolean = false,
    val authScreen: AuthScreen = AuthScreen.Login,
    val authMessage: String? = null,
    val authBusy: Boolean = false,
    val message: String? = null
)

private data class CorePart(
    val profile: UserProfile?,
    val tournaments: List<TournamentEntity>,
    val participants: List<ParticipantEntity>,
    val bracketMatches: List<BracketMatchEntity>,
    val teams: List<TeamEntity>
)

private data class ExtraPart(
    val teamMembers: List<TeamMemberEntity>,
    val userMatches: List<UserMatchEntity>,
    val achievements: List<AchievementEntity>,
    val notifications: List<NotificationEntity>
)

private data class RoomPart(
    val sessions: List<VetoSessionEntity>,
    val actions: List<VetoActionEntity>,
    val messages: List<MatchMessageEntity>,
    val tickets: List<AdminTicketEntity>,
    val ticketMessages: List<TicketMessageEntity>
)

private data class QuadUi(
    val online: OnlineState,
    val auth: AuthUiData,
    val admin: AdminData,
    val friends: FriendsUiData
)

/**
 * Единая точка доступа к данным DUELCOVE.
 *
 * Два режима:
 *  - онлайн (заданы DUELCOVE_SUPABASE_URL и DUELCOVE_SUPABASE_ANON_KEY): сервер Supabase —
 *    источник истины, Room работает как локальный кэш, синхронизация идёт опросом RPC dc_snapshot;
 *  - локальный (ключи не заданы): данные хранятся только на устройстве, интерфейс честно
 *    показывает локальный режим.
 */
class DuelcoveRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val profileStore: ProfileStore
) {
    private val tournamentDao: TournamentDao = db.tournamentDao()
    private val teamDao: TeamDao = db.teamDao()
    private val matchDao: MatchDao = db.matchDao()
    private val achievementDao: AchievementDao = db.achievementDao()
    private val notificationDao: NotificationDao = db.notificationDao()
    private val vetoDao: VetoDao = db.vetoDao()
    private val matchRoomDao: MatchRoomDao = db.matchRoomDao()

    private val online = SupabaseService(
        SupabaseConfig(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY)
    )
    val onlineConfigured: Boolean get() = online.configured

    private val _onlineState = MutableStateFlow(
        OnlineState(
            configured = online.configured,
            connected = false,
            message = if (online.configured) "Онлайн-режим: подключение к серверу…" else LOCAL_MODE_MESSAGE
        )
    )
    val onlineState: StateFlow<OnlineState> = _onlineState

    private val authUi = MutableStateFlow(AuthUiData())
    private val adminData = MutableStateFlow(AdminData())
    private val friendsUi = MutableStateFlow(FriendsUiData())
    private var session: OnlineSession? = null
    private var realtimeSocket: WebSocket? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    private fun updateAuth(block: (AuthUiData) -> AuthUiData) {
        authUi.value = block(authUi.value)
    }

    private fun setSession(newSession: OnlineSession?) {
        session = newSession
        updateAuth {
            it.copy(
                sessionUserId = newSession?.userId,
                adminSessionActive = newSession?.isAdminSession == true
            )
        }
    }

    /** Можно ли выполнять административные действия: локальный организатор или сессия владельца. */
    private suspend fun isAdminAllowed(): Boolean =
        if (online.configured) session?.isAdminSession == true
        else profileStore.profile.first()?.isAdmin == true

    private val coreFlow: Flow<CorePart> = combine(
        profileStore.profile,
        tournamentDao.observeAll(),
        tournamentDao.observeParticipants(),
        tournamentDao.observeMatches(),
        teamDao.observeAll()
    ) { profile, tournaments, participants, matches, teams ->
        CorePart(profile, tournaments, participants, matches, teams)
    }

    private val extraFlow: Flow<ExtraPart> = combine(
        teamDao.observeMembers(),
        matchDao.observeAll(),
        achievementDao.observeAll(),
        notificationDao.observeAll()
    ) { members, matches, achievements, notifications ->
        ExtraPart(members, matches, achievements, notifications)
    }

    private val roomFlow: Flow<RoomPart> = combine(
        vetoDao.observeSessions(),
        vetoDao.observeActions(),
        matchRoomDao.observeMessages(),
        matchRoomDao.observeTickets(),
        matchRoomDao.observeTicketMessages()
    ) { sessions, actions, messages, tickets, ticketMessages ->
        RoomPart(sessions, actions, messages, tickets, ticketMessages)
    }

    val snapshot: Flow<AppSnapshot> = combine(
        combine(coreFlow, extraFlow) { core, extra -> core to extra },
        roomFlow,
        combine(onlineState, authUi, adminData, friendsUi) { o, a, adm, friends -> QuadUi(o, a, adm, friends) }
    ) { pair, room, quad ->
        val (core, extra) = pair
        val onlineState = quad.online
        val auth = quad.auth
        val adm = quad.admin
        val friends = quad.friends
        val loggedIn = if (online.configured) {
            auth.sessionUserId != null && !auth.adminSessionActive && core.profile != null
        } else {
            core.profile != null
        }
        AppSnapshot(
            profile = core.profile,
            tournaments = core.tournaments,
            participants = core.participants,
            bracketMatches = core.bracketMatches,
            teams = core.teams,
            teamMembers = extra.teamMembers,
            userMatches = extra.userMatches,
            achievements = extra.achievements,
            notifications = extra.notifications,
            friends = friends.friends,
            friendRequestsIncoming = friends.incoming,
            friendRequestsOutgoing = friends.outgoing,
            friendSearch = friends.search,
            friendSearching = friends.searching,
            friendsBusy = friends.busy,
            friendsMessage = friends.message,
            vetoSessions = room.sessions,
            vetoActions = room.actions,
            matchMessages = room.messages,
            tickets = room.tickets,
            ticketMessages = room.ticketMessages,
            online = onlineState,
            serverIsAdmin = if (online.configured) adm.isAdmin else core.profile?.isAdmin == true,
            adminName = adm.adminName,
            adminUsers = adm.users,
            adminLog = adm.log,
            adminFoundUser = adm.foundUser,
            publicProfiles = adm.publicProfiles,
            storeItems = adm.storeItems,
            creatorApplications = adm.creatorApplications,
            authReady = auth.authReady,
            loggedIn = loggedIn,
            adminSessionActive = auth.adminSessionActive,
            authScreen = auth.screen,
            authMessage = auth.message,
            authBusy = auth.busy,
            message = auth.userMessage
        )
    }

    /** Запускается один раз при старте приложения: восстановление сессии, дедлайны, достижения. */
    suspend fun initialize() {
        syncAchievements()
        if (started) return
        started = true
        if (online.configured) {
            restoreOnlineSession()
        } else {
            updateAuth { it.copy(authReady = true) }
        }
        scope.launch {
            var ticks = 0
            while (isActive) {
                try {
                    if (online.configured) {
                        if (session != null && ticks % 3 == 0) {
                            runCatching { runOnlineRpc("dc_process_deadlines", JSONObject(), refresh = false) }
                        }
                        if (session != null) refreshOnline()
                    } else {
                        processDeadlinesLocal()
                    }
                } catch (_: Exception) {
                    // Ошибки сети обрабатываются внутри refreshOnline; цикл продолжает работу.
                }
                ticks++
                delay(if (online.configured) 3000 else 12000)
            }
        }
    }

    // ---------------------------------------------------------------- Онлайн-слой и авторизация

    private suspend fun ensureOnlineSession(): OnlineSession? {
        if (!online.configured) return null
        return session
    }

    /** Восстановление сессии при «Запомнить меня»: только refresh-токен, пароль не хранится. */
    private suspend fun restoreOnlineSession() {
        val stored = profileStore.currentRememberedSession()
        if (stored == null) {
            profileStore.clearProfile()
            updateAuth { it.copy(authReady = true, screen = AuthScreen.Login, sessionUserId = null, adminSessionActive = false) }
            _onlineState.value = _onlineState.value.copy(connected = false, message = "Онлайн-режим: войдите в аккаунт")
            return
        }
        try {
            val refreshed = online.refreshSession(stored.refreshToken)
            setSession(refreshed)
            profileStore.saveSession(
                StoredSession(refreshed.accessToken, refreshed.refreshToken, refreshed.userId, refreshed.expiresAt),
                remember = true
            )
            startRealtimeListener(refreshed)
            refreshFromServer(refreshed)
            if (profileStore.profile.first() == null) throw OnlineException("Профиль не найден. Войдите снова.")
            _onlineState.value = _onlineState.value.copy(
                connected = true, syncing = false, message = ONLINE_OK_MESSAGE,
                lastSyncAt = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            stopRealtimeListener()
            setSession(null)
            profileStore.clearSession()
            profileStore.clearProfile()
            friendsUi.value = FriendsUiData()
            _onlineState.value = _onlineState.value.copy(connected = false, message = "Онлайн-режим: войдите в аккаунт")
        } finally {
            updateAuth { it.copy(authReady = true) }
        }
    }

    fun openAuthScreen(screen: AuthScreen) {
        updateAuth { it.copy(screen = screen, message = null, busy = false) }
    }

    fun clearAuthMessage() {
        updateAuth { it.copy(message = null, userMessage = null) }
    }

    /** Показать пользователю информационное сообщение (например, правило команд). */
    fun showUserMessage(text: String) {
        updateAuth { it.copy(userMessage = text) }
    }

    /** Регистрация без почты: ник, Standoff 2 ID, пароль и повтор. Все проверки на сервере. */
    suspend fun submitRegistration(
        nickname: String,
        playerId: String,
        password: String,
        passwordRepeat: String,
        remember: Boolean
    ) {
        if (authUi.value.busy) return
        val cleanNick = Validation.cleanNickname(nickname)
        val cleanId = Validation.cleanPlayerId(playerId)
        val validationError = Validation.registrationError(cleanNick, cleanId, password, passwordRepeat)
        if (validationError != null) {
            updateAuth { it.copy(message = validationError) }
            return
        }
        if (!online.configured) {
            updateAuth { it.copy(message = "Регистрация доступна только в онлайн-режиме") }
            return
        }
        updateAuth { it.copy(busy = true, message = null) }
        try {
            val json = online.invokeAuth(
                "register",
                JSONObject()
                    .put("nickname", cleanNick)
                    .put("player_id", cleanId)
                    .put("password", password)
                    .put("password_repeat", passwordRepeat)
            )
            val newSession = online.parseAuthSession(json)
            finishUserLogin(newSession, remember)
            updateAuth {
                it.copy(
                    busy = false, message = null, screen = AuthScreen.Login,
                    sessionUserId = newSession.userId, adminSessionActive = false
                )
            }
            syncAchievements()
        } catch (e: Exception) {
            runCatching { session?.let { online.signOut(it.accessToken) } }
            stopRealtimeListener()
            setSession(null)
            profileStore.clearSession()
            profileStore.clearProfile()
            updateAuth {
                it.copy(
                    busy = false,
                    screen = AuthScreen.Register,
                    message = e.message ?: "Не удалось зарегистрироваться"
                )
            }
        }
    }

    /** Общий финиш входа/регистрации: безопасная сессия, профиль и подписка Realtime. */
    private suspend fun finishUserLogin(newSession: OnlineSession, remember: Boolean) {
        profileStore.clearProfile()
        profileStore.saveSession(
            StoredSession(newSession.accessToken, newSession.refreshToken, newSession.userId, newSession.expiresAt),
            remember = remember
        )
        setSession(newSession)
        startRealtimeListener(newSession)
        refreshFromServer(newSession)
        if (profileStore.profile.first() == null) {
            stopRealtimeListener()
            throw OnlineException("Профиль не найден. Повторите вход.")
        }
        _onlineState.value = _onlineState.value.copy(
            connected = true, syncing = false, message = ONLINE_OK_MESSAGE,
            lastSyncAt = System.currentTimeMillis()
        )
    }

    private fun startRealtimeListener(s: OnlineSession) {
        stopRealtimeListener()
        realtimeSocket = online.openRealtime(s.accessToken, s.userId) {
            scope.launch {
                if (session?.accessToken == s.accessToken) runCatching { refreshOnline() }
            }
        }
    }

    private fun stopRealtimeListener() {
        runCatching { realtimeSocket?.close(1000, "session closed") }
        realtimeSocket = null
    }

    suspend fun backToLogin() {
        updateAuth { it.copy(screen = AuthScreen.Login, message = null, busy = false) }
    }

    suspend fun backToRegister() {
        updateAuth { it.copy(screen = AuthScreen.Register, message = null, busy = false) }
    }

    /** Вход обычного пользователя по игровому нику и паролю через сервер Edge Function dc-auth. */
    suspend fun loginWithNickname(nickname: String, password: String, remember: Boolean) {
        if (authUi.value.busy) return
        val cleanNick = Validation.cleanNickname(nickname)
        if (cleanNick.isEmpty()) { updateAuth { it.copy(message = "Введите игровой ник") }; return }
        if (password.isEmpty()) { updateAuth { it.copy(message = "Введите пароль") }; return }
        updateAuth { it.copy(busy = true, message = null) }
        try {
            val json = online.invokeAuth(
                "login",
                JSONObject().put("nickname", cleanNick).put("password", password)
            )
            val newSession = online.parseAuthSession(json)
            finishUserLogin(newSession, remember)
            updateAuth { it.copy(busy = false, message = null, screen = AuthScreen.Login) }
            syncAchievements()
        } catch (e: Exception) {
            runCatching { session?.let { online.signOut(it.accessToken) } }
            stopRealtimeListener()
            setSession(null)
            profileStore.clearSession()
            profileStore.clearProfile()
            updateAuth { it.copy(busy = false, message = e.message ?: "Не удалось войти") }
        }
    }

    /** Отдельный вход администратора DUELCOVE (имя + пароль). Сессия не сохраняется на устройстве. */
    suspend fun adminLogin(adminName: String, password: String) {
        if (authUi.value.busy) return
        val cleanName = adminName.trim()
        val err = Validation.adminNameError(cleanName)
        if (err != null) { updateAuth { it.copy(message = err) }; return }
        if (password.isEmpty()) { updateAuth { it.copy(message = "Введите пароль администратора") }; return }
        updateAuth { it.copy(busy = true, message = null) }
        try {
            val json = online.invokeAuth(
                "admin_login",
                JSONObject().put("admin_name", cleanName).put("password", password)
            )
            val name = json.optJSONObject("admin")?.optString("name")?.ifBlank { cleanName } ?: cleanName
            val adminSession = online.parseAuthSession(json, isAdmin = true, adminName = name)
            profileStore.clearSession()
            profileStore.clearProfile()
            setSession(adminSession)
            startRealtimeListener(adminSession)
            refreshFromServer(adminSession)
            if (!adminData.value.isAdmin) {
                throw OnlineException("Сервер не подтвердил права администратора")
            }
            _onlineState.value = _onlineState.value.copy(
                connected = true, syncing = false, message = ONLINE_OK_MESSAGE,
                lastSyncAt = System.currentTimeMillis()
            )
            updateAuth {
                it.copy(busy = false, message = null, screen = AuthScreen.Login, adminSessionActive = true)
            }
        } catch (e: Exception) {
            stopRealtimeListener()
            setSession(null)
            profileStore.clearSession()
            profileStore.clearProfile()
            adminData.value = AdminData()
            updateAuth { it.copy(busy = false, message = e.message ?: "Не удалось войти в панель администратора") }
        }
    }

    /** Выход из аккаунта (обычного или администратора). */
    suspend fun logout() {
        val current = session
        if (current != null) runCatching { online.signOut(current.accessToken) }
        stopRealtimeListener()
        setSession(null)
        profileStore.clearSession()
        profileStore.clearProfile()
        adminData.value = AdminData()
        friendsUi.value = FriendsUiData()
        if (online.configured) {
            _onlineState.value = _onlineState.value.copy(
                connected = false, syncing = false, message = "Онлайн-режим: войдите в аккаунт"
            )
        }
        updateAuth {
            it.copy(
                screen = AuthScreen.Login, message = null, busy = false,
                sessionUserId = null, adminSessionActive = false, userMessage = null
            )
        }
    }

    suspend fun logoutAdmin() = logout()

    private suspend fun runOnlineRpc(name: String, params: JSONObject, refresh: Boolean = true): Result<String?> {
        return try {
            val s = ensureOnlineSession() ?: throw OnlineException(_onlineState.value.message)
            val raw = online.rpc(name, params, s.accessToken)
            if (refresh) refreshFromServer(s)
            _onlineState.value = _onlineState.value.copy(
                connected = true,
                syncing = false,
                message = ONLINE_OK_MESSAGE,
                lastSyncAt = System.currentTimeMillis()
            )
            Result.success(raw)
        } catch (e: Exception) {
            failOnline(e)
            Result.failure(e)
        }
    }

    private suspend fun failOnline(e: Throwable) {
        _onlineState.value = _onlineState.value.copy(
            connected = false,
            syncing = false,
            message = "Ошибка сервера: ${e.message ?: "нет связи"}"
        )
    }

    /** Публичная синхронизация (вызывается из UI и фонового цикла). */
    suspend fun refreshOnline() {
        if (!online.configured) return
        val s = ensureOnlineSession() ?: return
        try {
            _onlineState.value = _onlineState.value.copy(syncing = true)
            refreshFromServer(s)
            _onlineState.value = _onlineState.value.copy(
                connected = true,
                syncing = false,
                message = ONLINE_OK_MESSAGE,
                lastSyncAt = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            failOnline(e)
        }
    }

    private suspend fun refreshFromServer(s: OnlineSession) {
        val raw = online.rpc("dc_snapshot", JSONObject(), s.accessToken)
        applySnapshot(raw)
    }

    private suspend fun applySnapshot(raw: String) {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val localProfile = profileStore.profile.first()
        val me = root.optJSONArray("me")?.optJSONObject(0)
        if (me != null) {
            val serverNick = me.optString("nickname", localProfile?.nickname ?: "")
            val serverPlayer = me.optString("player_id", localProfile?.playerId ?: "")
            if (serverNick.isNotBlank() && serverPlayer.isNotBlank()) {
                val serverProfile = UserProfile(
                    nickname = serverNick,
                    playerId = serverPlayer,
                    registeredAt = me.longVal("created_at", localProfile?.registeredAt ?: System.currentTimeMillis()),
                    userId = me.optString("user_id", localProfile?.userId ?: session?.userId.orEmpty()),
                    isAdmin = false,
                    statikCode = me.str("statik_code").ifBlank { localProfile?.statikCode.orEmpty() },
                    avatarUrl = me.str("avatar_url")
                )
                if (serverProfile != localProfile) profileStore.save(serverProfile)
            }
        }

        val tournaments = root.optJSONArray("tournaments") ?: JSONArray()
        val participants = root.optJSONArray("participants") ?: JSONArray()
        val matches = root.optJSONArray("matches") ?: JSONArray()
        val sessions = root.optJSONArray("veto_sessions") ?: JSONArray()
        val actions = root.optJSONArray("veto_actions") ?: JSONArray()
        val messages = root.optJSONArray("messages") ?: JSONArray()
        val teams = root.optJSONArray("teams") ?: JSONArray()
        val members = root.optJSONArray("team_members") ?: JSONArray()
        val tickets = root.optJSONArray("tickets") ?: JSONArray()
        val ticketMessages = root.optJSONArray("ticket_messages") ?: JSONArray()
        val notifications = root.optJSONArray("notifications") ?: JSONArray()

        val publicArray = root.optJSONArray("profiles_public") ?: JSONArray()
        val publicProfiles = LinkedHashMap<String, PublicProfile>()
        for (i in 0 until publicArray.length()) {
            val o = publicArray.optJSONObject(i) ?: continue
            val pp = PublicProfile(
                userId = o.str("user_id"),
                nickname = o.str("nickname"),
                playerId = o.str("player_id"),
                avatarUrl = o.str("avatar_url"),
                creatorStatus = o.str("creator_status", "NONE"),
                creatorBadgeColor = o.str("creator_badge_color"),
                teamBadge = o.str("team_badge", "NONE")
            )
            if (pp.userId.isNotBlank()) publicProfiles[pp.userId] = pp
        }
        val storeArray = root.optJSONArray("store_items") ?: JSONArray()
        val storeItems = (0 until storeArray.length()).mapNotNull { i ->
            val o = storeArray.optJSONObject(i) ?: return@mapNotNull null
            StoreItem(
                id = o.longVal("id"),
                category = o.str("category"),
                name = o.str("name"),
                description = o.str("description"),
                price = o.str("price"),
                imageUrl = o.str("image_url"),
                sortOrder = o.intVal("sort_order")
            )
        }
        val appArray = root.optJSONArray("creator_applications") ?: JSONArray()
        val creatorApplications = (0 until appArray.length()).mapNotNull { i ->
            val o = appArray.optJSONObject(i) ?: return@mapNotNull null
            CreatorApplication(
                id = o.longVal("id"),
                userId = o.str("user_id"),
                platform = o.str("platform"),
                subscriberCount = o.longVal("subscriber_count"),
                status = o.str("status"),
                appliedAt = o.longVal("applied_at"),
                adminNotes = o.str("admin_notes")
            )
        }
        adminData.value = adminData.value.copy(
            isAdmin = root.optBoolean("is_admin", false),
            adminName = root.str("admin_name"),
            users = parseAdminUsers(root.optJSONArray("admin_users")),
            log = parseAdminLog(root.optJSONArray("admin_log")),
            publicProfiles = publicProfiles,
            storeItems = storeItems,
            creatorApplications = creatorApplications
        )
        val userId = session?.userId ?: localProfile?.userId.orEmpty()
        val teamEntities = (0 until teams.length()).mapNotNull { i -> teams.optJSONObject(i)?.let { parseTeam(it) } }
        val teamCaptainById = teamEntities.associate { it.id to it.captainUserId }
        val memberEntities = (0 until members.length()).mapNotNull { i ->
            val o = members.optJSONObject(i) ?: return@mapNotNull null
            parseMember(o, userId)
        }
        val participantEntities = (0 until participants.length()).mapNotNull { i ->
            val o = participants.optJSONObject(i) ?: return@mapNotNull null
            val captainUserId = o.optString("captain_user_id", "")
            val teamId = o.optLong("team_id", 0)
            parseParticipant(o).copy(
                isUser = userId.isNotBlank() &&
                    (captainUserId == userId || teamCaptainById[teamId] == userId)
            )
        }
        val tournamentEntities = (0 until tournaments.length()).mapNotNull { i ->
            tournaments.optJSONObject(i)?.let { parseTournament(it) }
        }
        val matchEntities = (0 until matches.length()).mapNotNull { i ->
            matches.optJSONObject(i)?.let { parseMatch(it) }
        }
        val sessionEntities = (0 until sessions.length()).mapNotNull { i ->
            sessions.optJSONObject(i)?.let { parseVetoSession(it) }
        }
        val actionEntities = (0 until actions.length()).mapNotNull { i ->
            actions.optJSONObject(i)?.let { parseVetoAction(it) }
        }
        val messageEntities = (0 until messages.length()).mapNotNull { i ->
            messages.optJSONObject(i)?.let { parseMessage(it) }
        }
        val ticketEntities = (0 until tickets.length()).mapNotNull { i ->
            tickets.optJSONObject(i)?.let { parseTicket(it) }
        }
        val ticketMessageEntities = (0 until ticketMessages.length()).mapNotNull { i ->
            ticketMessages.optJSONObject(i)?.let { parseTicketMessage(it) }
        }
        val notificationEntities = (0 until notifications.length()).mapNotNull { i ->
            val o = notifications.optJSONObject(i) ?: return@mapNotNull null
            NotificationEntity(
                type = o.str("type", "SYSTEM"),
                title = o.str("title"),
                body = o.str("body"),
                createdAt = o.longVal("created_at"),
                isRead = o.optBoolean("is_read", false),
                remoteId = o.longVal("id")
            )
        }
        val friendsArray = root.optJSONArray("friends") ?: JSONArray()
        val friendRequestsObj = root.optJSONObject("friend_requests")
        val friendEntities = (0 until friendsArray.length()).mapNotNull { i ->
            friendsArray.optJSONObject(i)?.let { parseFriend(it) }
        }
        val incomingRequests = parseFriendRequests(friendRequestsObj?.optJSONArray("incoming"))
        val outgoingRequests = parseFriendRequests(friendRequestsObj?.optJSONArray("outgoing"))

        db.withTransaction {
            matchRoomDao.deleteAllMessages()
            matchRoomDao.deleteAllTicketMessages()
            matchRoomDao.deleteAllTickets()
            vetoDao.deleteAllActions()
            vetoDao.deleteAllSessions()
            tournamentDao.deleteAllMatches()
            tournamentDao.deleteAllParticipants()
            tournamentDao.deleteAllTournaments()
            teamDao.deleteAllMembers()
            teamDao.deleteAllTeams()

            teamEntities.forEach { teamDao.insert(it) }
            memberEntities.forEach { teamDao.insertMember(it) }
            tournamentEntities.forEach { tournamentDao.insert(it) }
            participantEntities.forEach { tournamentDao.insertParticipant(it) }
            if (matchEntities.isNotEmpty()) tournamentDao.insertMatches(matchEntities)
            sessionEntities.forEach { vetoDao.upsertSession(it) }
            actionEntities.forEach { vetoDao.insertAction(it) }
            messageEntities.forEach {             matchRoomDao.insertMessage(it) }
            ticketEntities.forEach { matchRoomDao.insertTicket(it) }
            ticketMessageEntities.forEach { matchRoomDao.insertTicketMessage(it) }
            notificationDao.deleteAll()
            notificationEntities.forEach { notificationDao.insert(it) }
        }
        friendsUi.value = friendsUi.value.copy(
            friends = friendEntities,
            incoming = incomingRequests,
            outgoing = outgoingRequests
        )
        recordOnlineFinishedMatches(tournamentEntities, participantEntities, matchEntities, userId)
        syncAchievements()
    }

    private suspend fun recordOnlineFinishedMatches(
        tournaments: List<TournamentEntity>,
        participants: List<ParticipantEntity>,
        matches: List<BracketMatchEntity>,
        userId: String
    ) {
        if (userId.isBlank()) return
        val now = System.currentTimeMillis()
        for (m in matches) {
            if (!m.finished || m.teamAId == null || m.teamBId == null || m.winnerId == null) continue
            val aId = m.teamAId
            val bId = m.teamBId
            val tournament = tournaments.firstOrNull { it.id == m.tournamentId } ?: continue
            val userParticipant = participants.firstOrNull {
                it.tournamentId == m.tournamentId && it.isUser && (it.teamId == aId || it.teamId == bId)
            } ?: continue
            val isA = userParticipant.teamId == aId
            val opponentId = if (isA) bId else aId
            val opponent = teamDao.getById(opponentId)?.name ?: "Соперник"
            val playedAt = if (m.updatedAt > 0) m.updatedAt else now
            if (matchDao.countUserMatch(m.tournamentId, userParticipant.name, opponent, playedAt) > 0) continue
            val scoreFor = if (isA) m.scoreA else m.scoreB
            val scoreAgainst = if (isA) m.scoreB else m.scoreA
            val won = m.winnerId == userParticipant.teamId
            matchDao.insert(
                UserMatchEntity(
                    tournamentId = m.tournamentId,
                    tournamentTitle = tournament.title,
                    teamName = userParticipant.name,
                    opponent = opponent,
                    scoreFor = scoreFor,
                    scoreAgainst = scoreAgainst,
                    result = if (won) MatchOutcome.WIN.name else MatchOutcome.LOSS.name,
                    playedAt = playedAt
                )
            )
        }
    }

    // ---------------------------------------------------------------- Профиль

    /** Локальный режим (сервер не настроен): создание локального профиля. */
    suspend fun register(nickname: String, playerId: String, isAdminRequested: Boolean = false) {
        if (online.configured) return
        val cleanNick = Validation.cleanNickname(nickname)
        val cleanId = Validation.cleanPlayerId(playerId)
        val now = System.currentTimeMillis()
        profileStore.save(
            UserProfile(
                nickname = cleanNick,
                playerId = cleanId,
                registeredAt = now,
                userId = UUID.randomUUID().toString(),
                isAdmin = isAdminRequested
            )
        )
        notify(
            NotificationType.SYSTEM, "Добро пожаловать в DUELCOVE!",
            "Профиль «$cleanNick» создан. Соберите команду из 5 игроков и зарегистрируйте её на турнир."
        )
        syncAchievements()
    }

    /** Изменение ника и игрового ID. В онлайн-режиме требует подтверждения паролем на сервере. */
    suspend fun updateProfile(nickname: String, playerId: String, password: String? = null) {
        val current = profileStore.profile.first() ?: return
        val cleanNick = Validation.cleanNickname(nickname)
        val cleanId = Validation.cleanPlayerId(playerId)
        val err = Validation.nicknameError(cleanNick) ?: Validation.playerIdError(cleanId)
        if (err != null) { updateAuth { it.copy(userMessage = err) }; return }
        if (online.configured) {
            val s = ensureOnlineSession()
            if (s == null || s.isAdminSession) {
                updateAuth { it.copy(userMessage = "Требуется вход игрока") }
                return
            }
            if (password.isNullOrEmpty()) {
                updateAuth { it.copy(userMessage = "Введите текущий пароль для подтверждения изменений") }
                return
            }
            try {
                val json = online.invokeAuth(
                    "update_profile",
                    JSONObject()
                        .put("password", password)
                        .put("nickname", cleanNick)
                        .put("player_id", cleanId),
                    userToken = s.accessToken
                )
                val profileObj = json.optJSONObject("profile")
                val updated = current.copy(
                    nickname = profileObj?.optString("nickname")?.ifBlank { cleanNick } ?: cleanNick,
                    playerId = profileObj?.optString("player_id")?.ifBlank { cleanId } ?: cleanId
                )
                profileStore.save(updated)
                updateAuth { it.copy(userMessage = "Профиль обновлён") }
                refreshOnline()
            } catch (e: Exception) {
                updateAuth { it.copy(userMessage = e.message ?: "Не удалось изменить профиль") }
            }
            return
        }
        profileStore.save(current.copy(nickname = cleanNick, playerId = cleanId))
    }

    // ---------------------------------------------------------------- Аватар

    suspend fun uploadAvatar(uriString: String) {
        if (!online.configured) { updateAuth { it.copy(userMessage = "Аватар доступен только в онлайн-режиме") }; return }
        val s = ensureOnlineSession()
        if (s == null || s.isAdminSession) { updateAuth { it.copy(userMessage = "Требуется вход игрока") }; return }
        try {
            val uri = Uri.parse(uriString)
            val original = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: throw OnlineException("Не удалось прочитать изображение")
            val maxSide = 512
            val scale = minOf(1.0, maxSide.toDouble() / maxOf(original.width, original.height).coerceAtLeast(1))
            val width = (original.width * scale).toInt().coerceAtLeast(1)
            val height = (original.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1.0) Bitmap.createScaledBitmap(original, width, height, true) else original
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            val bytes = out.toByteArray()
            if (bytes.size > 2097152) throw OnlineException("Файл слишком большой: максимум 2 МБ")
            val objectName = "${s.userId}/avatar_${System.currentTimeMillis()}.jpg"
            val oldUrl = profileStore.profile.first()?.avatarUrl.orEmpty()
            val url = online.uploadAvatar(s.accessToken, objectName, bytes)
            val result = runOnlineRpc(
                "dc_avatar_set",
                JSONObject()
                    .put("p_url", url)
                    .put("p_file_name", objectName)
                    .put("p_file_size", bytes.size)
                    .put("p_width", width)
                    .put("p_height", height),
                refresh = false
            )
            if (result.isFailure) throw OnlineException(result.exceptionOrNull()?.message ?: "Не удалось сохранить аватар")
            profileStore.profile.first()?.let { profileStore.save(it.copy(avatarUrl = url)) }
            if (oldUrl.isNotBlank() && oldUrl != url) {
                val marker = "/storage/v1/object/public/avatars/"
                val oldPath = oldUrl.substringAfter(marker, "")
                if (oldPath.startsWith("${s.userId}/")) online.deleteAvatar(s.accessToken, oldPath)
            }
            refreshOnline()
            updateAuth { it.copy(userMessage = "Аватар обновлён") }
        } catch (e: Exception) {
            updateAuth { it.copy(userMessage = e.message ?: "Не удалось загрузить аватар") }
        }
    }

    suspend fun clearAvatar() {
        if (!online.configured) {
            profileStore.profile.first()?.let { profileStore.save(it.copy(avatarUrl = "")) }
            return
        }
        val s = ensureOnlineSession()
        val oldUrl = profileStore.profile.first()?.avatarUrl.orEmpty()
        val result = runOnlineRpc("dc_avatar_clear", JSONObject())
        if (result.isSuccess) {
            if (s != null && oldUrl.isNotBlank()) {
                val oldPath = oldUrl.substringAfter("/storage/v1/object/public/avatars/", "")
                if (oldPath.startsWith("${s.userId}/")) online.deleteAvatar(s.accessToken, oldPath)
            }
            profileStore.profile.first()?.let { profileStore.save(it.copy(avatarUrl = "")) }
            updateAuth { it.copy(userMessage = "Аватар удалён") }
        } else {
            updateAuth { it.copy(userMessage = result.exceptionOrNull()?.message ?: "Не удалось удалить аватар") }
        }
    }

    // ---------------------------------------------------------------- Контент-мейкеры и галочки

    suspend fun applyCreatorStatus(platform: String, subscribers: Long) {
        if (!online.configured) { updateAuth { it.copy(userMessage = "Заявки доступны только в онлайн-режиме") }; return }
        val result = runOnlineRpc(
            "dc_apply_creator_status",
            JSONObject().put("p_platform", platform).put("p_subscriber_count", subscribers)
        )
        updateAuth {
            it.copy(
                userMessage = if (result.isSuccess) "Заявка отправлена на проверку администрации"
                else (result.exceptionOrNull()?.message ?: "Не удалось отправить заявку")
            )
        }
    }

    suspend fun adminSearchUser(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) {
            adminData.value = adminData.value.copy(foundUser = null)
            updateAuth { it.copy(userMessage = "Введите STATIK или Standoff 2 ID") }
            return
        }
        try {
            val s = ensureOnlineSession() ?: throw OnlineException("Войдите как администратор")
            val raw = online.rpc("dc_find_user_by_statik_or_pid", JSONObject().put("p_search", clean), s.accessToken)
            val o = SupabaseService.parseObject(raw)
            if (o == null || o.optString("user_id").isBlank()) {
                adminData.value = adminData.value.copy(foundUser = null)
                updateAuth { it.copy(userMessage = "Пользователь не найден") }
            } else {
                adminData.value = adminData.value.copy(
                    foundUser = AdminUserInfo(
                        userId = o.str("user_id"),
                        statik = o.longVal("statik"),
                        statikCode = o.str("statik_code"),
                        nickname = o.str("nickname"),
                        playerId = o.str("player_id"),
                        createdAt = 0,
                        isBlocked = o.optBoolean("is_blocked", false),
                        blockedReason = "",
                        teams = emptyList(),
                        bans = emptyList(),
                        avatarUrl = o.str("avatar_url"),
                        creatorStatus = o.str("creator_status", "NONE"),
                        creatorBadgeColor = o.str("creator_badge_color"),
                        teamBadge = o.str("team_badge", "NONE")
                    )
                )
            }
        } catch (e: Exception) {
            failOnline(e)
            updateAuth { it.copy(userMessage = e.message ?: "Не удалось выполнить поиск") }
        }
    }

    fun clearAdminSearch() {
        adminData.value = adminData.value.copy(foundUser = null)
    }

    private suspend fun runAdminBadgeRpc(name: String, params: JSONObject, okText: String) {
        val result = runOnlineRpc(name, params)
        updateAuth {
            it.copy(userMessage = if (result.isSuccess) okText else (result.exceptionOrNull()?.message ?: "Не удалось выполнить операцию"))
        }
        if (result.isSuccess) adminData.value = adminData.value.copy(foundUser = null)
    }

    suspend fun adminSetCreatorStatus(userId: String, platform: String, status: String, subscribers: Long) {
        runAdminBadgeRpc(
            "dc_admin_set_creator_status",
            JSONObject().put("p_user_id", userId).put("p_platform", platform)
                .put("p_status", status).put("p_subscriber_count", subscribers),
            "Статус создателя назначен"
        )
    }

    suspend fun adminClearCreatorStatus(userId: String) {
        runAdminBadgeRpc(
            "dc_admin_clear_creator_status",
            JSONObject().put("p_user_id", userId),
            "Статус создателя снят"
        )
    }

    suspend fun adminSetTeamBadge(userId: String, badge: String) {
        runAdminBadgeRpc(
            "dc_admin_set_team_badge",
            JSONObject().put("p_user_id", userId).put("p_badge_type", badge),
            "Статус Team DUELCOVE назначен"
        )
    }

    suspend fun adminClearTeamBadge(userId: String) {
        runAdminBadgeRpc(
            "dc_admin_clear_team_badge",
            JSONObject().put("p_user_id", userId),
            "Статус Team DUELCOVE снят"
        )
    }

    suspend fun adminReviewApplication(appId: Long, approve: Boolean, status: String = "") {
        val params = JSONObject().put("p_app_id", appId).put("p_approve", approve).put("p_notes", "")
        if (approve && status.isNotBlank()) params.put("p_status", status)
        runAdminBadgeRpc("dc_admin_review_creator_application", params, if (approve) "Заявка одобрена" else "Заявка отклонена")
    }

    // ---------------------------------------------------------------- Команды

    private fun isCaptainOf(team: TeamEntity?, profile: UserProfile): Boolean {
        if (team == null) return false
        if (team.captainUserId.isNotBlank()) return team.captainUserId == profile.userId
        return team.isUserCreated && team.captainName == profile.nickname
    }

    suspend fun createTeam(name: String, tag: String, emblem: Int, description: String): Long? {
        val profile = profileStore.profile.first() ?: return null
        val cleanName = name.trim()
        val cleanTag = Validation.cleanTeamTag(tag)
        val id = newId()
        if (online.configured) {
            val params = JSONObject()
                .put("p_id", id)
                .put("p_name", cleanName)
                .put("p_tag", cleanTag)
                .put("p_emblem", emblem.coerceIn(0, 5))
                .put("p_description", description.trim())
            val result = runOnlineRpc("dc_create_team", params)
            if (result.isFailure) {
                updateAuth { it.copy(userMessage = result.exceptionOrNull()?.message ?: "Не удалось создать команду") }
                return null
            }
            updateAuth { it.copy(userMessage = "Команда создана") }
        } else {
            val alreadyInTeam = teamDao.getMembers().any { it.userId == profile.userId }
            if (!TeamRules.canCreateTeam(if (alreadyInTeam) 1L else null)) {
                updateAuth { it.copy(userMessage = TeamRules.ALREADY_IN_TEAM) }
                return null
            }
            db.withTransaction {
                teamDao.insert(
                    TeamEntity(
                        id = id,
                        name = cleanName,
                        tag = cleanTag,
                        emblem = emblem.coerceIn(0, 5),
                        description = description.trim(),
                        captainName = profile.nickname,
                        isUserCreated = true,
                        isDemo = false,
                        createdAt = System.currentTimeMillis(),
                        captainUserId = profile.userId,
                        ownerUserId = profile.userId
                    )
                )
                teamDao.insertMember(
                    TeamMemberEntity(
                        teamId = id,
                        name = profile.nickname,
                        playerId = profile.playerId,
                        isCaptain = true,
                        isUser = true,
                        userId = profile.userId
                    )
                )
            }
        updateAuth { it.copy(userMessage = "Команда создана") }
    }
        notify(
            NotificationType.TEAM, "Команда создана",
            "Команда «$cleanName» [$cleanTag] готова к турнирам. Добавьте в состав ещё 4 игроков."
        )
        syncAchievements()
        return id
    }

    suspend fun joinTeam(teamId: Long) {
        val profile = profileStore.profile.first() ?: return
        if (online.configured) {
            val result = runOnlineRpc("dc_join_team", JSONObject().put("p_team_id", teamId))
            updateAuth {
                it.copy(userMessage = if (result.isSuccess) "Вы вступили в команду"
                    else (result.exceptionOrNull()?.message ?: "Не удалось вступить в команду"))
            }
            return
        }
        val team = teamDao.getById(teamId) ?: return
        val members = teamDao.membersOf(teamId)
        if (members.any { it.userId == profile.userId }) return
        val currentMembership = teamDao.getMembers().firstOrNull { it.userId == profile.userId }
        if (!TeamRules.canJoinTeam(currentMembership?.teamId, teamId)) {
            updateAuth { it.copy(userMessage = TeamRules.ALREADY_IN_TEAM) }
            return
        }
        if (members.size >= GameFormat.FIVE_V_FIVE.teamSize) {
            updateAuth { it.copy(userMessage = "В составе уже 5 игроков") }
            return
        }
        teamDao.insertMember(
            TeamMemberEntity(
                teamId = teamId,
                name = profile.nickname,
                playerId = profile.playerId,
                isCaptain = false,
                isUser = true,
                userId = profile.userId
            )
        )
        updateAuth { it.copy(userMessage = "Вы вступили в команду") }
        notify(
            NotificationType.TEAM, "Вы вступили в команду",
            "Команда «${team.name}» теперь в вашем списке. Можно регистрироваться на турниры."
        )
        syncAchievements()
    }

    suspend fun leaveTeam(teamId: Long) {
        val profile = profileStore.profile.first() ?: return
        if (online.configured) {
            val result = runOnlineRpc("dc_leave_team", JSONObject().put("p_team_id", teamId))
            updateAuth {
                it.copy(userMessage = if (result.isSuccess) "Вы покинули команду"
                    else (result.exceptionOrNull()?.message ?: "Не удалось покинуть команду"))
            }
            return
        }
        val member = teamDao.membersOf(teamId).firstOrNull { it.isUser || it.userId == profile.userId } ?: return
        if (!TeamRules.canLeaveTeam(member.isCaptain)) {
            updateAuth { it.copy(userMessage = TeamRules.CAPTAIN_CANNOT_LEAVE) }
            return
        }
        teamDao.deleteMember(member)
        updateAuth { it.copy(userMessage = "Вы покинули команду") }
    }

    /** Капитан удаляет команду: участники освобождаются, история сохраняется. */
    suspend fun deleteTeam(teamId: Long) {
        if (!online.configured) return
        val result = runOnlineRpc("dc_team_delete", JSONObject().put("p_team_id", teamId))
        updateAuth {
            it.copy(userMessage = if (result.isSuccess) "Команда удалена"
                else (result.exceptionOrNull()?.message ?: "Не удалось удалить команду"))
        }
    }

    /** Капитан передаёт капитанство участнику команды. */
    suspend fun transferCaptain(teamId: Long, newCaptainUserId: String) {
        if (!online.configured) return
        val result = runOnlineRpc(
            "dc_team_transfer_captain",
            JSONObject().put("p_team_id", teamId).put("p_new_captain_user_id", newCaptainUserId)
        )
        updateAuth {
            it.copy(userMessage = if (result.isSuccess) "Капитанство передано"
                else (result.exceptionOrNull()?.message ?: "Не удалось передать капитанство"))
        }
    }

    /** Капитан добавляет игрока в состав. */
    suspend fun addTeamMember(teamId: Long, name: String, playerId: String): Boolean {
        val profile = profileStore.profile.first() ?: return false
        if (online.configured) {
            val params = JSONObject()
                .put("p_team_id", teamId)
                .put("p_name", name.trim())
                .put("p_player_id", playerId.trim())
            val result = runOnlineRpc("dc_add_member", params)
            if (result.isFailure) updateAuth { it.copy(userMessage = result.exceptionOrNull()?.message ?: "Не удалось добавить игрока") }
            return result.isSuccess
        }
        val team = teamDao.getById(teamId) ?: return false
        if (!isCaptainOf(team, profile)) return false
        val members = teamDao.membersOf(teamId)
        if (members.size >= GameFormat.FIVE_V_FIVE.teamSize) return false
        val cleanName = name.trim()
        val cleanId = playerId.trim()
        if (Validation.nicknameError(cleanName) != null) return false
        if (Validation.playerIdError(cleanId) != null) return false
        if (members.any { it.playerId.equals(cleanId, ignoreCase = true) }) return false
        teamDao.insertMember(
            TeamMemberEntity(
                teamId = teamId,
                name = cleanName,
                playerId = cleanId,
                isCaptain = false,
                isUser = false
            )
        )
        notify(
            NotificationType.TEAM, "Состав обновлён",
            "Игрок «$cleanName» добавлен в команду «${team.name}». Игроков: ${members.size + 1}/5."
        )
        return true
    }

    suspend fun removeTeamMember(memberId: Long): Boolean {
        val profile = profileStore.profile.first() ?: return false
        if (online.configured) {
            val result = runOnlineRpc("dc_remove_member", JSONObject().put("p_member_id", memberId))
            if (result.isFailure) updateAuth { it.copy(userMessage = result.exceptionOrNull()?.message ?: "Не удалось удалить игрока") }
            return result.isSuccess
        }
        val member = teamDao.getMemberById(memberId) ?: return false
        if (member.isCaptain) return false
        val team = teamDao.getById(member.teamId) ?: return false
        if (!isCaptainOf(team, profile)) return false
        teamDao.deleteMember(member)
        notify(
            NotificationType.TEAM, "Состав обновлён",
            "Игрок «${member.name}» удалён из команды «${team.name}»."
        )
        return true
    }

    // ---------------------------------------------------------------- Турниры (администратор)

    suspend fun createTournament(
        title: String,
        description: String,
        maxTeams: Int,
        qualifierCount: Int,
        qualificationDays: Int,
        matchFormat: VetoFormat,
        mapPool: List<String>,
        resultRule: ResultRule,
        resultRulesText: String,
        startAt: Long
    ): Long? {
        if (!isAdminAllowed()) return null
        val mainTeams = if (maxTeams == 4) 4 else 8
        val qualifiers = qualifierCount.coerceIn(2, mainTeams)
        val days = qualificationDays.coerceIn(1, 5)
        val pool = mapPool.filter { it in MapPool.ids }.distinct()
        if (!VetoEngine.isPoolValid(matchFormat, pool.size)) return null
        if (Validation.tournamentTitleError(title) != null) return null
        if (Validation.tournamentDescriptionError(description) != null) return null
        val id = newId()
        val now = System.currentTimeMillis()
        if (online.configured) {
            val params = JSONObject()
                .put("p_id", id)
                .put("p_title", title.trim())
                .put("p_description", description.trim())
                .put("p_max_teams", mainTeams)
                .put("p_qualifier_count", qualifiers)
                .put("p_qualification_days", days)
                .put("p_match_format", matchFormat.name)
                .put("p_map_pool", pool.joinToString(","))
                .put("p_result_rule", resultRule.name)
                .put("p_result_rules_text", resultRulesText.trim().take(400))
                .put("p_start_at", startAt)
            val result = runOnlineRpc("dc_create_tournament", params)
            if (result.isFailure) return null
        } else {
            tournamentDao.insert(
                TournamentEntity(
                    id = id,
                    title = title.trim(),
                    description = description.trim().ifEmpty {
                        "Командный турнир 5 на 5. Участие бесплатное, без взносов и денежных призов."
                    },
                    format = GameFormat.FIVE_V_FIVE.name,
                    status = TournamentStatus.DRAFT.name,
                    maxTeams = mainTeams,
                    startAt = startAt,
                    isDemo = false,
                    isCustom = true,
                    qualifierCount = qualifiers,
                    matchFormat = matchFormat.name,
                    qualificationDays = days,
                    mapPool = pool.joinToString(","),
                    resultRule = resultRule.name,
                    resultRulesText = resultRulesText.trim().take(400),
                    createdAt = now
                )
            )
        }
        notify(
            NotificationType.TOURNAMENT, "Турнир создан",
            "«${title.trim()}» создан как черновик. Запустите регистрацию команд в административной панели."
        )
        return id
    }

    /** Изменение настроек до запуска квалификации. */
    suspend fun updateTournamentSettings(
        tournamentId: Long,
        title: String,
        description: String,
        qualificationDays: Int,
        qualifierCount: Int,
        matchFormat: VetoFormat,
        mapPool: List<String>,
        resultRule: ResultRule,
        resultRulesText: String
    ): Boolean {
        if (!isAdminAllowed()) return false
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        val status = TournamentStatus.parse(tournament.status)
        if (status != TournamentStatus.DRAFT && status != TournamentStatus.REG_OPEN) return false
        if (Validation.tournamentTitleError(title) != null) return false
        if (Validation.tournamentDescriptionError(description) != null) return false
        val mainTeams = tournament.maxTeams
        val qualifiers = qualifierCount.coerceIn(2, mainTeams)
        val days = qualificationDays.coerceIn(1, 5)
        val pool = mapPool.filter { it in MapPool.ids }.distinct()
        if (!VetoEngine.isPoolValid(matchFormat, pool.size)) return false
        if (online.configured) {
            val params = JSONObject()
                .put("p_id", tournamentId)
                .put("p_title", title.trim())
                .put("p_description", description.trim())
                .put("p_qualification_days", days)
                .put("p_qualifier_count", qualifiers)
                .put("p_match_format", matchFormat.name)
                .put("p_map_pool", pool.joinToString(","))
                .put("p_result_rule", resultRule.name)
                .put("p_result_rules_text", resultRulesText.trim().take(400))
            return runOnlineRpc("dc_update_tournament_settings", params).isSuccess
        }
        tournamentDao.update(
            tournament.copy(
                title = title.trim(),
                description = description.trim(),
                qualificationDays = days,
                qualifierCount = qualifiers,
                matchFormat = matchFormat.name,
                mapPool = pool.joinToString(","),
                resultRule = resultRule.name,
                resultRulesText = resultRulesText.trim().take(400)
            )
        )
        return true
    }

    suspend fun startRegistration(tournamentId: Long): Boolean {
        if (!isAdminAllowed()) return false
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.DRAFT) return false
        if (online.configured) {
            return runOnlineRpc("dc_start_registration", JSONObject().put("p_id", tournamentId)).isSuccess
        }
        tournamentDao.update(tournament.copy(status = TournamentStatus.REG_OPEN.name))
        notify(
            NotificationType.TOURNAMENT, "Регистрация открыта",
            "«${tournament.title}» принимает заявки команд 5 на 5."
        )
        return true
    }

    suspend fun registerForTournament(tournamentId: Long, teamId: Long?) {
        val profile = profileStore.profile.first() ?: return
        val tournament = tournamentDao.getById(tournamentId) ?: return
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.REG_OPEN) return
        val team = teamId?.let { teamDao.getById(it) } ?: return
        if (!isCaptainOf(team, profile)) return
        val members = teamDao.membersOf(team.id)
        if (members.size < GameFormat.FIVE_V_FIVE.teamSize) return
        val existing = tournamentDao.participantsOf(tournamentId)
        if (existing.any { it.teamId == team.id }) return
        if (existing.size >= tournament.maxTeams * 2) return

        if (online.configured) {
            val params = JSONObject()
                .put("p_tournament_id", tournamentId)
                .put("p_team_id", team.id)
                .put("p_participant_id", newId())
            if (runOnlineRpc("dc_register", params).isFailure) return
        } else {
            val hasQualification = tournament.qualifierCount in 1 until tournament.maxTeams
            val participant = ParticipantEntity(
                tournamentId = tournamentId,
                name = team.name,
                tag = team.tag,
                roster = members.take(GameFormat.FIVE_V_FIVE.teamSize).joinToString(", ") { it.name },
                isUser = true,
                teamId = team.id,
                emblem = team.emblem,
                status = if (hasQualification) ParticipantStatus.IN_QUALIFICATION.name else ParticipantStatus.QUALIFIED.name,
                qualifiedVia = if (hasQualification) "" else "DIRECT",
                captainName = members.firstOrNull { it.isCaptain }?.name ?: team.captainName,
                captainPlayerId = members.firstOrNull { it.isCaptain }?.playerId ?: profile.playerId,
                captainUserId = profile.userId,
                registeredAt = System.currentTimeMillis()
            )
            tournamentDao.insertParticipant(participant)
        }
        notify(
            NotificationType.TOURNAMENT, "Команда зарегистрирована",
            "«${team.name}» участвует в турнире «${tournament.title}»."
        )
        syncAchievements()
    }

    suspend fun cancelRegistration(tournamentId: Long, teamId: Long? = null) {
        val profile = profileStore.profile.first() ?: return
        val tournament = tournamentDao.getById(tournamentId) ?: return
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.REG_OPEN) return
        val participant = tournamentDao.participantsOf(tournamentId).firstOrNull { p ->
            val team = teamDao.getById(p.teamId)
            p.isUser || isCaptainOf(team, profile) || (teamId != null && p.teamId == teamId && isCaptainOf(team, profile))
        } ?: return
        if (online.configured) {
            runOnlineRpc(
                "dc_cancel_registration",
                JSONObject().put("p_tournament_id", tournamentId).put("p_team_id", participant.teamId)
            )
            return
        }
        tournamentDao.deleteParticipant(participant)
    }

    /** Место организатора в основном турнире (без квалификации). */
    suspend fun promoteWildcard(tournamentId: Long, participantId: Long): Boolean {
        if (!isAdminAllowed()) return false
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        val status = TournamentStatus.parse(tournament.status)
        if (status != TournamentStatus.REG_OPEN && status != TournamentStatus.QUALIFICATION_FINISHED) return false
        val wildcardSlots = tournament.maxTeams - tournament.qualifierCount
        if (wildcardSlots <= 0) return false
        val participants = tournamentDao.participantsOf(tournamentId)
        val target = participants.firstOrNull { it.id == participantId } ?: return false
        val targetStatus = ParticipantStatus.parse(target.status)
        if (targetStatus != ParticipantStatus.IN_QUALIFICATION && targetStatus != ParticipantStatus.ELIMINATED) return false
        val used = participants.count {
            it.status == ParticipantStatus.QUALIFIED.name && it.qualifiedVia == "WILDCARD"
        }
        if (used >= wildcardSlots) return false
        if (online.configured) {
            val params = JSONObject().put("p_tournament_id", tournamentId).put("p_participant_id", participantId)
            return runOnlineRpc("dc_wildcard", params).isSuccess
        }
        tournamentDao.updateParticipant(
            target.copy(status = ParticipantStatus.QUALIFIED.name, qualifiedVia = "WILDCARD")
        )
        notify(
            NotificationType.TOURNAMENT, "Место организатора",
            "Команда «${target.name}» допущена в основной турнир «${tournament.title}» без квалификации."
        )
        return true
    }

    suspend fun remindTournament(tournamentId: Long) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        notify(
            NotificationType.TOURNAMENT, "Турнир скоро начнётся",
            "«${tournament.title}» стартует ${DateFormat.dateTime(tournament.startAt)}. Напоминание сохранено."
        )
    }

    /**
     * Запуск квалификации (или сразу основного турнира, если квалификация не нужна
     * либо команд в квалификации недостаточно). Только администратор.
     */
    suspend fun startTournament(tournamentId: Long): Boolean {
        if (!isAdminAllowed()) return false
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.REG_OPEN) return false
        val participants = tournamentDao.participantsOf(tournamentId)
        if (participants.size < 2) return false
        val mainTeams = tournament.maxTeams
        val qualifierCount = tournament.qualifierCount
        val wildcards = participants.filter {
            it.status == ParticipantStatus.QUALIFIED.name && it.qualifiedVia == "WILDCARD"
        }
        val qualifierPool = participants.filter { it.status == ParticipantStatus.IN_QUALIFICATION.name }
        val needQualification = qualifierCount in 1 until mainTeams && qualifierPool.size > qualifierCount

        if (needQualification) {
            val seeds = qualifierPool.sortedWith(compareBy({ it.registeredAt }, { it.id }))
                .map { it.teamId }.filter { it > 0 }.distinct()
            if (seeds.size < 2) return false
            val bracket = BracketEngine.generate(tournamentId, seeds, TournamentStage.QUALIFICATION.name)
            val now = System.currentTimeMillis()
            val endsAt = now + tournament.qualificationDays.coerceIn(1, 5) * DAY_MS
            if (online.configured) {
                val params = JSONObject()
                    .put("p_tournament_id", tournamentId)
                    .put("p_matches", matchesToJson(bracket.map { it.toEntity(tournamentId) }, now))
                    .put("p_ends_at", endsAt)
                    .put("p_days", tournament.qualificationDays.coerceIn(1, 5))
                val result = runOnlineRpc("dc_start_qualification", params)
                if (result.isFailure) return false
            } else {
                db.withTransaction {
                    tournamentDao.deleteMatchesOfStage(tournamentId, TournamentStage.QUALIFICATION.name)
                    tournamentDao.insertMatches(bracket.map { it.toEntity(tournamentId).copy(updatedAt = now) })
                    tournamentDao.update(
                        tournament.copy(
                            status = TournamentStatus.QUALIFICATION.name,
                            qualificationEndsAt = endsAt
                        )
                    )
                }
            }
            notify(
                NotificationType.TOURNAMENT, "Квалификация началась",
                "«${tournament.title}»: сетка квалификации опубликована. Команд: ${qualifierPool.size}, " +
                    "проходят: $qualifierCount. Срок: ${DateFormat.dateTime(endsAt)}."
            )
            syncAchievements()
            return true
        }

        // Квалификация не требуется: все команды сразу попадают в основной турнир.
        val qualified = participants.map { p ->
            if (p.status == ParticipantStatus.QUALIFIED.name) p
            else p.copy(status = ParticipantStatus.QUALIFIED.name, qualifiedVia = "DIRECT")
        }
        val seeds = qualified.map { it.teamId }.filter { it > 0 }.distinct()
        if (seeds.size < 2) return false
        val bracket = BracketEngine.generate(tournamentId, seeds, TournamentStage.MAIN.name)
        val now = System.currentTimeMillis()
        if (online.configured) {
            val params = JSONObject()
                .put("p_tournament_id", tournamentId)
                .put("p_matches", matchesToJson(bracket.map { it.toEntity(tournamentId) }, now))
            val result = runOnlineRpc("dc_start_main_direct", params)
            if (result.isFailure) return false
        } else {
            db.withTransaction {
                qualified.forEach { tournamentDao.updateParticipant(it) }
                tournamentDao.deleteMatchesOfStage(tournamentId, TournamentStage.MAIN.name)
                tournamentDao.insertMatches(bracket.map { it.toEntity(tournamentId).copy(updatedAt = now) })
                tournamentDao.update(tournament.copy(status = TournamentStatus.MAIN.name))
            }
        }
        notify(
            NotificationType.TOURNAMENT, "Основной турнир сформирован",
            "«${tournament.title}»: сетка основного турнира готова. Команд: ${qualified.size}."
        )
        syncAchievements()
        return true
    }

    /** Ручное завершение квалификации администратором (когда матчи целевого раунда завершены). */
    suspend fun finishQualification(tournamentId: Long): Boolean {
        if (!isAdminAllowed()) return false
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.QUALIFICATION) return false
        val matches = tournamentDao.matchesOf(tournamentId)
            .filter { it.stage == TournamentStage.QUALIFICATION.name }.map { it.toModel() }
        val target = qualificationTargetRound(tournament, matches) ?: return false
        val targetMatches = matches.filter { it.round == target }
        if (targetMatches.isEmpty() || targetMatches.any { !it.finished }) return false
        return completeQualification(tournament, matches)
    }

    private fun qualificationTargetRound(tournament: TournamentEntity, matches: List<BracketMatch>): Int? {
        val firstRoundCount = matches.count { it.round == 1 }
        if (firstRoundCount == 0) return null
        return BracketEngine.qualifierFinalRound(firstRoundCount * 2, tournament.qualifierCount)
    }

    private suspend fun completeQualification(tournament: TournamentEntity, matches: List<BracketMatch>): Boolean {
        val target = qualificationTargetRound(tournament, matches) ?: return false
        val winnerIds = BracketEngine.winnersOfRound(matches, target).distinct().take(tournament.qualifierCount)
        if (winnerIds.size < 2) return false
        val participants = tournamentDao.participantsOf(tournament.id)
        val updated = participants.map { p ->
            when {
                p.teamId in winnerIds ->
                    p.copy(status = ParticipantStatus.QUALIFIED.name, qualifiedVia = "QUALIFICATION")
                p.status == ParticipantStatus.IN_QUALIFICATION.name ->
                    p.copy(status = ParticipantStatus.ELIMINATED.name)
                else -> p
            }
        }
        if (online.configured) {
            val qualifiedIds = updated.filter { it.qualifiedVia == "QUALIFICATION" }.map { it.teamId }
            val eliminatedIds = updated.filter { it.status == ParticipantStatus.ELIMINATED.name }.map { it.teamId }
            val params = JSONObject()
                .put("p_tournament_id", tournament.id)
                .put("p_qualified", JSONArray(qualifiedIds))
                .put("p_eliminated", JSONArray(eliminatedIds))
            return runOnlineRpc("dc_finish_qualification", params).isSuccess
        }
        db.withTransaction {
            updated.forEach { tournamentDao.updateParticipant(it) }
            tournamentDao.update(tournament.copy(status = TournamentStatus.QUALIFICATION_FINISHED.name))
        }
        val names = updated.filter { it.teamId in winnerIds }.joinToString(", ") { it.name }
        notify(
            NotificationType.TOURNAMENT, "Квалификация завершена",
            "«${tournament.title}»: прошли в основной турнир — $names. Администратор может запустить основной этап."
        )
        return true
    }

    /** Запуск основной сетки из прошедших квалификацию команд и мест организатора. */
    suspend fun startMain(tournamentId: Long): Boolean {
        if (!isAdminAllowed()) return false
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.QUALIFICATION_FINISHED) return false
        val participants = tournamentDao.participantsOf(tournamentId)
        val qualified = participants.filter {
            ParticipantStatus.parse(it.status) == ParticipantStatus.QUALIFIED
        }.sortedWith(compareBy({ if (it.qualifiedVia == "WILDCARD") 1 else 0 }, { it.id }))
        val seeds = qualified.map { it.teamId }.filter { it > 0 }.distinct()
        if (seeds.size < 2) return false
        val bracket = BracketEngine.generate(tournamentId, seeds, TournamentStage.MAIN.name)
        val now = System.currentTimeMillis()
        if (online.configured) {
            val params = JSONObject()
                .put("p_tournament_id", tournamentId)
                .put("p_matches", matchesToJson(bracket.map { it.toEntity(tournamentId) }, now))
            val result = runOnlineRpc("dc_start_main", params)
            if (result.isFailure) return false
        } else {
            db.withTransaction {
                tournamentDao.deleteMatchesOfStage(tournamentId, TournamentStage.MAIN.name)
                tournamentDao.insertMatches(bracket.map { it.toEntity(tournamentId).copy(updatedAt = now) })
                tournamentDao.update(tournament.copy(status = TournamentStatus.MAIN.name))
            }
        }
        notify(
            NotificationType.TOURNAMENT, "Основной турнир начался",
            "«${tournament.title}»: сетка основного этапа сформирована. Команд: ${qualified.size}."
        )
        syncAchievements()
        return true
    }

    /** Завершение турнира администратором (после подтверждённого финала). */
    suspend fun finishTournament(tournamentId: Long): Boolean {
        if (!isAdminAllowed()) return false
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.MAIN) return false
        val mainMatches = tournamentDao.matchesOf(tournamentId)
            .filter { it.stage == TournamentStage.MAIN.name }.map { it.toModel() }
        val finalRound = mainMatches.maxOfOrNull { it.round } ?: return false
        val finalMatch = mainMatches.firstOrNull { it.round == finalRound && it.slot == 0 } ?: return false
        if (!finalMatch.finished || finalMatch.winnerId == null) return false
        val championId = finalMatch.winnerId
        if (online.configured) {
            val params = JSONObject()
                .put("p_tournament_id", tournamentId)
                .put("p_champion_team_id", championId)
            return runOnlineRpc("dc_finish_tournament", params).isSuccess
        }
        return finalizeTournament(tournament, championId)
    }

    private suspend fun finalizeTournament(tournament: TournamentEntity, championTeamId: Long): Boolean {
        val participants = tournamentDao.participantsOf(tournament.id)
        val champion = participants.firstOrNull { it.teamId == championTeamId }
        db.withTransaction {
            if (champion != null) {
                tournamentDao.updateParticipant(champion.copy(status = ParticipantStatus.CHAMPION.name))
            }
            tournamentDao.update(tournament.copy(status = TournamentStatus.FINISHED.name))
        }
        notify(
            NotificationType.TOURNAMENT, "Турнир завершён",
            "«${tournament.title}»: чемпион — «${champion?.name ?: "команда"}»."
        )
        return true
    }

    /** Исключение команды администратором с техническим поражением в незавершённых матчах. */
    suspend fun excludeTeam(tournamentId: Long, participantId: Long, reason: String): Boolean {
        if (!isAdminAllowed()) return false
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        val participants = tournamentDao.participantsOf(tournamentId)
        val target = participants.firstOrNull { it.id == participantId } ?: return false
        val status = TournamentStatus.parse(tournament.status)
        if (status != TournamentStatus.QUALIFICATION && status != TournamentStatus.MAIN &&
            status != TournamentStatus.QUALIFICATION_FINISHED && status != TournamentStatus.REG_OPEN
        ) return false
        val cleanReason = reason.trim().ifEmpty { "Нарушение правил турнира" }
        if (online.configured) {
            val params = JSONObject()
                .put("p_tournament_id", tournamentId)
                .put("p_participant_id", participantId)
                .put("p_reason", cleanReason)
            return runOnlineRpc("dc_exclude_team", params).isSuccess
        }
        tournamentDao.updateParticipant(
            target.copy(status = ParticipantStatus.DISQUALIFIED.name, excludedReason = cleanReason)
        )
        val stage = if (status == TournamentStatus.QUALIFICATION) TournamentStage.QUALIFICATION else TournamentStage.MAIN
        val matches = tournamentDao.matchesOf(tournamentId).filter { it.stage == stage.name }
        for (m in matches) {
            if (m.finished) continue
            if (m.teamAId == target.teamId || m.teamBId == target.teamId) {
                val opponent = if (m.teamAId == target.teamId) m.teamBId else m.teamAId
                systemMessage(m.matchId, "Команда «${target.name}» исключена: $cleanReason.")
                if (opponent != null) {
                    adminTechWinInternal(tournament, m, opponent, "Исключение команды «${target.name}»: $cleanReason", announce = false)
                } else {
                    adminReplayReset(m, tournament, "Команда «${target.name}» исключена из турнира.")
                }
            }
        }
        if (status == TournamentStatus.QUALIFICATION_FINISHED) {
            finishStageAfterChange(tournamentId)
        }
        notify(
            NotificationType.TOURNAMENT, "Команда исключена",
            "«${target.name}» исключена из турнира «${tournament.title}»: $cleanReason."
        )
        return true
    }

    // ---------------------------------------------------------------- Обработка дедлайнов

    private suspend fun processDeadlinesLocal() {
        val now = System.currentTimeMillis()
        val tournaments = tournamentDao.observeAll().first()
        for (t in tournaments) {
            if (TournamentStatus.parse(t.status) != TournamentStatus.QUALIFICATION) continue
            if (t.qualificationEndsAt <= 0 || now < t.qualificationEndsAt) continue
            val matches = tournamentDao.matchesOf(t.id).filter { it.stage == TournamentStage.QUALIFICATION.name }
            for (m in matches) {
                if (m.finished) continue
                val st = MatchStatus.parse(m.status)
                if (st == MatchStatus.NOT_PLAYED) continue
                val newStatus = when (st) {
                    MatchStatus.RESULT_SUBMITTED, MatchStatus.DISPUTED, MatchStatus.ADMIN_REVIEW -> MatchStatus.ADMIN_REVIEW
                    else -> MatchStatus.NOT_PLAYED
                }
                tournamentDao.updateMatch(m.copy(status = newStatus.name, updatedAt = now))
                systemMessage(
                    m.matchId,
                    if (newStatus == MatchStatus.NOT_PLAYED)
                        "Срок квалификации истёк. Матч не сыгран и передан на рассмотрение администратора."
                    else "Срок квалификации истёк. Спорный результат передан на рассмотрение администратора."
                )
            }
            notify(
                NotificationType.TOURNAMENT, "Срок квалификации истёк",
                "«${t.title}»: незавершённые матчи переведены в статус «Не сыгран» / «Рассматривается администратором». Победители не назначаются автоматически."
            )
        }
    }

    suspend fun processDeadlines() {
        if (online.configured) {
            if (session != null) runOnlineRpc("dc_process_deadlines", JSONObject(), refresh = true)
        } else {
            processDeadlinesLocal()
        }
    }

    // ---------------------------------------------------------------- Матч-комната: организация

    private suspend fun getUserProfile(): UserProfile? = profileStore.profile.first()

    /** Можно ли текущему пользователю действовать от имени команды матча. */
    private suspend fun canActForTeam(teamId: Long): Boolean {
        val profile = getUserProfile() ?: return false
        if (online.configured) {
            if (session == null) return false
            val team = teamDao.getById(teamId) ?: return false
            return isCaptainOf(team, profile) || profile.isAdmin
        }
        // В локальном режиме организатор может вести обе команды с одного устройства.
        return profile.isAdmin || isCaptainOf(teamDao.getById(teamId), profile)
    }

    private suspend fun systemMessage(matchId: String, text: String) {
        if (online.configured) return // системные сообщения создаёт сервер
        matchRoomDao.insertMessage(
            MatchMessageEntity(
                matchId = matchId,
                senderTeamId = 0,
                senderName = "DUELCOVE",
                senderRole = MessageRole.SYSTEM.name,
                kind = MessageKind.SYSTEM.name,
                text = text,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun startVeto(matchId: String): Boolean {
        if (online.configured) {
            return runOnlineRpc("dc_veto_start", JSONObject().put("p_match_id", matchId)).isSuccess
        }
        val match = tournamentDao.getMatch(matchId) ?: return false
        val tournament = tournamentDao.getById(match.tournamentId) ?: return false
        if (vetoDao.getSession(matchId) != null) return true
        if (match.finished || match.teamAId == null || match.teamBId == null) return false
        val st = MatchStatus.parse(match.status)
        if (st == MatchStatus.NOT_PLAYED || st == MatchStatus.FINISHED) return false
        val format = VetoFormat.parse(tournament.matchFormat)
        val pool = MapPool.parsePool(tournament.mapPool)
        if (!VetoEngine.isPoolValid(format, pool.size)) return false
        vetoDao.upsertSession(
            VetoSessionEntity(
                matchId = matchId,
                tournamentId = match.tournamentId,
                format = format.name,
                firstTeamId = match.teamAId,
                currentStep = 0,
                finished = false,
                resultMaps = "",
                createdAt = System.currentTimeMillis(),
                finishedAt = null
            )
        )
        systemMessage(matchId, "Открыта процедура Ban/Pick (${format.label}). Первой ходит команда A.")
        return true
    }

    suspend fun vetoChoose(matchId: String, mapId: String): Boolean {
        if (online.configured) {
            val params = JSONObject().put("p_match_id", matchId).put("p_map_id", mapId)
            return runOnlineRpc("dc_veto_choose", params).isSuccess
        }
        val session = vetoDao.getSession(matchId) ?: return false
        if (session.finished) return false
        val match = tournamentDao.getMatch(matchId) ?: return false
        val tournament = tournamentDao.getById(match.tournamentId) ?: return false
        if (match.finished) return false
        val format = VetoFormat.parse(session.format)
        val pool = MapPool.parsePool(tournament.mapPool)
        val step = VetoEngine.stepAt(format, session.currentStep, pool.size) ?: return false
        val actions = vetoDao.actionsOf(matchId)
        val taken = actions.map { it.mapId }
        if (!VetoEngine.isAvailable(mapId, taken, pool)) return false
        val otherTeam = listOfNotNull(match.teamAId, match.teamBId).firstOrNull { it != session.firstTeamId }
        val teamId = if (step.side == VetoSide.FIRST) session.firstTeamId else (otherTeam ?: return false)
        if (!canActForTeam(teamId)) return false
        val teamName = teamDao.getById(teamId)?.name ?: "Команда"
        val now = System.currentTimeMillis()
        val nextStep = session.currentStep + 1
        val allTypes = actions.map { VetoActionType.valueOf(it.action) } + step.action
        val allMaps = taken + mapId
        val totalSteps = VetoEngine.stepCount(format, pool.size)
        val finishedNow = nextStep >= totalSteps
        var resultMaps: List<String> = emptyList()
        if (finishedNow) {
            resultMaps = VetoEngine.resultMaps(format, pool, allTypes, allMaps)
        }
        var creator: TeamMemberEntity? = null
        var creatorTeam: TeamEntity? = null

        db.withTransaction {
            vetoDao.insertAction(
                VetoActionEntity(
                    matchId = matchId,
                    step = session.currentStep,
                    teamId = teamId,
                    action = step.action.name,
                    mapId = mapId,
                    createdAt = now
                )
            )
            if (finishedNow) {
                vetoDao.upsertSession(
                    session.copy(
                        currentStep = nextStep,
                        finished = true,
                        resultMaps = resultMaps.joinToString(","),
                        finishedAt = now
                    )
                )
                val roster = (listOfNotNull(match.teamAId, match.teamBId)).flatMap { tid ->
                    teamDao.membersOf(tid).filter { it.playerId.isNotBlank() }.map { tid to it }
                }
                if (roster.isNotEmpty()) {
                    val pick = roster[Random.nextInt(roster.size)]
                    creatorTeam = teamDao.getById(pick.first)
                    creator = pick.second
                }
                val withLobby = if (creator != null) {
                    match.copy(
                        mapIds = resultMaps.joinToString(","),
                        lobbyCreatorTeamId = creatorTeam?.id ?: 0,
                        lobbyCreatorName = creator?.name ?: "",
                        lobbyCreatorPlayerId = creator?.playerId ?: "",
                        status = if (match.readyA && match.readyB) MatchStatus.READY.name else match.status,
                        updatedAt = now
                    )
                } else {
                    match.copy(mapIds = resultMaps.joinToString(","), updatedAt = now)
                }
                tournamentDao.updateMatch(withLobby)
            } else {
                vetoDao.upsertSession(session.copy(currentStep = nextStep))
            }
        }
        systemMessage(
            matchId,
            if (step.action == VetoActionType.BAN) "«$teamName» забанила карту ${MapPool.name(mapId)}."
            else "«$teamName» выбрала карту ${MapPool.name(mapId)}."
        )
        if (finishedNow) {
            systemMessage(
                matchId,
                "Ban/Pick завершено. Карты матча: ${resultMaps.joinToString(", ") { MapPool.name(it) }}."
            )
            if (creator != null) {
                systemMessage(
                    matchId,
                    "Создатель игрового лобби: ${creator?.name} (команда «${creatorTeam?.name ?: "—"}»), " +
                        "Standoff 2 ID: ${creator?.playerId} (указан игроком). Обе команды добавляют его в друзья, " +
                        "после чего он вручную создаёт лобби в Standoff 2."
                )
                notify(
                    NotificationType.MATCH, "Ban/Pick завершено",
                    "Создатель лобби — ${creator?.name} (${creatorTeam?.name}). Карты: ${resultMaps.joinToString(", ") { MapPool.name(it) }}."
                )
            }
        }
        return true
    }

    suspend fun setMatchSchedule(matchId: String, timeMillis: Long): Boolean {
        if (online.configured) {
            val params = JSONObject().put("p_match_id", matchId).put("p_scheduled_at", timeMillis)
            return runOnlineRpc("dc_match_schedule", params).isSuccess
        }
        val match = tournamentDao.getMatch(matchId) ?: return false
        if (match.finished || match.teamAId == null || match.teamBId == null) return false
        val st = MatchStatus.parse(match.status)
        if (st == MatchStatus.FINISHED || st == MatchStatus.NOT_PLAYED) return false
        if (!canActForTeam(match.teamAId) && !canActForTeam(match.teamBId)) return false
        val newStatus = if (st == MatchStatus.PENDING) MatchStatus.SCHEDULING.name else match.status
        tournamentDao.updateMatch(
            match.copy(scheduledAt = timeMillis, status = newStatus, updatedAt = System.currentTimeMillis())
        )
        systemMessage(matchId, "Предложено время матча: ${DateFormat.dateTime(timeMillis)}.")
        return true
    }

    suspend fun setReady(matchId: String, teamId: Long, ready: Boolean): Boolean {
        if (online.configured) {
            val params = JSONObject()
                .put("p_match_id", matchId).put("p_team_id", teamId).put("p_ready", ready)
            return runOnlineRpc("dc_match_ready", params).isSuccess
        }
        val match = tournamentDao.getMatch(matchId) ?: return false
        if (match.finished || match.teamAId == null || match.teamBId == null) return false
        if (teamId != match.teamAId && teamId != match.teamBId) return false
        if (!canActForTeam(teamId)) return false
        val st = MatchStatus.parse(match.status)
        if (st == MatchStatus.FINISHED || st == MatchStatus.NOT_PLAYED || st == MatchStatus.IN_PROGRESS ||
            st == MatchStatus.AWAITING_RESULT || st == MatchStatus.RESULT_SUBMITTED ||
            st == MatchStatus.DISPUTED || st == MatchStatus.ADMIN_REVIEW
        ) return false
        val readyA = if (teamId == match.teamAId) ready else match.readyA
        val readyB = if (teamId == match.teamBId) ready else match.readyB
        val vetoDone = match.mapIds.isNotBlank()
        val newStatus = when {
            readyA && readyB && vetoDone -> MatchStatus.READY.name
            match.status == MatchStatus.READY.name && !(readyA && readyB) -> MatchStatus.SCHEDULING.name
            else -> match.status
        }
        tournamentDao.updateMatch(
            match.copy(readyA = readyA, readyB = readyB, status = newStatus, updatedAt = System.currentTimeMillis())
        )
        val teamName = teamDao.getById(teamId)?.name ?: "Команда"
        systemMessage(
            matchId,
            if (ready) "«$teamName» подтвердила готовность к матчу." else "«$teamName» сняла готовность к матчу."
        )
        return true
    }

    suspend fun markLobbyCreated(matchId: String): Boolean {
        if (online.configured) {
            return runOnlineRpc("dc_match_lobby_created", JSONObject().put("p_match_id", matchId)).isSuccess
        }
        val match = tournamentDao.getMatch(matchId) ?: return false
        if (match.finished || match.teamAId == null || match.teamBId == null) return false
        if (!canActForTeam(match.teamAId) && !canActForTeam(match.teamBId)) return false
        if (match.lobbyCreated) return true
        if (match.mapIds.isBlank()) return false
        if (!(match.readyA && match.readyB)) return false
        tournamentDao.updateMatch(
            match.copy(
                lobbyCreated = true,
                status = MatchStatus.READY.name,
                updatedAt = System.currentTimeMillis()
            )
        )
        systemMessage(matchId, "Команды отметили, что игровое лобби Standoff 2 создано вручную.")
        return true
    }

    suspend fun startMatch(matchId: String): Boolean {
        if (online.configured) {
            return runOnlineRpc("dc_match_start", JSONObject().put("p_match_id", matchId)).isSuccess
        }
        val match = tournamentDao.getMatch(matchId) ?: return false
        if (match.finished || !match.lobbyCreated) return false
        if (!canActForTeam(match.teamAId ?: 0) && !canActForTeam(match.teamBId ?: 0)) return false
        val st = MatchStatus.parse(match.status)
        if (st != MatchStatus.READY) return false
        tournamentDao.updateMatch(
            match.copy(status = MatchStatus.IN_PROGRESS.name, updatedAt = System.currentTimeMillis())
        )
        systemMessage(matchId, "Матч начался.")
        return true
    }

    suspend fun endMatch(matchId: String): Boolean {
        if (online.configured) {
            return runOnlineRpc("dc_match_end", JSONObject().put("p_match_id", matchId)).isSuccess
        }
        val match = tournamentDao.getMatch(matchId) ?: return false
        if (MatchStatus.parse(match.status) != MatchStatus.IN_PROGRESS) return false
        if (!canActForTeam(match.teamAId ?: 0) && !canActForTeam(match.teamBId ?: 0)) return false
        tournamentDao.updateMatch(
            match.copy(status = MatchStatus.AWAITING_RESULT.name, updatedAt = System.currentTimeMillis())
        )
        systemMessage(matchId, "Матч завершён. Команды отправляют результат.")
        return true
    }

    /**
     * Отправка результата одной из команд. Только подтверждение соперником или решение
     * администратора продвигает команду дальше.
     */
    suspend fun submitResult(
        matchId: String,
        submittedByTeamId: Long,
        winnerId: Long,
        scoreA: Int,
        scoreB: Int,
        mapScores: List<MapScore>,
        comment: String,
        screenshotUri: String?
    ): Boolean {
        val match = tournamentDao.getMatch(matchId) ?: return false
        val tournament = tournamentDao.getById(match.tournamentId) ?: return false
        if (match.finished || match.teamAId == null || match.teamBId == null) return false
        if (submittedByTeamId != match.teamAId && submittedByTeamId != match.teamBId) return false
        if (winnerId != match.teamAId && winnerId != match.teamBId) return false
        if (scoreA < 0 || scoreB < 0) return false
        val winnerScore = if (winnerId == match.teamAId) scoreA else scoreB
        val loserScore = if (winnerId == match.teamAId) scoreB else scoreA
        if (winnerScore <= loserScore) return false
        val format = VetoFormat.parse(tournament.matchFormat)
        val maps = match.mapIds.split(",").filter { it.isNotBlank() }
        if (format != VetoFormat.BO1) {
            if (maps.size < format.mapsInSeries) return false
            if (mapScores.size != maps.size) return false
            if (mapScores.map { it.mapId } != maps) return false
            if (mapScores.any { it.scoreA < 0 || it.scoreB < 0 || it.scoreA == it.scoreB }) return false
        } else if (mapScores.isNotEmpty()) {
            if (mapScores.any { it.scoreA < 0 || it.scoreB < 0 || it.scoreA == it.scoreB }) return false
        }
        val storedScreenshot = prepareScreenshot(matchId, screenshotUri)
        if (screenshotUri != null && storedScreenshot.isBlank()) return false

        if (online.configured) {
            val params = JSONObject()
                .put("p_match_id", matchId)
                .put("p_winner_id", winnerId)
                .put("p_score_a", scoreA)
                .put("p_score_b", scoreB)
                .put("p_map_results", MapScoresCodec.encode(mapScores))
                .put("p_comment", comment.trim().take(400))
                .put("p_screenshot_url", storedScreenshot)
            return runOnlineRpc("dc_match_submit_result", params).isSuccess
        }

        val st = MatchStatus.parse(match.status)
        if (st != MatchStatus.AWAITING_RESULT && st != MatchStatus.RESULT_SUBMITTED) return false
        val rule = ResultRule.parse(tournament.resultRule)
        val newStatus = if (rule == ResultRule.ADMIN_CONFIRM) MatchStatus.ADMIN_REVIEW else MatchStatus.RESULT_SUBMITTED
        val now = System.currentTimeMillis()
        tournamentDao.updateMatch(
            match.copy(
                resultSubmittedByTeamId = submittedByTeamId,
                proposedWinnerId = winnerId,
                proposedScoreA = scoreA,
                proposedScoreB = scoreB,
                mapResults = MapScoresCodec.encode(mapScores),
                resultComment = comment.trim().take(400),
                screenshotPath = storedScreenshot,
                submittedAt = now,
                status = newStatus.name,
                updatedAt = now
            )
        )
        val teamName = teamDao.getById(submittedByTeamId)?.name ?: "Команда"
        val winnerName = teamDao.getById(winnerId)?.name ?: "Команда"
        systemMessage(
            matchId,
            "«$teamName» отправила результат: победа «$winnerName» со счётом $scoreA : $scoreB. " +
                if (newStatus == MatchStatus.ADMIN_REVIEW) "Ожидает решения администратора."
                else "Ожидает подтверждения соперника."
        )
        notify(
            NotificationType.MATCH, "Результат отправлен",
            "Матч $matchId: $scoreA : $scoreB. Ожидает подтверждения."
        )
        return true
    }

    private suspend fun prepareScreenshot(matchId: String, uriString: String?): String {
        if (uriString.isNullOrBlank()) return ""
        return try {
            val bytes = context.contentResolver.openInputStream(Uri.parse(uriString))?.use { it.readBytes() }
                ?: return ""
            if (bytes.isEmpty() || bytes.size > 6 * 1024 * 1024) return ""
            if (online.configured) {
                val s = ensureOnlineSession() ?: return ""
                online.uploadProof(s.accessToken, "match-${matchId.hashCode()}-${System.currentTimeMillis()}.jpg", bytes)
            } else {
                val dir = File(context.filesDir, "proofs").apply { mkdirs() }
                val file = File(dir, "match_${matchId.hashCode()}.jpg")
                file.writeBytes(bytes)
                file.absolutePath
            }
        } catch (_: Exception) {
            ""
        }
    }

    /** Подтверждение результата соперником. */
    suspend fun confirmResult(matchId: String, teamId: Long): Boolean {
        if (online.configured) {
            return runOnlineRpc("dc_match_confirm_result", JSONObject().put("p_match_id", matchId)).isSuccess
        }
        val match = tournamentDao.getMatch(matchId) ?: return false
        val tournament = tournamentDao.getById(match.tournamentId) ?: return false
        val st = MatchStatus.parse(match.status)
        if (st != MatchStatus.RESULT_SUBMITTED) return false
        if (match.proposedWinnerId == 0L) return false
        if (teamId != match.teamAId && teamId != match.teamBId) return false
        if (teamId == match.resultSubmittedByTeamId) return false
        if (!canActForTeam(teamId)) return false
        val winnerId = match.proposedWinnerId
        val updated = match.copy(
            scoreA = match.proposedScoreA,
            scoreB = match.proposedScoreB,
            finished = true,
            winnerId = winnerId,
            status = MatchStatus.FINISHED.name,
            resolvedByAdmin = false,
            updatedAt = System.currentTimeMillis()
        )
        applyLocalResult(tournament, updated, resolvedByAdmin = false)
        return true
    }

    /** Возражение соперника: результат уходит на рассмотрение администратора. */
    suspend fun disputeResult(matchId: String, teamId: Long, reason: String): Boolean {
        if (online.configured) {
            val params = JSONObject().put("p_match_id", matchId).put("p_reason", reason.trim().take(400))
            return runOnlineRpc("dc_match_dispute_result", params).isSuccess
        }
        val match = tournamentDao.getMatch(matchId) ?: return false
        val st = MatchStatus.parse(match.status)
        if (st != MatchStatus.RESULT_SUBMITTED) return false
        if (teamId != match.teamAId && teamId != match.teamBId) return false
        if (teamId == match.resultSubmittedByTeamId) return false
        if (!canActForTeam(teamId)) return false
        val cleanReason = reason.trim().ifEmpty { "Соперник не согласен с результатом" }.take(400)
        val now = System.currentTimeMillis()
        tournamentDao.updateMatch(
            match.copy(status = MatchStatus.DISPUTED.name, adminNote = cleanReason, updatedAt = now)
        )
        matchRoomDao.insertTicket(
            AdminTicketEntity(
                tournamentId = match.tournamentId,
                matchId = match.matchId,
                createdByTeamId = teamId,
                createdByName = teamDao.getById(teamId)?.name ?: "Команда",
                text = "Оспорен результат матча: $cleanReason",
                status = TicketStatus.OPEN.name,
                createdAt = now
            )
        )
        val teamName = teamDao.getById(teamId)?.name ?: "Команда"
        systemMessage(matchId, "«$teamName» оспорила результат: $cleanReason. Матч передан администратору.")
        notify(NotificationType.MATCH, "Результат оспорен", "Матч $matchId передан администратору.")
        return true
    }

    private suspend fun applyLocalResult(
        tournament: TournamentEntity,
        updated: BracketMatchEntity,
        resolvedByAdmin: Boolean
    ) {
        val now = System.currentTimeMillis()
        val stage = updated.stage
        val entities = tournamentDao.matchesOf(tournament.id).filter { it.stage == stage }
        val models = entities.map { it.toModel() }
        val winnerId = updated.winnerId ?: return
        val newModels = BracketEngine.applyResult(
            tournament.id, stage, models, updated.matchId, winnerId, updated.scoreA, updated.scoreB
        )
        val byId = newModels.associateBy { it.id }
        val updatedEntities = entities.map { e ->
            if (e.matchId == updated.matchId) {
                updated.copy(resolvedByAdmin = resolvedByAdmin, updatedAt = now)
            } else {
                val m = byId[e.matchId] ?: e.toModel()
                e.copy(
                    teamAId = m.teamAId,
                    teamBId = m.teamBId,
                    scoreA = m.scoreA,
                    scoreB = m.scoreB,
                    finished = m.finished,
                    winnerId = m.winnerId,
                    status = m.status,
                    updatedAt = if (m != e.toModel()) now else e.updatedAt
                )
            }
        }
        db.withTransaction {
            tournamentDao.insertMatches(updatedEntities)
            recordCompletedMatches(tournament, listOf(updated.toModel()), tournamentDao.participantsOf(tournament.id))
        }
        val winnerName = teamDao.getById(winnerId)?.name ?: "Команда"
        systemMessage(
            updated.matchId,
            if (resolvedByAdmin) "Администратор подтвердил результат: победа «$winnerName» ${updated.scoreA} : ${updated.scoreB}."
            else "Соперник подтвердил результат: победа «$winnerName» ${updated.scoreA} : ${updated.scoreB}."
        )
        afterMatchFinished(tournament, updated, newModels)
    }

    private suspend fun afterMatchFinished(
        tournament: TournamentEntity,
        finishedMatch: BracketMatchEntity,
        stageModels: List<BracketMatch>
    ) {
        if (finishedMatch.stage == TournamentStage.QUALIFICATION.name) {
            val target = qualificationTargetRound(tournament, stageModels) ?: return
            val targetMatches = stageModels.filter { it.round == target }
            if (targetMatches.isNotEmpty() && targetMatches.all { it.finished }) {
                completeQualification(tournament, stageModels)
            }
        } else {
            val maxRound = stageModels.maxOfOrNull { it.round } ?: return
            val finalMatch = stageModels.firstOrNull { it.round == maxRound && it.slot == 0 } ?: return
            if (finalMatch.finished && finalMatch.winnerId != null) {
                finalizeTournament(tournament, finalMatch.winnerId)
            }
        }
    }

    private suspend fun finishStageAfterChange(tournamentId: Long) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        val stage = when (TournamentStatus.parse(tournament.status)) {
            TournamentStatus.QUALIFICATION -> TournamentStage.QUALIFICATION
            TournamentStatus.MAIN -> TournamentStage.MAIN
            else -> return
        }
        val models = tournamentDao.matchesOf(tournamentId).filter { it.stage == stage.name }.map { it.toModel() }
        val maxRound = models.maxOfOrNull { it.round } ?: return
        val finalMatch = models.firstOrNull { it.round == maxRound && it.slot == 0 } ?: return
        if (finalMatch.finished && finalMatch.winnerId != null) {
            if (stage == TournamentStage.QUALIFICATION) {
                completeQualification(tournament, models)
            } else {
                finalizeTournament(tournament, finalMatch.winnerId)
            }
        }
    }

    // ---------------------------------------------------------------- Действия администратора с матчем

    enum class AdminMatchAction { CONFIRM_PROPOSED, CANCEL_RESULT, TECH_WIN, REPLAY, RESCHEDULE }

    suspend fun adminMatchAction(
        matchId: String,
        action: AdminMatchAction,
        winnerTeamId: Long = 0,
        reason: String = "",
        scheduledAt: Long = 0
    ): Boolean {
        if (online.configured) {
            val params = JSONObject()
                .put("p_match_id", matchId)
                .put("p_action", action.name)
                .put("p_winner_team_id", winnerTeamId)
                .put("p_reason", reason.trim().take(400))
                .put("p_scheduled_at", scheduledAt)
            return runOnlineRpc("dc_admin_resolve", params).isSuccess
        }
        if (!isAdminAllowed()) return false
        val match = tournamentDao.getMatch(matchId) ?: return false
        val tournament = tournamentDao.getById(match.tournamentId) ?: return false
        val cleanReason = reason.trim().take(400)
        return when (action) {
            AdminMatchAction.CONFIRM_PROPOSED -> {
                if (match.finished || match.proposedWinnerId == 0L) return false
                val winnerId = match.proposedWinnerId
                if (winnerId != match.teamAId && winnerId != match.teamBId) return false
                val st = MatchStatus.parse(match.status)
                if (st != MatchStatus.RESULT_SUBMITTED && st != MatchStatus.DISPUTED && st != MatchStatus.ADMIN_REVIEW) return false
                val updated = match.copy(
                    scoreA = match.proposedScoreA,
                    scoreB = match.proposedScoreB,
                    finished = true,
                    winnerId = winnerId,
                    status = MatchStatus.FINISHED.name,
                    resolvedByAdmin = true,
                    adminNote = cleanReason.ifEmpty { match.adminNote },
                    updatedAt = System.currentTimeMillis()
                )
                applyLocalResult(tournament, updated, resolvedByAdmin = true)
                true
            }

            AdminMatchAction.CANCEL_RESULT -> {
                if (match.finished) return false
                val st = MatchStatus.parse(match.status)
                if (st != MatchStatus.RESULT_SUBMITTED && st != MatchStatus.DISPUTED && st != MatchStatus.ADMIN_REVIEW) return false
                val restored = when {
                    match.lobbyCreated -> MatchStatus.READY
                    match.scheduledAt > 0 -> MatchStatus.SCHEDULING
                    else -> MatchStatus.PENDING
                }
                tournamentDao.updateMatch(
                    match.copy(
                        resultSubmittedByTeamId = 0,
                        proposedWinnerId = 0,
                        proposedScoreA = 0,
                        proposedScoreB = 0,
                        mapResults = "",
                        resultComment = "",
                        screenshotPath = "",
                        submittedAt = 0,
                        adminNote = cleanReason,
                        status = restored.name,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                systemMessage(matchId, "Администратор отменил отправленный результат. ${cleanReason}".trim())
                true
            }

            AdminMatchAction.TECH_WIN -> {
                if (match.finished) return false
                if (winnerTeamId != match.teamAId && winnerTeamId != match.teamBId) return false
                adminTechWinInternal(tournament, match, winnerTeamId, cleanReason.ifEmpty { "Решение администратора" }, announce = true)
                true
            }

            AdminMatchAction.REPLAY -> {
                val stageMatches = tournamentDao.matchesOf(tournament.id)
                    .filter { it.stage == match.stage }.map { it.toModel() }
                if (!BracketEngine.canReplay(stageMatches, matchId)) return false
                // Если победитель уже передан в следующий раунд — убираем его оттуда.
                if (match.finished && match.winnerId != null) {
                    val nextId = BracketEngine.matchId(
                        tournament.id, match.stage, match.round + 1, match.slot / 2
                    )
                    val next = tournamentDao.getMatch(nextId)
                    if (next != null && !next.finished) {
                        tournamentDao.updateMatch(
                            next.copy(
                                teamAId = if (next.teamAId == match.winnerId) null else next.teamAId,
                                teamBId = if (next.teamBId == match.winnerId) null else next.teamBId,
                                status = MatchStatus.PENDING.name,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
                adminReplayReset(match, tournament, "Администратор назначил переигровку матча. ${cleanReason}".trim())
                true
            }

            AdminMatchAction.RESCHEDULE -> {
                if (scheduledAt <= 0) return false
                if (match.finished) return false
                val st = MatchStatus.parse(match.status)
                val newStatus = when (st) {
                    MatchStatus.NOT_PLAYED -> MatchStatus.SCHEDULING.name
                    MatchStatus.PENDING -> MatchStatus.SCHEDULING.name
                    else -> match.status
                }
                tournamentDao.updateMatch(
                    match.copy(scheduledAt = scheduledAt, status = newStatus, updatedAt = System.currentTimeMillis())
                )
                if (tournament.status == TournamentStatus.QUALIFICATION.name &&
                    tournament.qualificationEndsAt in 1..System.currentTimeMillis()
                ) {
                    tournamentDao.update(
                        tournament.copy(qualificationEndsAt = maxOf(tournament.qualificationEndsAt, System.currentTimeMillis() + DAY_MS))
                    )
                }
                systemMessage(matchId, "Администратор перенёс матч на ${DateFormat.dateTime(scheduledAt)}. ${cleanReason}".trim())
                notify(NotificationType.MATCH, "Матч перенесён", "Новое время: ${DateFormat.dateTime(scheduledAt)}.")
                true
            }
        }
    }

    private suspend fun adminTechWinInternal(
        tournament: TournamentEntity,
        match: BracketMatchEntity,
        winnerTeamId: Long,
        reason: String,
        announce: Boolean
    ) {
        val format = VetoFormat.parse(tournament.matchFormat)
        val winScore = when (format) {
            VetoFormat.BO1 -> 13
            VetoFormat.BO3 -> 2
            VetoFormat.BO5 -> 3
        }
        val aWins = winnerTeamId == match.teamAId
        val now = System.currentTimeMillis()
        val updated = match.copy(
            scoreA = if (aWins) winScore else 0,
            scoreB = if (aWins) 0 else winScore,
            finished = true,
            winnerId = winnerTeamId,
            status = MatchStatus.FINISHED.name,
            resolvedByAdmin = true,
            techWin = true,
            adminNote = reason,
            updatedAt = now
        )
        applyLocalResult(tournament, updated, resolvedByAdmin = true)
        val winnerName = teamDao.getById(winnerTeamId)?.name ?: "Команда"
        systemMessage(match.matchId, "Техническая победа присуждена команде «$winnerName». Причина: $reason.")
        if (announce) {
            notify(
                NotificationType.MATCH, "Техническая победа",
                "«$winnerName» присуждена техническая победа. Причина: $reason."
            )
        }
    }

    private suspend fun adminReplayReset(match: BracketMatchEntity, tournament: TournamentEntity, message: String) {
        val now = System.currentTimeMillis()
        val newStatus = if (match.scheduledAt > 0) MatchStatus.SCHEDULING.name else MatchStatus.PENDING.name
        db.withTransaction {
            tournamentDao.updateMatch(
                match.copy(
                    scoreA = 0,
                    scoreB = 0,
                    finished = false,
                    winnerId = null,
                    status = newStatus,
                    mapIds = "",
                    readyA = false,
                    readyB = false,
                    lobbyCreated = false,
                    lobbyCreatorTeamId = 0,
                    lobbyCreatorName = "",
                    lobbyCreatorPlayerId = "",
                    resultSubmittedByTeamId = 0,
                    proposedWinnerId = 0,
                    proposedScoreA = 0,
                    proposedScoreB = 0,
                    mapResults = "",
                    resultComment = "",
                    screenshotPath = "",
                    submittedAt = 0,
                    resolvedByAdmin = false,
                    adminNote = "",
                    techWin = false,
                    updatedAt = now
                )
            )
            vetoDao.deleteActions(match.matchId)
            vetoDao.deleteSession(match.matchId)
        }
        if (TournamentStatus.parse(tournament.status) == TournamentStatus.QUALIFICATION &&
            tournament.qualificationEndsAt <= now
        ) {
            tournamentDao.update(
                tournament.copy(qualificationEndsAt = maxOf(tournament.qualificationEndsAt, now + DAY_MS))
            )
        }
        systemMessage(match.matchId, message)
        notify(NotificationType.MATCH, "Матч возвращён в игру", message)
    }

    // ---------------------------------------------------------------- Чат и обращения

    suspend fun sendMessage(matchId: String, text: String): Boolean {
        val clean = text.trim().take(500)
        if (clean.isEmpty()) return false
        if (online.configured) {
            val params = JSONObject().put("p_match_id", matchId).put("p_text", clean)
            return runOnlineRpc("dc_match_message", params).isSuccess
        }
        val profile = profileStore.profile.first() ?: return false
        val match = tournamentDao.getMatch(matchId) ?: return false
        // Определяем команду-отправителя: пользователь должен быть капитаном команды матча.
        val teamId = listOfNotNull(match.teamAId, match.teamBId).firstOrNull { tid ->
            isCaptainOf(teamDao.getById(tid), profile)
        }
        val role: MessageRole
        val senderName: String
        val senderTeamId: Long
        if (teamId != null) {
            role = MessageRole.CAPTAIN
            senderName = profile.nickname
            senderTeamId = teamId
        } else if (profile.isAdmin) {
            role = MessageRole.ADMIN
            senderName = "Организатор (${profile.nickname})"
            senderTeamId = 0
        } else {
            return false
        }
        matchRoomDao.insertMessage(
            MatchMessageEntity(
                matchId = matchId,
                senderTeamId = senderTeamId,
                senderName = senderName,
                senderRole = role.name,
                kind = MessageKind.CHAT.name,
                text = clean,
                createdAt = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun createTicket(matchId: String, tournamentId: Long, text: String): Boolean {
        val clean = text.trim().take(500)
        if (clean.isEmpty()) return false
        if (online.configured) {
            val params = JSONObject()
                .put("p_tournament_id", tournamentId)
                .put("p_match_id", matchId)
                .put("p_text", clean)
            return runOnlineRpc("dc_ticket_create", params).isSuccess
        }
        val profile = profileStore.profile.first() ?: return false
        val match = tournamentDao.getMatch(matchId)
        val teamId = listOfNotNull(match?.teamAId, match?.teamBId).firstOrNull { tid ->
            isCaptainOf(teamDao.getById(tid), profile)
        } ?: 0L
        matchRoomDao.insertTicket(
            AdminTicketEntity(
                tournamentId = tournamentId,
                matchId = matchId,
                createdByTeamId = teamId,
                createdByName = teamDao.getById(teamId)?.name ?: profile.nickname,
                text = clean,
                status = TicketStatus.OPEN.name,
                createdAt = System.currentTimeMillis()
            )
        )
        systemMessage(matchId, "Команда обратилась к администратору: $clean")
        notify(NotificationType.SYSTEM, "Обращение к администратору", "Обращение отправлено организатору турнира.")
        return true
    }

    suspend fun resolveTicket(ticketId: Long, reply: String): Boolean {
        if (!isAdminAllowed()) return false
        if (online.configured) {
            val params = JSONObject().put("p_ticket_id", ticketId).put("p_reply", reply.trim().take(400))
            return runOnlineRpc("dc_ticket_resolve", params).isSuccess
        }
        val ticket = matchRoomDao.observeTickets().first().firstOrNull { it.id == ticketId } ?: return false
        matchRoomDao.updateTicket(
            ticket.copy(
                status = TicketStatus.CLOSED.name,
                adminReply = reply.trim().take(400),
                resolvedAt = System.currentTimeMillis()
            )
        )
        if (ticket.matchId.isNotBlank()) {
            systemMessage(ticket.matchId, "Ответ администратора: ${reply.trim().take(400).ifEmpty { "Обращение рассмотрено." }}")
        }
        return true
    }

    suspend fun adminSetPaused(tournamentId: Long, paused: Boolean, reason: String) {
        val clean = reason.trim().take(240)
        if (online.configured) {
            val ok = runOnlineRpc(
                "dc_admin_set_paused",
                JSONObject()
                    .put("p_tournament_id", tournamentId)
                    .put("p_paused", paused)
                    .put("p_reason", clean)
            ).isSuccess
            if (!ok) updateAuth { it.copy(userMessage = "Не удалось изменить паузу турнира") }
            return
        }
        val t = tournamentDao.getById(tournamentId) ?: return
        tournamentDao.update(t.copy(isPaused = paused, pausedReason = if (paused) clean else ""))
    }

    suspend fun adminBlockUser(userId: String, reason: String, durationDays: Int = 0) {
        val clean = reason.trim().take(300)
        val result = runOnlineRpc(
            "dc_admin_block_user",
            JSONObject().put("p_user_id", userId).put("p_reason", clean).put("p_days", durationDays)
        )
        updateAuth {
            it.copy(userMessage = if (result.isSuccess) "Пользователь заблокирован" else (result.exceptionOrNull()?.message ?: "Не удалось заблокировать пользователя"))
        }
    }

    suspend fun adminCancelTournament(tournamentId: Long): Boolean {
        if (online.configured) {
            val result = runOnlineRpc("dc_cancel_tournament", JSONObject().put("p_id", tournamentId))
            updateAuth {
                it.copy(userMessage = if (result.isSuccess) "Турнир отменён"
                    else (result.exceptionOrNull()?.message ?: "Не удалось отменить турнир"))
            }
            return result.isSuccess
        }
        val t = tournamentDao.getById(tournamentId) ?: return false
        tournamentDao.update(t.copy(status = TournamentStatus.CANCELLED.name, isPaused = false, pausedReason = ""))
        return true
    }

    suspend fun adminChangePassword(currentPassword: String, newPassword: String, repeat: String) {
        if (online.configured) {
            val s = ensureOnlineSession()
            if (s == null || !s.isAdminSession) {
                updateAuth { it.copy(userMessage = "Требуется вход администратора") }
                return
            }
            val err = Validation.passwordError(newPassword) ?: Validation.passwordRepeatError(newPassword, repeat)
            if (err != null) { updateAuth { it.copy(userMessage = err) }; return }
            try {
                online.invokeAuth(
                    "admin_change_password",
                    JSONObject()
                        .put("current_password", currentPassword)
                        .put("new_password", newPassword)
                        .put("new_password_repeat", repeat),
                    userToken = s.accessToken
                )
                updateAuth { it.copy(userMessage = "Пароль администратора изменён") }
            } catch (e: Exception) {
                updateAuth { it.copy(userMessage = e.message ?: "Не удалось изменить пароль") }
            }
            return
        }
        updateAuth { it.copy(userMessage = "Смена пароля доступна в онлайн-режиме") }
    }

    // ---------------------------------------------------------------- Поддержка

    suspend fun createSupportTicket(subject: String, text: String): Boolean {
        if (!online.configured) {
            updateAuth { it.copy(userMessage = "Поддержка доступна в онлайн-режиме") }
            return false
        }
        val cleanText = text.trim()
        val cleanSubject = subject.trim()
        val err = SupportRules.messageError(cleanText) ?: SupportRules.subjectError(cleanSubject)
        if (err != null) { updateAuth { it.copy(userMessage = err) }; return false }
        val result = runOnlineRpc(
            "dc_support_ticket_create",
            JSONObject().put("p_subject", cleanSubject).put("p_text", cleanText)
        )
        updateAuth {
            it.copy(userMessage = if (result.isSuccess) "Обращение отправлено в поддержку"
                else (result.exceptionOrNull()?.message ?: "Не удалось отправить обращение"))
        }
        return result.isSuccess
    }

    suspend fun sendTicketMessage(ticketId: Long, text: String): Boolean {
        if (!online.configured) return false
        val clean = text.trim()
        val err = SupportRules.messageError(clean)
        if (err != null) { updateAuth { it.copy(userMessage = err) }; return false }
        val result = runOnlineRpc(
            "dc_support_ticket_message",
            JSONObject().put("p_ticket_id", ticketId).put("p_text", clean)
        )
        if (result.isFailure) {
            updateAuth { it.copy(userMessage = result.exceptionOrNull()?.message ?: "Не удалось отправить сообщение") }
        }
        return result.isSuccess
    }

    suspend fun setTicketStatus(ticketId: Long, status: TicketStatus): Boolean {
        if (!online.configured) return false
        val result = runOnlineRpc(
            "dc_admin_ticket_status",
            JSONObject().put("p_ticket_id", ticketId).put("p_status", status.name)
        )
        updateAuth {
            it.copy(userMessage = if (result.isSuccess) "Статус обращения: «${status.label}»"
                else (result.exceptionOrNull()?.message ?: "Не удалось изменить статус"))
        }
        return result.isSuccess
    }

    /** Отмечает входящие сообщения обращения прочитанными (без показа сообщений об успехе). */
    suspend fun markTicketRead(ticketId: Long) {
        if (!online.configured || session == null) return
        runCatching { runOnlineRpc("dc_support_ticket_read", JSONObject().put("p_ticket_id", ticketId), refresh = true) }
    }

    suspend fun adminUnblockUser(userId: String) {
        val result = runOnlineRpc("dc_admin_unblock_user", JSONObject().put("p_user_id", userId))
        updateAuth {
            it.copy(userMessage = if (result.isSuccess) "Блокировка снята" else (result.exceptionOrNull()?.message ?: "Не удалось снять блокировку"))
        }
    }

    /** Обращение к администратору из профиля (без привязки к матчу). */
    suspend fun sendGeneralTicket(text: String) {
        val clean = text.trim().take(500)
        if (clean.isEmpty()) return
        if (online.configured) {
            val result = runOnlineRpc(
                "dc_ticket_create",
                JSONObject().put("p_tournament_id", 0).put("p_match_id", "").put("p_text", clean)
            )
            updateAuth {
                it.copy(userMessage = if (result.isSuccess) "Обращение отправлено администратору" else (result.exceptionOrNull()?.message ?: "Не удалось отправить обращение"))
            }
            return
        }
        val profile = profileStore.profile.first() ?: return
        matchRoomDao.insertTicket(
            AdminTicketEntity(
                tournamentId = 0,
                matchId = "",
                createdByTeamId = 0,
                createdByName = profile.nickname,
                text = clean,
                status = TicketStatus.OPEN.name,
                createdAt = System.currentTimeMillis()
            )
        )
        updateAuth { it.copy(userMessage = "Обращение отправлено организатору") }
    }

    // ---------------------------------------------------------------- Друзья

    fun clearFriendsMessage() {
        friendsUi.value = friendsUi.value.copy(message = null)
    }

    fun clearFriendSearch() {
        friendsUi.value = friendsUi.value.copy(search = null, message = null)
    }

    suspend fun searchFriend(playerId: String) {
        val cleanId = Validation.cleanPlayerId(playerId)
        val err = Validation.playerIdError(cleanId)
        if (err != null) {
            friendsUi.value = friendsUi.value.copy(message = err, search = null)
            return
        }
        if (!online.configured) {
            friendsUi.value = friendsUi.value.copy(
                searching = false, search = null,
                message = "Поиск друзей доступен только в онлайн-режиме"
            )
            return
        }
        if (friendsUi.value.searching) return
        friendsUi.value = friendsUi.value.copy(searching = true, message = null, search = null)
        try {
            val s = ensureOnlineSession() ?: throw OnlineException("Войдите в аккаунт")
            val raw = online.rpc("dc_friend_find", JSONObject().put("p_player_id", cleanId), s.accessToken)
            val o = SupabaseService.parseObject(raw) ?: throw OnlineException("Некорректный ответ сервера")
            val found = o.optBoolean("found", false)
            val result = FriendSearchResult(
                found = found,
                userId = if (found) o.str("user_id") else "",
                nickname = if (found) o.str("nickname") else "",
                playerId = if (found) o.str("player_id") else "",
                relation = if (found) FriendRelation.parse(o.str("relation", "NONE")) else FriendRelation.NONE,
                requestId = o.longVal("request_id")
            )
            friendsUi.value = friendsUi.value.copy(
                searching = false,
                search = result,
                message = if (found) null else "Пользователь не найден"
            )
        } catch (e: Exception) {
            friendsUi.value = friendsUi.value.copy(
                searching = false, search = null,
                message = e.message ?: "Не удалось выполнить поиск"
            )
        }
    }

    suspend fun sendFriendRequest(playerId: String) {
        if (friendsUi.value.busy) return
        if (!online.configured) {
            friendsUi.value = friendsUi.value.copy(message = "Друзья доступны только в онлайн-режиме")
            return
        }
        friendsUi.value = friendsUi.value.copy(busy = true, message = null)
        val result = runOnlineRpc(
            "dc_friend_request_send",
            JSONObject().put("p_player_id", Validation.cleanPlayerId(playerId))
        )
        if (result.isSuccess) {
            val current = friendsUi.value.search
            friendsUi.value = friendsUi.value.copy(
                busy = false,
                search = current?.copy(relation = FriendRelation.OUTGOING),
                message = "Заявка отправлена"
            )
        } else {
            friendsUi.value = friendsUi.value.copy(
                busy = false,
                message = result.exceptionOrNull()?.message ?: "Не удалось отправить заявку"
            )
        }
    }

    suspend fun respondFriendRequest(requestId: Long, accept: Boolean) {
        if (friendsUi.value.busy) return
        if (!online.configured) return
        friendsUi.value = friendsUi.value.copy(busy = true, message = null)
        val result = runOnlineRpc(
            "dc_friend_respond",
            JSONObject().put("p_request_id", requestId).put("p_accept", accept)
        )
        if (result.isSuccess) {
            friendsUi.value = friendsUi.value.copy(
                busy = false,
                message = if (accept) "Заявка принята" else "Заявка отклонена"
            )
        } else {
            friendsUi.value = friendsUi.value.copy(
                busy = false,
                message = result.exceptionOrNull()?.message ?: "Не удалось обработать заявку"
            )
        }
    }

    suspend fun removeFriend(friendUserId: String) {
        if (friendsUi.value.busy) return
        if (!online.configured) return
        if (friendUserId.isBlank()) return
        friendsUi.value = friendsUi.value.copy(busy = true, message = null)
        val result = runOnlineRpc(
            "dc_friend_remove",
            JSONObject().put("p_friend_user_id", friendUserId)
        )
        if (result.isSuccess) {
            friendsUi.value = friendsUi.value.copy(busy = false, message = "Пользователь удалён из друзей")
        } else {
            friendsUi.value = friendsUi.value.copy(
                busy = false,
                message = result.exceptionOrNull()?.message ?: "Не удалось удалить из друзей"
            )
        }
    }

    // ---------------------------------------------------------------- Уведомления, достижения, статистика

    suspend fun markNotificationRead(id: Long) {
        if (online.configured) {
            val item = notificationDao.getAll().firstOrNull { it.id == id }
            val remoteId = item?.remoteId ?: 0L
            if (remoteId > 0) {
                runCatching { runOnlineRpc("dc_notifications_read", JSONObject().put("p_id", remoteId)) }
            }
            return
        }
        notificationDao.markRead(id)
    }

    suspend fun markAllNotificationsRead() {
        if (online.configured) {
            runCatching { runOnlineRpc("dc_notifications_read_all", JSONObject()) }
            return
        }
        notificationDao.markAllRead()
    }

    private suspend fun notify(type: NotificationType, title: String, body: String) {
        if (online.configured) return
        notificationDao.insert(
            NotificationEntity(
                type = type.name,
                title = title,
                body = body,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun syncAchievements() {
        val input = buildAchievementInput()
        val unlockedKeys = achievementDao.getAll().map { it.key }.toSet()
        val evaluation = Achievements.evaluate(input, unlockedKeys)
        val newly = evaluation.newlyUnlocked
        if (newly.isEmpty()) return
        val now = System.currentTimeMillis()
        achievementDao.insertAll(newly.map { AchievementEntity(it.name, now) })
        for (id in newly) {
            val def = Achievements.byId(id)
            notify(NotificationType.ACHIEVEMENT, "Новое достижение: ${def.title}", def.description)
        }
    }

    suspend fun buildAchievementInput(): AchievementInput {
        val profile = profileStore.profile.first()
        val matches = matchDao.getAll()
        val records = matches.map {
            UserMatchRecord(
                outcome = if (it.result == MatchOutcome.WIN.name) MatchOutcome.WIN else MatchOutcome.LOSS,
                playedAt = it.playedAt
            )
        }
        val tournamentsPlayed = matches.map { it.tournamentId }.distinct().size
        val stats = StatsCalculator.compute(records, tournamentsPlayed)
        val members = teamDao.getMembers()
        val teams = teamDao.getAll()
        val myMemberships = members.filter { m ->
            m.userId == profile?.userId || m.isUser
        }
        val isCaptain = myMemberships.any { it.isCaptain } || teams.any {
            it.isUserCreated && (profile == null || it.captainUserId.isBlank() || it.captainUserId == profile.userId)
        }
        return AchievementInput(
            registered = profile != null,
            tournamentsParticipated = stats.tournaments,
            wins = stats.wins,
            bestWinStreak = stats.bestStreak,
            matchesPlayed = stats.matches,
            inTeam = myMemberships.isNotEmpty(),
            isCaptain = isCaptain
        )
    }

    private suspend fun recordCompletedMatches(
        tournament: TournamentEntity,
        completed: List<BracketMatch>,
        participants: List<ParticipantEntity>
    ) {
        val now = System.currentTimeMillis()
        var offset = 0L
        for (m in completed) {
            val aId = m.teamAId
            val bId = m.teamBId
            val wId = m.winnerId
            if (aId == null || bId == null || wId == null) continue
            bumpTeam(aId, won = wId == aId)
            bumpTeam(bId, won = wId == bId)
            val userParticipant = participants.firstOrNull {
                it.isUser && (it.teamId == aId || it.teamId == bId)
            } ?: continue
            val isA = userParticipant.teamId == aId
            val opponentId = if (isA) bId else aId
            val opponent = teamDao.getById(opponentId)?.name ?: "Соперник"
            val scoreFor = if (isA) m.scoreA else m.scoreB
            val scoreAgainst = if (isA) m.scoreB else m.scoreA
            val won = wId == userParticipant.teamId
            matchDao.insert(
                UserMatchEntity(
                    tournamentId = tournament.id,
                    tournamentTitle = tournament.title,
                    teamName = userParticipant.name,
                    opponent = opponent,
                    scoreFor = scoreFor,
                    scoreAgainst = scoreAgainst,
                    result = if (won) MatchOutcome.WIN.name else MatchOutcome.LOSS.name,
                    playedAt = now + offset
                )
            )
            offset += 1
            notify(
                NotificationType.MATCH, if (won) "Победа в матче" else "Поражение в матче",
                "«${userParticipant.name}» $scoreFor : $scoreAgainst «$opponent» — ${tournament.title}."
            )
        }
    }

    private suspend fun bumpTeam(teamId: Long, won: Boolean) {
        if (online.configured) return // статистику команд на сервере обновляет триггер
        val team = teamDao.getById(teamId) ?: return
        teamDao.update(team.copy(matches = team.matches + 1, wins = team.wins + if (won) 1 else 0))
    }

    private fun newId(): Long = System.currentTimeMillis() * 1000L + Random.nextInt(0, 1000)

    private fun matchesToJson(entities: List<BracketMatchEntity>, now: Long): JSONArray {
        val array = JSONArray()
        for (e in entities) {
            val o = JSONObject()
                .put("match_id", e.matchId)
                .put("tournament_id", e.tournamentId)
                .put("stage", e.stage)
                .put("round", e.round)
                .put("slot", e.slot)
                .put("team_a_id", e.teamAId ?: JSONObject.NULL)
                .put("team_b_id", e.teamBId ?: JSONObject.NULL)
                .put("score_a", e.scoreA)
                .put("score_b", e.scoreB)
                .put("finished", e.finished)
                .put("winner_id", e.winnerId ?: JSONObject.NULL)
                .put("status", e.status)
                .put("map_ids", e.mapIds)
                .put("updated_at", now)
            array.put(o)
        }
        return array
    }

    companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
        const val LOCAL_MODE_MESSAGE =
            "Локальный режим: сервер не настроен, данные и чат видны только на этом устройстве."
        const val ONLINE_OK_MESSAGE = "Онлайн-режим: данные синхронизируются с сервером"
    }
}

// ---------------------------------------------------------------- JSON → сущности (онлайн-кэш)

private fun JSONObject.longOrNull(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    val v = opt(key)
    return when (v) {
        is Number -> v.toLong()
        is String -> v.toLongOrNull()
        else -> null
    }
}

private fun JSONObject.longVal(key: String, default: Long = 0L): Long = longOrNull(key) ?: default
private fun JSONObject.intVal(key: String, default: Int = 0): Int = longOrNull(key)?.toInt() ?: default
private fun JSONObject.str(key: String, default: String = ""): String =
    if (!has(key) || isNull(key)) default else optString(key, default)

private fun parseFriend(o: JSONObject): FriendUser = FriendUser(
    userId = o.str("user_id"),
    nickname = o.str("nickname"),
    playerId = o.str("player_id"),
    since = o.longVal("since")
)

private fun parseFriendRequest(o: JSONObject): FriendRequest = FriendRequest(
    id = o.longVal("id"),
    userId = o.str("user_id"),
    nickname = o.str("nickname"),
    playerId = o.str("player_id"),
    createdAt = o.longVal("created_at")
)

private fun parseFriendRequests(array: JSONArray?): List<FriendRequest> {
    if (array == null) return emptyList()
    val result = ArrayList<FriendRequest>()
    for (i in 0 until array.length()) {
        array.optJSONObject(i)?.let { result.add(parseFriendRequest(it)) }
    }
    return result
}

private fun parseTournament(o: JSONObject): TournamentEntity = TournamentEntity(
    id = o.longVal("id"),
    title = o.str("title"),
    description = o.str("description"),
    format = o.str("format", GameFormat.FIVE_V_FIVE.name),
    status = o.str("status", TournamentStatus.DRAFT.name),
    maxTeams = o.intVal("max_teams", 8),
    startAt = o.longVal("start_at"),
    isDemo = false,
    isCustom = true,
    qualifierCount = o.intVal("qualifier_count", 4),
    matchFormat = o.str("match_format", VetoFormat.BO1.name),
    qualificationDays = o.intVal("qualification_days", 3),
    qualificationEndsAt = o.longVal("qualification_ends_at"),
    mapPool = o.str("map_pool", MapPool.ids.joinToString(",")),
    resultRule = o.str("result_rule", ResultRule.OPPONENT_CONFIRM.name),
    resultRulesText = o.str("result_rules_text"),
    createdAt = o.longVal("created_at"),
    isPaused = o.optBoolean("is_paused", false),
    pausedReason = o.str("paused_reason")
)

private fun parseParticipant(o: JSONObject): ParticipantEntity = ParticipantEntity(
    id = o.longVal("id"),
    tournamentId = o.longVal("tournament_id"),
    name = o.str("name"),
    tag = o.str("tag"),
    roster = o.str("roster"),
    isUser = false,
    teamId = o.longVal("team_id"),
    emblem = o.intVal("emblem"),
    status = o.str("status", ParticipantStatus.IN_QUALIFICATION.name),
    qualifiedVia = o.str("qualified_via"),
    captainName = o.str("captain_name"),
    captainPlayerId = o.str("captain_player_id"),
    captainUserId = o.str("captain_user_id"),
    excludedReason = o.str("excluded_reason"),
    registeredAt = o.longVal("registered_at")
)

private fun parseMatch(o: JSONObject): BracketMatchEntity = BracketMatchEntity(
    matchId = o.str("match_id"),
    tournamentId = o.longVal("tournament_id"),
    stage = o.str("stage", TournamentStage.MAIN.name),
    round = o.intVal("round", 1),
    slot = o.intVal("slot"),
    teamAId = o.longOrNull("team_a_id"),
    teamBId = o.longOrNull("team_b_id"),
    scoreA = o.intVal("score_a"),
    scoreB = o.intVal("score_b"),
    finished = o.optBoolean("finished", false),
    winnerId = o.longOrNull("winner_id"),
    status = o.str("status", MatchStatus.PENDING.name),
    mapIds = o.str("map_ids"),
    scheduledAt = o.longVal("scheduled_at"),
    readyA = o.optBoolean("ready_a", false),
    readyB = o.optBoolean("ready_b", false),
    lobbyCreated = o.optBoolean("lobby_created", false),
    lobbyCreatorTeamId = o.longVal("lobby_creator_team_id"),
    lobbyCreatorName = o.str("lobby_creator_name"),
    lobbyCreatorPlayerId = o.str("lobby_creator_player_id"),
    resultSubmittedByTeamId = o.longVal("result_submitted_by_team_id"),
    proposedWinnerId = o.longVal("proposed_winner_id"),
    proposedScoreA = o.intVal("proposed_score_a"),
    proposedScoreB = o.intVal("proposed_score_b"),
    mapResults = o.str("map_results"),
    resultComment = o.str("result_comment"),
    screenshotPath = o.str("screenshot_path"),
    submittedAt = o.longVal("submitted_at"),
    resolvedByAdmin = o.optBoolean("resolved_by_admin", false),
    adminNote = o.str("admin_note"),
    techWin = o.optBoolean("tech_win", false),
    updatedAt = o.longVal("updated_at")
)

private fun parseVetoSession(o: JSONObject): VetoSessionEntity = VetoSessionEntity(
    matchId = o.str("match_id"),
    tournamentId = o.longVal("tournament_id"),
    format = o.str("format", VetoFormat.BO1.name),
    firstTeamId = o.longVal("first_team_id"),
    currentStep = o.intVal("current_step"),
    finished = o.optBoolean("finished", false),
    resultMaps = o.str("result_maps"),
    createdAt = o.longVal("created_at"),
    finishedAt = o.longOrNull("finished_at")
)

private fun parseVetoAction(o: JSONObject): VetoActionEntity = VetoActionEntity(
    id = o.longVal("id"),
    matchId = o.str("match_id"),
    step = o.intVal("step"),
    teamId = o.longVal("team_id"),
    action = o.str("action"),
    mapId = o.str("map_id"),
    createdAt = o.longVal("created_at")
)

private fun parseMessage(o: JSONObject): MatchMessageEntity = MatchMessageEntity(
    id = o.longVal("id"),
    matchId = o.str("match_id"),
    senderTeamId = o.longVal("sender_team_id"),
    senderName = o.str("sender_name"),
    senderRole = o.str("sender_role", MessageRole.CAPTAIN.name),
    kind = o.str("kind", MessageKind.CHAT.name),
    text = o.str("text"),
    createdAt = o.longVal("created_at")
)

private fun parseTicket(o: JSONObject): AdminTicketEntity = AdminTicketEntity(
    id = o.longVal("id"),
    tournamentId = o.longVal("tournament_id"),
    matchId = o.str("match_id"),
    createdByTeamId = o.longVal("created_by_team_id"),
    createdByName = o.str("created_by_name"),
    text = o.str("text"),
    status = TicketStatus.parse(o.str("status", TicketStatus.OPEN.name)).name,
    adminReply = o.str("admin_reply"),
    createdAt = o.longVal("created_at"),
    resolvedAt = o.longVal("resolved_at"),
    subject = o.str("subject"),
    createdByUserId = o.str("created_by_user_id"),
    updatedAt = o.longVal("updated_at"),
    lastMessageAt = o.longVal("last_message_at")
)

private fun parseTicketMessage(o: JSONObject): TicketMessageEntity = TicketMessageEntity(
    id = o.longVal("id"),
    ticketId = o.longVal("ticket_id"),
    senderRole = o.str("sender_role", "USER"),
    senderUserId = o.str("sender_user_id"),
    senderName = o.str("sender_name"),
    text = o.str("text"),
    createdAt = o.longVal("created_at"),
    isRead = o.optBoolean("is_read", false)
)

private fun parseTeam(o: JSONObject): TeamEntity = TeamEntity(
    id = o.longVal("id"),
    name = o.str("name"),
    tag = o.str("tag"),
    emblem = o.intVal("emblem"),
    description = o.str("description"),
    captainName = o.str("captain_name"),
    isUserCreated = true,
    isDemo = false,
    createdAt = o.longVal("created_at"),
    wins = o.intVal("wins"),
    matches = o.intVal("matches"),
    captainUserId = o.str("captain_user_id"),
    ownerUserId = o.str("owner_user_id"),
    isDeleted = o.optBoolean("is_deleted", false),
    deletedAt = o.longVal("deleted_at")
)

private fun parseMember(o: JSONObject, currentUserId: String): TeamMemberEntity {
    val userId = o.str("user_id")
    return TeamMemberEntity(
        id = o.longVal("id"),
        teamId = o.longVal("team_id"),
        name = o.str("name"),
        playerId = o.str("player_id"),
        isCaptain = o.optBoolean("is_captain", false),
        isUser = currentUserId.isNotBlank() && userId == currentUserId,
        userId = userId
    )
}

private fun BracketMatch.toEntity(tournamentId: Long): BracketMatchEntity = BracketMatchEntity(
    matchId = id,
    tournamentId = tournamentId,
    stage = stage,
    round = round,
    slot = slot,
    teamAId = teamAId,
    teamBId = teamBId,
    scoreA = scoreA,
    scoreB = scoreB,
    finished = finished,
    winnerId = winnerId,
    status = status,
    mapIds = mapIds
)

private fun BracketMatchEntity.toModel(): BracketMatch = BracketMatch(
    id = matchId,
    stage = stage,
    round = round,
    slot = slot,
    teamAId = teamAId,
    teamBId = teamBId,
    scoreA = scoreA,
    scoreB = scoreB,
    finished = finished,
    winnerId = winnerId,
    status = status,
    mapIds = mapIds
)


private fun parseAdminUsers(array: JSONArray?): List<AdminUserInfo> {
    if (array == null) return emptyList()
    val result = ArrayList<AdminUserInfo>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        val teamsArray = o.optJSONArray("teams") ?: JSONArray()
        val teams = ArrayList<AdminUserTeam>()
        for (j in 0 until teamsArray.length()) {
            val t = teamsArray.optJSONObject(j) ?: continue
            teams += AdminUserTeam(
                id = t.longVal("id"),
                name = t.str("name"),
                wins = t.intVal("wins"),
                matches = t.intVal("matches"),
                isDeleted = t.optBoolean("is_deleted", false)
            )
        }
        val bansArray = o.optJSONArray("bans") ?: JSONArray()
        val bans = ArrayList<AdminBanEntry>()
        for (j in 0 until bansArray.length()) {
            val b = bansArray.optJSONObject(j) ?: continue
            bans += AdminBanEntry(
                id = b.longVal("id"),
                reason = b.str("reason"),
                bannedAt = b.longVal("banned_at"),
                expiresAt = b.longVal("expires_at"),
                liftedAt = b.longVal("lifted_at"),
                adminName = b.str("admin_name")
            )
        }
        result += AdminUserInfo(
            userId = o.str("user_id"),
            statik = o.longVal("statik"),
            statikCode = o.str("statik_code"),
            nickname = o.str("nickname"),
            playerId = o.str("player_id"),
            createdAt = o.longVal("created_at"),
            isBlocked = o.optBoolean("is_blocked", false),
            blockedReason = o.str("blocked_reason"),
            blockedUntil = o.longVal("blocked_until"),
            teams = teams,
            bans = bans,
            avatarUrl = o.str("avatar_url"),
            creatorStatus = o.str("creator_status", "NONE"),
            creatorBadgeColor = o.str("creator_badge_color"),
            teamBadge = o.str("team_badge", "NONE")
        )
    }
    return result
}

private fun parseAdminLog(array: JSONArray?): List<AdminLogEntry> {
    if (array == null) return emptyList()
    val result = ArrayList<AdminLogEntry>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        result += AdminLogEntry(
            id = o.longVal("id"),
            adminName = o.str("admin_name"),
            actionType = o.str("action_type"),
            objectType = o.str("object_type"),
            objectId = o.str("object_id"),
            details = o.str("details"),
            createdAt = o.longVal("created_at")
        )
    }
    return result
}
