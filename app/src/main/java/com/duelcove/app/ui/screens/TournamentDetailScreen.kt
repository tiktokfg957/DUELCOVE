package com.duelcove.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.ParticipantEntity
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.domain.BracketEngine
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.GameFormat
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcChip
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DemoBadge
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.FormatBadge
import com.duelcove.app.ui.LocalModeNote
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.StatusChip
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.matchesOf
import com.duelcove.app.ui.openTab
import com.duelcove.app.ui.participantsOf
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurfaceHigh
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
    val matches = state.matchesOf(tournamentId)
    val format = GameFormat.parse(tournament.format)
    val status = TournamentStatus.parse(tournament.status)
    val userParticipant = participants.firstOrNull { it.isUser }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Турнир",
                subtitle = if (tournament.isDemo) "Демонстрационные данные" else "Локальный турнир",
                onBack = { nav.popBackStack() }
            )
        }
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                borderColor = DcRed.copy(alpha = 0.35f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(status)
                    Spacer(Modifier.weight(1f))
                    DemoBadge(if (tournament.isDemo) "ДЕМО" else "ЛОКАЛЬНЫЙ")
                }
                Spacer(Modifier.height(10.dp))
                Text(tournament.title, style = MaterialTheme.typography.headlineSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Text(tournament.description, style = MaterialTheme.typography.bodyMedium, color = DcTextDim)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FormatBadge(format)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Участников: ${participants.size} из ${tournament.maxTeams}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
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
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Бесплатное участие. Без взносов, ставок и денежных призов.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }

        item {
            TournamentActionCard(
                tournament = tournament,
                status = status,
                format = format,
                participants = participants,
                userParticipant = userParticipant,
                matches = matches,
                state = state,
                viewModel = viewModel,
                nav = nav
            )
        }

        item { SectionHeader(title = "Участники (${participants.size})") }
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                contentPadding = 8.dp
            ) {
                if (participants.isEmpty()) {
                    Text(
                        text = "Пока никто не зарегистрирован. Станьте первым участником.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    participants.forEachIndexed { index, participant ->
                        ParticipantRow(index = index + 1, participant = participant)
                        if (index < participants.lastIndex) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp)
                                    .height(1.dp)
                                    .background(DcStroke)
                            )
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "Турнирная сетка") }
        if (matches.isEmpty()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (status == TournamentStatus.REG_OPEN || status == TournamentStatus.SOON || status == TournamentStatus.REG_CLOSED) {
                            "Сетка появится после старта турнира. Запустите турнир в демо-режиме, чтобы сыграть его локально."
                        } else {
                            "Сетка ещё не сформирована."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }
        } else {
            val totalRounds = matches.maxOf { it.round }
            for (round in 1..totalRounds) {
                val roundMatches = matches.filter { it.round == round }.sortedBy { it.slot }
                item(key = "round-$round") {
                    BracketRoundSection(
                        title = BracketEngine.roundTitle(round, totalRounds),
                        matches = roundMatches,
                        userTeam = userParticipant?.name
                    )
                }
            }
        }
    }
}

