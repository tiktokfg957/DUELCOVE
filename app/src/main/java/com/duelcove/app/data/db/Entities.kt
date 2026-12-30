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
    val isCustom: Boolean
)

@Entity(tableName = "participants", indices = [Index("tournamentId")])
data class ParticipantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tournamentId: Long,
    val name: String,
    val tag: String = "",
    val roster: String = "",
    val isUser: Boolean = false
)

@Entity(tableName = "bracket_matches", indices = [Index("tournamentId")])
data class BracketMatchEntity(
    @PrimaryKey val matchId: String,
    val tournamentId: Long,
    val round: Int,
    val slot: Int,
    val teamA: String?,
    val teamB: String?,
    val scoreA: Int,
    val scoreB: Int,
    val finished: Boolean,
    val winner: String?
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
