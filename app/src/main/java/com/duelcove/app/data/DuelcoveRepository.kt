package com.duelcove.app.data

import androidx.room.withTransaction
import com.duelcove.app.data.db.AchievementDao
import com.duelcove.app.data.db.AchievementEntity
import com.duelcove.app.data.db.AppDatabase
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.MatchDao
import com.duelcove.app.data.db.NotificationDao
import com.duelcove.app.data.db.NotificationEntity
import com.duelcove.app.data.db.ParticipantEntity
import com.duelcove.app.data.db.TeamDao
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.data.db.TeamMemberEntity
import com.duelcove.app.data.db.TournamentDao
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.data.db.UserMatchEntity
import com.duelcove.app.domain.AchievementInput
import com.duelcove.app.domain.Achievements
import com.duelcove.app.domain.BracketEngine
import com.duelcove.app.domain.BracketMatch
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.GameFormat
import com.duelcove.app.domain.MatchOutcome
import com.duelcove.app.domain.NotificationType
import com.duelcove.app.domain.StatsCalculator
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.domain.UserMatchRecord
import com.duelcove.app.domain.UserProfile
import com.duelcove.app.domain.Validation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.Random

/** Полное состояние приложения для интерфейса. */
data class AppSnapshot(
    val profile: UserProfile? = null,
    val tournaments: List<TournamentEntity> = emptyList(),
    val participants: List<ParticipantEntity> = emptyList(),
    val bracketMatches: List<BracketMatchEntity> = emptyList(),
    val teams: List<TeamEntity> = emptyList(),
    val teamMembers: List<TeamMemberEntity> = emptyList(),
    val userMatches: List<UserMatchEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList()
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

/**
 * Единая точка доступа к данным.
 * Сейчас данные локальные (Room + DataStore). Для будущего сервера достаточно
 * заменить реализацию методов этого класса на сетевые вызовы с той же сигнатурой.
 */
class DuelcoveRepository(
    private val db: AppDatabase,
    private val profileStore: ProfileStore
) {
    private val tournamentDao: TournamentDao = db.tournamentDao()
    private val teamDao: TeamDao = db.teamDao()
    private val matchDao: MatchDao = db.matchDao()
    private val achievementDao: AchievementDao = db.achievementDao()
    private val notificationDao: NotificationDao = db.notificationDao()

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

    val snapshot: Flow<AppSnapshot> = combine(coreFlow, extraFlow) { core, extra ->
        AppSnapshot(
            profile = core.profile,
            tournaments = core.tournaments,
            participants = core.participants,
            bracketMatches = core.bracketMatches,
            teams = core.teams,
            teamMembers = extra.teamMembers,
            userMatches = extra.userMatches,
            achievements = extra.achievements,
            notifications = extra.notifications
        )
    }

    /** Запускается один раз при старте: заполняет демо-данные и проверяет достижения. */
    suspend fun initialize() {
        if (tournamentDao.count() == 0) {
            seedDemoData()
        }
        syncAchievements()
    }

    // ---------------------------------------------------------------- Профиль

    suspend fun register(nickname: String, playerId: String) {
        val profile = UserProfile(
            nickname = Validation.cleanNickname(nickname),
            playerId = Validation.cleanPlayerId(playerId),
            registeredAt = System.currentTimeMillis()
        )
        profileStore.save(profile)
        notify(
            NotificationType.SYSTEM, "Добро пожаловать в DUELCOVE!",
            "Профиль «${profile.nickname}» создан. Выберите турнир и выходите на арену."
        )
        syncAchievements()
    }

    suspend fun updateProfile(nickname: String, playerId: String) {
        val current = profileStore.profile.first() ?: return
        profileStore.save(
            current.copy(
                nickname = Validation.cleanNickname(nickname),
                playerId = Validation.cleanPlayerId(playerId)
            )
        )
    }

    // ---------------------------------------------------------------- Команды

    suspend fun createTeam(name: String, tag: String, emblem: Int, description: String): Long? {
        val profile = profileStore.profile.first() ?: return null
        val cleanName = name.trim()
        val cleanTag = Validation.cleanTeamTag(tag)
        val id = db.withTransaction {
            val teamId = teamDao.insert(
                TeamEntity(
                    name = cleanName,
                    tag = cleanTag,
                    emblem = emblem.coerceIn(0, 5),
                    description = description.trim(),
                    captainName = profile.nickname,
                    isUserCreated = true,
                    isDemo = false,
                    createdAt = System.currentTimeMillis()
                )
            )
            teamDao.insertMember(
                TeamMemberEntity(
                    teamId = teamId,
                    name = profile.nickname,
                    playerId = profile.playerId,
                    isCaptain = true,
                    isUser = true
                )
            )
            teamId
        }
        notify(
            NotificationType.TEAM, "Команда создана",
            "Команда «$cleanName» [$cleanTag] готова к турнирам. Вы — капитан."
        )
        syncAchievements()
        return id
    }

    suspend fun joinTeam(teamId: Long) {
        val profile = profileStore.profile.first() ?: return
        val team = teamDao.getById(teamId) ?: return
        val members = teamDao.membersOf(teamId)
        if (members.any { it.isUser }) return
        teamDao.insertMember(
            TeamMemberEntity(
                teamId = teamId,
                name = profile.nickname,
                playerId = profile.playerId,
                isCaptain = false,
                isUser = true
            )
        )
        notify(
            NotificationType.TEAM, "Вы вступили в команду",
            "Команда «${team.name}» теперь в вашем списке. Можно регистрироваться на турниры."
        )
        syncAchievements()
    }

    suspend fun leaveTeam(teamId: Long) {
        val member = teamDao.membersOf(teamId).firstOrNull { it.isUser } ?: return
        if (member.isCaptain) return
        teamDao.deleteMember(member)
    }

    // ---------------------------------------------------------------- Турниры

    suspend fun createTournament(title: String, description: String, format: GameFormat, maxTeams: Int, startAt: Long): Long {
        val id = tournamentDao.insert(
            TournamentEntity(
                title = title.trim(),
                description = description.trim().ifEmpty { "Локальный турнир, созданный пользователем. Участие бесплатное." },
                format = format.name,
                status = TournamentStatus.REG_OPEN.name,
                maxTeams = maxTeams,
                startAt = startAt,
                isDemo = false,
                isCustom = true
            )
        )
        notify(
            NotificationType.TOURNAMENT, "Турнир создан",
            "«${title.trim()}» открыт для регистрации. Формат: ${format.label}."
        )
        return id
    }

    suspend fun registerForTournament(tournamentId: Long, teamId: Long?) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        if (tournament.status != TournamentStatus.REG_OPEN.name) return
        val existing = tournamentDao.participantsOf(tournamentId)
        if (existing.any { it.isUser }) return
        if (existing.size >= tournament.maxTeams) return
        val profile = profileStore.profile.first() ?: return
        val format = GameFormat.parse(tournament.format)

        val participant = if (format == GameFormat.ONE_V_ONE) {
            ParticipantEntity(
                tournamentId = tournamentId,
                name = profile.nickname,
                tag = "SOLO",
                roster = profile.nickname,
                isUser = true
            )
        } else {
            val team = teamId?.let { teamDao.getById(it) } ?: return
            val members = teamDao.membersOf(team.id)
            if (members.none { it.isUser }) return
            ParticipantEntity(
                tournamentId = tournamentId,
                name = team.name,
                tag = team.tag,
                roster = members.take(format.teamSize).joinToString(", ") { it.name },
                isUser = true
            )
        }
        tournamentDao.insertParticipant(participant)
        notify(
            NotificationType.TOURNAMENT, "Вы зарегистрированы",
            "«${participant.name}» участвует в турнире «${tournament.title}»."
        )
        syncAchievements()
    }

    suspend fun cancelRegistration(tournamentId: Long) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        if (tournament.status != TournamentStatus.REG_OPEN.name) return
        val participant = tournamentDao.participantsOf(tournamentId).firstOrNull { it.isUser } ?: return
        tournamentDao.deleteParticipant(participant)
    }

    suspend fun remindTournament(tournamentId: Long) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        notify(
            NotificationType.TOURNAMENT, "Турнир скоро начнётся",
            "«${tournament.title}» стартует ${DateFormat.dateTime(tournament.startAt)}. Напоминание сохранено."
        )
    }

    /** Запуск турнира в локальном демо-режиме: создаётся сетка по зарегистрированным участникам. */
    suspend fun startTournamentDemo(tournamentId: Long): Boolean {
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        if (tournament.status == TournamentStatus.LIVE.name || tournament.status == TournamentStatus.FINISHED.name) return false
        val participants = tournamentDao.participantsOf(tournamentId)
        if (participants.size < 2) return false
        val bracket = BracketEngine.generate(tournamentId, participants.map { it.name })
        db.withTransaction {
            tournamentDao.deleteMatches(tournamentId)
            tournamentDao.insertMatches(bracket.map { it.toEntity(tournamentId) })
            tournamentDao.update(tournament.copy(status = TournamentStatus.LIVE.name))
        }
        notify(
            NotificationType.TOURNAMENT, "Турнир начался",
            "«${tournament.title}»: сетка опубликована. Участников: ${participants.size}."
        )
        syncAchievements()
        return true
    }

    /** Локальная симуляция следующего раунда турнира. Результаты сохраняются на устройстве. */
    suspend fun playNextRound(tournamentId: Long) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        if (tournament.status != TournamentStatus.LIVE.name) return
        val entities = tournamentDao.matchesOf(tournamentId)
        if (entities.isEmpty()) return
        val matches = entities.map { it.toModel() }
        val playedRounds = entities.count { it.finished }
        val rng = Random(tournamentId * 31 + playedRounds * 7 + 3)
        val result = BracketEngine.playNextRound(tournamentId, matches, rng)

        db.withTransaction {
            tournamentDao.insertMatches(result.matches.map { it.toEntity(tournamentId) })
            for (done in result.completed) {
                val a = done.teamA
                val b = done.teamB
                val w = done.winner
                if (a != null && b != null && w != null) {
                    bumpTeam(a, won = w == a)
                    bumpTeam(b, won = w == b)
                }
            }
        }

        val userParticipant = tournamentDao.participantsOf(tournamentId).firstOrNull { it.isUser }
        val now = System.currentTimeMillis()
        if (userParticipant != null) {
            var offset = 0L
            for (m in result.completed) {
                val isA = m.teamA == userParticipant.name
                val isB = m.teamB == userParticipant.name
                if (!isA && !isB) continue
                val opponent = (if (isA) m.teamB else m.teamA) ?: "—"
                val scoreFor = if (isA) m.scoreA else m.scoreB
                val scoreAgainst = if (isA) m.scoreB else m.scoreA
                val won = m.winner == userParticipant.name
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

        if (result.champion != null) {
            tournamentDao.update(tournament.copy(status = TournamentStatus.FINISHED.name))
            notify(
                NotificationType.TOURNAMENT, "Турнир завершён",
                "«${tournament.title}»: победитель — «${result.champion}». Результаты сохранены."
            )
        } else if (result.completed.isNotEmpty()) {
            notify(
                NotificationType.MATCH, "Обновились результаты",
                "«${tournament.title}»: сыграно матчей — ${result.completed.size}. Сетка обновлена."
            )
        }
        syncAchievements()
    }

    private suspend fun bumpTeam(name: String, won: Boolean) {
        val team = teamDao.getByName(name) ?: return
        teamDao.update(team.copy(matches = team.matches + 1, wins = team.wins + if (won) 1 else 0))
    }

    // ---------------------------------------------------------------- Уведомления и достижения

    suspend fun markNotificationRead(id: Long) = notificationDao.markRead(id)

    suspend fun markAllNotificationsRead() = notificationDao.markAllRead()

    private suspend fun notify(type: NotificationType, title: String, body: String) {
        notificationDao.insert(
            NotificationEntity(
                type = type.name,
                title = title,
                body = body,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    /** Проверяет условия достижений и сохраняет новые открытия. */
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
            notify(
                NotificationType.ACHIEVEMENT,
                "Новое достижение: ${def.title}",
                def.description
            )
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
        val myMemberships = members.filter { it.isUser }
        val isCaptain = myMemberships.any { it.isCaptain } || teams.any { it.isUserCreated }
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

    // ---------------------------------------------------------------- Демо-данные

    private suspend fun seedDemoData() {
        val now = System.currentTimeMillis()
        val hour = 60 * 60 * 1000L
        val day = 24 * hour

        db.withTransaction {
            for (d in SeedData.teams) {
                val teamId = teamDao.insert(
                    TeamEntity(
                        name = d.name,
                        tag = d.tag,
                        emblem = d.emblem,
                        description = d.description,
                        captainName = d.captain,
                        isUserCreated = false,
                        isDemo = true,
                        createdAt = now - 30 * day,
                        wins = d.wins,
                        matches = d.matches
                    )
                )
                d.roster.forEachIndexed { index, (memberName, playerId) ->
                    teamDao.insertMember(
                        TeamMemberEntity(
                            teamId = teamId,
                            name = memberName,
                            playerId = playerId,
                            isCaptain = index == 0,
                            isUser = false
                        )
                    )
                }
            }

            val soloEntries = SeedData.players.map { Triple(it.name, it.tag, it.name) }
            val teamEntries2 = SeedData.teams.map { d ->
                Triple(d.name, d.tag, d.roster.take(2).joinToString(", ") { it.first })
            }
            val teamEntries5 = SeedData.teams.map { d ->
                Triple(d.name, d.tag, d.roster.take(5).joinToString(", ") { it.first })
            }

            seedTournament(
                title = "DUELCOVE Open #1",
                description = "Открытый любительский турнир 1 на 1. Бесплатное участие, без взносов и денежных призов. Покажи свой аим и забери первую победу.",
                format = GameFormat.ONE_V_ONE,
                status = TournamentStatus.REG_OPEN,
                maxTeams = 8,
                startAt = now + day + 3 * hour,
                entries = soloEntries.take(4),
                playRounds = 0
            )
            seedTournament(
                title = "Кубок Новичков",
                description = "Турнир для новых команд 2 на 2. Отличный старт для тех, кто только собирает состав.",
                format = GameFormat.TWO_V_TWO,
                status = TournamentStatus.SOON,
                maxTeams = 8,
                startAt = now + 3 * day + 2 * hour,
                entries = teamEntries2.take(4),
                playRounds = 0
            )
            seedTournament(
                title = "Ночная лига 5x5",
                description = "Полные составы, три раунда на вылет. Регистрация уже закрыта, сетка появится на старте.",
                format = GameFormat.FIVE_V_FIVE,
                status = TournamentStatus.REG_CLOSED,
                maxTeams = 8,
                startAt = now + 2 * day + 6 * hour,
                entries = teamEntries5,
                playRounds = 0
            )
            seedTournament(
                title = "DUELCOVE Arena Night",
                description = "Вечерний турнир 1 на 1. Первый раунд уже сыгран, впереди полуфиналы и финал.",
                format = GameFormat.ONE_V_ONE,
                status = TournamentStatus.LIVE,
                maxTeams = 8,
                startAt = now - hour,
                entries = soloEntries,
                playRounds = 1
            )
            seedTournament(
                title = "Летний Кубок",
                description = "Завершённый турнир 2 на 2. Посмотрите, как выглядит полная сетка и результаты финала.",
                format = GameFormat.TWO_V_TWO,
                status = TournamentStatus.FINISHED,
                maxTeams = 8,
                startAt = now - 3 * day,
                entries = teamEntries2,
                playRounds = 3
            )
            seedTournament(
                title = "Пятничный микс",
                description = "Быстрый вечерний турнир 1 на 1 для разминки перед выходными.",
                format = GameFormat.ONE_V_ONE,
                status = TournamentStatus.REG_OPEN,
                maxTeams = 8,
                startAt = now + 5 * day + hour,
                entries = soloEntries.drop(2).take(3),
                playRounds = 0
            )
        }
    }

    private suspend fun seedTournament(
        title: String,
        description: String,
        format: GameFormat,
        status: TournamentStatus,
        maxTeams: Int,
        startAt: Long,
        entries: List<Triple<String, String, String>>,
        playRounds: Int
    ) {
        val id = tournamentDao.insert(
            TournamentEntity(
                title = title,
                description = description,
                format = format.name,
                status = status.name,
                maxTeams = maxTeams,
                startAt = startAt,
                isDemo = true,
                isCustom = false
            )
        )
        entries.forEach { (name, tag, roster) ->
            tournamentDao.insertParticipant(
                ParticipantEntity(tournamentId = id, name = name, tag = tag, roster = roster, isUser = false)
            )
        }
        if (playRounds > 0) {
            var bracket = BracketEngine.generate(id, entries.map { it.first })
            val rng = Random(id * 101 + 13)
            repeat(playRounds) {
                bracket = BracketEngine.playNextRound(id, bracket, rng).matches
            }
            tournamentDao.insertMatches(bracket.map { it.toEntity(id) })
        }
    }
}

private fun BracketMatch.toEntity(tournamentId: Long): BracketMatchEntity = BracketMatchEntity(
    matchId = id,
    tournamentId = tournamentId,
    round = round,
    slot = slot,
    teamA = teamA,
    teamB = teamB,
    scoreA = scoreA,
    scoreB = scoreB,
    finished = finished,
    winner = winner
)

private fun BracketMatchEntity.toModel(): BracketMatch = BracketMatch(
    id = matchId,
    round = round,
    slot = slot,
    teamA = teamA,
    teamB = teamB,
    scoreA = scoreA,
    scoreB = scoreB,
    finished = finished,
    winner = winner
)

