package com.duelcove.app.ui

import com.duelcove.app.data.AppSnapshot
import com.duelcove.app.data.db.AdminTicketEntity
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.MatchMessageEntity
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.data.db.TeamMemberEntity
import com.duelcove.app.data.db.TicketMessageEntity
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.data.db.VetoActionEntity
import com.duelcove.app.data.db.VetoSessionEntity
import com.duelcove.app.domain.AchievementInput
import com.duelcove.app.domain.AchievementProgress
import com.duelcove.app.domain.Achievements
import com.duelcove.app.domain.FriendRequest
import com.duelcove.app.domain.FriendSearchResult
import com.duelcove.app.domain.FriendUser
import com.duelcove.app.domain.MatchOutcome
import com.duelcove.app.domain.StatsCalculator
import com.duelcove.app.domain.TicketStatus
import com.duelcove.app.domain.TournamentStage
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.domain.UserMatchRecord
import com.duelcove.app.domain.UserProfile
import com.duelcove.app.domain.UserStats
import kotlin.math.roundToInt

data class PlayerRating(
    val name: String,
    val tag: String,
    val points: Int,
    val wins: Int,
    val matches: Int,
    val isUser: Boolean
) {
    val winRate: Int get() = if (matches == 0) 0 else (wins * 100.0 / matches).roundToInt()
    val losses: Int get() = (matches - wins).coerceAtLeast(0)
}

data class TeamRating(
    val team: TeamEntity,
    val points: Int,
    val isUser: Boolean
)

data class MainUiState(
    val loading: Boolean = true,
    val snapshot: AppSnapshot = AppSnapshot(),
    val stats: UserStats = UserStats(),
    val achievements: List<AchievementProgress> = emptyList(),
    val unlockedCount: Int = 0,
    val topPlayers: List<PlayerRating> = emptyList(),
    val teamRatings: List<TeamRating> = emptyList(),
    val myTeams: List<TeamEntity> = emptyList(),
    val myMemberships: List<TeamMemberEntity> = emptyList(),
    val unreadNotifications: Int = 0
) {
    val profile: UserProfile? get() = snapshot.profile
    val onlineConfigured: Boolean get() = snapshot.online.configured
    val onlineConnected: Boolean get() = snapshot.online.configured && snapshot.online.connected
    /** В онлайн-режиме права администратора подтверждает только сервер (dc_snapshot.is_admin). */
    val isAdmin: Boolean get() = if (onlineConfigured) snapshot.serverIsAdmin else snapshot.profile?.isAdmin == true
    val adminName: String get() = snapshot.adminName
    val adminUsers: List<com.duelcove.app.data.AdminUserInfo> get() = snapshot.adminUsers
    val adminLog: List<com.duelcove.app.data.AdminLogEntry> get() = snapshot.adminLog
    val adminFoundUser: com.duelcove.app.data.AdminUserInfo? get() = snapshot.adminFoundUser
    val publicProfiles: Map<String, com.duelcove.app.data.PublicProfile> get() = snapshot.publicProfiles
    val storeItems: List<com.duelcove.app.data.StoreItem> get() = snapshot.storeItems
    val creatorApplications: List<com.duelcove.app.data.CreatorApplication> get() = snapshot.creatorApplications

    /** Ключ цвета галочки пользователя: purple/red/gold/pink/green/blue или пустая строка. */
    fun badgeKeyOf(userId: String?): String {
        if (userId.isNullOrBlank()) return ""
        val p = snapshot.publicProfiles[userId] ?: return ""
        if (p.creatorBadgeColor.isNotBlank()) return p.creatorBadgeColor
        return when {
            p.creatorStatus == "RISING" -> "purple"
            p.creatorStatus == "VERIFIED" -> "red"
            p.creatorStatus == "ELITE" -> "gold"
            p.teamBadge == "MODERATOR" -> "pink"
            p.teamBadge == "TESTER" -> "green"
            p.teamBadge == "CREATOR" -> "blue"
            else -> ""
        }
    }

    fun avatarUrlOf(userId: String?): String {
        if (userId.isNullOrBlank()) return ""
        if (userId == snapshot.profile?.userId) return snapshot.profile?.avatarUrl.orEmpty()
        return snapshot.publicProfiles[userId]?.avatarUrl.orEmpty()
    }
    val authReady: Boolean get() = snapshot.authReady
    val loggedIn: Boolean get() = if (onlineConfigured) snapshot.loggedIn else snapshot.profile != null
    val adminSessionActive: Boolean get() = snapshot.adminSessionActive
    val authScreen: com.duelcove.app.data.AuthScreen get() = snapshot.authScreen
    val authMessage: String? get() = snapshot.authMessage
    val authBusy: Boolean get() = snapshot.authBusy
    val message: String? get() = snapshot.message
    val friends: List<FriendUser> get() = snapshot.friends
    val friendRequestsIncoming: List<FriendRequest> get() = snapshot.friendRequestsIncoming
    val friendRequestsOutgoing: List<FriendRequest> get() = snapshot.friendRequestsOutgoing
    val friendSearch: FriendSearchResult? get() = snapshot.friendSearch
    val friendSearching: Boolean get() = snapshot.friendSearching
    val friendsBusy: Boolean get() = snapshot.friendsBusy
    val friendsMessage: String? get() = snapshot.friendsMessage
    val incomingFriendRequestCount: Int get() = snapshot.friendRequestsIncoming.size
    val ticketMessages: List<TicketMessageEntity> get() = snapshot.ticketMessages
    val activeTeams: List<TeamEntity> get() = snapshot.teams.filter { !it.isDeleted }
    val blockedUsersCount: Int get() = adminUsers.count { it.isBlocked }
    val openSupportCount: Int get() = snapshot.tickets.count { TicketStatus.parse(it.status) != TicketStatus.CLOSED }
    val adminSupportUnread: Int get() = snapshot.tickets.sumOf { supportUnreadFor(it, true) }
    val userSupportUnread: Int get() = snapshot.tickets.sumOf { supportUnreadFor(it, false) }
}

