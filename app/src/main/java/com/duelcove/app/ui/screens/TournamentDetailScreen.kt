package com.duelcove.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.ParticipantEntity
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.GameFormat
import com.duelcove.app.domain.MapPool
import com.duelcove.app.domain.MatchStatus
import com.duelcove.app.domain.ParticipantStatus
import com.duelcove.app.domain.ResultRule
import com.duelcove.app.domain.TournamentStage
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.domain.VetoFormat
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcChip
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.FormatBadge
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.StatusChip
import com.duelcove.app.ui.SyncNote
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.matchesOf
import com.duelcove.app.ui.membersOf
import com.duelcove.app.ui.openTab
import com.duelcove.app.ui.participantsOf
import com.duelcove.app.ui.teamById
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcBlue
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcSurfaceTop
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun TournamentDetailScreen(
    tournamentId: Long,
    state: MainUiState,
    viewModel: MainViewModel,
    nav: NavHostController
) {
    val tournament = state.snapshot.tournaments.firstOrNull { it.id == tournamentId }
    if (tournament == null) {
        Column(Modifier.fillMaxSize()) {
            DcHeader(title = "Турнир", onBack = { nav.popBackStack() })
            EmptyState(
                icon = Icons.Rounded.EmojiEvents,
                title = "Турнир не найден",
                text = "Возможно, он был удалён или данные ещё не загружены."
            )
        }
        return
    }

    val participants = state.participantsOf(tournamentId)
    val qualMatches = state.matchesOf(tournamentId, TournamentStage.QUALIFICATION)
    val mainMatches = state.matchesOf(tournamentId, TournamentStage.MAIN)
    val status = TournamentStatus.parse(tournament.status)
    val hasQualification = tournament.qualifierCount in 1 until tournament.maxTeams
    val profile = state.profile
    val userParticipant = participants.firstOrNull { p ->
        val team = state.teamById(p.teamId)
        p.isUser || (profile != null && team?.captainUserId == profile.userId)
    }
    val userTeamId = userParticipant?.teamId
    val teamsById = state.snapshot.teams.associateBy { it.id }
    val mainParticipants = participants.filter {
        val s = ParticipantStatus.parse(it.status)
        s == ParticipantStatus.QUALIFIED || s == ParticipantStatus.CHAMPION
    }
    val wildcardSlots = (tournament.maxTeams - tournament.qualifierCount).coerceAtLeast(0)
    val wildcardUsed = participants.count {
        it.status == ParticipantStatus.QUALIFIED.name && it.qualifiedVia == "WILDCARD"
    }

    var tab by remember(tournamentId) {
        mutableStateOf(if (hasQualification && (status == TournamentStatus.QUALIFICATION || status == TournamentStatus.QUALIFICATION_FINISHED)) 0 else 1)
    }
    LaunchedEffect(status, tournamentId) {
        tab = when (status) {
            TournamentStatus.QUALIFICATION, TournamentStatus.QUALIFICATION_FINISHED -> if (hasQualification) 0 else 1
            TournamentStatus.MAIN, TournamentStatus.FINISHED -> 1
            else -> if (hasQualification) 0 else 1
        }
    }

    var showSettings by remember { mutableStateOf(false) }
    var excludeTarget by remember { mutableStateOf<ParticipantEntity?>(null) }

    val openMatch: (BracketMatchEntity) -> Unit = { match ->
        if (match.teamAId != null && match.teamBId != null) {
            nav.navigate("match/$tournamentId/${Uri.encode(match.matchId)}")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Турнир",
                subtitle = if (state.onlineConfigured) "Командный турнир 5 на 5 • онлайн" else "Командный турнир 5 на 5 • локальный режим",
                onBack = { nav.popBackStack() }
            )
        }
        item {
            TournamentSummaryCard(tournament, participants.size, status)
        }
        item {
            SyncNote(
                online = state.snapshot.online,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }
        item {
            TournamentActionCard(
                tournament = tournament,
                status = status,
                hasQualification = hasQualification,
                participants = participants,
                userParticipant = userParticipant,
                qualMatches = qualMatches,
                mainMatches = mainMatches,
                teamsById = teamsById,
                state = state,
                viewModel = viewModel,
                nav = nav,
                onOpenMatch = openMatch,
                onEditSettings = { showSettings = true }
            )
        }
        if (hasQualification) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DcChip(
                        text = "Квалификация (${qualMatches.size})",
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    DcChip(
                        text = "Основной турнир (${mainMatches.size})",
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (tab == 0 && hasQualification) {
            item { SectionHeader(title = "Сетка квалификации") }
            if (qualMatches.isEmpty()) {
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = when (status) {
                                TournamentStatus.DRAFT -> "Сначала запустите регистрацию команд."
                                TournamentStatus.REG_OPEN -> "Сетка квалификации появится после запуска квалификации. Проходят ${tournament.qualifierCount} команд."
                                else -> "Сетка квалификации ещё не сформирована."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "Нажмите на матч, чтобы открыть матч-комнату: чат командиров, Ban/Pick, лобби и подтверждение результата.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                    )
                }
                item {
                    TeamBracket(
                        tournamentId = tournamentId,
                        stage = TournamentStage.QUALIFICATION,
                        matches = qualMatches,
                        teamsById = teamsById,
                        userTeamId = userTeamId,
                        onMatchClick = openMatch,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }
            item { SectionHeader(title = "Команды квалификации (${participants.size})") }
            if (participants.isEmpty()) {
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (status == TournamentStatus.DRAFT) "Турнир ещё не открыт для регистрации."
                            else "Пока никто не зарегистрирован. Создайте команду из 5 игроков и зарегистрируйте её.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            } else {
                items(participants, key = { it.id }) { participant ->
                    ParticipantRow(
                        participant = participant,
                        showWildcardAction = state.isAdmin &&
                            (status == TournamentStatus.REG_OPEN || status == TournamentStatus.QUALIFICATION_FINISHED) &&
                            (participant.status == ParticipantStatus.IN_QUALIFICATION.name ||
                                participant.status == ParticipantStatus.ELIMINATED.name) &&
                            wildcardSlots > wildcardUsed,
                        onWildcard = { viewModel.promoteWildcard(tournamentId, participant.id) },
                        showExcludeAction = state.isAdmin && status != TournamentStatus.FINISHED &&
                            participant.status != ParticipantStatus.DISQUALIFIED.name &&
                            participant.status != ParticipantStatus.CHAMPION.name,
                        onExclude = { excludeTarget = participant },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            item { SectionHeader(title = if (hasQualification) "Сетка основного турнира" else "Сетка турнира") }
            if (mainMatches.isEmpty()) {
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = when (status) {
                                TournamentStatus.DRAFT -> "Сначала запустите регистрацию команд."
                                TournamentStatus.REG_OPEN -> if (hasQualification) {
                                    "Основная сетка сформируется после завершения квалификации и запуска основного турнира администратором. В неё попадут только прошедшие команды и команды с местом организатора."
                                } else {
                                    "Сетка появится после запуска турнира администратором."
                                }
                                TournamentStatus.QUALIFICATION -> "Основная сетка сформируется после завершения квалификации."
                                TournamentStatus.QUALIFICATION_FINISHED -> "Квалификация завершена. Администратор проверяет список прошедших и запускает основной турнир."
                                else -> "Сетка основного турнира ещё не сформирована."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "Нажмите на матч, чтобы открыть матч-комнату. Победители выходят в следующий раунд только после подтверждённого результата; финал определяет чемпиона.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                    )
                }
                item {
                    TeamBracket(
                        tournamentId = tournamentId,
                        stage = TournamentStage.MAIN,
                        matches = mainMatches,
                        teamsById = teamsById,
                        userTeamId = userTeamId,
                        onMatchClick = openMatch,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }
            if (status == TournamentStatus.FINISHED) {
                val finalRound = mainMatches.maxOfOrNull { it.round } ?: 1
                val championId = mainMatches.firstOrNull { it.round == finalRound }?.winnerId
                val champion = teamsById[championId]
                if (champion != null) {
                    item {
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            borderColor = DcAmber.copy(alpha = 0.6f),
                            color = DcSurfaceHigh
                        ) {
                            Text("ЧЕМПИОН ТУРНИРА", style = MaterialTheme.typography.labelSmall, color = DcAmber)
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TeamEmblem(emblem = champion.emblem, tag = champion.tag, size = 46.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(champion.name, style = MaterialTheme.typography.headlineSmall, color = DcText)
                            }
                        }
                    }
                }
            }
            item {
                SectionHeader(
                    title = if (hasQualification) "Участники основного турнира (${mainParticipants.size})"
                    else "Участники (${participants.size})"
                )
            }
            val shown = if (hasQualification) mainParticipants else participants
            if (shown.isEmpty()) {
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (hasQualification) {
                                "В основной турнир попадают только команды, прошедшие квалификацию, или команды, получившие место организатора. Квалифицированные команды появятся здесь после завершения квалификации."
                            } else {
                                "Пока никто не зарегистрирован."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            } else {
                items(shown, key = { "main-${it.id}" }) { participant ->
                    ParticipantRow(
                        participant = participant,
                        showWildcardAction = false,
                        onWildcard = {},
                        showExcludeAction = state.isAdmin && status != TournamentStatus.FINISHED &&
                            participant.status != ParticipantStatus.DISQUALIFIED.name &&
                            participant.status != ParticipantStatus.CHAMPION.name,
                        onExclude = { excludeTarget = participant },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    if (showSettings) {
        TournamentSettingsDialog(
            title = "Настройки турнира",
            initial = tournament.toSettingsInput(),
            isEdit = true,
            confirmLabel = "Сохранить",
            onDismiss = { showSettings = false },
            onConfirm = { input ->
                viewModel.updateTournamentSettings(
                    tournamentId = tournament.id,
                    title = input.title,
                    description = input.description,
                    qualificationDays = input.qualificationDays,
                    qualifierCount = input.qualifierCount,
                    matchFormat = input.matchFormat,
                    mapPool = input.mapPool,
                    resultRule = input.resultRule,
                    resultRulesText = input.resultRulesText
                )
                showSettings = false
            }
        )
    }

    val target = excludeTarget
    if (target != null) {
        ExcludeTeamDialog(
            participantName = target.name,
            onDismiss = { excludeTarget = null },
            onConfirm = { reason ->
                viewModel.excludeTeam(tournamentId, target.id, reason)
                excludeTarget = null
            }
        )
    }
}

@Composable
private fun ExcludeTeamDialog(
    participantName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Исключить команду", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Команда «$participantName» будет исключена из турнира. В незавершённых матчах сопернику присуждается техническая победа.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = "Причина исключения",
                    placeholder = "Нарушение правил турнира",
                    singleLine = false,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Исключить",
                onClick = { onConfirm(reason.ifBlank { "Нарушение правил турнира" }) }
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}

@Composable
private fun TournamentSummaryCard(
    tournament: TournamentEntity,
    participantCount: Int,
    status: TournamentStatus
) {
    val hasQualification = tournament.qualifierCount in 1 until tournament.maxTeams
    val pool = MapPool.parsePool(tournament.mapPool)
    val rule = ResultRule.parse(tournament.resultRule)
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        borderColor = DcRed.copy(alpha = 0.35f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(status)
            Spacer(Modifier.weight(1f))
            Text(
                if (status == TournamentStatus.DRAFT) "ЧЕРНОВИК" else "5×5",
                style = MaterialTheme.typography.labelSmall,
                color = DcTextMute
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(tournament.title, style = MaterialTheme.typography.headlineSmall, color = DcText)
        Spacer(Modifier.height(6.dp))
        Text(tournament.description, style = MaterialTheme.typography.bodyMedium, color = DcTextDim)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FormatBadge(GameFormat.FIVE_V_FIVE)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Матчи: ${VetoFormat.parse(tournament.matchFormat).label}",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Команд: $participantCount / ${tournament.maxTeams * 2}",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (hasQualification) {
                "Квалификация ${tournament.qualificationDays} дн.: проходят ${tournament.qualifierCount} • основной этап: ${tournament.maxTeams} команд • мест организатора: ${(tournament.maxTeams - tournament.qualifierCount).coerceAtLeast(0)}"
            } else {
                "Основной этап: ${tournament.maxTeams} команд • без квалификации"
            },
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim
        )
        if (status == TournamentStatus.QUALIFICATION && tournament.qualificationEndsAt > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Квалификация до: ${DateFormat.dateTime(tournament.qualificationEndsAt)} (${DateFormat.timeUntil(tournament.qualificationEndsAt)})",
                style = MaterialTheme.typography.bodySmall,
                color = DcBlue
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Пул карт: ${pool.joinToString(", ") { MapPool.name(it) }}",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Подтверждение результата: ${rule.label}",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim
        )
        if (tournament.resultRulesText.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(tournament.resultRulesText, style = MaterialTheme.typography.bodySmall, color = DcTextMute)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (status == TournamentStatus.FINISHED) {
                "Дата проведения: ${DateFormat.dateTime(tournament.startAt)}"
            } else {
                "Начало: ${DateFormat.dateTime(tournament.startAt)} • ${DateFormat.timeUntil(tournament.startAt)}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Бесплатное участие. DUELCOVE не запускает Standoff 2 и не добавляет игроков в друзья — лобби организуют игроки вручную.",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
    }
}

@Composable
private fun TournamentActionCard(
    tournament: TournamentEntity,
    status: TournamentStatus,
    hasQualification: Boolean,
    participants: List<ParticipantEntity>,
    userParticipant: ParticipantEntity?,
    qualMatches: List<BracketMatchEntity>,
    mainMatches: List<BracketMatchEntity>,
    teamsById: Map<Long, TeamEntity>,
    state: MainUiState,
    viewModel: MainViewModel,
    nav: NavHostController,
    onOpenMatch: (BracketMatchEntity) -> Unit,
    onEditSettings: () -> Unit
) {
    var selectedTeamId by remember(tournament.id) { mutableStateOf<Long?>(null) }
    val teamIds = state.myTeams.map { it.id }
    LaunchedEffect(teamIds) {
        if (selectedTeamId == null || teamIds.none { it == selectedTeamId }) {
            selectedTeamId = state.myTeams.firstOrNull { team -> state.membersOf(team.id).size >= 5 }?.id
                ?: teamIds.firstOrNull()
        }
    }

    val activeStage = if (status == TournamentStatus.QUALIFICATION) TournamentStage.QUALIFICATION else TournamentStage.MAIN
    val activeMatches = if (activeStage == TournamentStage.QUALIFICATION) qualMatches else mainMatches
    val userId = userParticipant?.teamId
    val userNextMatch = if (userId != null && userId > 0) {
        activeMatches.firstOrNull {
            it.teamAId == userId || it.teamBId == userId
        }
    } else null
    val userNextOpponentId = userNextMatch?.let { if (it.teamAId == userId) it.teamBId else it.teamAId }
    val userNextOpponent = userNextOpponentId?.let { teamsById[it] }
    val pool = MapPool.parsePool(tournament.mapPool)

    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        color = DcSurfaceHigh
    ) {
        when (status) {
            TournamentStatus.DRAFT -> {
                Text(
                    text = "Турнир создан как черновик. Проверьте настройки и запустите регистрацию команд.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                if (state.isAdmin) {
                    Spacer(Modifier.height(12.dp))
                    DcSecondaryButton(
                        text = "Настроить турнир",
                        onClick = onEditSettings,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    DcPrimaryButton(
                        text = "Запустить регистрацию",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { viewModel.startRegistration(tournament.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Организатор ещё не открыл регистрацию.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            TournamentStatus.REG_OPEN -> {
                if (userParticipant != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = DcGreen,
                            modifier = Modifier.width(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Ваша команда: «${userParticipant.name}»",
                                style = MaterialTheme.typography.titleSmall,
                                color = DcGreen
                            )
                            Text(
                                text = when (ParticipantStatus.parse(userParticipant.status)) {
                                    ParticipantStatus.QUALIFIED ->
                                        if (userParticipant.qualifiedVia == "WILDCARD") "Место организатора: основной турнир"
                                        else "Прошла в основной турнир"
                                    else -> "Участвует в квалификации"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextMute
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    DcSecondaryButton(
                        text = "Отменить регистрацию",
                        icon = Icons.Rounded.Close,
                        onClick = { viewModel.cancelRegistration(tournament.id, userParticipant.teamId) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (state.myTeams.isEmpty()) {
                    Text(
                        text = "Для участия нужна команда из 5 игроков. Создайте команду или вступите в существующую.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.height(12.dp))
                    DcPrimaryButton(
                        text = "Перейти к командам",
                        icon = Icons.Rounded.Groups,
                        onClick = { nav.openTab("teams") },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Выберите свою команду для регистрации (нужно 5 игроков в составе)",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcText
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.myTeams, key = { it.id }) { team ->
                            val members = state.membersOf(team.id).size
                            DcChip(
                                text = "${team.name} (${members}/5)",
                                selected = selectedTeamId == team.id,
                                onClick = { selectedTeamId = team.id }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val selectedTeam = state.myTeams.firstOrNull { it.id == selectedTeamId }
                    val selectedMembers = selectedTeam?.let { state.membersOf(it.id).size } ?: 0
                    DcPrimaryButton(
                        text = "Зарегистрировать команду",
                        icon = Icons.Rounded.CheckCircle,
                        onClick = { viewModel.registerForTournament(tournament.id, selectedTeamId) },
                        enabled = selectedTeam != null && selectedMembers >= 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (selectedTeam != null && selectedMembers < 5) {
                            "В команде «${selectedTeam.name}» $selectedMembers из 5 игроков. Добавьте состав в разделе «Команды»."
                        } else {
                            "Состав команды должен содержать 5 игроков. Регистрирует команду её капитан."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                    if (selectedTeam != null && selectedMembers < 5) {
                        Spacer(Modifier.height(8.dp))
                        DcSecondaryButton(
                            text = "Открыть команду",
                            onClick = { nav.navigate("team/${selectedTeam.id}") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (state.isAdmin) {
                    Spacer(Modifier.height(14.dp))
                    val qualifyPool = participants.count { it.status == ParticipantStatus.IN_QUALIFICATION.name }
                    val startLabel = if (hasQualification && qualifyPool > tournament.qualifierCount) {
                        "Запустить квалификацию"
                    } else {
                        "Сформировать основной турнир"
                    }
                    DcSecondaryButton(
                        text = "Настроить турнир (срок, формат, карты)",
                        onClick = onEditSettings,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    DcPrimaryButton(
                        text = startLabel,
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { viewModel.startTournament(tournament.id) },
                        enabled = participants.size >= 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (participants.size < 2) {
                            "Для старта нужно минимум 2 зарегистрированные команды."
                        } else if (hasQualification && qualifyPool > tournament.qualifierCount) {
                            "Квалификация: $qualifyPool команд играют за ${tournament.qualifierCount} путёвок. Длительность — ${tournament.qualificationDays} дн. Мест организатора: ${(tournament.maxTeams - tournament.qualifierCount)}."
                        } else {
                            "Квалификация не требуется: команды перейдут в основной турнир. Мест организатора: ${(tournament.maxTeams - tournament.qualifierCount)}."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            TournamentStatus.QUALIFICATION -> {
                val unplayed = qualMatches.count { MatchStatus.parse(it.status) == MatchStatus.NOT_PLAYED }
                val pendingReview = qualMatches.count { MatchStatus.parse(it.status) == MatchStatus.ADMIN_REVIEW }
                Text(
                    text = "Квалификация идёт до ${DateFormat.dateTime(tournament.qualificationEndsAt)}. Матчи проводятся в матч-комнатах: команды сами договариваются о времени, делают Ban/Pick и подтверждают результат.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                if (unplayed > 0 || pendingReview > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Не сыграно: $unplayed • на рассмотрении администратора: $pendingReview. Победители автоматически не назначаются.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcRed
                    )
                }
                if (userNextMatch != null) {
                    Spacer(Modifier.height(10.dp))
                    UserNextMatchBlock(
                        userParticipant = userParticipant,
                        opponent = userNextOpponent,
                        match = userNextMatch,
                        onClick = { onOpenMatch(userNextMatch) }
                    )
                }
                if (state.isAdmin) {
                    Spacer(Modifier.height(12.dp))
                    val canFinish = qualMatches.isNotEmpty() &&
                        qualMatches.any { it.finished } &&
                        run {
                            val firstRound = qualMatches.count { it.round == 1 }
                            val target = com.duelcove.app.domain.BracketEngine.qualifierFinalRound(firstRound * 2, tournament.qualifierCount)
                            target != null && qualMatches.filter { it.round == target }.let { it.isNotEmpty() && it.all { m -> m.finished } }
                        }
                    DcPrimaryButton(
                        text = "Завершить квалификацию",
                        icon = Icons.Rounded.CheckCircle,
                        onClick = { viewModel.finishQualification(tournament.id) },
                        enabled = canFinish,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (canFinish) "Все матчи целевого раунда завершены. Зафиксируйте прошедшие команды." else "Кнопка станет доступна, когда завершатся все матчи раунда, определяющего прошедших. Спорные и несыгранные матчи решаются в административной панели.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            TournamentStatus.QUALIFICATION_FINISHED -> {
                val qualified = participants.filter { ParticipantStatus.parse(it.status) == ParticipantStatus.QUALIFIED }
                Text(
                    text = "Квалификация завершена. Прошедшие команды (${qualified.size}): ${qualified.joinToString(", ") { it.name }.ifEmpty { "—" }}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Text(
                    text = "Администратор проверяет список и запускает основной турнир. Места организатора можно выдать командам ниже.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
                if (state.isAdmin) {
                    Spacer(Modifier.height(12.dp))
                    DcPrimaryButton(
                        text = "Запустить основной турнир",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { viewModel.startMain(tournament.id) },
                        enabled = qualified.size >= 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            TournamentStatus.MAIN -> {
                Text(
                    text = "Основной турнир идёт. Победители проходят дальше только после подтверждённого результата или решения администратора; финал определяет чемпиона.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                if (userNextMatch != null) {
                    Spacer(Modifier.height(10.dp))
                    UserNextMatchBlock(
                        userParticipant = userParticipant,
                        opponent = userNextOpponent,
                        match = userNextMatch,
                        onClick = { onOpenMatch(userNextMatch) }
                    )
                }
                if (state.isAdmin) {
                    val finalRound = mainMatches.maxOfOrNull { it.round } ?: 0
                    val finalMatch = mainMatches.firstOrNull { it.round == finalRound && it.slot == 0 }
                    val canFinish = finalMatch?.finished == true && finalMatch.winnerId != null
                    Spacer(Modifier.height(12.dp))
                    DcPrimaryButton(
                        text = "Завершить турнир",
                        icon = Icons.Rounded.EmojiEvents,
                        onClick = { viewModel.finishTournament(tournament.id) },
                        enabled = canFinish,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!canFinish) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Турнир завершится автоматически после подтверждения финала либо вручную кнопкой выше, когда финал будет завершён.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            }

            TournamentStatus.FINISHED -> {
                val finalRound = mainMatches.maxOfOrNull { it.round } ?: 1
                val championId = mainMatches.firstOrNull { it.round == finalRound }?.winnerId
                val champion = teamsById[championId]
                if (champion != null) {
                    Text("ЧЕМПИОН ТУРНИРА", style = MaterialTheme.typography.labelSmall, color = DcTextMute)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TeamEmblem(emblem = champion.emblem, tag = champion.tag, size = 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(champion.name, style = MaterialTheme.typography.headlineSmall, color = DcAmber)
                    }
                } else {
                    Text("Турнир завершён", style = MaterialTheme.typography.titleMedium, color = DcText)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Матч-комнаты и история матчей остаются доступны для просмотра.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }

            TournamentStatus.CANCELLED -> {
                Text("Турнир отменён организатором", style = MaterialTheme.typography.titleMedium, color = DcRed)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Регистрация и матчи остановлены. История матчей и результатов сохранена.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }
    }
}

@Composable
private fun UserNextMatchBlock(
    userParticipant: ParticipantEntity?,
    opponent: TeamEntity?,
    match: BracketMatchEntity,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DcSurfaceTop)
            .padding(12.dp)
    ) {
        Text(
            text = "«${userParticipant?.name ?: "Ваша команда"}» • ваш матч",
            style = MaterialTheme.typography.labelSmall,
            color = DcTextMute
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (opponent != null) {
                TeamEmblem(emblem = opponent.emblem, tag = opponent.tag, size = 30.dp)
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = opponent?.name ?: "Соперник определяется",
                    style = MaterialTheme.typography.titleSmall,
                    color = DcText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Статус: ${MatchStatus.parse(match.status).label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        DcPrimaryButton(
            text = "Открыть матч-комнату",
            icon = Icons.Rounded.PlayArrow,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ParticipantRow(
    participant: ParticipantEntity,
    showWildcardAction: Boolean,
    onWildcard: () -> Unit,
    showExcludeAction: Boolean,
    onExclude: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = ParticipantStatus.parse(participant.status)
    val (bg, fg) = when (status) {
        ParticipantStatus.QUALIFIED, ParticipantStatus.CHAMPION -> Color(0x2635D07F) to DcGreen
        ParticipantStatus.IN_QUALIFICATION -> Color(0x265B93FF) to DcBlue
        ParticipantStatus.ELIMINATED -> Color(0x2698A1B3) to DcTextDim
        ParticipantStatus.DISQUALIFIED -> Color(0x26FF3142) to DcRed
    }
    DcCard(modifier = modifier, contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TeamEmblem(emblem = participant.emblem, tag = participant.tag, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = participant.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = DcText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Капитан: ${participant.captainName.ifBlank { "—" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (participant.status == ParticipantStatus.DISQUALIFIED.name && participant.excludedReason.isNotBlank()) {
                    Text(
                        text = "Причина: ${participant.excludedReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcRed
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (participant.qualifiedVia == "WILDCARD" && status == ParticipantStatus.QUALIFIED)
                            "МЕСТО ОРГАНИЗАТОРА" else status.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
        if (showWildcardAction || showExcludeAction) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showWildcardAction) {
                    DcChip(text = "Место организатора", selected = false, onClick = onWildcard, modifier = Modifier.weight(1f))
                }
                if (showExcludeAction) {
                    DcChip(text = "Исключить", selected = false, onClick = onExclude, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
