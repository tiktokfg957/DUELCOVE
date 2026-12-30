package com.duelcove.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.duelcove.app.domain.ParticipantStatus
import com.duelcove.app.domain.TournamentStage
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.domain.VetoFormat
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcChip
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.FormatBadge
import com.duelcove.app.ui.LocalModeNote
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.StatusChip
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.matchesOf
import com.duelcove.app.ui.membersOf
import com.duelcove.app.ui.openTab
import com.duelcove.app.ui.participantsOf
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcBlue
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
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
                text = "Возможно, он был удалён или данные ещё загружаются."
            )
        }
        return
    }

    val participants = state.participantsOf(tournamentId)
    val qualMatches = state.matchesOf(tournamentId, TournamentStage.QUALIFICATION)
    val mainMatches = state.matchesOf(tournamentId, TournamentStage.MAIN)
    val status = TournamentStatus.parse(tournament.status)
    val hasQualification = tournament.qualifierCount in 1 until tournament.maxTeams
    val userParticipant = participants.firstOrNull { it.isUser }
    val userTeamId = userParticipant?.teamId
    val teamsById = state.snapshot.teams.associateBy { it.id }
    val mainParticipants = participants.filter {
        val s = ParticipantStatus.parse(it.status)
        s == ParticipantStatus.QUALIFIED || s == ParticipantStatus.WILDCARD || s == ParticipantStatus.CHAMPION
    }
    val wildcardSlots = (tournament.maxTeams - tournament.qualifierCount).coerceAtLeast(0)
    val wildcardUsed = participants.count {
        it.status == ParticipantStatus.QUALIFIED.name && it.qualifiedVia == "WILDCARD"
    }

    var tab by remember(tournamentId) {
        mutableStateOf(if (hasQualification && (status == TournamentStatus.REG_OPEN || status == TournamentStatus.QUALIFICATION)) 0 else 1)
    }
    LaunchedEffect(status, tournamentId) {
        tab = when (status) {
            TournamentStatus.QUALIFICATION -> 0
            TournamentStatus.MAIN, TournamentStatus.FINISHED -> 1
            else -> if (hasQualification) 0 else 1
        }
    }

    val openMatch: (BracketMatchEntity) -> Unit = { match ->
        if (!match.finished && match.teamAId != null && match.teamBId != null) {
            nav.navigate("veto/$tournamentId/${Uri.encode(match.matchId)}")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Турнир",
                subtitle = "Локальный командный турнир 5 на 5",
                onBack = { nav.popBackStack() }
            )
        }
        item {
            TournamentSummaryCard(tournament, participants.size, status)
        }
        item {
            LocalModeNote(
                text = "DUELCOVE организует сетку, veto карт и результаты на этом устройстве. Подключения к игровому лобби Standoff 2 нет.",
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
                onOpenVeto = { matchId -> nav.navigate("veto/$tournamentId/${Uri.encode(matchId)}") }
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
                        text = "Квалификация",
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    DcChip(
                        text = "Основной турнир",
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
                            text = if (status == TournamentStatus.REG_OPEN) {
                                "Сетка квалификации появится после запуска турнира. Проходят ${tournament.qualifierCount} команд."
                            } else {
                                "Сетка квалификации ещё не сформирована."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "Нажмите на матч с двумя командами, чтобы пройти veto карт. Победители продвигаются по сетке.",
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
                            "Пока никто не зарегистрирован. Создайте команду из 5 игроков и зарегистрируйте её.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            } else {
                items(participants, key = { it.id }) { participant ->
                    ParticipantRow(
                        participant = participant,
                        showWildcardAction = status == TournamentStatus.REG_OPEN &&
                            participant.status == ParticipantStatus.IN_QUALIFICATION.name &&
                            wildcardSlots > wildcardUsed,
                        onWildcard = { viewModel.promoteWildcard(tournamentId, participant.id) },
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
                                TournamentStatus.REG_OPEN -> if (hasQualification) {
                                    "Основная сетка сформируется автоматически после завершения квалификации. В неё попадут только прошедшие команды и команды с местом организатора."
                                } else {
                                    "Сетка появится после запуска турнира."
                                }
                                TournamentStatus.QUALIFICATION -> "Основная сетка сформируется автоматически после завершения квалификации."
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
                        text = "Нажмите на матч с двумя командами, чтобы пройти veto карт. Победители выходят в следующий раунд, финал определяет чемпиона.",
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
                            Text(
                                "ЧЕМПИОН ТУРНИРА",
                                style = MaterialTheme.typography.labelSmall,
                                color = DcAmber
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TeamEmblem(emblem = champion.emblem, tag = champion.tag, size = 46.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    champion.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = DcText
                                )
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
                                "В основной турнир попадают только команды, прошедшие квалификацию, или команды, получившие место организатора. Квалифицированные команды появятся здесь автоматически."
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
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TournamentSummaryCard(
    tournament: TournamentEntity,
    participantCount: Int,
    status: TournamentStatus
) {
    val hasQualification = tournament.qualifierCount in 1 until tournament.maxTeams
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        borderColor = DcRed.copy(alpha = 0.35f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(status)
            Spacer(Modifier.weight(1f))
            Text("ЛОКАЛЬНЫЙ", style = MaterialTheme.typography.labelSmall, color = DcTextMute)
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
                text = "Veto: ${VetoFormat.parse(tournament.matchFormat).label}",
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
                "Квалификация: проходят ${tournament.qualifierCount} команд • основной этап: ${tournament.maxTeams} команд • мест организатора: ${(tournament.maxTeams - tournament.qualifierCount).coerceAtLeast(0)}"
            } else {
                "Основной этап: ${tournament.maxTeams} команд • без квалификации"
            },
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim
        )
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
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Бесплатное участие. Без взносов, ставок и денежных призов.",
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
    onOpenVeto: (String) -> Unit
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
            !it.finished && (it.teamAId == userId || it.teamBId == userId) &&
                it.teamAId != null && it.teamBId != null
        }
    } else null
    val userNextOpponentId = userNextMatch?.let { if (it.teamAId == userId) it.teamBId else it.teamAId }
    val userNextOpponent = userNextOpponentId?.let { teamsById[it] }
    val playableQual = qualMatches.any { !it.finished && it.teamAId != null && it.teamBId != null }
    val playableMain = mainMatches.any { !it.finished && it.teamAId != null && it.teamBId != null }

    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        color = DcSurfaceHigh
    ) {
        when (status) {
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
                        onClick = { viewModel.cancelRegistration(tournament.id) },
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
                        text = "Выберите команду для регистрации (нужно 5 игроков в составе)",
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
                            "В команде «${selectedTeam.name}» ${selectedMembers} из 5 игроков. Добавьте состав в разделе «Команды»."
                        } else {
                            "Состав команды должен содержать 5 игроков. В турнире участвует команда, а не отдельный игрок."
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
                Spacer(Modifier.height(14.dp))
                val qualifyPool = participants.count { it.status == ParticipantStatus.IN_QUALIFICATION.name }
                val startLabel = if (hasQualification && qualifyPool > tournament.qualifierCount) {
                    "Запустить квалификацию"
                } else {
                    "Сформировать основной турнир"
                }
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
                        "Квалификация: $qualifyPool команд играют за ${tournament.qualifierCount} путёвок в основной турнир. Мест организатора: ${(tournament.maxTeams - tournament.qualifierCount)}."
                    } else {
                        "Квалификация не требуется: команды перейдут в основной турнир. Мест организатора: ${(tournament.maxTeams - tournament.qualifierCount)}."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }

            TournamentStatus.QUALIFICATION -> {
                Text(
                    text = "Квалификация идёт. Победители продвигаются по сетке, после финального раунда квалификации основной турнир сформируется автоматически.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                if (userParticipant != null) {
                    Spacer(Modifier.height(10.dp))
                    UserNextOpponentBlock(
                        userParticipant = userParticipant,
                        opponent = userNextOpponent,
                        statusText = if (userNextOpponent != null) "Следующий соперник" else "Сетка обновляется",
                        onOpenVeto = userNextMatch?.let { { onOpenVeto(it.matchId) } }
                    )
                }
                Spacer(Modifier.height(12.dp))
                DcPrimaryButton(
                    text = "Провести следующий раунд квалификации (локально)",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.playNextRound(tournament.id) },
                    enabled = playableQual,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Результаты матчей рассчитываются локально на устройстве и сохраняются. Проходят ${tournament.qualifierCount} команд.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }

            TournamentStatus.MAIN -> {
                Text(
                    text = "Основной турнир идёт. Победители проходят дальше, финал определяет чемпиона.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                if (userParticipant != null) {
                    Spacer(Modifier.height(10.dp))
                    UserNextOpponentBlock(
                        userParticipant = userParticipant,
                        opponent = userNextOpponent,
                        statusText = if (userNextOpponent != null) "Следующий соперник" else "Матч ещё не сформирован",
                        onOpenVeto = userNextMatch?.let { { onOpenVeto(it.matchId) } }
                    )
                }
                Spacer(Modifier.height(12.dp))
                DcPrimaryButton(
                    text = "Провести следующий раунд основного турнира (локально)",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.playNextRound(tournament.id) },
                    enabled = playableMain,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (userParticipant != null) {
                        "Ваша команда: «${userParticipant.name}». Ваши матчи попадают в статистику и историю."
                    } else {
                        "Вы не участвуете в этом турнире, но можете наблюдать за сеткой и ходом матчей."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }

            TournamentStatus.FINISHED -> {
                val finalRound = mainMatches.maxOfOrNull { it.round } ?: 1
                val championId = mainMatches.firstOrNull { it.round == finalRound }?.winnerId
                val champion = teamsById[championId]
                if (champion != null) {
                    Text(
                        "ЧЕМПИОН ТУРНИРА",
                        style = MaterialTheme.typography.labelSmall,
                        color = DcTextMute
                    )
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
                    text = "Все результаты сохранены локально на устройстве.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }
    }
}

@Composable
private fun UserNextOpponentBlock(
    userParticipant: ParticipantEntity,
    opponent: TeamEntity?,
    statusText: String,
    onOpenVeto: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DcSurfaceTop)
            .padding(12.dp)
    ) {
        Text(
            text = "«${userParticipant.name}» • $statusText",
            style = MaterialTheme.typography.labelSmall,
            color = DcTextMute
        )
        Spacer(Modifier.height(4.dp))
        if (opponent != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamEmblem(emblem = opponent.emblem, tag = opponent.tag, size = 30.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = opponent.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = DcText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = "Соперник определится после завершения предыдущих матчей.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
        }
        if (onOpenVeto != null) {
            Spacer(Modifier.height(8.dp))
            DcSecondaryButton(
                text = "Veto карт перед матчем",
                onClick = onOpenVeto,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ParticipantRow(
    participant: ParticipantEntity,
    showWildcardAction: Boolean,
    onWildcard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = ParticipantStatus.parse(participant.status)
    val (bg, fg) = when (status) {
        ParticipantStatus.IN_QUALIFICATION -> Color(0x265B93FF) to DcBlue
        ParticipantStatus.QUALIFIED -> Color(0x2635D07F) to DcGreen
        ParticipantStatus.ELIMINATED -> Color(0x2698A1B3) to DcTextDim
        ParticipantStatus.WILDCARD -> Color(0x26FFB224) to DcAmber
        ParticipantStatus.CHAMPION -> Color(0x33FFB224) to DcAmber
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DcSurfaceHigh)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TeamEmblem(
                emblem = participant.emblem,
                tag = participant.tag.ifEmpty { participant.name.take(2).uppercase() },
                size = 38.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = participant.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = DcText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (participant.isUser) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DcRedSoft)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("ВЫ", style = MaterialTheme.typography.labelSmall, color = DcRed)
                        }
                    }
                }
                if (participant.roster.isNotBlank()) {
                    Text(
                        text = participant.roster,
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (status == ParticipantStatus.QUALIFIED && participant.qualifiedVia == "WILDCARD") {
                        "Место организатора"
                    } else status.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg
                )
            }
        }
        if (showWildcardAction) {
            Spacer(Modifier.height(8.dp))
            DcSecondaryButton(
                text = "Допустить в основной этап (место организатора)",
                onClick = onWildcard,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

