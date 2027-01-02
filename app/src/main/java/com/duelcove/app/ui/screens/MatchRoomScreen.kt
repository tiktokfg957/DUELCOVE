package com.duelcove.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.ParticipantEntity
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.domain.BracketEngine
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.MapPool
import com.duelcove.app.domain.MapScore
import com.duelcove.app.domain.MapScoresCodec
import com.duelcove.app.domain.MatchStatus
import com.duelcove.app.domain.MessageKind
import com.duelcove.app.domain.ResultRule
import com.duelcove.app.domain.TicketStatus
import com.duelcove.app.domain.TournamentStage
import com.duelcove.app.domain.VetoFormat
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcChip
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.DateTimePickerDialog
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.MatchStatusChip
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.SyncNote
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.canActForTeam
import com.duelcove.app.ui.canChatIn
import com.duelcove.app.ui.matchById
import com.duelcove.app.ui.matchesOf
import com.duelcove.app.ui.messagesOf
import com.duelcove.app.ui.participantsOf
import com.duelcove.app.ui.teamById
import com.duelcove.app.ui.ticketsOfTournament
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
fun MatchRoomScreen(
    tournamentId: Long,
    matchId: String,
    state: MainUiState,
    viewModel: MainViewModel,
    nav: NavHostController
) {
    val tournament = state.snapshot.tournaments.firstOrNull { it.id == tournamentId }
    val match = state.matchById(matchId)

    LaunchedEffect(matchId) { viewModel.refreshOnline() }

    if (tournament == null || match == null) {
        Column(Modifier.fillMaxSize()) {
            DcHeader(title = "Матч-комната", onBack = { nav.popBackStack() })
            EmptyState(
                icon = Icons.Rounded.EmojiEvents,
                title = "Матч не найден",
                text = "Возможно, сетка была обновлена или данные ещё не загружены."
            )
        }
        return
    }

    val teamA = state.teamById(match.teamAId)
    val teamB = state.teamById(match.teamBId)
    val participants = state.participantsOf(tournamentId)
    val participantA = participants.firstOrNull { it.teamId == match.teamAId }
    val participantB = participants.firstOrNull { it.teamId == match.teamBId }
    val stage = TournamentStage.parse(match.stage)
    val thatStageMatches = state.matchesOf(tournamentId, stage)
    val totalRounds = thatStageMatches.maxOfOrNull { it.round } ?: match.round
    val status = MatchStatus.parse(match.status)
    val format = VetoFormat.parse(tournament.matchFormat)
    val mapIds = match.mapIds.split(",").filter { it.isNotBlank() }
    val canActA = match.teamAId?.let { state.canActForTeam(it) } == true
    val canActB = match.teamBId?.let { state.canActForTeam(it) } == true
    val canActAny = canActA || canActB
    val canChat = state.canChatIn(match)
    val userInMatch = state.myMemberships.any { it.teamId == match.teamAId || it.teamId == match.teamBId }

    var showSchedule by remember { mutableStateOf(false) }
    var showResultForm by remember { mutableStateOf(false) }
    var showDispute by remember { mutableStateOf(false) }
    var showTicket by remember { mutableStateOf(false) }
    var chatText by remember { mutableStateOf("") }

    val activeStatuses = setOf(
        MatchStatus.PENDING, MatchStatus.SCHEDULING, MatchStatus.READY
    )
    val existingTicket = state.ticketsOfTournament(tournamentId).firstOrNull { it.matchId == matchId }
    val submittedByTeam = state.teamById(match.resultSubmittedByTeamId)
    val proposedWinner = state.teamById(match.proposedWinnerId)
    val confirmTeamId = if (status == MatchStatus.RESULT_SUBMITTED && match.proposedWinnerId != 0L) {
        listOfNotNull(match.teamAId, match.teamBId).firstOrNull { tid ->
            tid != match.resultSubmittedByTeamId && state.canActForTeam(tid)
        }
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Матч-комната",
                subtitle = tournament.title,
                onBack = { nav.popBackStack() }
            )
        }
        item {
            SyncNote(
                online = state.snapshot.online,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        // ---------------------------------------------------------- Шапка матча
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                borderColor = DcRed.copy(alpha = 0.35f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DcRedSoft)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(stage.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = DcRed)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = BracketEngine.roundTitle(match.round, totalRounds),
                        style = MaterialTheme.typography.labelMedium,
                        color = DcTextDim
                    )
                    Spacer(Modifier.weight(1f))
                    MatchStatusChip(status)
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Top) {
                    TeamColumn(teamA, participantA, Modifier.weight(1f), Alignment.Start)
                    Text(
                        "VS",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcTextMute,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp)
                    )
                    TeamColumn(teamB, participantB, Modifier.weight(1f), Alignment.End)
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Формат: ${format.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (match.scheduledAt > 0) "Время: ${DateFormat.dateTime(match.scheduledAt)}" else "Время не согласовано",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (match.scheduledAt > 0) DcBlue else DcAmber
                    )
                }
                if (activeStatuses.contains(status) && canActAny) {
                    Spacer(Modifier.height(10.dp))
                    DcSecondaryButton(
                        text = "Предложить / изменить время матча",
                        icon = Icons.Rounded.DateRange,
                        onClick = { showSchedule = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (status == MatchStatus.NOT_PLAYED) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Матч не сыгран в срок квалификации. Победитель не назначен автоматически: администратор может назначить переигровку, техническую победу или перенести матч.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcRed
                    )
                }
                if (match.adminNote.isNotBlank() && (status == MatchStatus.DISPUTED || status == MatchStatus.ADMIN_REVIEW || status == MatchStatus.NOT_PLAYED || match.techWin || match.resolvedByAdmin)) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Примечание администратора: ${match.adminNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcAmber
                    )
                }
            }
        }

        // ---------------------------------------------------------- Инструкции
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                color = DcSurfaceHigh
            ) {
                Text("Как организовать матч в Standoff 2", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                listOf(
                    "Обе команды добавляют создателя лобби в друзья в Standoff 2 (вручную, в игре).",
                    "Создатель лобби вручную создаёт приватное лобби в Standoff 2.",
                    "В лобби выставляется карта из итогового набора Ban/Pick.",
                    "Игроки обеих команд (по 5) заходят в лобби и проводят матч.",
                    "После матча командиры отмечают статусы кнопками ниже и отправляют результат."
                ).forEachIndexed { index, line ->
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Text("${index + 1}.", style = MaterialTheme.typography.bodySmall, color = DcRed, modifier = Modifier.width(18.dp))
                        Text(line, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "DUELCOVE не запускает Standoff 2, не добавляет игроков в друзья и не создаёт лобби. Игра проводится вручную.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }

        // ---------------------------------------------------------- Готовность и статусы
        if (!match.finished && status != MatchStatus.NOT_PLAYED) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    color = DcSurfaceHigh
                ) {
                    Text("Организация и готовность", style = MaterialTheme.typography.titleSmall, color = DcText)
                    Spacer(Modifier.height(8.dp))
                    ReadyRow(
                        team = teamA,
                        ready = match.readyA,
                        canAct = canActA && activeStatuses.contains(status),
                        onReady = { viewModel.setReady(matchId, match.teamAId ?: 0, true) },
                        onCancel = { viewModel.setReady(matchId, match.teamAId ?: 0, false) }
                    )
                    Spacer(Modifier.height(6.dp))
                    ReadyRow(
                        team = teamB,
                        ready = match.readyB,
                        canAct = canActB && activeStatuses.contains(status),
                        onReady = { viewModel.setReady(matchId, match.teamBId ?: 0, true) },
                        onCancel = { viewModel.setReady(matchId, match.teamBId ?: 0, false) }
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = when {
                            mapIds.isEmpty() -> "Сначала завершите Ban/Pick карт — без набора карт матч не готов."
                            !(match.readyA && match.readyB) -> "Обе команды должны подтвердить готовность."
                            match.lobbyCreated -> "Лобби создано. Можно начинать матч."
                            else -> "Обе команды готовы. Отметьте «Лобби создано», когда создадите лобби в Standoff 2 вручную."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                    Spacer(Modifier.height(10.dp))
                    if (!match.lobbyCreated) {
                        DcPrimaryButton(
                            text = "Лобби создано",
                            onClick = { viewModel.markLobbyCreated(matchId) },
                            enabled = canActAny && mapIds.isNotEmpty() && match.readyA && match.readyB,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (status == MatchStatus.READY && match.lobbyCreated) {
                        Spacer(Modifier.height(8.dp))
                        DcPrimaryButton(
                            text = "Матч начался",
                            onClick = { viewModel.startMatch(matchId) },
                            enabled = canActAny,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (status == MatchStatus.IN_PROGRESS) {
                        Spacer(Modifier.height(8.dp))
                        DcPrimaryButton(
                            text = "Матч завершён",
                            onClick = { viewModel.endMatch(matchId) },
                            enabled = canActAny,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // ---------------------------------------------------------- Ban/Pick
        item {
            VetoSection(tournament = tournament, match = match, state = state, viewModel = viewModel)
        }

        // ---------------------------------------------------------- Создатель лобби
        if (match.lobbyCreatorName.isNotBlank()) {
            item {
                LobbyCreatorCard(match)
            }
        }

        // ---------------------------------------------------------- Результат
        item {
            ResultSection(
                tournament = tournament,
                match = match,
                status = status,
                format = format,
                mapIds = mapIds,
                teamA = teamA,
                teamB = teamB,
                proposedWinner = proposedWinner,
                submittedByTeam = submittedByTeam,
                canActA = canActA,
                canActB = canActB,
                confirmTeamId = confirmTeamId,
                onOpenForm = { showResultForm = true },
                onConfirm = { teamId -> viewModel.confirmResult(matchId, teamId) },
                onDispute = { showDispute = true }
            )
        }

        // ---------------------------------------------------------- Чат командиров
        item { SectionHeader(title = "Чат командиров") }
        item {
            Text(
                text = if (state.onlineConfigured) {
                    "Общий чат матч-комнаты на сервере: сообщения видны обеим командам и обновляются автоматически."
                } else {
                    "Локальный режим: чат хранится только на этом устройстве и не передаётся сопернику. Для общего чата подключите сервер."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (state.onlineConfigured) DcGreen else DcAmber,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )
        }
        val messages = state.messagesOf(matchId)
        if (messages.isEmpty()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        "Сообщений пока нет. Согласуйте время, сообщите о проблеме или обсудите организацию лобби.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }
        } else {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    messages.forEach { message ->
                        val system = message.kind == MessageKind.SYSTEM.name
                        if (system) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextMute,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            )
                        } else {
                            val team = state.teamById(message.senderTeamId)
                            val isAdminMsg = message.senderRole == com.duelcove.app.domain.MessageRole.ADMIN.name
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isAdminMsg) DcRedSoft else DcSurfaceHigh)
                                    .border(1.dp, if (isAdminMsg) DcRed.copy(alpha = 0.4f) else DcStroke, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = message.senderName.ifBlank { "Командир" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isAdminMsg) DcRed else DcText
                                    )
                                    if (team != null) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "[${team.tag}] ${team.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DcTextMute,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = DateFormat.dateTime(message.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DcTextMute
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(message.text, style = MaterialTheme.typography.bodyMedium, color = DcText)
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = chatText,
                    onValueChange = { chatText = it.take(500) },
                    modifier = Modifier.weight(1f),
                    enabled = canChat,
                    placeholder = {
                        Text(
                            if (canChat) "Сообщение командирам…" else "Писать могут командиры команд матча",
                            color = DcTextMute
                        )
                    },
                    singleLine = false,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DcText,
                        unfocusedTextColor = DcText,
                        focusedContainerColor = DcSurfaceHigh,
                        unfocusedContainerColor = DcSurfaceHigh,
                        disabledContainerColor = DcSurface,
                        cursorColor = DcRed,
                        focusedBorderColor = DcRed,
                        unfocusedBorderColor = DcStroke,
                        disabledBorderColor = DcStroke
                    )
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        if (chatText.isNotBlank()) {
                            viewModel.sendMessage(matchId, chatText)
                            chatText = ""
                        }
                    },
                    enabled = canChat && chatText.isNotBlank()
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Отправить",
                        tint = if (canChat && chatText.isNotBlank()) DcRed else DcTextMute
                    )
                }
            }
        }

        // ---------------------------------------------------------- Обращение к администратору
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                DcSecondaryButton(
                    text = "Жалоба / обращение к администратору",
                    icon = Icons.Rounded.ReportProblem,
                    onClick = { showTicket = true },
                    enabled = canChat || state.isAdmin,
                    modifier = Modifier.fillMaxWidth()
                )
                if (existingTicket != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (TicketStatus.parse(existingTicket.status) == TicketStatus.CLOSED) {
                            "Последнее обращение закрыто. Ответ: ${existingTicket.adminReply.ifBlank { "—" }}"
                        } else {
                            "Последнее обращение: «${existingTicket.text}» — статус: «${TicketStatus.parse(existingTicket.status).label}»."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (TicketStatus.parse(existingTicket.status) == TicketStatus.CLOSED) DcGreen else DcAmber
                    )
                }
            }
        }
    }

    if (showSchedule) {
        DateTimePickerDialog(
            title = "Время матча",
            initialMillis = if (match.scheduledAt > 0) match.scheduledAt else System.currentTimeMillis() + 60L * 60L * 1000L,
            confirmLabel = "Предложить время",
            onDismiss = { showSchedule = false },
            onConfirm = {
                viewModel.setMatchSchedule(matchId, it)
                showSchedule = false
            }
        )
    }

    if (showResultForm) {
        val actingTeams = buildList {
            match.teamAId?.let { if (canActA) add(it) }
            match.teamBId?.let { if (canActB && it !in this) add(it) }
        }
        ResultFormDialog(
            match = match,
            teamA = teamA,
            teamB = teamB,
            format = format,
            maps = mapIds,
            actingTeams = actingTeams,
            onDismiss = { showResultForm = false },
            onSubmit = { submittedBy, winnerId, scoreA, scoreB, mapScores, comment, screenshotUri ->
                viewModel.submitResult(matchId, submittedBy, winnerId, scoreA, scoreB, mapScores, comment, screenshotUri)
                showResultForm = false
            }
        )
    }

    if (showDispute && confirmTeamId != null) {
        DisputeDialog(
            onDismiss = { showDispute = false },
            onConfirm = { reason ->
                viewModel.disputeResult(matchId, confirmTeamId, reason)
                showDispute = false
            }
        )
    }

    if (showTicket) {
        TicketDialog(
            onDismiss = { showTicket = false },
            onConfirm = { text ->
                viewModel.createTicket(matchId, tournamentId, text)
                showTicket = false
            }
        )
    }
}

@Composable
private fun TeamColumn(
    team: TeamEntity?,
    participant: ParticipantEntity?,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        TeamEmblem(emblem = team?.emblem ?: 0, tag = team?.tag ?: "??", size = 48.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = team?.name ?: "Ожидается",
            style = MaterialTheme.typography.titleSmall,
            color = if (team == null) DcTextMute else DcText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (alignment == Alignment.Start) TextAlign.Start else TextAlign.End
        )
        if (team != null) {
            Text(
                text = "[${team.tag}]",
                style = MaterialTheme.typography.labelSmall,
                color = DcTextMute
            )
        }
        Text(
            text = "Командир: ${participant?.captainName?.takeIf { it.isNotBlank() } ?: team?.captainName ?: "—"}",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val captainId = participant?.captainPlayerId.orEmpty()
        Text(
            text = "Standoff 2 ID: ${captainId.ifBlank { "—" }}${if (captainId.isNotBlank()) " (не подтв.)" else ""}",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReadyRow(
    team: TeamEntity?,
    ready: Boolean,
    canAct: Boolean,
    onReady: () -> Unit,
    onCancel: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DcSurfaceTop)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (team != null) {
            TeamEmblem(emblem = team.emblem, tag = team.tag, size = 28.dp)
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = team?.name ?: "Команда",
                style = MaterialTheme.typography.titleSmall,
                color = DcText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (ready) "Готовность подтверждена" else "Готовность не подтверждена",
                style = MaterialTheme.typography.bodySmall,
                color = if (ready) DcGreen else DcTextMute
            )
        }
        if (canAct) {
            if (ready) {
                DcChip(text = "Снять", selected = false, onClick = onCancel)
            } else {
                DcChip(text = "Готов", selected = true, onClick = onReady)
            }
        } else if (ready) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DcGreen, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun LobbyCreatorCard(match: BracketMatchEntity) {
    val clipboard = LocalClipboardManager.current
    val creatorTeam = match.lobbyCreatorTeamId
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        borderColor = DcAmber.copy(alpha = 0.5f),
        color = DcSurfaceHigh
    ) {
        Text("СОЗДАТЕЛЬ ИГРОВОГО ЛОББИ", style = MaterialTheme.typography.labelSmall, color = DcAmber)
        Spacer(Modifier.height(6.dp))
        Text(match.lobbyCreatorName, style = MaterialTheme.typography.titleLarge, color = DcText)
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Standoff 2 ID: ${match.lobbyCreatorPlayerId.ifBlank { "—" }} • указан игроком, не подтверждён",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim
        )
        if (creatorTeam != 0L) {
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(DcSurfaceTop)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Команда: ${match.teamIdsLabel(creatorTeam)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DcTextDim
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        DcSecondaryButton(
            text = "Скопировать ID",
            icon = Icons.Rounded.ContentCopy,
            onClick = { clipboard.setText(AnnotatedString(match.lobbyCreatorPlayerId)) },
            enabled = match.lobbyCreatorPlayerId.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        listOf(
            "Обе команды добавляют этого игрока в друзья в Standoff 2 вручную.",
            "Выбранный игрок вручную создаёт игровое лобби в Standoff 2.",
            "В лобби выставляется карта из итогового набора Ban/Pick.",
            "Игроки обеих команд заходят в лобби и проводят матч.",
            "Создатель лобби отвечает только за организацию лобби и не получает преимущества или автоматической победы."
        ).forEach { line ->
            Row(Modifier.padding(vertical = 2.dp)) {
                Text("•", style = MaterialTheme.typography.bodySmall, color = DcAmber, modifier = Modifier.width(12.dp))
                Text(line, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
            }
        }
    }
}

private fun BracketMatchEntity.teamIdsLabel(teamId: Long): String = "ID команды $teamId"

@Composable
private fun ResultSection(
    tournament: TournamentEntity,
    match: BracketMatchEntity,
    status: MatchStatus,
    format: VetoFormat,
    mapIds: List<String>,
    teamA: TeamEntity?,
    teamB: TeamEntity?,
    proposedWinner: TeamEntity?,
    submittedByTeam: TeamEntity?,
    canActA: Boolean,
    canActB: Boolean,
    confirmTeamId: Long?,
    onOpenForm: () -> Unit,
    onConfirm: (Long) -> Unit,
    onDispute: () -> Unit
) {
    val rule = ResultRule.parse(tournament.resultRule)
    val mapScores = MapScoresCodec.decode(match.mapResults)
    Column(Modifier.fillMaxWidth()) {
        SectionHeader(title = "Результат матча • ${rule.label}")
        DcCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            color = DcSurfaceHigh
        ) {
            when (status) {
                MatchStatus.FINISHED -> {
                    val winner = if (match.winnerId == match.teamAId) teamA else teamB
                    val loser = if (match.winnerId == match.teamAId) teamB else teamA
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = DcAmber, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("МАТЧ ЗАВЕРШЁН", style = MaterialTheme.typography.labelSmall, color = DcGreen)
                            Text(
                                text = "Победа «${winner?.name ?: "команда"}»",
                                style = MaterialTheme.typography.titleMedium,
                                color = DcText
                            )
                            Text(
                                text = "${teamA?.name ?: "Команда A"} ${match.scoreA} : ${match.scoreB} ${teamB?.name ?: "Команда B"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextDim
                            )
                        }
                    }
                    if (match.techWin) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Техническая победа. Причина: ${match.adminNote.ifBlank { "решение администратора" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcAmber
                        )
                    } else if (match.resolvedByAdmin) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Результат подтверждён администратором.${if (match.adminNote.isNotBlank()) " ${match.adminNote}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcAmber
                        )
                    }
                    if (submittedByTeam != null && !match.techWin) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Результат отправила команда «${submittedByTeam.name}»" +
                                if (!match.resolvedByAdmin && match.resultSubmittedByTeamId != 0L) ", подтверждение соперника получено." else ".",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                    if (mapScores.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        MapScoresBlock(mapScores, teamA, teamB)
                    }
                    if (match.resultComment.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Комментарий: ${match.resultComment}", style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                    }
                    if (match.screenshotPath.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Скриншот результата прикреплён.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                    }
                    if (loser != null && winner != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Матч-комната остаётся доступной для просмотра истории.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }

                MatchStatus.NOT_PLAYED -> {
                    Text(
                        text = "Матч не сыгран. Результат отсутствует; ожидается решение администратора (переигровка, техническая победа, перенос).",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcRed
                    )
                }

                else -> {
                    if (match.proposedWinnerId != 0L) {
                        Text(
                            text = when (status) {
                                MatchStatus.RESULT_SUBMITTED -> "РЕЗУЛЬТАТ ОТПРАВЛЕН • ОЖИДАЕТ ПОДТВЕРЖДЕНИЯ"
                                MatchStatus.DISPUTED -> "РЕЗУЛЬТАТ ОСПОРЕН"
                                MatchStatus.ADMIN_REVIEW -> "РАССМАТРИВАЕТСЯ АДМИНИСТРАТОРОМ"
                                else -> "ОТПРАВЛЕННЫЙ РЕЗУЛЬТАТ"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when (status) {
                                MatchStatus.RESULT_SUBMITTED -> DcAmber
                                MatchStatus.DISPUTED -> DcRed
                                else -> DcAmber
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "«${proposedWinner?.name ?: "Команда"}» ${match.proposedScoreA} : ${match.proposedScoreB} (отправила: ${submittedByTeam?.name ?: "команда"})",
                            style = MaterialTheme.typography.titleSmall,
                            color = DcText
                        )
                        val submittedMaps = MapScoresCodec.decode(match.mapResults)
                        if (submittedMaps.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            MapScoresBlock(submittedMaps, teamA, teamB)
                        }
                        if (match.resultComment.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Комментарий: ${match.resultComment}", style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                        }
                        if (match.screenshotPath.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Скриншот прикреплён.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                        }
                        Spacer(Modifier.height(10.dp))
                        when {
                            status == MatchStatus.RESULT_SUBMITTED && confirmTeamId != null -> {
                                Text(
                                    text = "Подтвердите результат, если он верный, или оспорьте его. Только подтверждение продвигает команду дальше.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DcTextMute
                                )
                                Spacer(Modifier.height(8.dp))
                                DcPrimaryButton(
                                    text = "Подтвердить результат",
                                    icon = Icons.Rounded.CheckCircle,
                                    onClick = { onConfirm(confirmTeamId) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                DcSecondaryButton(
                                    text = "Оспорить результат",
                                    icon = Icons.Rounded.Warning,
                                    onClick = onDispute,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            status == MatchStatus.RESULT_SUBMITTED -> Text(
                                "Ожидает подтверждения или возражения соперника.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcAmber
                            )
                            status == MatchStatus.DISPUTED -> Text(
                                "Соперник оспорил результат. Ожидается решение администратора; команда не продвигается до решения.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcRed
                            )
                            status == MatchStatus.ADMIN_REVIEW -> Text(
                                "Результат проверяет администратор. Команда не продвигается до решения администратора.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcAmber
                            )
                        }
                    } else if (status == MatchStatus.AWAITING_RESULT) {
                        Text(
                            text = "Матч завершён. Одна из команд отправляет результат: победителя, счёт${if (format != VetoFormat.BO1) ", результат каждой карты" else ""}, при необходимости скриншот и комментарий.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextDim
                        )
                        Spacer(Modifier.height(10.dp))
                        DcPrimaryButton(
                            text = "Отправить результат",
                            onClick = onOpenForm,
                            enabled = canActA || canActB,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!(canActA || canActB)) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Отправить результат могут командиры команд матча.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextMute
                            )
                        }
                    } else {
                        Text(
                            text = if (mapIds.isEmpty()) "Результат станет доступен после завершения матча." else
                                "Результат можно отправить после того, как команды отметят «Матч завершён».",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapScoresBlock(scores: List<MapScore>, teamA: TeamEntity?, teamB: TeamEntity?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DcSurfaceTop)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        scores.forEach { score ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = MapPool.name(score.mapId),
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${teamA?.tag ?: "A"} ${score.scoreA} : ${score.scoreB} ${teamB?.tag ?: "B"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = DcText
                )
            }
        }
    }
}

@Composable
private fun ResultFormDialog(
    match: BracketMatchEntity,
    teamA: TeamEntity?,
    teamB: TeamEntity?,
    format: VetoFormat,
    maps: List<String>,
    actingTeams: List<Long>,
    onDismiss: () -> Unit,
    onSubmit: (Long, Long, Int, Int, List<MapScore>, String, String?) -> Unit
) {
    val winScore = when (format) {
        VetoFormat.BO1 -> 13
        VetoFormat.BO3 -> 2
        VetoFormat.BO5 -> 3
    }
    val aId = match.teamAId ?: 0L
    val bId = match.teamBId ?: 0L
    var submittedBy by remember { mutableStateOf(actingTeams.firstOrNull() ?: aId) }
    var winnerId by remember { mutableStateOf(aId) }
    var scoreA by remember { mutableStateOf(winScore.toString()) }
    var scoreB by remember { mutableStateOf("0") }
    val mapScoreA = remember { mutableStateListOf<String>().apply { repeat(maps.size) { add("13") } } }
    val mapScoreB = remember { mutableStateListOf<String>().apply { repeat(maps.size) { add("0") } } }
    var comment by remember { mutableStateOf("") }
    var screenshotUri by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) screenshotUri = uri.toString()
    }
    val needMapScores = format != VetoFormat.BO1

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Отправить результат", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (actingTeams.size > 1) {
                    Text("От имени команды", style = MaterialTheme.typography.titleSmall, color = DcText)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DcChip(
                            text = teamA?.name ?: "Команда A",
                            selected = submittedBy == aId,
                            onClick = { submittedBy = aId },
                            modifier = Modifier.weight(1f)
                        )
                        DcChip(
                            text = teamB?.name ?: "Команда B",
                            selected = submittedBy == bId,
                            onClick = { submittedBy = bId },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Text("Победившая команда", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DcChip(
                        text = teamA?.name ?: "Команда A",
                        selected = winnerId == aId,
                        onClick = {
                            winnerId = aId
                            scoreA = winScore.toString(); scoreB = "0"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DcChip(
                        text = teamB?.name ?: "Команда B",
                        selected = winnerId == bId,
                        onClick = {
                            winnerId = bId
                            scoreA = "0"; scoreB = winScore.toString()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("Счёт серии (карты)", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DcTextField(
                        value = scoreA,
                        onValueChange = { scoreA = it.filter(Char::isDigit).take(2) },
                        label = "Счёт ${teamA?.tag ?: "A"}",
                        modifier = Modifier.weight(1f)
                    )
                    DcTextField(
                        value = scoreB,
                        onValueChange = { scoreB = it.filter(Char::isDigit).take(2) },
                        label = "Счёт ${teamB?.tag ?: "B"}",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (needMapScores && maps.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Результат каждой карты", style = MaterialTheme.typography.titleSmall, color = DcText)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Карты: ${maps.joinToString(", ") { MapPool.name(it) }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                    maps.forEachIndexed { index, mapId ->
                        Spacer(Modifier.height(6.dp))
                        Text(MapPool.name(mapId), style = MaterialTheme.typography.labelMedium, color = DcTextDim)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DcTextField(
                                value = mapScoreA.getOrElse(index) { "0" },
                                onValueChange = { if (index < mapScoreA.size) mapScoreA[index] = it.filter(Char::isDigit).take(2) },
                                label = "Счёт ${teamA?.tag ?: "A"}",
                                modifier = Modifier.weight(1f)
                            )
                            DcTextField(
                                value = mapScoreB.getOrElse(index) { "0" },
                                onValueChange = { if (index < mapScoreB.size) mapScoreB[index] = it.filter(Char::isDigit).take(2) },
                                label = "Счёт ${teamB?.tag ?: "B"}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                DcSecondaryButton(
                    text = if (screenshotUri != null) "Скриншот выбран • заменить" else "Прикрепить скриншот результата",
                    onClick = { picker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = comment,
                    onValueChange = { comment = it.take(400) },
                    label = "Комментарий (необязательно)",
                    singleLine = false,
                    minLines = 2
                )
                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = DcRed)
                }
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Отправить",
                onClick = {
                    val a = scoreA.toIntOrNull()
                    val b = scoreB.toIntOrNull()
                    if (a == null || b == null) {
                        error = "Укажите счёт цифрами"
                        return@DcPrimaryButton
                    }
                    val winnerScore = if (winnerId == aId) a else b
                    val loserScore = if (winnerId == aId) b else a
                    if (winnerScore <= loserScore) {
                        error = "Счёт победителя должен быть больше счёта соперника"
                        return@DcPrimaryButton
                    }
                    val scores = mutableListOf<MapScore>()
                    if (needMapScores) {
                        if (maps.isEmpty()) {
                            error = "Сначала завершите Ban/Pick карт"
                            return@DcPrimaryButton
                        }
                        for (i in maps.indices) {
                            val ma = mapScoreA.getOrNull(i)?.toIntOrNull()
                            val mb = mapScoreB.getOrNull(i)?.toIntOrNull()
                            if (ma == null || mb == null || ma < 0 || mb < 0) {
                                error = "Укажите корректный счёт каждой карты"
                                return@DcPrimaryButton
                            }
                            if (ma == mb) {
                                error = "Счёт карты ${MapPool.name(maps[i])} не может быть ничейным"
                                return@DcPrimaryButton
                            }
                            scores += MapScore(maps[i], ma, mb)
                        }
                    } else if (maps.isNotEmpty()) {
                        scores += MapScore(maps.first(), a, b)
                    }
                    onSubmit(submittedBy, winnerId, a, b, scores, comment, screenshotUri)
                }
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}

@Composable
private fun DisputeDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Оспорить результат", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Матч перейдёт в статус «Спорный результат» и будет передан администратору. Команда не продвинется дальше до решения администратора.",
                    style = MaterialTheme.typography.bodySmall, color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = reason,
                    onValueChange = { reason = it.take(400) },
                    label = "Причина возражения",
                    placeholder = "Например, неверный счёт одной из карт",
                    singleLine = false,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Оспорить",
                onClick = { onConfirm(reason.ifBlank { "Соперник не согласен с результатом" }) }
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}

@Composable
private fun TicketDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Обращение к администратору", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Опишите проблему: неявка соперника, спор о времени, нарушение правил или техническая ошибка.",
                    style = MaterialTheme.typography.bodySmall, color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = text,
                    onValueChange = { text = it.take(500) },
                    label = "Текст обращения",
                    singleLine = false,
                    minLines = 3
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Отправить",
                onClick = { if (text.isNotBlank()) onConfirm(text) },
                enabled = text.isNotBlank()
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}
