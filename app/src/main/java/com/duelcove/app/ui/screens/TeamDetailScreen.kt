package com.duelcove.app.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.domain.StatsCalculator
import com.duelcove.app.domain.TeamRules
import com.duelcove.app.domain.Validation
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.BadgeIcon
import com.duelcove.app.ui.UserAvatar
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.StatTile
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.membersOf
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
fun TeamDetailScreen(teamId: Long, state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    val team = state.snapshot.teams.firstOrNull { it.id == teamId }
    if (team == null) {
        Column(Modifier.fillMaxSize()) {
            DcHeader(title = "Команда", onBack = { nav.popBackStack() })
            EmptyState(
                icon = Icons.Rounded.Groups,
                title = "Команда не найдена",
                text = "Возможно, она была удалена или данные ещё загружаются."
            )
        }
        return
    }

    var showAddMember by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTransfer by remember { mutableStateOf(false) }
    val currentTeamId = state.myMemberships.firstOrNull()?.teamId
    val members = state.membersOf(teamId).sortedWith(compareByDescending<com.duelcove.app.data.db.TeamMemberEntity> { it.isCaptain }.thenBy { it.id })
    val myMember = members.firstOrNull { it.isUser }
    val isMember = myMember != null
    val isCaptain = if (state.onlineConfigured) {
        myMember?.isCaptain == true
    } else {
        myMember?.isCaptain == true || team.isUserCreated
    }
    val points = StatsCalculator.teamRatingPoints(team.wins, team.matches)
    val winRate = if (team.matches == 0) 0 else Math.round(team.wins * 100.0 / team.matches).toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Команда",
                subtitle = "Команда DUELCOVE • формат 5 на 5",
                onBack = { nav.popBackStack() }
            )
        }
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                borderColor = if (isMember) DcRed.copy(alpha = 0.4f) else DcStroke
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TeamEmblem(emblem = team.emblem, tag = team.tag, size = 64.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = team.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = DcText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Тег [${team.tag}] • капитан ${team.captainName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = team.description.ifBlank { "Описание не указано." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCaptain) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DcRedSoft)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("ВЫ КАПИТАН", style = MaterialTheme.typography.labelSmall, color = DcRed)
                        }
                        Spacer(Modifier.width(8.dp))
                    } else if (isMember) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DcRedSoft)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("ВЫ В СОСТАВЕ", style = MaterialTheme.typography.labelSmall, color = DcRed)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("Победы", team.wins.toString(), Modifier.weight(1f), accent = DcGreen)
                StatTile("Матчи", team.matches.toString(), Modifier.weight(1f))
                StatTile("Винрейт", "$winRate%", Modifier.weight(1f), accent = DcAmber)
                StatTile("Рейтинг", points.toString(), Modifier.weight(1f), accent = DcRed)
            }
        }

        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                color = DcSurfaceHigh
            ) {
                if (isMember && !isCaptain) {
                    Text(
                        text = "Вы участник команды «${team.name}». Участвовать в турнирах может команда из 5 игроков; регистрирует её капитан.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.height(10.dp))
                    DcSecondaryButton(
                        text = "Покинуть команду",
                        onClick = { showLeaveConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (isCaptain) {
                    Text(
                        text = "Вы капитан этой команды. Капитан не может просто покинуть команду: удалите её или передайте капитанство участнику. Пока команда не удалена или капитанство не передано, создать вторую команду нельзя.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.height(10.dp))
                    DcPrimaryButton(
                        text = if (members.size < 5) "Добавить игрока (${members.size}/5)" else "Состав укомплектован (5/5)",
                        icon = Icons.Rounded.Add,
                        onClick = { showAddMember = true },
                        enabled = members.size < 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val transferCandidates = members.filter { it.userId.isNotBlank() && !it.isCaptain }
                    if (transferCandidates.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        DcSecondaryButton(
                            text = "Передать капитанство",
                            onClick = { showTransfer = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    DcSecondaryButton(
                        text = "Удалить команду",
                        onClick = { showDeleteConfirm = true },
                        contentColor = DcRed,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val inAnotherTeam = currentTeamId != null && currentTeamId != team.id
                    Text(
                        text = if (inAnotherTeam) TeamRules.ALREADY_IN_TEAM
                        else "Вступите в команду, чтобы играть за неё на турнирах 5 на 5.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (inAnotherTeam) DcAmber else DcTextDim
                    )
                    Spacer(Modifier.height(10.dp))
                    DcPrimaryButton(
                        text = "Вступить в команду",
                        icon = Icons.Rounded.Add,
                        onClick = { viewModel.joinTeam(team.id) },
                        enabled = members.size < 5 && !inAnotherTeam,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (members.size < 5) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Сейчас в составе ${members.size} из 5 игроков. Для участия в турнирах 5 на 5 нужно 5 игроков.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }
        }

        item { SectionHeader(title = "Состав команды (${members.size})") }
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                contentPadding = 8.dp
            ) {
                if (members.isEmpty()) {
                    Text(
                        text = "В составе пока нет игроков.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    members.forEachIndexed { index, member ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(name = member.name, avatarUrl = state.avatarUrlOf(member.userId), size = 38.dp, highlighted = member.isUser)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (member.isUser) DcRed else DcText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val badgeKey = state.badgeKeyOf(member.userId)
                                    if (badgeKey.isNotBlank()) {
                                        Spacer(Modifier.width(6.dp))
                                        BadgeIcon(key = badgeKey, size = 16.dp)
                                    }
                                    if (member.isCaptain) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = "Капитан",
                                            tint = DcAmber,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (member.isUser) "ID: ${member.playerId} • указан пользователем" else "ID: ${member.playerId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DcTextMute,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (member.isCaptain) "Капитан" else "Игрок",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (member.isCaptain) DcAmber else DcTextMute,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isCaptain && !member.isCaptain) {
                                IconButton(onClick = { viewModel.removeTeamMember(member.id) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Удалить из команды",
                                        tint = DcTextMute,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (index < members.lastIndex) {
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
    }

    if (showAddMember) {
        AddMemberDialog(
            onDismiss = { showAddMember = false },
            onAdd = { name, playerId ->
                viewModel.addTeamMember(team.id, name, playerId)
                showAddMember = false
            }
        )
    }
    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            containerColor = com.duelcove.app.ui.theme.DcSurface,
            title = { Text("Покинуть команду?", style = MaterialTheme.typography.titleLarge, color = DcText) },
            text = { Text("Вы выйдете из состава команды «${team.name}» и сможете вступить в другую команду.", style = MaterialTheme.typography.bodySmall, color = DcTextDim) },
            confirmButton = {
                DcPrimaryButton(text = "Покинуть", onClick = {
                    viewModel.leaveTeam(team.id)
                    showLeaveConfirm = false
                })
            },
            dismissButton = { DcSecondaryButton(text = "Отмена", onClick = { showLeaveConfirm = false }) }
        )
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = com.duelcove.app.ui.theme.DcSurface,
            title = { Text("Удалить команду?", style = MaterialTheme.typography.titleLarge, color = DcText) },
            text = {
                Text(
                    "Команда «${team.name}» будет удалена. Все участники освободятся от членства и получат уведомление. История матчей, турниров и результатов сохранится.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
            },
            confirmButton = {
                DcPrimaryButton(text = "Удалить команду", onClick = {
                    viewModel.deleteTeam(team.id)
                    showDeleteConfirm = false
                    nav.popBackStack()
                })
            },
            dismissButton = { DcSecondaryButton(text = "Отмена", onClick = { showDeleteConfirm = false }) }
        )
    }
    if (showTransfer) {
        val candidates = members.filter { it.userId.isNotBlank() && !it.isCaptain }
        AlertDialog(
            onDismissRequest = { showTransfer = false },
            containerColor = com.duelcove.app.ui.theme.DcSurface,
            title = { Text("Передать капитанство", style = MaterialTheme.typography.titleLarge, color = DcText) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Выберите участника команды. После передачи вы станете обычным участником.", style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                    Spacer(Modifier.height(10.dp))
                    candidates.forEach { candidate ->
                        DcSecondaryButton(
                            text = "${candidate.name} • ${candidate.playerId}",
                            onClick = {
                                viewModel.transferCaptain(team.id, candidate.userId)
                                showTransfer = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                }
            },
            confirmButton = { DcSecondaryButton(text = "Закрыть", onClick = { showTransfer = false }) }
        )
    }
}

@Composable
private fun AddMemberDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var playerId by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var idError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.duelcove.app.ui.theme.DcSurface,
        title = { Text("Добавить игрока в состав", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Игрок добавляется в состав команды. ID игрока Standoff 2 указывается вручную и не проверяется через игру.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
                Spacer(Modifier.height(12.dp))
                DcTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = Validation.nicknameError(it)
                    },
                    label = "Игровой никнейм",
                    error = nameError
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = playerId,
                    onValueChange = {
                        playerId = it
                        if (idError != null) idError = Validation.playerIdError(it)
                    },
                    label = "ID игрока Standoff 2",
                    error = idError
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Добавить",
                onClick = {
                    val nErr = Validation.nicknameError(name)
                    val iErr = Validation.playerIdError(playerId)
                    nameError = nErr
                    idError = iErr
                    if (nErr == null && iErr == null) onAdd(name, playerId)
                }
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}