@Composable
private fun TournamentActionCard(
    tournament: TournamentEntity,
    status: TournamentStatus,
    format: GameFormat,
    participants: List<ParticipantEntity>,
    userParticipant: ParticipantEntity?,
    matches: List<BracketMatchEntity>,
    state: MainUiState,
    viewModel: MainViewModel,
    nav: NavHostController
) {
    var selectedTeamId by remember(tournament.id) { mutableStateOf<Long?>(null) }
    val teamIds = state.myTeams.map { it.id }
    LaunchedEffect(teamIds) {
        if (selectedTeamId == null || teamIds.none { it == selectedTeamId }) {
            selectedTeamId = teamIds.firstOrNull()
        }
    }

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
                        Text(
                            text = "Вы участвуете: «${userParticipant.name}»",
                            style = MaterialTheme.typography.titleSmall,
                            color = DcGreen
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    DcSecondaryButton(
                        text = "Отменить регистрацию",
                        icon = Icons.Rounded.Close,
                        onClick = { viewModel.cancelRegistration(tournament.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    DcPrimaryButton(
                        text = "Запустить турнир (демо)",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { viewModel.startTournamentDemo(tournament.id) },
                        enabled = participants.size >= 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (participants.size < 2) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Для старта нужно минимум 2 участника. Подождите других игроков или создайте свой турнир.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Демо-режим: сетка и результаты считаются на устройстве.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                } else if (participants.size >= tournament.maxTeams) {
                    Text(
                        text = "Регистрация заполнена: ${participants.size} из ${tournament.maxTeams}",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcAmber
                    )
                    Spacer(Modifier.height(10.dp))
                    DcPrimaryButton(
                        text = "Запустить турнир (демо)",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { viewModel.startTournamentDemo(tournament.id) },
                        enabled = participants.size >= 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (format == GameFormat.ONE_V_ONE) {
                    Text(
                        text = "Формат 1 на 1. Вы выступите под ником «${state.profile?.nickname ?: "игрок"}».",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.height(12.dp))
                    DcPrimaryButton(
                        text = "Зарегистрироваться",
                        icon = Icons.Rounded.CheckCircle,
                        onClick = { viewModel.registerForTournament(tournament.id, null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (state.myTeams.isEmpty()) {
                    Text(
                        text = "Для формата ${format.label} нужна команда. Создайте её или вступите в существующую команду.",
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
                        text = "Выберите команду для регистрации (${format.label})",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcText
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.myTeams, key = { it.id }) { team ->
                            DcChip(
                                text = "${team.name} [${team.tag}]",
                                selected = selectedTeamId == team.id,
                                onClick = { selectedTeamId = team.id }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    DcPrimaryButton(
                        text = "Зарегистрировать команду",
                        icon = Icons.Rounded.CheckCircle,
                        onClick = { viewModel.registerForTournament(tournament.id, selectedTeamId) },
                        enabled = selectedTeamId != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "В составе команды должно быть не меньше ${format.teamSize} игроков, чтобы играть в этом формате.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            TournamentStatus.REG_CLOSED -> {
                Text(
                    text = "Регистрация закрыта. Можно запустить турнир в локальном демо-режиме по текущим участникам.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(12.dp))
                DcPrimaryButton(
                    text = "Запустить турнир (демо)",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.startTournamentDemo(tournament.id) },
                    enabled = participants.size >= 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (participants.size < 2) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Для старта нужно минимум 2 участника.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            TournamentStatus.SOON -> {
                Text(
                    text = "Турнир скоро начнётся: ${DateFormat.dateTime(tournament.startAt)} (${DateFormat.timeUntil(tournament.startAt)}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(12.dp))
                DcSecondaryButton(
                    text = "Напомнить о старте",
                    icon = Icons.Rounded.Notifications,
                    onClick = { viewModel.remindTournament(tournament.id) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                DcPrimaryButton(
                    text = "Запустить турнир (демо)",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.startTournamentDemo(tournament.id) },
                    enabled = participants.size >= 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Напоминание появится во внутренних уведомлениях. Системные push-уведомления требуют сервера и в 0.1.0 не используются.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }

            TournamentStatus.LIVE -> {
                Text(
                    text = "Турнир идёт. Следующий раунд можно провести в локальном демо-режиме. Результаты сохраняются на устройстве.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(12.dp))
                DcPrimaryButton(
                    text = "Симулировать следующий раунд",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.playNextRound(tournament.id) },
                    enabled = matches.any { !it.finished },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (userParticipant != null) {
                        "Вы играете за «${userParticipant.name}». Исход матчей определяется случайно, ваши матчи попадут в статистику."
                    } else {
                        "Вы не участвуете в этом турнире, но можете наблюдать за сеткой и ходом матчей."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }

            TournamentStatus.FINISHED -> {
                val champion = matches.lastOrNull { it.round == matches.maxOfOrNull { m -> m.round } ?: 1 }?.winner
                if (champion != null) {
                    Text(
                        text = "ПОБЕДИТЕЛЬ ТУРНИРА",
                        style = MaterialTheme.typography.labelSmall,
                        color = DcTextMute
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(champion, style = MaterialTheme.typography.headlineSmall, color = DcAmber)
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
private fun ParticipantRow(index: Int, participant: ParticipantEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = index.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = DcTextMute,
            modifier = Modifier.width(22.dp)
        )
        TeamEmblem(
            emblem = participant.name.hashCode(),
            tag = participant.tag.ifEmpty { participant.name.take(2).uppercase() },
            size = 36.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = participant.name,
                style = MaterialTheme.typography.titleSmall,
                color = DcText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (participant.roster.isNotBlank() && participant.roster != participant.name) {
                Text(
                    text = participant.roster,
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (participant.isUser) {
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
}

@Composable
private fun BracketRoundSection(title: String, matches: List<BracketMatchEntity>, userTeam: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = DcRed,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        matches.forEach { match ->
            BracketMatchRow(match = match, userTeam = userTeam)
        }
    }
}

@Composable
private fun BracketMatchRow(match: BracketMatchEntity, userTeam: String?) {
    val aWon = match.finished && match.winner != null && match.winner == match.teamA
    val bWon = match.finished && match.winner != null && match.winner == match.teamB
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(DcSurfaceHigh)
            .border(1.dp, DcStroke, shape)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = match.teamA ?: "Ожидается",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                match.teamA == null -> DcTextMute
                aWon -> DcText
                match.teamA == userTeam -> DcRed
                else -> DcTextDim
            },
            fontWeight = if (aWon) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (match.finished) "${match.scoreA} : ${match.scoreB}" else "— : —",
                style = MaterialTheme.typography.titleSmall,
                color = if (match.finished) DcText else DcTextMute,
                maxLines = 1
            )
        }
        Text(
            text = match.teamB ?: "Ожидается",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                match.teamB == null -> DcTextMute
                bWon -> DcText
                match.teamB == userTeam -> DcRed
                else -> DcTextDim
            },
            fontWeight = if (bWon) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

