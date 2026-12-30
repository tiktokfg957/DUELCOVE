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
import com.duelcove.app.data.db.VetoActionEntity
import com.duelcove.app.data.db.VetoDao
import com.duelcove.app.data.db.VetoSessionEntity
import com.duelcove.app.domain.AchievementInput
import com.duelcove.app.domain.Achievements
import com.duelcove.app.domain.BracketEngine
import com.duelcove.app.domain.BracketMatch
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.GameFormat
import com.duelcove.app.domain.MapPool
import com.duelcove.app.domain.MatchOutcome
import com.duelcove.app.domain.NotificationType
import com.duelcove.app.domain.ParticipantStatus
import com.duelcove.app.domain.StatsCalculator
import com.duelcove.app.domain.TournamentStage
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.domain.UserMatchRecord
import com.duelcove.app.domain.UserProfile
import com.duelcove.app.domain.Validation
import com.duelcove.app.domain.VetoActionType
import com.duelcove.app.domain.VetoEngine
import com.duelcove.app.domain.VetoFormat
import com.duelcove.app.domain.VetoSide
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
    val notifications: List<NotificationEntity> = emptyList(),
    val vetoSessions: List<VetoSessionEntity> = emptyList(),
    val vetoActions: List<VetoActionEntity> = emptyList()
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

private data class VetoPart(
    val sessions: List<VetoSessionEntity>,
    val actions: List<VetoActionEntity>
)

