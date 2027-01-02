package com.duelcove.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TournamentDao {
    @Query("SELECT * FROM tournaments ORDER BY startAt ASC")
    fun observeAll(): Flow<List<TournamentEntity>>

    @Query("SELECT COUNT(*) FROM tournaments")
    suspend fun count(): Int

    @Query("SELECT * FROM tournaments WHERE id = :id")
    suspend fun getById(id: Long): TournamentEntity?

    @Insert
    suspend fun insert(tournament: TournamentEntity): Long

    @Update
    suspend fun update(tournament: TournamentEntity)

    @Delete
    suspend fun delete(tournament: TournamentEntity)

    @Query("SELECT * FROM participants ORDER BY id ASC")
    fun observeParticipants(): Flow<List<ParticipantEntity>>

    @Query("SELECT * FROM participants WHERE tournamentId = :tournamentId ORDER BY id ASC")
    suspend fun participantsOf(tournamentId: Long): List<ParticipantEntity>

    @Query("SELECT * FROM participants WHERE tournamentId = :tournamentId ORDER BY id ASC")
    fun observeParticipantsOf(tournamentId: Long): Flow<List<ParticipantEntity>>

    @Insert
    suspend fun insertParticipant(participant: ParticipantEntity): Long

    @Update
    suspend fun updateParticipant(participant: ParticipantEntity)

    @Delete
    suspend fun deleteParticipant(participant: ParticipantEntity)

    @Query("SELECT * FROM bracket_matches ORDER BY round ASC, slot ASC")
    fun observeMatches(): Flow<List<BracketMatchEntity>>

    @Query("SELECT * FROM bracket_matches WHERE tournamentId = :tournamentId ORDER BY round ASC, slot ASC")
    suspend fun matchesOf(tournamentId: Long): List<BracketMatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatches(matches: List<BracketMatchEntity>)

    @Update
    suspend fun updateMatch(match: BracketMatchEntity)

    @Query("DELETE FROM bracket_matches WHERE tournamentId = :tournamentId")
    suspend fun deleteMatches(tournamentId: Long)

    @Query("DELETE FROM bracket_matches WHERE tournamentId = :tournamentId AND stage = :stage")
    suspend fun deleteMatchesOfStage(tournamentId: Long, stage: String)

    @Query("SELECT * FROM bracket_matches WHERE matchId = :matchId")
    suspend fun getMatch(matchId: String): BracketMatchEntity?

    @Query("DELETE FROM participants WHERE tournamentId = :tournamentId")
    suspend fun deleteParticipantsOf(tournamentId: Long)

    @Query("DELETE FROM tournaments")
    suspend fun deleteAllTournaments()

    @Query("DELETE FROM participants")
    suspend fun deleteAllParticipants()

    @Query("DELETE FROM bracket_matches")
    suspend fun deleteAllMatches()
}

@Dao
interface TeamDao {
    @Query("SELECT * FROM teams ORDER BY id ASC")
    fun observeAll(): Flow<List<TeamEntity>>

    @Query("SELECT * FROM teams ORDER BY id ASC")
    suspend fun getAll(): List<TeamEntity>

    @Query("SELECT * FROM teams WHERE id = :id")
    suspend fun getById(id: Long): TeamEntity?

    @Query("SELECT * FROM teams WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): TeamEntity?

    @Insert
    suspend fun insert(team: TeamEntity): Long

    @Update
    suspend fun update(team: TeamEntity)

    @Delete
    suspend fun delete(team: TeamEntity)

    @Query("SELECT * FROM team_members ORDER BY id ASC")
    fun observeMembers(): Flow<List<TeamMemberEntity>>

    @Query("SELECT * FROM team_members ORDER BY id ASC")
    suspend fun getMembers(): List<TeamMemberEntity>

    @Query("SELECT * FROM team_members WHERE teamId = :teamId ORDER BY id ASC")
    suspend fun membersOf(teamId: Long): List<TeamMemberEntity>

    @Insert
    suspend fun insertMember(member: TeamMemberEntity): Long

    @Delete
    suspend fun deleteMember(member: TeamMemberEntity)

    @Query("SELECT * FROM team_members WHERE id = :id")
    suspend fun getMemberById(id: Long): TeamMemberEntity?

    @Query("DELETE FROM team_members")
    suspend fun deleteAllMembers()

    @Query("DELETE FROM teams")
    suspend fun deleteAllTeams()
}

@Dao
interface MatchDao {
    @Query("SELECT * FROM user_matches ORDER BY playedAt ASC")
    fun observeAll(): Flow<List<UserMatchEntity>>