/** Преобразует сохранённые данные в состояние интерфейса. Чистая функция. */
object StateMapper {
    fun build(snapshot: AppSnapshot): MainUiState {
        val records = snapshot.userMatches.map {
            UserMatchRecord(
                outcome = if (it.result == MatchOutcome.WIN.name) MatchOutcome.WIN else MatchOutcome.LOSS,
                playedAt = it.playedAt
            )
        }
        val tournamentsPlayed = snapshot.userMatches.map { it.tournamentId }.distinct().size
        val stats = StatsCalculator.compute(records, tournamentsPlayed)

        val myMemberships = snapshot.teamMembers.filter { it.isUser }
        val isCaptain = myMemberships.any { it.isCaptain } || snapshot.teams.any {
            it.isUserCreated && (snapshot.profile == null || it.captainUserId.isBlank() || it.captainUserId == snapshot.profile.userId)
        }
        val input = AchievementInput(
            registered = snapshot.profile != null,
            tournamentsParticipated = stats.tournaments,
            wins = stats.wins,
            bestWinStreak = stats.bestStreak,
            matchesPlayed = stats.matches,
            inTeam = myMemberships.isNotEmpty(),
            isCaptain = isCaptain
        )
        val unlockedAtByKey = snapshot.achievements.associate { it.key to it.unlockedAt }
        val evaluation = Achievements.evaluate(input, unlockedAtByKey.keys)
        val progress = evaluation.progress.map { item ->
            if (item.unlocked) item.copy(unlockedAt = unlockedAtByKey[item.def.id.name]) else item
        }
        val unlockedCount = progress.count { it.unlocked }

        val myTeamIds = myMemberships.map { it.teamId }.toSet()
        val teamsById = snapshot.teams.associateBy { it.id }

        // Рейтинг команд строится только по реальным командам.
        val teamRatings = snapshot.teams
            .map { team ->
                TeamRating(
                    team = team,
                    points = StatsCalculator.teamRatingPoints(team.wins, team.matches),
                    isUser = team.id in myTeamIds || team.isUserCreated
                )
            }
            .sortedWith(compareByDescending<TeamRating> { it.points }.thenByDescending { it.team.wins })

        // Рейтинг игроков — только реальные участники составов команд.
        val playerMap = linkedMapOf<String, PlayerRating>()
        for (member in snapshot.teamMembers) {
            val team = teamsById[member.teamId] ?: continue
            val key = "${member.name.lowercase()}|${member.playerId.lowercase()}"
            val points = StatsCalculator.teamRatingPoints(team.wins, team.matches)
            val existing = playerMap[key]
            if (existing == null || points > existing.points) {
                playerMap[key] = PlayerRating(
                    name = member.name,
                    tag = team.tag,
                    points = points,
                    wins = team.wins,
                    matches = team.matches,
                    isUser = member.isUser
                )
            }
        }
        val topPlayers = playerMap.values.sortedWith(
            compareByDescending<PlayerRating> { it.points }.thenByDescending { it.wins }
        )

        return MainUiState(
            loading = false,
            snapshot = snapshot,
            stats = stats,
            achievements = progress,
            unlockedCount = unlockedCount,
            topPlayers = topPlayers,
            teamRatings = teamRatings,
            myTeams = snapshot.teams.filter { it.id in myTeamIds },
            myMemberships = myMemberships,
            unreadNotifications = snapshot.notifications.count { !it.isRead }
        )
    }
}