/**
 * Единая точка доступа к данным.
 * Данные локальные (Room + DataStore): турниры, сетки и veto сохраняются на устройстве.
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
    private val vetoDao: VetoDao = db.vetoDao()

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

    private val vetoFlow: Flow<VetoPart> = combine(
        vetoDao.observeSessions(),
        vetoDao.observeActions()
    ) { sessions, actions -> VetoPart(sessions, actions) }

    val snapshot: Flow<AppSnapshot> = combine(coreFlow, extraFlow, vetoFlow) { core, extra, veto ->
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
            vetoSessions = veto.sessions,
            vetoActions = veto.actions
        )
    }

    /** Запускается один раз при старте: проверяет достижения. Тестовые данные не создаются. */
    suspend fun initialize() {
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
            "Профиль «${profile.nickname}» создан. Соберите команду из 5 игроков и зарегистрируйте её на турнир."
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
            "Команда «$cleanName» [$cleanTag] готова к турнирам. Добавьте в состав ещё 4 игроков."
        )
        syncAchievements()
        return id
    }

    suspend fun joinTeam(teamId: Long) {
        val profile = profileStore.profile.first() ?: return
        val team = teamDao.getById(teamId) ?: return
        val members = teamDao.membersOf(teamId)
        if (members.any { it.isUser }) return
        if (members.size >= GameFormat.FIVE_V_FIVE.teamSize) return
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

    /** Капитан (или локальный организатор) добавляет игрока в состав команды. */
    suspend fun addTeamMember(teamId: Long, name: String, playerId: String): Boolean {
        val team = teamDao.getById(teamId) ?: return false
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
                isUser = cleanName == profileStore.profile.first()?.nickname && cleanId == profileStore.profile.first()?.playerId
            )
        )
        notify(
            NotificationType.TEAM, "Состав обновлён",
            "Игрок «$cleanName» добавлен в команду «${team.name}». Игроков: ${members.size + 1}/5."
        )
        return true
    }

    suspend fun removeTeamMember(memberId: Long): Boolean {
        val member = teamDao.getMemberById(memberId) ?: return false
        if (member.isCaptain) return false
        val team = teamDao.getById(member.teamId) ?: return false
        teamDao.deleteMember(member)
        notify(
            NotificationType.TEAM, "Состав обновлён",
            "Игрок «${member.name}» удалён из команды «${team.name}»."
        )
        return true
    }

    // ---------------------------------------------------------------- Турниры

    suspend fun createTournament(
        title: String,
        description: String,
        maxTeams: Int,
        qualifierCount: Int,
        matchFormat: VetoFormat,
        startAt: Long
    ): Long {
        val mainTeams = if (maxTeams == 4) 4 else 8
        val qualifiers = qualifierCount.coerceIn(2, mainTeams)
        val id = tournamentDao.insert(
            TournamentEntity(
                title = title.trim(),
                description = description.trim().ifEmpty {
                    "Локальный командный турнир 5 на 5. Участие бесплатное, без взносов и денежных призов."
                },
                format = GameFormat.FIVE_V_FIVE.name,
                status = TournamentStatus.REG_OPEN.name,
                maxTeams = mainTeams,
                startAt = startAt,
                isDemo = false,
                isCustom = true,
                qualifierCount = qualifiers,
                matchFormat = matchFormat.name
            )
        )
        val wildcardSlots = mainTeams - qualifiers
        val stageText = if (qualifiers >= mainTeams) {
            "без квалификации"
        } else {
            "квалификация: проходят $qualifiers, мест организатора: $wildcardSlots"
        }
        notify(
            NotificationType.TOURNAMENT, "Турнир создан",
            "«${title.trim()}» открыт для регистрации команд. Формат 5 на 5, $stageText."
        )
        return id
    }

    /** Регистрация команды (минимум 5 игроков в составе). */
    suspend fun registerForTournament(tournamentId: Long, teamId: Long?) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.REG_OPEN) return
        val team = teamId?.let { teamDao.getById(it) } ?: return
        val members = teamDao.membersOf(team.id)
        if (members.size < GameFormat.FIVE_V_FIVE.teamSize) return
        if (members.none { it.isUser }) return
        val existing = tournamentDao.participantsOf(tournamentId)
        if (existing.any { it.teamId == team.id }) return
        if (existing.size >= tournament.maxTeams * 2) return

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
            qualifiedVia = if (hasQualification) "" else "DIRECT"
        )
        tournamentDao.insertParticipant(participant)
        notify(
            NotificationType.TOURNAMENT, "Команда зарегистрирована",
            "«${participant.name}» участвует в турнире «${tournament.title}»."
        )
        syncAchievements()
    }

    suspend fun cancelRegistration(tournamentId: Long) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.REG_OPEN) return
        val participant = tournamentDao.participantsOf(tournamentId).firstOrNull { it.isUser } ?: return
        tournamentDao.deleteParticipant(participant)
    }

    /** Организатор даёт команде отдельное место в основном турнире (без квалификации). */
    suspend fun promoteWildcard(tournamentId: Long, participantId: Long): Boolean {
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.REG_OPEN) return false
        val wildcardSlots = tournament.maxTeams - tournament.qualifierCount
        if (wildcardSlots <= 0) return false
        val participants = tournamentDao.participantsOf(tournamentId)
        val target = participants.firstOrNull { it.id == participantId } ?: return false
        if (target.status != ParticipantStatus.IN_QUALIFICATION.name) return false
        val used = participants.count {
            it.status == ParticipantStatus.QUALIFIED.name && it.qualifiedVia == "WILDCARD"
        }
        if (used >= wildcardSlots) return false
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
     * Старт турнира: формирует сетку квалификации, либо сразу основной сетки,
     * если квалификация не нужна или все зарегистрированные команды уже прошли дальше.
     */
    suspend fun startTournament(tournamentId: Long): Boolean {
        val tournament = tournamentDao.getById(tournamentId) ?: return false
        if (TournamentStatus.parse(tournament.status) != TournamentStatus.REG_OPEN) return false
        val participants = tournamentDao.participantsOf(tournamentId)
        if (participants.size < 2) return false
        val mainTeams = tournament.maxTeams
        val qualifierCount = tournament.qualifierCount

        if (qualifierCount !in 1 until mainTeams) {
            val qualified = participants.map {
                it.copy(status = ParticipantStatus.QUALIFIED.name, qualifiedVia = "DIRECT")
            }
            db.withTransaction {
                qualified.forEach { tournamentDao.updateParticipant(it) }
                if (!buildMainBracket(tournament, qualified.map { it.teamId })) return@withTransaction
                tournamentDao.update(tournament.copy(status = TournamentStatus.MAIN.name))
            }
            notify(
                NotificationType.TOURNAMENT, "Основной турнир сформирован",
                "«${tournament.title}»: сетка основного турнира готова. Команд: ${qualified.size}."
            )
            syncAchievements()
            return true
        }

        val wildcards = participants.filter {
            it.status == ParticipantStatus.QUALIFIED.name && it.qualifiedVia == "WILDCARD"
        }
        val qualifierPool = participants.filter {
            it.status == ParticipantStatus.IN_QUALIFICATION.name
        }

        if (qualifierPool.size <= qualifierCount) {
            val qualified = participants.map {
                if (it.status == ParticipantStatus.QUALIFIED.name) it
                else it.copy(status = ParticipantStatus.QUALIFIED.name, qualifiedVia = "QUALIFICATION")
            }
            val seeds = qualified.filter { it.qualifiedVia == "QUALIFICATION" }.map { it.teamId } +
                wildcards.map { it.teamId }
            db.withTransaction {
                qualified.forEach { tournamentDao.updateParticipant(it) }
                if (!buildMainBracket(tournament, seeds)) return@withTransaction
                tournamentDao.update(tournament.copy(status = TournamentStatus.MAIN.name))
            }
            notify(
                NotificationType.TOURNAMENT, "Основной турнир сформирован",
                "«${tournament.title}»: все зарегистрированные команды прошли в основной этап."
            )
            syncAchievements()
            return true
        }

        val seeds = qualifierPool.map { it.teamId }.filter { it > 0 }
        if (seeds.size < 2) return false
        val bracket = BracketEngine.generate(tournamentId, seeds, TournamentStage.QUALIFICATION.name)
        db.withTransaction {
            tournamentDao.deleteMatchesOfStage(tournamentId, TournamentStage.QUALIFICATION.name)
            tournamentDao.insertMatches(bracket.map { it.toEntity(tournamentId) })
            tournamentDao.update(tournament.copy(status = TournamentStatus.QUALIFICATION.name))
        }
        notify(
            NotificationType.TOURNAMENT, "Квалификация началась",
            "«${tournament.title}»: сетка квалификации опубликована. Команд: ${qualifierPool.size}, проходят: $qualifierCount."
        )
        syncAchievements()
        return true
    }

    private suspend fun buildMainBracket(tournament: TournamentEntity, seeds: List<Long>): Boolean {
        val distinctSeeds = seeds.filter { it > 0 }.distinct()
        if (distinctSeeds.size < 2) return false
        val bracket = BracketEngine.generate(tournament.id, distinctSeeds, TournamentStage.MAIN.name)
        tournamentDao.deleteMatchesOfStage(tournament.id, TournamentStage.MAIN.name)
        tournamentDao.insertMatches(bracket.map { it.toEntity(tournament.id) })
        return true
    }

    /**
     * Локальная симуляция следующего раунда текущего этапа.
     * Результаты, продвижение команд и статистика сохраняются на устройстве.
     */
    suspend fun playNextRound(tournamentId: Long) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        val status = TournamentStatus.parse(tournament.status)
        val stage = when (status) {
            TournamentStatus.QUALIFICATION -> TournamentStage.QUALIFICATION
            TournamentStatus.MAIN -> TournamentStage.MAIN
            else -> return
        }
        val entities = tournamentDao.matchesOf(tournamentId).filter { it.stage == stage.name }
        if (entities.isEmpty()) return
        val matches = entities.map { it.toModel() }
        val playedCount = entities.count { it.finished }
        val rng = Random(tournamentId * 31 + playedCount * 7 + 3 + stage.ordinal)
        val format = VetoFormat.parse(tournament.matchFormat)
        val result = BracketEngine.playNextRound(
            tournamentId = tournamentId,
            matches = matches,
            rng = rng,
            stage = stage.name,
            seriesFormat = format
        )
        val participants = tournamentDao.participantsOf(tournamentId)

        db.withTransaction {
            tournamentDao.insertMatches(result.matches.map { it.toEntity(tournamentId) })
            recordCompletedMatches(tournament, result.completed, participants)
        }

        if (stage == TournamentStage.QUALIFICATION) {
            finishQualificationIfReady(tournament, result.matches)
        } else {
            if (result.championId != null) {
                val champion = participants.firstOrNull { it.teamId == result.championId }
                db.withTransaction {
                    if (champion != null) {
                        tournamentDao.updateParticipant(
                            champion.copy(status = ParticipantStatus.CHAMPION.name)
                        )
                    }
                    tournamentDao.update(tournament.copy(status = TournamentStatus.FINISHED.name))
                }
                notify(
                    NotificationType.TOURNAMENT, "Турнир завершён",
                    "«${tournament.title}»: чемпион — «${champion?.name ?: "команда"}». Результаты сохранены."
                )
            } else if (result.completed.isNotEmpty()) {
                notify(
                    NotificationType.MATCH, "Обновились результаты",
                    "«${tournament.title}»: сыграно матчей — ${result.completed.size}. Сетка обновлена."
                )
            }
        }
        syncAchievements()
    }

    private suspend fun finishQualificationIfReady(
        tournament: TournamentEntity,
        qualMatches: List<BracketMatch>
    ) {
        val firstRoundMatches = qualMatches.count { it.round == 1 }
        if (firstRoundMatches == 0) return
        val bracketSize = firstRoundMatches * 2
        val targetRound = BracketEngine.qualifierFinalRound(bracketSize, tournament.qualifierCount) ?: return
        val targetMatches = qualMatches.filter { it.round == targetRound }
        if (targetMatches.isEmpty() || targetMatches.any { !it.finished }) return

        val winnerIds = BracketEngine.winnersOfRound(qualMatches, targetRound)
            .distinct()
            .take(tournament.qualifierCount)
        if (winnerIds.size < 2) return

        val participants = tournamentDao.participantsOf(tournament.id)
        val wildcards = participants.filter {
            it.status == ParticipantStatus.QUALIFIED.name && it.qualifiedVia == "WILDCARD"
        }
        val updated = participants.map { p ->
            when {
                p.teamId in winnerIds ->
                    p.copy(status = ParticipantStatus.QUALIFIED.name, qualifiedVia = "QUALIFICATION")
                p.status == ParticipantStatus.IN_QUALIFICATION.name ->
                    p.copy(status = ParticipantStatus.ELIMINATED.name)
                else -> p
            }
        }
        val orderedSeeds = winnerIds + wildcards.map { it.teamId }
        val qualifiedNames = updated.filter { it.teamId in winnerIds }.joinToString(", ") { it.name }
        db.withTransaction {
            updated.forEach { tournamentDao.updateParticipant(it) }
            val built = buildMainBracket(tournament, orderedSeeds)
            if (built) {
                tournamentDao.update(tournament.copy(status = TournamentStatus.MAIN.name))
            }
        }
        notify(
            NotificationType.TOURNAMENT, "Квалификация завершена",
            "«${tournament.title}»: прошли в основной турнир — $qualifiedNames. Сетка основного этапа сформирована."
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
        val team = teamDao.getById(teamId) ?: return
        teamDao.update(team.copy(matches = team.matches + 1, wins = team.wins + if (won) 1 else 0))
    }

    // ---------------------------------------------------------------- Veto карт

    /** Создаёт сессию veto для матча, если её ещё нет. */
    suspend fun startVeto(tournamentId: Long, matchId: String) {
        val tournament = tournamentDao.getById(tournamentId) ?: return
        val match = tournamentDao.getMatch(matchId) ?: return
        if (match.finished || match.teamAId == null || match.teamBId == null) return
        if (vetoDao.getSession(matchId) != null) return
        val format = VetoFormat.parse(tournament.matchFormat)
        val firstTeam = if ((match.round + match.slot) % 2 == 0) match.teamAId else match.teamBId
        vetoDao.upsertSession(
            VetoSessionEntity(
                matchId = matchId,
                tournamentId = tournamentId,
                format = format.name,
                firstTeamId = firstTeam,
                currentStep = 0,
                finished = false,
                resultMaps = "",
                createdAt = System.currentTimeMillis(),
                finishedAt = null
            )
        )
    }

    /** Очередной бан или пик карты в veto. */
    suspend fun vetoChoose(matchId: String, mapId: String) {
        val session = vetoDao.getSession(matchId) ?: return
        if (session.finished) return
        val match = tournamentDao.getMatch(matchId) ?: return
        if (match.finished) return
        val format = VetoFormat.parse(session.format)
        val step = VetoEngine.stepAt(format, session.currentStep) ?: return
        val actions = vetoDao.actionsOf(matchId)
        val taken = actions.map { it.mapId }
        if (!VetoEngine.isAvailable(mapId, taken)) return
        val teamId = if (step.side == VetoSide.FIRST) {
            session.firstTeamId
        } else {
            listOfNotNull(match.teamAId, match.teamBId).firstOrNull { it != session.firstTeamId } ?: return
        }
        val now = System.currentTimeMillis()
        val nextStep = session.currentStep + 1
        val allTypes = actions.map { VetoActionType.valueOf(it.action) } + step.action
        val allMaps = taken + mapId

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
            if (nextStep >= VetoEngine.stepCount(format)) {
                val resultMaps = VetoEngine.resultMaps(format, allTypes, allMaps)
                vetoDao.upsertSession(
                    session.copy(
                        currentStep = nextStep,
                        finished = true,
                        resultMaps = resultMaps.joinToString(","),
                        finishedAt = now
                    )
                )
                tournamentDao.updateMatch(match.copy(mapIds = resultMaps.joinToString(",")))
            } else {
                vetoDao.upsertSession(session.copy(currentStep = nextStep))
            }
        }

        if (nextStep >= VetoEngine.stepCount(format)) {
            val teamName = teamDao.getById(teamId)?.name ?: "Команда"
            val resultText = session.let {
                VetoEngine.resultMaps(format, allTypes, allMaps).joinToString(", ") { MapPool.name(it) }
            }
            val aName = teamDao.getById(match.teamAId ?: 0)?.name ?: "Команда A"
            val bName = teamDao.getById(match.teamBId ?: 0)?.name ?: "Команда B"
            notify(
                NotificationType.MATCH, "Veto карт завершено",
                "«$aName» — «$bName»: маппул матча — $resultText (последний выбор: $teamName)."
            )
        }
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
