package com.duelcove.app.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.data.AdminLogEntry
import com.duelcove.app.data.AdminUserInfo
import com.duelcove.app.data.DuelcoveRepository
import com.duelcove.app.data.db.AdminTicketEntity
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.ParticipantEntity
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.domain.BracketEngine
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.MatchStatus
import com.duelcove.app.domain.ParticipantStatus
import com.duelcove.app.domain.TicketStatus
import com.duelcove.app.domain.TournamentStage
import com.duelcove.app.domain.TournamentStatus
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
import com.duelcove.app.ui.StatusChip
import com.duelcove.app.ui.SyncNote
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.matchesOf
import com.duelcove.app.ui.participantsOf
import com.duelcove.app.ui.teamById
import com.duelcove.app.ui.ticketsOfTournament
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun AdminScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    if (!state.isAdmin) {
        Column(Modifier.fillMaxSize()) {
            DcHeader(title = "Административная панель", onBack = { nav.popBackStack() })
            EmptyState(
                icon = Icons.Rounded.AdminPanelSettings,
                title = "Доступ только для администратора",
                text = "Обычный игрок не может управлять турнирами и результатами чужих матчей. В онлайн-режиме права владельца подтверждает сервер; вход выполняется на отдельном экране DUELCOVE ADMIN."
            )
        }
        return
    }

    val tournaments = state.snapshot.tournaments.sortedByDescending { it.startAt }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    val selected = tournaments.firstOrNull { it.id == selectedId }
        ?: tournaments.firstOrNull { TournamentStatus.parse(it.status) != TournamentStatus.FINISHED }
        ?: tournaments.firstOrNull()

    var settingsTarget by remember { mutableStateOf<TournamentEntity?>(null) }
    var techWinTarget by remember { mutableStateOf<BracketMatchEntity?>(null) }
    var rescheduleTarget by remember { mutableStateOf<BracketMatchEntity?>(null) }
    var replayTarget by remember { mutableStateOf<BracketMatchEntity?>(null) }
    var excludeTarget by remember { mutableStateOf<ParticipantEntity?>(null) }
    var ticketTarget by remember { mutableStateOf<AdminTicketEntity?>(null) }
    var pauseTarget by remember { mutableStateOf<TournamentEntity?>(null) }
    var blockTarget by remember { mutableStateOf<AdminUserInfo?>(null) }
    var userSearch by remember { mutableStateOf("") }
    var ticketFilter by remember { mutableStateOf("OPEN") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        item {
            DcHeader(
                title = "DUELCOVE ADMIN",
                subtitle = if (state.adminName.isNotBlank()) "Владелец: ${state.adminName}" else "Панель владельца проекта",
                onBack = { if (state.adminSessionActive) viewModel.logoutAdmin() else nav.popBackStack() },
                actions = {
                    androidx.compose.material3.IconButton(onClick = { viewModel.refreshOnline() }) {
                        Icon(Icons.Rounded.DateRange, contentDescription = "Обновить", tint = DcRed)
                    }
                    if (state.adminSessionActive) {
                        DcChip(text = "Выйти", selected = false, onClick = { viewModel.logoutAdmin() })
                    }
                }
            )
        }
        item {
            SyncNote(
                online = state.snapshot.online,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        // ------------------------------------------------------ Главная панель (сводка)
        item { AdminDashboard(state) }

        // ------------------------------------------------------ Пользователи
        item { SectionHeader(title = "Пользователи (${state.adminUsers.size})") }
        if (state.adminUsers.isEmpty()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (state.onlineConfigured) "Зарегистрированных пользователей пока нет."
                        else "Управление пользователями доступно в онлайн-режиме (Supabase).",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }
        } else {
            item {
                DcTextField(
                    value = userSearch,
                    onValueChange = { userSearch = it },
                    label = "Поиск по нику или игровому ID",
                    placeholder = "Например, ShadowFox или 123456",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }
            val query = userSearch.trim().lowercase()
            val filteredUsers = state.adminUsers.filter {
                query.isEmpty() || it.nickname.lowercase().contains(query) || it.playerId.lowercase().contains(query)
            }
            if (filteredUsers.isEmpty()) {
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Text("Пользователи не найдены.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                    }
                }
            } else {
                items(filteredUsers, key = { "adm-user-${it.userId}" }) { user ->
                    AdminUserCard(
                        user = user,
                        onBlock = { blockTarget = user },
                        onUnblock = { viewModel.adminUnblockUser(user.userId) }
                    )
                }
            }
        }

        // ------------------------------------------------------ Журнал действий
        item { SectionHeader(title = "Журнал действий (${state.adminLog.size})") }
        if (state.adminLog.isEmpty()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (state.onlineConfigured) "Административных действий пока нет."
                        else "Журнал действий ведётся в онлайн-режиме на сервере.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }
        } else {
            items(state.adminLog.take(80), key = { "adm-log-${it.id}" }) { entry ->
                AdminLogCard(entry)
            }
        }

        // ------------------------------------------------------ Все обращения и жалобы
        val allTickets = state.snapshot.tickets.sortedByDescending { it.createdAt }
        val shownTickets = when (ticketFilter) {
            "OPEN" -> allTickets.filter { it.status == TicketStatus.OPEN.name }
            "RESOLVED" -> allTickets.filter { it.status == TicketStatus.RESOLVED.name }
            else -> allTickets
        }
        item { SectionHeader(title = "Обращения и жалобы (всего: ${allTickets.size})") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("OPEN" to "Новые и открытые", "RESOLVED" to "Закрытые", "ALL" to "Все")) { (key, label) ->
                    DcChip(text = label, selected = ticketFilter == key, onClick = { ticketFilter = key })
                }
            }
        }
        if (shownTickets.isEmpty()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text("Обращений нет.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                }
            }
        } else {
            items(shownTickets, key = { "adm-all-ticket-${it.id}" }) { ticket ->
                val open = ticket.status == TicketStatus.OPEN.name
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 3.dp),
                    contentPadding = 12.dp,
                    borderColor = if (open) DcAmber.copy(alpha = 0.5f) else com.duelcove.app.ui.theme.DcStroke
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = (if (open) "Новое / открытое" else "Закрыто") +
                                    (if (ticket.matchId.isNotBlank()) " • матч ${ticket.matchId}" else " • общее обращение"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (open) DcAmber else DcTextMute
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(ticket.text, style = MaterialTheme.typography.bodySmall, color = DcText)
                            Text(
                                text = "От: ${ticket.createdByName.ifBlank { "—" }} • ${DateFormat.dateTime(ticket.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextMute
                            )
                            if (!open && ticket.adminReply.isNotBlank()) {
                                Text("Ответ: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = DcGreen)
                            }
                        }
                        if (open) {
                            Spacer(Modifier.width(8.dp))
                            DcChip(text = "Ответить", selected = true, onClick = { ticketTarget = ticket })
                        }
                    }
                }
            }
        }

        if (selected == null) {
            item {
                EmptyState(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "Турниров нет",
                    text = "Создайте турнир в разделе «Турниры», чтобы управлять им здесь."
                )
            }
            return@LazyColumn
        }

        item {
            SectionHeader(title = "Турнир")
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tournaments, key = { it.id }) { t ->
                    DcChip(
                        text = t.title,
                        selected = selected.id == t.id,
                        onClick = { selectedId = t.id }
                    )
                }
            }
        }
        item {
            AdminTournamentCard(
                tournament = selected,
                state = state,
                viewModel = viewModel,
                nav = nav,
                onEditSettings = { settingsTarget = selected },
                onPause = { pauseTarget = selected }
            )
        }

        // ------------------------------------------------------ Все команды турнира
        val participants = state.participantsOf(selected.id)
        item { SectionHeader(title = "Команды турнира (${participants.size})") }
        if (participants.isEmpty()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text("Зарегистрированных команд пока нет.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                }
            }
        } else {
            items(participants, key = { "adm-part-${it.id}" }) { p ->
                val status = ParticipantStatus.parse(p.status)
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 3.dp),
                    contentPadding = 10.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TeamEmblem(emblem = p.emblem, tag = p.tag, size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleSmall, color = DcText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${status.label}${if (p.qualifiedVia == "WILDCARD") " (место организатора)" else ""} • капитан ${p.captainName.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextMute,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (status != ParticipantStatus.DISQUALIFIED && status != ParticipantStatus.CHAMPION &&
                            TournamentStatus.parse(selected.status) != TournamentStatus.FINISHED
                        ) {
                            DcChip(text = "Исключить", selected = false, onClick = { excludeTarget = p })
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------ Матчи и матч-комнаты
        val allMatches = state.matchesOf(selected.id)
        item { SectionHeader(title = "Матчи и матч-комнаты (${allMatches.size})") }
        if (allMatches.isEmpty()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        "Матчи появятся после запуска квалификации или основного турнира.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }
        } else {
            items(allMatches, key = { "adm-match-${it.matchId}" }) { m ->
                AdminMatchCard(
                    tournament = selected,
                    match = m,
                    state = state,
                    nav = nav,
                    viewModel = viewModel,
                    onTechWin = { techWinTarget = m },
                    onReschedule = { rescheduleTarget = m },
                    onReplay = { replayTarget = m }
                )
            }
        }

        // ------------------------------------------------------ Обращения
        val tickets = state.ticketsOfTournament(selected.id)
        val openTickets = tickets.count { it.status == TicketStatus.OPEN.name }
        item { SectionHeader(title = "Обращения к администратору (открытых: $openTickets)") }
        if (tickets.isEmpty()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text("Обращений нет.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                }
            }
        } else {
            items(tickets, key = { "adm-ticket-${it.id}" }) { ticket ->
                val open = ticket.status == TicketStatus.OPEN.name
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 3.dp),
                    contentPadding = 12.dp,
                    borderColor = if (open) DcAmber.copy(alpha = 0.5f) else com.duelcove.app.ui.theme.DcStroke
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Открыто" + if (ticket.matchId.isNotBlank()) " • матч ${ticket.matchId}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (open) DcAmber else DcTextMute
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(ticket.text, style = MaterialTheme.typography.bodySmall, color = DcText)
                            Text(
                                text = "От: ${ticket.createdByName.ifBlank { "—" }} • ${DateFormat.dateTime(ticket.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextMute
                            )
                            if (!open && ticket.adminReply.isNotBlank()) {
                                Text("Ответ: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = DcGreen)
                            }
                        }
                        if (open) {
                            Spacer(Modifier.width(8.dp))
                            DcChip(text = "Ответить", selected = true, onClick = { ticketTarget = ticket })
                        }
                    }
                }
            }
        }
    }

    val settings = settingsTarget
    if (settings != null) {
        TournamentSettingsDialog(
            title = "Настройки турнира",
            initial = settings.toSettingsInput(),
            isEdit = true,
            confirmLabel = "Сохранить",
            onDismiss = { settingsTarget = null },
            onConfirm = { input ->
                viewModel.updateTournamentSettings(
                    tournamentId = settings.id,
                    title = input.title,
                    description = input.description,
                    qualificationDays = input.qualificationDays,
                    qualifierCount = input.qualifierCount,
                    matchFormat = input.matchFormat,
                    mapPool = input.mapPool,
                    resultRule = input.resultRule,
                    resultRulesText = input.resultRulesText
                )
                settingsTarget = null
            }
        )
    }

    val tech = techWinTarget
    if (tech != null) {
        val teamA = state.teamById(tech.teamAId)
        val teamB = state.teamById(tech.teamBId)
        TechWinDialog(
            teamAId = tech.teamAId ?: 0,
            teamBId = tech.teamBId ?: 0,
            teamAName = teamA?.name ?: "Команда A",
            teamBName = teamB?.name ?: "Команда B",
            onDismiss = { techWinTarget = null },
            onConfirm = { winnerId, reason ->
                viewModel.adminMatchAction(tech.matchId, DuelcoveRepository.AdminMatchAction.TECH_WIN, winnerTeamId = winnerId, reason = reason)
                techWinTarget = null
            }
        )
    }

    val reschedule = rescheduleTarget
    if (reschedule != null) {
        DateTimePickerDialog(
            title = "Перенос матча",
            initialMillis = if (reschedule.scheduledAt > 0) reschedule.scheduledAt else System.currentTimeMillis() + 60L * 60L * 1000L,
            confirmLabel = "Перенести",
            onDismiss = { rescheduleTarget = null },
            onConfirm = { time ->
                viewModel.adminMatchAction(reschedule.matchId, DuelcoveRepository.AdminMatchAction.RESCHEDULE, scheduledAt = time)
                rescheduleTarget = null
            }
        )
    }

    val replay = replayTarget
    if (replay != null) {
        ReasonDialog(
            title = "Назначить переигровку",
            description = "Матч будет возвращён в игру: результат, готовность, лобби и Ban/Pick сбросятся. Если матч в квалификации с истёкшим сроком, срок продлевается на 24 часа.",
            confirmLabel = "Назначить переигровку",
            onDismiss = { replayTarget = null },
            onConfirm = { reason ->
                viewModel.adminMatchAction(replay.matchId, DuelcoveRepository.AdminMatchAction.REPLAY, reason = reason)
                replayTarget = null
            }
        )
    }

    val exclude = excludeTarget
    if (exclude != null) {
        ReasonDialog(
            title = "Исключить команду",
            description = "Команда «${exclude.name}» будет исключена из турнира. В незавершённых матчах сопернику присуждается техническая победа.",
            confirmLabel = "Исключить",
            onDismiss = { excludeTarget = null },
            onConfirm = { reason ->
                selected?.id?.let { viewModel.excludeTeam(it, exclude.id, reason) }
                excludeTarget = null
            }
        )
    }

    val ticket = ticketTarget
    if (ticket != null) {
        TicketReplyDialog(
            ticket = ticket,
            onDismiss = { ticketTarget = null },
            onConfirm = { reply ->
                viewModel.resolveTicket(ticket.id, reply)
                ticketTarget = null
            }
        )
    }

    val pause = pauseTarget
    if (pause != null) {
        if (pause.isPaused) {
            viewModel.adminSetPaused(pause.id, false, "")
            pauseTarget = null
        } else {
            ReasonDialog(
                title = "Приостановить турнир",
                description = "Турнир «${pause.title}» будет приостановлен: регистрация, готовность, Ban/Pick и старт матчей временно блокируются. Возобновить можно в любой момент.",
                confirmLabel = "Приостановить",
                onDismiss = { pauseTarget = null },
                onConfirm = { reason ->
                    viewModel.adminSetPaused(pause.id, true, reason)
                    pauseTarget = null
                }
            )
        }
    }

    val block = blockTarget
    if (block != null) {
        BlockUserDialog(
            user = block,
            onDismiss = { blockTarget = null },
            onConfirm = { reason ->
                viewModel.adminBlockUser(block.userId, reason)
                blockTarget = null
            }
        )
    }
}

