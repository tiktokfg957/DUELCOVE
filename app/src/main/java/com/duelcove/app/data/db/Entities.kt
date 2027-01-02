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
    val matchFormat: String = "BO1",
    val qualificationDays: Int = 3,
    val qualificationEndsAt: Long = 0,
    val mapPool: String = "sandstone,province,rust,breeze,dune,hanami,prison",
    val resultRule: String = "OPPONENT_CONFIRM",
    val resultRulesText: String = "",
    val createdAt: Long = 0,
    val isPaused: Boolean = false,
    val pausedReason: String = ""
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
    val qualifiedVia: String = "",
    val captainName: String = "",
    val captainPlayerId: String = "",
    val captainUserId: String = "",
    val excludedReason: String = "",
    val registeredAt: Long = 0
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
    val mapIds: String,
    val scheduledAt: Long = 0,
    val readyA: Boolean = false,
    val readyB: Boolean = false,
    val lobbyCreated: Boolean = false,
    val lobbyCreatorTeamId: Long = 0,
    val lobbyCreatorName: String = "",
    val lobbyCreatorPlayerId: String = "",
    val resultSubmittedByTeamId: Long = 0,
    val proposedWinnerId: Long = 0,
    val proposedScoreA: Int = 0,
    val proposedScoreB: Int = 0,
    val mapResults: String = "",
    val resultComment: String = "",
    val screenshotPath: String = "",
    val submittedAt: Long = 0,
    val resolvedByAdmin: Boolean = false,
    val adminNote: String = "",
    val techWin: Boolean = false,
    val updatedAt: Long = 0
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
    val matches: Int = 0,
    val captainUserId: String = "",
    val ownerUserId: String = "",
    val isDeleted: Boolean = false,
    val deletedAt: Long = 0
)

@Entity(tableName = "team_members", indices = [Index("teamId")])
data class TeamMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teamId: Long,
    val name: String,
    val playerId: String,
    val isCaptain: Boolean,
    val isUser: Boolean,
    val userId: String = ""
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
    val isRead: Boolean = false,
    val remoteId: Long = 0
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

/** Сообщение чата командиров или системное событие матч-комнаты. */
@Entity(tableName = "match_messages", indices = [Index("matchId")])
data class MatchMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: String,
    val senderTeamId: Long = 0,
    val senderName: String = "",
    val senderRole: String = "CAPTAIN",
    val kind: String = "CHAT",
    val text: String,
    val createdAt: Long
)

/** Обращение к администратору (поддержка): заголовок переписки. */
@Entity(tableName = "admin_tickets", indices = [Index("tournamentId")])
data class AdminTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tournamentId: Long,
    val matchId: String = "",
    val createdByTeamId: Long = 0,
    val createdByName: String = "",
    val text: String,
    val status: String = "OPEN",
    val adminReply: String = "",
    val createdAt: Long,
    val resolvedAt: Long = 0,
    val subject: String = "",
    val createdByUserId: String = "",
    val updatedAt: Long = 0,
    val lastMessageAt: Long = 0
)

/** Сообщение переписки в обращении поддержки. */
@Entity(tableName = "ticket_messages", indices = [Index("ticketId")])
data class TicketMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketId: Long,
    val senderRole: String = "USER",
    val senderUserId: String = "",
    val senderName: String = "",
    val text: String,
    val createdAt: Long,
    val isRead: Boolean = false
)
