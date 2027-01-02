package com.duelcove.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.domain.TeamRules
import com.duelcove.app.domain.Validation
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.EmblemPalettes
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.SyncNote
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.membersOf
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun TeamsScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    var showCreate by remember { mutableStateOf(false) }
    val teams = state.activeTeams.sortedWith(
        compareByDescending<com.duelcove.app.data.db.TeamEntity> { state.myMemberships.any { m -> m.teamId == it.id } }
            .thenByDescending { it.wins }
    )
    val currentTeam = state.myTeams.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            DcHeader(
                title = "Команды",
                subtitle = "Команд в лиге: ${teams.size}"
            )
        }
        item {
            SyncNote(
                online = state.snapshot.online,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
        if (currentTeam != null) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    color = DcSurfaceHigh
                ) {
                    Text(
                        text = TeamRules.ALREADY_IN_TEAM,
                        style = MaterialTheme.typography.bodySmall,
                        color = com.duelcove.app.ui.theme.DcAmber
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Ваша команда: «${currentTeam.name}».",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                }
            }
        }
        item {
            DcPrimaryButton(
                text = "Создать команду",
                icon = Icons.Rounded.Add,
                onClick = {
                    if (TeamRules.canCreateTeam(currentTeam?.id)) showCreate = true
                    else viewModel.showMessage(TeamRules.ALREADY_IN_TEAM)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }
        if (teams.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Groups,
                    title = "Команд пока нет",
                    text = "Создайте первую команду и станьте её капитаном."
                )
            }
        } else {
            items(teams, key = { it.id }) { team ->
                val members = state.membersOf(team.id)
                val isMine = state.myMemberships.any { it.teamId == team.id }
                DcCard(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    onClick = { nav.navigate("team/${team.id}") }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TeamEmblem(emblem = team.emblem, tag = team.tag, size = 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = team.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DcText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isMine) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(DcRedSoft)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("МОЯ", style = MaterialTheme.typography.labelSmall, color = DcRed)
                                    }
                                }
                            }
                            Text(
                                text = "[${team.tag}] • капитан ${team.captainName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextMute,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = team.description.ifBlank { "Описание не указано." },
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Состав: ${members.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = DcTextDim
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Победы: ${team.wins} / ${team.matches}",
                            style = MaterialTheme.typography.labelMedium,
                            color = DcGreen
                        )

                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateTeamDialog(
            onDismiss = { showCreate = false },
            onCreate = { name, tag, emblem, description ->
                viewModel.createTeam(name, tag, emblem, description)
                showCreate = false
            }
        )
    }
}

@Composable
fun CreateTeamDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var emblem by remember { mutableStateOf(0) }
    var description by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var tagError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = {
            Text("Новая команда", style = MaterialTheme.typography.titleLarge, color = DcText)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DcTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = Validation.teamNameError(it)
                    },
                    label = "Название команды",
                    placeholder = "Например, Северный Ветер",
                    error = nameError
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = tag,
                    onValueChange = {
                        tag = it.uppercase()
                        if (tagError != null) tagError = Validation.teamTagError(it)
                    },
                    label = "Тег (2–5 символов)",
                    placeholder = "CW",
                    error = tagError
                )
                Spacer(Modifier.height(12.dp))
                Text("Эмблема", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmblemPalettes.forEachIndexed { index, palette ->
                        val selected = emblem == index
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(palette)
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) DcText else DcStroke,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { emblem = index },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Выбрано",
                                    tint = DcText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                DcTextField(
                    value = description,
                    onValueChange = {
                        description = it
                        if (descriptionError != null) descriptionError = Validation.teamDescriptionError(it)
                    },
                    label = "Описание (необязательно)",
                    singleLine = false,
                    minLines = 2,
                    error = descriptionError
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Вы станете капитаном команды.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Создать",
                onClick = {
                    val newNameError = Validation.teamNameError(name)
                    val newTagError = Validation.teamTagError(tag)
                    val newDescriptionError = Validation.teamDescriptionError(description)
                    nameError = newNameError
                    tagError = newTagError
                    descriptionError = newDescriptionError
                    if (newNameError == null && newTagError == null && newDescriptionError == null) {
                        onCreate(name, tag, emblem, description)
                    }
                }
            )
        },
        dismissButton = {
            DcSecondaryButton(text = "Отмена", onClick = onDismiss)
        }
    )
}