@Composable
private fun AdminDashboard(state: MainUiState) {
    val tournaments = state.snapshot.tournaments
    val activeTournaments = tournaments.count {
        val s = TournamentStatus.parse(it.status)
        s == TournamentStatus.QUALIFICATION || s == TournamentStatus.MAIN ||
            s == TournamentStatus.QUALIFICATION_FINISHED || s == TournamentStatus.REG_OPEN
    }
    val finishedMatches = state.snapshot.bracketMatches.count { it.finished }
    val pendingResults = state.snapshot.bracketMatches.count {
        val s = MatchStatus.parse(it.status)
        s == MatchStatus.RESULT_SUBMITTED || s == MatchStatus.DISPUTED || s == MatchStatus.ADMIN_REVIEW
    }
    val newTickets = state.snapshot.tickets.count { it.status == TicketStatus.OPEN.name }
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        borderColor = DcRed.copy(alpha = 0.35f)
    ) {
        Text("Главная панель", style = MaterialTheme.typography.titleMedium, color = DcText)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminStat("Пользователи", if (state.onlineConfigured) state.adminUsers.size.toString() else "—", Modifier.weight(1f))
            AdminStat("Команды", state.snapshot.teams.size.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminStat("Турниры", tournaments.size.toString(), Modifier.weight(1f))
            AdminStat("Активные", activeTournaments.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminStat("Завершённые матчи", finishedMatches.toString(), Modifier.weight(1f))
            AdminStat("Ждут подтверждения", pendingResults.toString(), Modifier.weight(1f), accent = DcAmber)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminStat("Новые обращения", newTickets.toString(), Modifier.weight(1f), accent = DcAmber)
            AdminStat("Закрытые обращения", state.snapshot.tickets.count { it.status == TicketStatus.RESOLVED.name }.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun AdminStat(label: String, value: String, modifier: Modifier = Modifier, accent: androidx.compose.ui.graphics.Color = DcText) {
    Column(
        modifier = modifier
            .background(DcSurfaceHigh, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
        Text(label, style = MaterialTheme.typography.bodySmall, color = DcTextMute, maxLines = 2)
    }
}

@Composable
private fun AdminUserCard(user: AdminUserInfo, onBlock: () -> Unit, onUnblock: () -> Unit) {
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 3.dp),
        contentPadding = 12.dp,
        borderColor = if (user.isBlocked) DcRed.copy(alpha = 0.5f) else com.duelcove.app.ui.theme.DcStroke
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(user.nickname, style = MaterialTheme.typography.titleSmall, color = DcText)
                Text(
                    "ID игрока: ${user.playerId} • регистрация ${DateFormat.numericDate(user.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                if (user.teams.isNotEmpty()) {
                    Text(
                        "Команды: " + user.teams.joinToString(", ") { "${it.name} (${it.wins}/${it.matches})" },
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                } else {
                    Text("Без команды", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                }
                if (user.isBlocked) {
                    Text(
                        "Заблокирован: ${user.blockedReason.ifBlank { "нарушение правил" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DcRed
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (user.isBlocked) {
                DcChip(text = "Разблокировать", selected = false, onClick = onUnblock)
            } else {
                DcChip(text = "Заблокировать", selected = false, onClick = onBlock)
            }
        }
    }
}

@Composable
private fun AdminLogCard(entry: AdminLogEntry) {
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp),
        contentPadding = 10.dp
    ) {
        Text(
            "${DateFormat.dateTime(entry.createdAt)} • ${entry.adminName.ifBlank { "Администратор" }}",
            style = MaterialTheme.typography.labelSmall,
            color = DcTextMute
        )
        Text(
            "${entry.actionType}${if (entry.objectType.isNotBlank()) " • ${entry.objectType} ${entry.objectId}" else ""}",
            style = MaterialTheme.typography.labelMedium,
            color = DcRed
        )
        if (entry.details.isNotBlank()) {
            Text(entry.details, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
        }
    }
}

@Composable
private fun BlockUserDialog(user: AdminUserInfo, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Заблокировать пользователя", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Пользователь «${user.nickname}» (ID ${user.playerId}) не сможет входить в аккаунт и участвовать в турнирах до снятия блокировки.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = reason,
                    onValueChange = { reason = it.take(300) },
                    label = "Причина блокировки (обязательно)",
                    singleLine = false,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Заблокировать",
                enabled = reason.trim().length >= 3,
                onClick = { onConfirm(reason.trim()) }
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}

@Composable
private fun AdminTournamentCard(
    tournament: TournamentEntity,
    state: MainUiState,
    viewModel: MainViewModel,
    nav: NavHostController,
    onEditSettings: () -> Unit,
    onPause: () -> Unit
) {
    val status = TournamentStatus.parse(tournament.status)
    val participants = state.participantsOf(tournament.id)
    val qualMatches = state.matchesOf(tournament.id, TournamentStage.QUALIFICATION)
    val mainMatches = state.matchesOf(tournament.id, TournamentStage.MAIN)
    val hasQualification = tournament.qualifierCount in 1 until tournament.maxTeams
    val qualifierPool = participants.count { it.status == ParticipantStatus.IN_QUALIFICATION.name }
    val qualified = participants.count { ParticipantStatus.parse(it.status) == ParticipantStatus.QUALIFIED }

    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        borderColor = DcRed.copy(alpha = 0.35f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tournament.title, style = MaterialTheme.typography.titleMedium, color = DcText, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            StatusChip(status)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Команд: ${participants.size} / ${tournament.maxTeams * 2} • в квалификации: $qualifierPool • прошли: $qualified",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim
        )
        if (tournament.isPaused) {
            Text(
                text = "Турнир приостановлен администратором" + if (tournament.pausedReason.isNotBlank()) ": ${tournament.pausedReason}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = DcAmber
            )
        }
        if (status == TournamentStatus.QUALIFICATION && tournament.qualificationEndsAt > 0) {
            Text(
                text = "Срок квалификации: ${DateFormat.dateTime(tournament.qualificationEndsAt)} (${DateFormat.timeUntil(tournament.qualificationEndsAt)})",
                style = MaterialTheme.typography.bodySmall,
                color = DcAmber
            )
        }
        Spacer(Modifier.height(10.dp))
        when (status) {
            TournamentStatus.DRAFT -> {
                DcSecondaryButton(text = "Настройки турнира", onClick = onEditSettings, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                DcPrimaryButton(
                    text = "Запустить регистрацию",
                    onClick = { viewModel.startRegistration(tournament.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            TournamentStatus.REG_OPEN -> {
                DcSecondaryButton(text = "Настройки (срок, формат, карты)", onClick = onEditSettings, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                DcPrimaryButton(
                    text = if (hasQualification && qualifierPool > tournament.qualifierCount) "Запустить квалификацию" else "Сформировать основной турнир",
                    onClick = { viewModel.startTournament(tournament.id) },
                    enabled = participants.size >= 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Регистрация открыта. Срок квалификации и настройки можно менять до её запуска.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
            TournamentStatus.QUALIFICATION -> {
                val firstRound = qualMatches.count { it.round == 1 }
                val target = BracketEngine.qualifierFinalRound(firstRound * 2, tournament.qualifierCount)
                val canFinish = target != null && qualMatches.filter { it.round == target }.let { it.isNotEmpty() && it.all { m -> m.finished } }
                DcPrimaryButton(
                    text = "Завершить квалификацию",
                    onClick = { viewModel.finishQualification(tournament.id) },
                    enabled = canFinish,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (canFinish) "Все матчи целевого раунда завершены — можно зафиксировать прошедших."
                    else "Незавершённые матчи решайте ниже: техническая победа, переигровка или перенос. Просроченные матчи получают статус «Не сыгран».",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
            TournamentStatus.QUALIFICATION_FINISHED -> {
                DcPrimaryButton(
                    text = "Запустить основной турнир",
                    onClick = { viewModel.startMain(tournament.id) },
                    enabled = qualified >= 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Проверьте список прошедших команд. В основной турнир попадают только квалифицированные команды и места организатора.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
            TournamentStatus.MAIN -> {
                val finalRound = mainMatches.maxOfOrNull { it.round } ?: 0
                val finalMatch = mainMatches.firstOrNull { it.round == finalRound && it.slot == 0 }
                val canFinish = finalMatch?.finished == true && finalMatch.winnerId != null
                DcPrimaryButton(
                    text = "Завершить турнир",
                    onClick = { viewModel.finishTournament(tournament.id) },
                    enabled = canFinish,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            TournamentStatus.FINISHED -> {
                Text("Турнир завершён. История матчей и матч-комнаты доступны для просмотра.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
            }
        }
        if (status != TournamentStatus.DRAFT && status != TournamentStatus.FINISHED) {
            Spacer(Modifier.height(8.dp))
            DcSecondaryButton(
                text = if (tournament.isPaused) "Возобновить турнир" else "Приостановить турнир",
                onClick = onPause,
                contentColor = if (tournament.isPaused) DcGreen else DcAmber,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(8.dp))
        DcSecondaryButton(
            text = "Открыть страницу турнира",
            onClick = { nav.navigate("tournament/${tournament.id}") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AdminMatchCard(
    tournament: TournamentEntity,
    match: BracketMatchEntity,
    state: MainUiState,
    nav: NavHostController,
    viewModel: MainViewModel,
    onTechWin: () -> Unit,
    onReschedule: () -> Unit,
    onReplay: () -> Unit
) {
    val teamA = state.teamById(match.teamAId)
    val teamB = state.teamById(match.teamBId)
    val status = MatchStatus.parse(match.status)
    val stage = TournamentStage.parse(match.stage)
    val thatStageMatches = state.matchesOf(tournament.id, stage)
    val totalRounds = thatStageMatches.maxOfOrNull { it.round } ?: match.round
    val canReplay = BracketEngine.canReplay(thatStageMatches.map { it.toModelForReplay() }, match.matchId) &&
        match.teamAId != null && match.teamBId != null
    val hasProposal = match.proposedWinnerId != 0L
    val reviewable = status == MatchStatus.RESULT_SUBMITTED || status == MatchStatus.DISPUTED || status == MatchStatus.ADMIN_REVIEW
    val active = match.teamAId != null && match.teamBId != null && !match.finished && status != MatchStatus.NOT_PLAYED

    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 3.dp),
        contentPadding = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${stage.label} • ${BracketEngine.roundTitle(match.round, totalRounds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DcTextMute
                )
                Text(
                    text = "${teamA?.name ?: "Ожидается"} — ${teamB?.name ?: "Ожидается"}",
                    style = MaterialTheme.typography.titleSmall,
                    color = DcText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val resultLine = when {
                    match.finished -> "${match.scoreA} : ${match.scoreB} • победитель: ${state.teamById(match.winnerId)?.name ?: "—"}${if (match.techWin) " (тех.)" else ""}"
                    match.proposedWinnerId != 0L -> "Отправлено: ${state.teamById(match.proposedWinnerId)?.name ?: "—"} ${match.proposedScoreA} : ${match.proposedScoreB}"
                    else -> ""
                }
                if (resultLine.isNotBlank()) {
                    Text(resultLine, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                }
            }
            MatchStatusChip(status)
        }
        if (active || match.finished || status == MatchStatus.NOT_PLAYED) {
            Spacer(Modifier.height(8.dp))
            val actions = mutableListOf<Pair<String, () -> Unit>>()
            if (reviewable && hasProposal && !match.finished) {
                actions += "Подтвердить результат" to {
                    viewModel.adminMatchAction(match.matchId, DuelcoveRepository.AdminMatchAction.CONFIRM_PROPOSED)
                }
                actions += "Отменить результат" to {
                    viewModel.adminMatchAction(match.matchId, DuelcoveRepository.AdminMatchAction.CANCEL_RESULT)
                }
            }
            if (!match.finished && match.teamAId != null && match.teamBId != null) {
                actions += "Техническая победа" to onTechWin
                actions += "Перенести матч" to onReschedule
            }
            if (canReplay) {
                actions += "Переигровка" to onReplay
            }
            actions += "Матч-комната" to {
                nav.navigate("match/${tournament.id}/${android.net.Uri.encode(match.matchId)}")
            }
            actions.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { (label, onClick) ->
                        DcSecondaryButton(
                            text = label,
                            onClick = onClick,
                            modifier = Modifier.weight(1f),
                            contentColor = if (label.contains("Подтвердить")) DcGreen else DcText
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

private fun BracketMatchEntity.toModelForReplay(): com.duelcove.app.domain.BracketMatch =
    com.duelcove.app.domain.BracketMatch(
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

@Composable
private fun TechWinDialog(
    teamAId: Long,
    teamBId: Long,
    teamAName: String,
    teamBName: String,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    var winnerId by remember { mutableStateOf(teamAId) }
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Техническая победа", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Кому присудить техническую победу?", style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DcChip(text = teamAName, selected = winnerId == teamAId, onClick = { winnerId = teamAId }, modifier = Modifier.weight(1f))
                    DcChip(text = teamBName, selected = winnerId == teamBId, onClick = { winnerId = teamBId }, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = reason,
                    onValueChange = { reason = it.take(400) },
                    label = "Причина (обязательно)",
                    placeholder = "Неявка, нарушение правил, решение организатора",
                    singleLine = false,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Присудить победу",
                onClick = { onConfirm(winnerId, reason.ifBlank { "Решение администратора" }) },
                enabled = winnerId != 0L
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}

@Composable
private fun ReasonDialog(
    title: String,
    description: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = reason,
                    onValueChange = { reason = it.take(400) },
                    label = "Комментарий / причина",
                    singleLine = false,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(text = confirmLabel, onClick = { onConfirm(reason.ifBlank { "Решение администратора" }) })
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}

@Composable
private fun TicketReplyDialog(
    ticket: AdminTicketEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reply by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Ответ на обращение", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Обращение: ${ticket.text}", style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = reply,
                    onValueChange = { reply = it.take(400) },
                    label = "Ответ администратора",
                    singleLine = false,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Закрыть обращение",
                onClick = { onConfirm(reply.ifBlank { "Обращение рассмотрено." }) }
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}