    @Query("SELECT * FROM user_matches ORDER BY playedAt ASC")
    suspend fun getAll(): List<UserMatchEntity>

    @Query("SELECT COUNT(*) FROM user_matches")
    suspend fun count(): Int

    @Insert
    suspend fun insert(match: UserMatchEntity): Long

    @Query("SELECT COUNT(*) FROM user_matches WHERE tournamentId = :tournamentId AND teamName = :teamName AND opponent = :opponent AND playedAt = :playedAt")
    suspend fun countUserMatch(tournamentId: Long, teamName: String, opponent: String, playedAt: Long): Int
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAll(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<AchievementEntity>)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Insert
    suspend fun insert(notification: NotificationEntity): Long

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC, id DESC")
    suspend fun getAll(): List<NotificationEntity>

    @Query("DELETE FROM notifications")
    suspend fun deleteAll()

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()
}

@Dao
interface VetoDao {
    @Query("SELECT * FROM veto_sessions")
    fun observeSessions(): Flow<List<VetoSessionEntity>>

    @Query("SELECT * FROM veto_actions ORDER BY step ASC, id ASC")
    fun observeActions(): Flow<List<VetoActionEntity>>

    @Query("SELECT * FROM veto_sessions WHERE matchId = :matchId")
    suspend fun getSession(matchId: String): VetoSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: VetoSessionEntity)

    @Query("SELECT * FROM veto_actions WHERE matchId = :matchId ORDER BY step ASC, id ASC")
    suspend fun actionsOf(matchId: String): List<VetoActionEntity>

    @Insert
    suspend fun insertAction(action: VetoActionEntity): Long

    @Query("DELETE FROM veto_actions WHERE matchId = :matchId")
    suspend fun deleteActions(matchId: String)

    @Query("DELETE FROM veto_sessions WHERE matchId = :matchId")
    suspend fun deleteSession(matchId: String)

    @Query("DELETE FROM veto_actions")
    suspend fun deleteAllActions()

    @Query("DELETE FROM veto_sessions")
    suspend fun deleteAllSessions()
}

@Dao
interface MatchRoomDao {
    @Query("SELECT * FROM match_messages ORDER BY createdAt ASC, id ASC")
    fun observeMessages(): Flow<List<MatchMessageEntity>>

    @Query("SELECT * FROM match_messages WHERE matchId = :matchId ORDER BY createdAt ASC, id ASC")
    suspend fun messagesOf(matchId: String): List<MatchMessageEntity>

    @Insert
    suspend fun insertMessage(message: MatchMessageEntity): Long

    @Query("SELECT * FROM admin_tickets ORDER BY createdAt DESC")
    fun observeTickets(): Flow<List<AdminTicketEntity>>

    @Query("SELECT * FROM admin_tickets WHERE matchId = :matchId ORDER BY createdAt DESC")
    suspend fun ticketsOf(matchId: String): List<AdminTicketEntity>

    @Insert
    suspend fun insertTicket(ticket: AdminTicketEntity): Long

    @Update
    suspend fun updateTicket(ticket: AdminTicketEntity)

    @Query("DELETE FROM match_messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM admin_tickets")
    suspend fun deleteAllTickets()

    @Query("SELECT * FROM ticket_messages ORDER BY createdAt ASC, id ASC")
    fun observeTicketMessages(): Flow<List<TicketMessageEntity>>

    @Insert
    suspend fun insertTicketMessage(message: TicketMessageEntity): Long

    @Query("DELETE FROM ticket_messages")
    suspend fun deleteAllTicketMessages()
}
