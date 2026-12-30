package com.duelcove.app.ui

import com.duelcove.app.data.AppSnapshot
import com.duelcove.app.data.SeedData
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.data.db.TeamMemberEntity
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.domain.AchievementInput
import com.duelcove.app.domain.AchievementProgress
import com.duelcove.app.domain.Achievements
import com.duelcove.app.domain.MatchOutcome
import com.duelcove.app.domain.StatsCalculator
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

        val ratings = mutableListOf<PlayerRating>()
        ratings += SeedData.players.map { PlayerRating(it.name, it.tag, it.points, it.wins, it.matches, false) }
        val profile = snapshot.profile
        if (profile != null) {
            ratings += PlayerRating(
                name = profile.nickname,
                tag = "ВЫ",
                points = stats.ratingPoints,
                wins = stats.wins,
                matches = stats.matches,
                isUser = true
            )
        }
        val topPlayers = ratings.sortedWith(compareByDescending<PlayerRating> { it.points }.thenByDescending { it.wins })

        val myTeamIds = myMemberships.map { it.teamId }.toSet()
        val teamRatings = snapshot.teams
            .map { team ->
                TeamRating(
                    team = team,
                    points = StatsCalculator.teamRatingPoints(team.wins, team.matches),
                    isUser = team.id in myTeamIds || team.isUserCreated
                )
            }
            .sortedWith(compareByDescending<TeamRating> { it.points }.thenByDescending { it.team.wins })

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
    val upcoming = snapshot.tournaments.filter {
        it.status == TournamentStatus.REG_OPEN.name || it.status == TournamentStatus.SOON.name
    }
    val live = snapshot.tournaments.filter { it.status == TournamentStatus.LIVE.name }
    return upcoming.minByOrNull { it.startAt } ?: live.firstOrNull()
}

fun MainUiState.participantsOf(tournamentId: Long) =
    snapshot.participants.filter { it.tournamentId == tournamentId }

fun MainUiState.matchesOf(tournamentId: Long) =
    snapshot.bracketMatches.filter { it.tournamentId == tournamentId }

fun MainUiState.membersOf(teamId: Long) =
    snapshot.teamMembers.filter { it.teamId == teamId }
