package com.duelcove.app.ui

import com.duelcove.app.data.AppSnapshot
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.data.db.TeamMemberEntity
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.data.db.VetoActionEntity
import com.duelcove.app.data.db.VetoSessionEntity
import com.duelcove.app.domain.AchievementInput
import com.duelcove.app.domain.AchievementProgress
import com.duelcove.app.domain.Achievements
import com.duelcove.app.domain.MatchOutcome
import com.duelcove.app.domain.StatsCalculator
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
        val isCaptain = myMemberships.any { it.isCaptain } || snapshot.teams.any { it.isUserCreated }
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

        // Рейтинг команд строится только по реальным командам из локальной базы.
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
        it.status == TournamentStatus.QUALIFICATION.name || it.status == TournamentStatus.MAIN.name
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