/** Ближайший турнир для главного экрана. */
fun MainUiState.nearestTournament(): TournamentEntity? {
    val reg = snapshot.tournaments.filter { it.status == TournamentStatus.REG_OPEN.name }
    val active = snapshot.tournaments.filter {
        it.status == TournamentStatus.QUALIFICATION.name ||
            it.status == TournamentStatus.QUALIFICATION_FINISHED.name ||
            it.status == TournamentStatus.MAIN.name
    }
    return reg.minByOrNull { it.startAt } ?: active.firstOrNull()
}

fun MainUiState.participantsOf(tournamentId: Long) =
    snapshot.participants.filter { it.tournamentId == tournamentId }

fun MainUiState.matchesOf(tournamentId: Long, stage: TournamentStage? = null): List<BracketMatchEntity> =
    snapshot.bracketMatches
        .filter { it.tournamentId == tournamentId && (stage == null || it.stage == stage.name) }
        .sortedWith(compareBy({ it.round }, { it.slot }))

fun MainUiState.membersOf(teamId: Long) =
    snapshot.teamMembers.filter { it.teamId == teamId }

fun MainUiState.teamById(id: Long?): TeamEntity? =
    if (id == null) null else snapshot.teams.firstOrNull { it.id == id }

fun MainUiState.matchById(matchId: String): BracketMatchEntity? =
    snapshot.bracketMatches.firstOrNull { it.matchId == matchId }

fun MainUiState.vetoSessionOf(matchId: String): VetoSessionEntity? =
    snapshot.vetoSessions.firstOrNull { it.matchId == matchId }

fun MainUiState.vetoActionsOf(matchId: String): List<VetoActionEntity> =
    snapshot.vetoActions.filter { it.matchId == matchId }.sortedBy { it.step }

fun MainUiState.messagesOf(matchId: String): List<MatchMessageEntity> =
    snapshot.matchMessages.filter { it.matchId == matchId }
        .sortedWith(compareBy({ it.createdAt }, { it.id }))

fun MainUiState.ticketsOfTournament(tournamentId: Long): List<AdminTicketEntity> =
    snapshot.tickets.filter { it.tournamentId == tournamentId }
        .sortedByDescending { it.createdAt }

fun MainUiState.openTicketCount(): Int =
    snapshot.tickets.count { TicketStatus.parse(it.status) != TicketStatus.CLOSED }

fun MainUiState.ticketMessagesOf(ticketId: Long): List<TicketMessageEntity> =
    snapshot.ticketMessages.filter { it.ticketId == ticketId }
        .sortedWith(compareBy({ it.createdAt }, { it.id }))

/** Непрочитанные сообщения обращения для администратора (сообщения пользователя) или пользователя (ответы поддержки). */
fun MainUiState.supportUnreadFor(ticket: AdminTicketEntity, viewerIsAdmin: Boolean): Int {
    val otherRole = if (viewerIsAdmin) "USER" else "ADMIN"
    return snapshot.ticketMessages.count { it.ticketId == ticket.id && it.senderRole == otherRole && !it.isRead }
}

fun MainUiState.supportLastMessage(ticket: AdminTicketEntity): TicketMessageEntity? =
    snapshot.ticketMessages.filter { it.ticketId == ticket.id }.maxWithOrNull(compareBy({ it.createdAt }, { it.id }))

/**
 * Может ли текущий пользователь действовать от имени команды матча.
 * В онлайн-режиме — только капитан команды (проверяет и сервер).
 * В локальном режиме — капитан команды или организатор (ведёт обе команды с одного устройства).
 */
fun MainUiState.canActForTeam(teamId: Long): Boolean {
    val current = profile ?: return false
    val team = teamById(teamId) ?: return false
    if (onlineConfigured) {
        if (!onlineConnected) return false
        return team.captainUserId == current.userId
    }
    if (current.isAdmin) return true
    return if (team.captainUserId.isNotBlank()) team.captainUserId == current.userId
    else team.isUserCreated && team.captainName == current.nickname
}

/** Может ли пользователь писать в чат матч-комнаты. */
fun MainUiState.canChatIn(match: BracketMatchEntity): Boolean {
    if (!onlineConfigured && isAdmin) return true
    val teamIds = listOfNotNull(match.teamAId, match.teamBId)
    return teamIds.any { canActForTeam(it) }
}

/** Участвует ли команда пользователя в матче. */
fun MainUiState.isUserInMatch(match: BracketMatchEntity): Boolean {
    val current = profile ?: return false
    val teamIds = listOfNotNull(match.teamAId, match.teamBId)
    return teamIds.any { tid ->
        val team = teamById(tid)
        team != null && (team.captainUserId == current.userId || (team.captainUserId.isBlank() && team.isUserCreated))
    }
}
