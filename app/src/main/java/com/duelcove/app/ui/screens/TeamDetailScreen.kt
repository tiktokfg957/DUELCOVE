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
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.domain.StatsCalculator
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DemoBadge
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.MonogramAvatar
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

    val members = state.membersOf(teamId).sortedWith(compareByDescending<com.duelcove.app.data.db.TeamMemberEntity> { it.isCaptain }.thenBy { it.id })
    val myMember = members.firstOrNull { it.isUser }
    val isMember = myMember != null
    val isCaptain = myMember?.isCaptain == true || team.isUserCreated
    val points = StatsCalculator.teamRatingPoints(team.wins, team.matches)
    val winRate = if (team.matches == 0) 0 else Math.round(team.wins * 100.0 / team.matches).toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Команда",
                subtitle = if (team.isDemo) "Демонстрационные данные" else "Ваша команда",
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
                    if (team.isDemo) DemoBadge("ДЕМО")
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
                        text = "Вы участник команды «${team.name}». Можно регистрироваться на турниры в её составе.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.height(10.dp))
                    DcSecondaryButton(
                        text = "Покинуть команду",
                        onClick = { viewModel.leaveTeam(team.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (isCaptain) {
                    Text(
                        text = "Вы капитан этой команды. Выберите её при регистрации на турнир в разделе «Турниры».",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                } else {
                    Text(
                        text = "Вступите в команду, чтобы играть за неё на турнирах 2 на 2 и 5 на 5.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.height(10.dp))
                    DcPrimaryButton(
                        text = "Вступить в команду",
                        icon = Icons.Rounded.Add,
                        onClick = { viewModel.joinTeam(team.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isMember && members.size < 5) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Сейчас в составе ${members.size} из 5 игроков. Для формата 5 на 5 в команде должно быть 5 участников; локальный демо-режим использует доступный состав.",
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
                            MonogramAvatar(name = member.name, size = 38.dp, highlighted = member.isUser)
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
}
