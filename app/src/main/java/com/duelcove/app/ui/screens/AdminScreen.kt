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
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.duelcove.app.domain.AdminSection
import com.duelcove.app.domain.BracketEngine
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.MatchStatus
import com.duelcove.app.domain.ParticipantStatus
import com.duelcove.app.domain.Statik
import com.duelcove.app.domain.TicketStatus
import com.duelcove.app.domain.TournamentStage
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.ui.BadgeIcon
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
import com.duelcove.app.ui.membersOf
import com.duelcove.app.ui.participantsOf
import com.duelcove.app.ui.supportLastMessage
import com.duelcove.app.ui.supportUnreadFor
import com.duelcove.app.ui.teamById
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcStroke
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
                text = "Обычный игрок не может управлять турнирами, поддержкой и пользователями. В онлайн-режиме права владельца подтверждает сервер; вход выполняется на отдельном экране DUELCOVE ADMIN."
            )
        }
        return
    }

    var section by remember { mutableStateOf(AdminSection.OVERVIEW) }
    var selectedTicketId by remember { mutableStateOf<Long?>(null) }
    var userSearch by remember { mutableStateOf("") }
    var banSearch by remember { mutableStateOf("") }
    var ticketFilter by remember { mutableStateOf("ALL") }
    var badgePlatform by remember { mutableStateOf("YOUTUBE") }
    var badgeStatus by remember { mutableStateOf("RISING") }
    var badgeSubscribers by remember { mutableStateOf("") }

    var selectedTournamentId by remember { mutableStateOf<Long?>(null) }
    var showCreateTournament by remember { mutableStateOf(false) }
    var settingsTarget by remember { mutableStateOf<TournamentEntity?>(null) }
    var cancelTarget by remember { mutableStateOf<TournamentEntity?>(null) }
    var pauseTarget by remember { mutableStateOf<TournamentEntity?>(null) }
    var techWinTarget by remember { mutableStateOf<BracketMatchEntity?>(null) }
    var rescheduleTarget by remember { mutableStateOf<BracketMatchEntity?>(null) }
    var replayTarget by remember { mutableStateOf<BracketMatchEntity?>(null) }
    var excludeTarget by remember { mutableStateOf<ParticipantEntity?>(null) }
    var blockTarget by remember { mutableStateOf<AdminUserInfo?>(null) }
    var showPasswordDialog by remember { mutableStateOf(false) }

    // Открытый чат обращения поддержки.
    val openTicket = selectedTicketId
    if (openTicket != null) {
        SupportChatScreen(
            ticketId = openTicket,
            state = state,
            viewModel = viewModel,
            isAdmin = true,
            onBack = { selectedTicketId = null }
        )
        return
    }

    val tournaments = state.snapshot.tournaments.sortedByDescending { it.startAt }
    val selectedTournament = tournaments.firstOrNull { it.id == selectedTournamentId }
        ?: tournaments.firstOrNull { TournamentStatus.parse(it.status) != TournamentStatus.FINISHED }
        ?: tournaments.firstOrNull()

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
                    IconButton(onClick = { viewModel.refreshOnline() }) {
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
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdminSection.entries) { item ->
                    val label = when (item) {
                        AdminSection.SUPPORT -> if (state.adminSupportUnread > 0) "Обращения (${state.adminSupportUnread})" else item.label
                        AdminSection.BANS -> if (state.blockedUsersCount > 0) "Блокировки (${state.blockedUsersCount})" else item.label
                        else -> item.label
                    }
                    DcChip(text = label, selected = section == item, onClick = { section = item })
                }
            }
        }

        when (section) {
            AdminSection.OVERVIEW -> item {
                AdminDashboard(state = state, onOpen = { section = it })
            }

            AdminSection.TOURNAMENTS -> {
                item {
                    DcPrimaryButton(
                        text = "Создать турнир",
                        onClick = { showCreateTournament = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                }
                if (selectedTournament == null) {
                    item {
                        EmptyState(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "Турниров нет",
                            text = "Создайте турнир 5 на 5. После создания он появится у игроков в разделе «Турниры»."
                        )
                    }
                } else {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(tournaments, key = { "adm-t-${it.id}" }) { t ->
                                DcChip(
                                    text = t.title,
                                    selected = selectedTournament.id == t.id,
                                    onClick = { selectedTournamentId = t.id }
                                )
                            }
                        }
                    }
                    item {
                        AdminTournamentCard(
                            tournament = selectedTournament,
                            state = state,
                            viewModel = viewModel,
                            nav = nav,
                            onEditSettings = { settingsTarget = selectedTournament },
                            onPause = { pauseTarget = selectedTournament },
                            onCancel = { cancelTarget = selectedTournament }
                        )
                    }
                    val participants = state.participantsOf(selectedTournament.id)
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
                                        TournamentStatus.parse(selectedTournament.status) != TournamentStatus.FINISHED &&
                                        TournamentStatus.parse(selectedTournament.status) != TournamentStatus.CANCELLED
                                    ) {
                                        DcChip(text = "Исключить", selected = false, onClick = { excludeTarget = p })
                                    }
                                }
                            }
                        }
                    }
                    val allMatches = state.matchesOf(selectedTournament.id)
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
                                tournament = selectedTournament,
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
                }
            }

            AdminSection.TEAMS -> {
                val allTeams = state.snapshot.teams.sortedWith(
                    compareBy<com.duelcove.app.data.db.TeamEntity> { it.isDeleted }.thenByDescending { it.createdAt }
                )
                item { SectionHeader(title = "Команды (активных: ${state.activeTeams.size})") }
                if (allTeams.isEmpty()) {
                    item {
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        ) {
                            Text("Команд пока нет.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                        }
                    }
                } else {
                    items(allTeams, key = { "adm-team-${it.id}" }) { team ->
                        val members = state.membersOf(team.id)
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            onClick = { if (!team.isDeleted) nav.navigate("team/${team.id}") },
                            borderColor = if (team.isDeleted) DcStroke else DcRed.copy(alpha = 0.25f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TeamEmblem(emblem = team.emblem, tag = team.tag, size = 40.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(team.name, style = MaterialTheme.typography.titleSmall, color = DcText)
                                    Text(
                                        text = "[${team.tag}] • капитан ${team.captainName} • победы ${team.wins}/${team.matches}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DcTextDim
                                    )
                                }
                                if (team.isDeleted) {
                                    Text("АРХИВ", style = MaterialTheme.typography.labelSmall, color = DcTextMute)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (team.isDeleted) "Команда удалена капитаном. История матчей и турниров сохранена."
                                else if (members.isEmpty()) "Состав не загружен."
                                else "Состав (${members.size}): " + members.joinToString(", ") { it.name + if (it.isCaptain) " (капитан)" else "" },
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextMute,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AdminSection.USERS -> {
                item { SectionHeader(title = "Пользователи (${state.adminUsers.size})") }
                item {
                    DcTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        label = "Поиск по STATIK, нику или Standoff 2 ID",
                        placeholder = "STATIK#000001, ShadowFox или 123456",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
                val filtered = filterUsers(state.adminUsers, userSearch)
                if (filtered.isEmpty()) {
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
                    items(filtered, key = { "adm-user-${it.userId}" }) { user ->
                        AdminUserCard(
                            user = user,
                            onBlock = { blockTarget = user },
                            onUnblock = { viewModel.adminUnblockUser(user.userId) }
                        )
                    }
                }
            }

            AdminSection.SUPPORT -> {
                val allTickets = state.snapshot.tickets.sortedByDescending { it.lastMessageAt.coerceAtLeast(it.createdAt) }
                val shown = allTickets.filter { t ->
                    val st = TicketStatus.parse(t.status)
                    when (ticketFilter) {
                        "OPEN" -> st == TicketStatus.OPEN
                        "IN_PROGRESS" -> st == TicketStatus.IN_PROGRESS
                        "CLOSED" -> st == TicketStatus.CLOSED
                        else -> true
                    }
                }
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        borderColor = if (state.adminSupportUnread > 0) DcAmber.copy(alpha = 0.6f) else DcRed.copy(alpha = 0.3f)
                    ) {
                        Text("Обращения пользователей", style = MaterialTheme.typography.titleMedium, color = DcText)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Всего: ${allTickets.size} • Открытых: ${state.openSupportCount} • Непрочитанных сообщений: ${state.adminSupportUnread}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.adminSupportUnread > 0) DcAmber else DcTextDim
                        )
                    }
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(listOf("ALL" to "Все", "OPEN" to "Ожидание", "IN_PROGRESS" to "В работе", "CLOSED" to "Закрыто")) { (key, label) ->
                            DcChip(text = label, selected = ticketFilter == key, onClick = { ticketFilter = key })
                        }
                    }
                }
                if (shown.isEmpty()) {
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
                    items(shown, key = { "adm-ticket-${it.id}" }) { ticket ->
                        val status = TicketStatus.parse(ticket.status)
                        val unread = state.supportUnreadFor(ticket, viewerIsAdmin = true)
                        val last = state.supportLastMessage(ticket)
                        val author = state.adminUsers.firstOrNull { it.userId == ticket.createdByUserId }
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            onClick = { selectedTicketId = ticket.id },
                            borderColor = if (unread > 0) DcAmber.copy(alpha = 0.7f) else DcStroke
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = author?.statikCode?.takeIf { it.isNotBlank() } ?: "STATIK#—",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DcRed
                                    )
                                    Text(
                                        text = "${author?.nickname ?: ticket.createdByName.ifBlank { "Пользователь" }} • ID: ${author?.playerId ?: "—"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DcText
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = ticket.subject.ifBlank { "Обращение №${ticket.id}" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DcText
                                    )
                                    Text(
                                        text = last?.let { (if (it.senderRole == "ADMIN") "Поддержка: " else "Пользователь: ") + it.text } ?: ticket.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DcTextDim,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = "Создано: ${DateFormat.dateTime(ticket.createdAt)} • Последний ответ: ${DateFormat.dateTime(last?.createdAt ?: ticket.updatedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DcTextMute
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    TicketStatusChip(status)
                                    if (unread > 0) {
                                        Spacer(Modifier.height(4.dp))
                                        Text("Непрочитанных: $unread", style = MaterialTheme.typography.labelSmall, color = DcAmber)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminSection.BANS -> {
                item { SectionHeader(title = "Блокировки") }
                item {
                    DcTextField(
                        value = banSearch,
                        onValueChange = { banSearch = it },
                        label = "Найти по STATIK, нику или Standoff 2 ID",
                        placeholder = "STATIK#000002",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
                val banned = filterUsers(state.adminUsers.filter { it.isBlocked }, banSearch)
                val searchResults = if (banSearch.isBlank()) emptyList() else filterUsers(state.adminUsers, banSearch)
                item { Text("Заблокированные (${state.blockedUsersCount})", style = MaterialTheme.typography.titleSmall, color = DcText, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
                if (banned.isEmpty()) {
                    item {
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        ) {
                            Text("Заблокированных пользователей нет.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                        }
                    }
                } else {
                    items(banned, key = { "adm-ban-${it.userId}" }) { user ->
                        AdminUserCard(
                            user = user,
                            showHistory = true,
                            onBlock = { blockTarget = user },
                            onUnblock = { viewModel.adminUnblockUser(user.userId) }
                        )
                    }
                }
                if (banSearch.isNotBlank()) {
                    item { Text("Результаты поиска", style = MaterialTheme.typography.titleSmall, color = DcText, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
                    if (searchResults.isEmpty()) {
                        item {
                            DcCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp)
                            ) {
                                Text("Пользователь не найден.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                            }
                        }
                    } else {
                        items(searchResults, key = { "adm-ban-search-${it.userId}" }) { user ->
                            AdminUserCard(
                                user = user,
                                showHistory = true,
                                onBlock = { blockTarget = user },
                                onUnblock = { viewModel.adminUnblockUser(user.userId) }
                            )
                        }
                    }
                }
            }

            AdminSection.BADGES -> {
                item { SectionHeader(title = "Галочки и статусы") }
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        color = DcSurfaceHigh
                    ) {
                        Text(
                            text = "Управление галочками и статусами пользователей",
                            style = MaterialTheme.typography.titleMedium,
                            color = DcText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Найдите пользователя по STATIK или Standoff 2 ID, чтобы назначить, изменить или снять статус. Все операции проверяются на сервере.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Контент-мейкеры",
                            style = MaterialTheme.typography.titleSmall,
                            color = DcText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Rising Creator (фиолетовая), Verified Creator (красная), Elite Creator (золотая)",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextDim
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Team DUELCOVE",
                            style = MaterialTheme.typography.titleSmall,
                            color = DcText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Moderator (розовая), Tester (зелёная), Creator (синяя)",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextDim
                        )
                    }
                }
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        color = DcSurfaceHigh
                    ) {
                        Text(
                            text = "Поиск пользователя для назначения галочки",
                            style = MaterialTheme.typography.titleSmall,
                            color = DcText
                        )
                        Spacer(Modifier.height(8.dp))
                        DcTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            label = "STATIK или Standoff 2 ID",
                            placeholder = "STATIK#000001 или 1234567890",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        DcSecondaryButton(
                            text = "Найти пользователя",
                            onClick = { viewModel.adminSearchUser(userSearch) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                state.adminFoundUser?.let { found ->
                    item {
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            borderColor = DcRed.copy(alpha = 0.5f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(found.nickname, style = MaterialTheme.typography.titleMedium, color = DcText)
                                        if (found.creatorStatus != "NONE") {
                                            Spacer(Modifier.width(6.dp))
                                            BadgeIcon(key = if (found.creatorBadgeColor.isNotBlank()) found.creatorBadgeColor else found.creatorStatus, size = 18.dp)
                                        }
                                        if (found.teamBadge != "NONE") {
                                            Spacer(Modifier.width(6.dp))
                                            BadgeIcon(key = found.teamBadge, size = 18.dp)
                                        }
                                    }
                                    Text(
                                        "${found.statikCode.ifBlank { "STATIK#—" }} • ID: ${found.playerId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DcTextDim
                                    )
                                    Text(
                                        "Создатель: ${found.creatorStatus} • Team: ${found.teamBadge}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DcTextMute
                                    )
                                }
                                DcSecondaryButton(text = "Сброс", onClick = { viewModel.clearAdminSearch() })
                            }
                        }
                    }
                    item {
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            color = DcSurfaceHigh
                        ) {
                            Text("Назначить статус создателя", style = MaterialTheme.typography.titleSmall, color = DcText)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("YOUTUBE", "TWITCH", "TIKTOK").forEach { p ->
                                    DcChip(text = p, selected = badgePlatform == p, onClick = { badgePlatform = p })
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("RISING" to "Rising", "VERIFIED" to "Verified", "ELITE" to "Elite").forEach { (st, label) ->
                                    DcChip(text = label, selected = badgeStatus == st, onClick = { badgeStatus = st })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            DcTextField(
                                value = badgeSubscribers,
                                onValueChange = { badgeSubscribers = it.filter { ch -> ch.isDigit() }.take(10) },
                                label = "Подписчиков на выбранной платформе"
                            )
                            Spacer(Modifier.height(8.dp))
                            DcPrimaryButton(
                                text = "Назначить статус создателя",
                                onClick = {
                                    viewModel.adminSetCreatorStatus(
                                        found.userId, badgePlatform, badgeStatus,
                                        badgeSubscribers.toLongOrNull() ?: 0L
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            DcSecondaryButton(
                                text = "Снять статус создателя",
                                contentColor = DcRed,
                                onClick = { viewModel.adminClearCreatorStatus(found.userId) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item {
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            color = DcSurfaceHigh
                        ) {
                            Text("Статус Team DUELCOVE", style = MaterialTheme.typography.titleSmall, color = DcText)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("MODERATOR" to "Moderator", "TESTER" to "Tester", "CREATOR" to "Creator").forEach { (b, label) ->
                                    DcChip(text = label, selected = found.teamBadge == b, onClick = { viewModel.adminSetTeamBadge(found.userId, b) })
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            DcSecondaryButton(
                                text = "Снять бадж Team DUELCOVE",
                                contentColor = DcRed,
                                onClick = { viewModel.adminClearTeamBadge(found.userId) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                val pendingApps = state.creatorApplications.filter { it.status == "PENDING" }
                item { SectionHeader(title = "Заявки на статус создателя (${pendingApps.size})") }
                if (pendingApps.isEmpty()) {
                    item {
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        ) {
                            Text("Новых заявок нет.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                        }
                    }
                } else {
                    items(pendingApps, key = { "creator-app-${it.id}" }) { app ->
                        val nick = state.adminUsers.firstOrNull { it.userId == app.userId }?.nickname ?: app.userId
                        DcCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        ) {
                            Text(nick, style = MaterialTheme.typography.titleSmall, color = DcText)
                            Text(
                                "${app.platform} • ${app.subscriberCount} подписчиков",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextDim
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DcPrimaryButton(
                                    text = "Одобрить",
                                    onClick = { viewModel.adminReviewApplication(app.id, true) },
                                    modifier = Modifier.weight(1f)
                                )
                                DcSecondaryButton(
                                    text = "Отклонить",
                                    contentColor = DcRed,
                                    onClick = { viewModel.adminReviewApplication(app.id, false) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            AdminSection.LOG -> {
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
                    items(state.adminLog.take(200), key = { "adm-log-${it.id}" }) { entry ->
                        AdminLogCard(entry)
                    }
                }
            }

            AdminSection.SETTINGS -> {
                item { SectionHeader(title = "Настройки") }
                item {
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Text("Учётная запись владельца", style = MaterialTheme.typography.titleMedium, color = DcText)
                        Spacer(Modifier.height(4.dp))
                        Text("Имя администратора: ${state.adminName.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                        Text("Версия приложения: DUELCOVE 0.5.1", style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                        Text("Права администратора проверяются сервером при каждом действии. Административная сессия не сохраняется на устройстве.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                        Spacer(Modifier.height(10.dp))
                        DcSecondaryButton(
                            text = "Изменить пароль администратора",
                            onClick = { showPasswordDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        DcSecondaryButton(
                            text = "Выйти из панели администратора",
                            onClick = { viewModel.logoutAdmin() },
                            contentColor = DcRed,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Диалоги

    if (showCreateTournament) {
        TournamentSettingsDialog(
            title = "Новый турнир 5 на 5",
            initial = TournamentSettingsInput(),
            isEdit = false,
            confirmLabel = "Создать черновик",
            onDismiss = { showCreateTournament = false },
            onConfirm = { input ->
                viewModel.createTournament(
                    title = input.title,
                    description = input.description,
                    maxTeams = input.maxTeams,
                    qualifierCount = input.qualifierCount,
                    qualificationDays = input.qualificationDays,
                    matchFormat = input.matchFormat,
                    mapPool = input.mapPool,
                    resultRule = input.resultRule,
                    resultRulesText = input.resultRulesText,
                    startAt = input.startAt
                )
                showCreateTournament = false
            }
        )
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

    val cancel = cancelTarget
    if (cancel != null) {
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            containerColor = DcSurface,
            title = { Text("Отменить турнир?", style = MaterialTheme.typography.titleLarge, color = DcText) },
            text = {
                Text(
                    "Турнир «${cancel.title}» получит статус «Отменён». Участники получат уведомление. История матчей сохранится.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
            },
            confirmButton = {
                DcPrimaryButton(text = "Отменить турнир", onClick = {
                    viewModel.adminCancelTournament(cancel.id)
                    cancelTarget = null
                })
            },
            dismissButton = { DcSecondaryButton(text = "Назад", onClick = { cancelTarget = null }) }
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
                selectedTournament?.id?.let { viewModel.excludeTeam(it, exclude.id, reason) }
                excludeTarget = null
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
            onConfirm = { reason, days ->
                viewModel.adminBlockUser(block.userId, reason, days)
                blockTarget = null
            }
        )
    }

    if (showPasswordDialog) {
        AdminPasswordDialog(
            onDismiss = { showPasswordDialog = false },
            onConfirm = { current, new, repeat ->
                viewModel.adminChangePassword(current, new, repeat)
                showPasswordDialog = false
            }
        )
    }
}

/** Поиск по STATIK (с префиксом или числом), нику или Standoff 2 ID. */
private fun filterUsers(users: List<AdminUserInfo>, query: String): List<AdminUserInfo> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return users
    val statikNumber = Statik.parseNumber(q) ?: q.removePrefix("statik#").toLongOrNull()
    return users.filter { user ->
        user.nickname.lowercase().contains(q) ||
            user.playerId.lowercase().contains(q) ||
            user.statikCode.lowercase().contains(q) ||
            (statikNumber != null && user.statik == statikNumber)
    }
}

@Composable
private fun AdminDashboard(state: MainUiState, onOpen: (AdminSection) -> Unit) {
    val tournaments = state.snapshot.tournaments
    val activeTournaments = tournaments.count {
        val s = TournamentStatus.parse(it.status)
        s == TournamentStatus.QUALIFICATION || s == TournamentStatus.MAIN ||
            s == TournamentStatus.QUALIFICATION_FINISHED || s == TournamentStatus.REG_OPEN
    }
    val activeUsers = state.adminUsers.count { user -> user.teams.any { !it.isDeleted } }
    val openSupport = state.openSupportCount
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        borderColor = DcRed.copy(alpha = 0.35f)
    ) {
        Text("Обзор", style = MaterialTheme.typography.titleMedium, color = DcText)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminStat("Пользователи", state.adminUsers.size.toString(), Modifier.weight(1f))
            AdminStat("Активные (в командах)", activeUsers.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminStat("Команды", state.activeTeams.size.toString(), Modifier.weight(1f))
            AdminStat("Заблокированные", state.blockedUsersCount.toString(), Modifier.weight(1f), accent = DcRed)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminStat("Турниры", tournaments.size.toString(), Modifier.weight(1f))
            AdminStat("Активные турниры", activeTournaments.toString(), Modifier.weight(1f), accent = DcGreen)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminStat("Открытые обращения", openSupport.toString(), Modifier.weight(1f), accent = DcAmber)
            AdminStat("Непрочитанные сообщения", state.adminSupportUnread.toString(), Modifier.weight(1f), accent = DcAmber)
        }
    }
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        onClick = { onOpen(AdminSection.SUPPORT) },
        borderColor = if (state.adminSupportUnread > 0) DcAmber.copy(alpha = 0.7f) else DcRed.copy(alpha = 0.35f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Обращения пользователей", style = MaterialTheme.typography.titleMedium, color = DcText)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Открытых: $openSupport • Непрочитанных сообщений: ${state.adminSupportUnread}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.adminSupportUnread > 0) DcAmber else DcTextDim
                )
                Text("Нажмите, чтобы открыть список обращений и чат с пользователем.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
            }
            if (state.adminSupportUnread > 0) {
                Text("НОВЫЕ", style = MaterialTheme.typography.labelMedium, color = DcAmber)
            }
        }
    }
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Text("Быстрые разделы", style = MaterialTheme.typography.titleSmall, color = DcText)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DcSecondaryButton(text = "Турниры", onClick = { onOpen(AdminSection.TOURNAMENTS) }, modifier = Modifier.weight(1f))
            DcSecondaryButton(text = "Команды", onClick = { onOpen(AdminSection.TEAMS) }, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DcSecondaryButton(text = "Блокировки", onClick = { onOpen(AdminSection.BANS) }, modifier = Modifier.weight(1f))
            DcSecondaryButton(text = "Журнал", onClick = { onOpen(AdminSection.LOG) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun AdminStat(label: String, value: String, modifier: Modifier = Modifier, accent: Color = DcText) {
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
private fun AdminUserCard(
    user: AdminUserInfo,
    onBlock: () -> Unit,
    onUnblock: () -> Unit,
    showHistory: Boolean = false
) {
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 3.dp),
        contentPadding = 12.dp,
        borderColor = if (user.isBlocked) DcRed.copy(alpha = 0.5f) else DcStroke
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = user.statikCode.ifBlank { "STATIK#—" },
                    style = MaterialTheme.typography.labelMedium,
                    color = DcRed
                )
                Text(user.nickname, style = MaterialTheme.typography.titleSmall, color = DcText)
                Text(
                    "Standoff 2 ID: ${user.playerId} • регистрация ${DateFormat.numericDate(user.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                if (user.teams.isNotEmpty()) {
                    Text(
                        "Команды: " + user.teams.joinToString(", ") { "${it.name} (${it.wins}/${it.matches})" + if (it.isDeleted) " [архив]" else "" },
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                } else {
                    Text("Без команды", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                }
                Text(
                    text = if (user.isBlocked) {
                        "Статус: заблокирован" + if (user.blockedUntil > 0) " до ${DateFormat.dateTime(user.blockedUntil)}" else " (бессрочно)"
                    } else "Статус: активен",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (user.isBlocked) DcRed else DcGreen
                )
                if (user.isBlocked) {
                    Text(
                        "Причина: ${user.blockedReason.ifBlank { "нарушение правил" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DcRed
                    )
                }
                if (showHistory && user.bans.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("История блокировок:", style = MaterialTheme.typography.labelSmall, color = DcTextDim)
                    user.bans.take(5).forEach { ban ->
                        val stateText = when {
                            ban.liftedAt > 0 -> "снята ${DateFormat.numericDate(ban.liftedAt)}"
                            ban.expiresAt > 0 && ban.expiresAt < System.currentTimeMillis() -> "истекла ${DateFormat.numericDate(ban.expiresAt)}"
                            ban.expiresAt > 0 -> "до ${DateFormat.dateTime(ban.expiresAt)}"
                            else -> "бессрочно"
                        }
                        Text(
                            text = "${DateFormat.dateTime(ban.bannedAt)} • ${ban.reason.ifBlank { "нарушение правил" }} • $stateText",
                            style = MaterialTheme.typography.labelSmall,
                            color = DcTextMute
                        )
                    }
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
private fun BlockUserDialog(user: AdminUserInfo, onDismiss: () -> Unit, onConfirm: (String, Int) -> Unit) {
    var reason by remember { mutableStateOf("") }
    var days by remember { mutableStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Заблокировать пользователя", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "${user.statikCode.ifBlank { "STATIK#—" }} • ${user.nickname} (ID ${user.playerId}). Пользователь не сможет входить в аккаунт и выполнять защищённые действия до снятия или окончания срока блокировки.",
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
                Spacer(Modifier.height(10.dp))
                Text("Срок блокировки", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Бессрочно", 1 to "1 д.", 7 to "7 дн.").forEach { (value, label) ->
                        DcChip(text = label, selected = days == value, onClick = { days = value })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30 to "30 дн.", 90 to "90 дн.", 365 to "365 дн.").forEach { (value, label) ->
                        DcChip(text = label, selected = days == value, onClick = { days = value })
                    }
                }
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Заблокировать",
                enabled = reason.trim().length >= 3,
                onClick = { onConfirm(reason.trim(), days) }
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}

@Composable
private fun AdminPasswordDialog(onDismiss: () -> Unit, onConfirm: (String, String, String) -> Unit) {
    var current by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Смена пароля администратора", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DcTextField(value = current, onValueChange = { current = it; error = null }, label = "Текущий пароль", password = true)
                Spacer(Modifier.height(10.dp))
                DcTextField(value = newPassword, onValueChange = { newPassword = it; error = null }, label = "Новый пароль", password = true)
                Spacer(Modifier.height(10.dp))
                DcTextField(value = repeat, onValueChange = { repeat = it; error = null }, label = "Повтор нового пароля", password = true, error = error)
                Spacer(Modifier.height(6.dp))
                Text("Минимум 8 символов, буквы и цифры. Пароль хранится только в Supabase Auth.", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Сменить пароль",
                onClick = {
                    when {
                        current.isEmpty() -> error = "Введите текущий пароль"
                        newPassword.length < 8 -> error = "Пароль слишком короткий: минимум 8 символов"
                        newPassword.none { it.isLetter() } -> error = "Пароль должен содержать хотя бы одну букву"
                        newPassword.none { it.isDigit() } -> error = "Пароль должен содержать хотя бы одну цифру"
                        newPassword != repeat -> error = "Пароли не совпадают"
                        else -> onConfirm(current, newPassword, repeat)
                    }
                }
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
    onPause: () -> Unit,
    onCancel: () -> Unit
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
        Text(
            text = "Формат: 5 на 5 • матчи ${tournament.matchFormat} • основной этап ${tournament.maxTeams} команд",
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
            TournamentStatus.CANCELLED -> {
                Text("Турнир отменён. История матчей сохранена.", style = MaterialTheme.typography.bodySmall, color = DcRed)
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
        if (status != TournamentStatus.FINISHED && status != TournamentStatus.CANCELLED) {
            Spacer(Modifier.height(8.dp))
            DcSecondaryButton(
                text = "Отменить турнир",
                onClick = onCancel,
                contentColor = DcRed,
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
