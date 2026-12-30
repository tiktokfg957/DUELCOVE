package com.duelcove.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tournaments")
data class TournamentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val format: String,
    val status: String,
    val maxTeams: Int,
    val startAt: Long,
    val isDemo: Boolean,
    val isCustom: Boolean,
    val qualifierCount: Int = 0,
    val matchFormat: String = "BO1"
)

@Entity(tableName = "participants", indices = [Index("tournamentId")])
data class ParticipantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tournamentId: Long,
    val name: String,
    val tag: String = "",
    val roster: String = "",
    val isUser: Boolean = false,
    val teamId: Long = 0,
    val emblem: Int = 0,
    val status: String = "IN_QUALIFICATION",
    val qualifiedVia: String = ""
)

@Entity(tableName = "bracket_matches", indices = [Index("tournamentId")])
data class BracketMatchEntity(
    @PrimaryKey val matchId: String,
    val tournamentId: Long,
    val stage: String,
    val round: Int,
    val slot: Int,
    val teamAId: Long?,
    val teamBId: Long?,
    val scoreA: Int,
    val scoreB: Int,
    val finished: Boolean,
    val winnerId: Long?,
    val status: String,
    val mapIds: String
)

@Entity(tableName = "teams")
data class TeamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tag: String,
    val emblem: Int,
    val description: String,
    val captainName: String,
    val isUserCreated: Boolean,
    val isDemo: Boolean,
    val createdAt: Long,
    val wins: Int = 0,
    val matches: Int = 0
)

@Entity(tableName = "team_members", indices = [Index("teamId")])
data class TeamMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teamId: Long,
    val name: String,
    val playerId: String,
    val isCaptain: Boolean,
    val isUser: Boolean
)

@Entity(tableName = "user_matches")
data class UserMatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tournamentId: Long,
    val tournamentTitle: String,
    val teamName: String,
    val opponent: String,
    val scoreFor: Int,
    val scoreAgainst: Int,
    val result: String,
    val playedAt: Long
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val key: String,
    val unlockedAt: Long
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val isRead: Boolean = false
)

/** Сессия veto карт для конкретного матча. */
@Entity(tableName = "veto_sessions")
data class VetoSessionEntity(
    @PrimaryKey val matchId: String,
    val tournamentId: Long,
    val format: String,
    val firstTeamId: Long,
    val currentStep: Int,
    val finished: Boolean,
    val resultMaps: String,
    val createdAt: Long,
    val finishedAt: Long?
)

/** Действие команды в veto (бан или пик карты). */
@Entity(tableName = "veto_actions", indices = [Index("matchId")])
data class VetoActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: String,
    val step: Int,
    val teamId: Long,
    val action: String,
    val mapId: String,
    val createdAt: Long
)
