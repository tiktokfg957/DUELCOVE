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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcChip
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DemoBadge
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MonogramAvatar
import com.duelcove.app.ui.PlayerRating
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.TeamRating
import com.duelcove.app.ui.membersOf
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

private val playerSorts = listOf("Очки", "Победы", "Матчи", "% побед")
private val teamSorts = listOf("Очки", "Победы", "Матчи")

@Composable
fun RatingScreen(state: MainUiState, nav: NavHostController) {
    var tab by remember { mutableStateOf(0) }
    var playerSort by remember { mutableStateOf(0) }
    var teamSort by remember { mutableStateOf(0) }

    val players: List<PlayerRating> = when (playerSort) {
        1 -> state.topPlayers.sortedWith(compareByDescending<PlayerRating> { it.wins }.thenByDescending { it.points })
        2 -> state.topPlayers.sortedWith(compareByDescending<PlayerRating> { it.matches }.thenByDescending { it.points })
        3 -> state.topPlayers.sortedWith(compareByDescending<PlayerRating> { it.winRate }.thenByDescending { it.points })
        else -> state.topPlayers.sortedWith(compareByDescending<PlayerRating> { it.points }.thenByDescending { it.wins })
    }
    val teams: List<TeamRating> = when (teamSort) {
        1 -> state.teamRatings.sortedWith(compareByDescending<TeamRating> { it.team.wins }.thenByDescending { it.points })
        2 -> state.teamRatings.sortedWith(compareByDescending<TeamRating> { it.team.matches }.thenByDescending { it.points })
        else -> state.teamRatings.sortedWith(compareByDescending<TeamRating> { it.points }.thenByDescending { it.team.wins })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            DcHeader(
                title = "Рейтинг",
                subtitle = "Сезон 0.1 • локальные данные"
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DcChip(text = "Игроки", selected = tab == 0, onClick = { tab = 0 })
                DcChip(text = "Команды", selected = tab == 1, onClick = { tab = 1 })
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DcSurface)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("Сортировка:", style = MaterialTheme.typography.labelSmall, color = DcTextMute)
                }
            }
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sorts = if (tab == 0) playerSorts else teamSorts
                items(sorts) { label ->
                    val index = sorts.indexOf(label)
                    val selected = if (tab == 0) playerSort == index else teamSort == index
                    DcChip(
                        text = label,
                        selected = selected,
                        onClick = {
                            if (tab == 0) playerSort = index else teamSort = index
                        }
                    )
                }
            }
        }

        if (tab == 0) {
            item {
                PlayerPodium(players.take(3))
            }
            itemsIndexed(players) { index, player ->
                val position = index + 1
                val isUser = player.isUser
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isUser) DcRedSoft else DcSurface)
                        .border(1.dp, if (isUser) DcRed.copy(alpha = 0.5f) else DcStroke, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = position.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = when (position) {
                            1 -> DcAmber
                            2 -> DcTextDim
                            3 -> DcRed
                            else -> DcTextMute
                        },
                        modifier = Modifier.width(28.dp)
                    )
                    MonogramAvatar(name = player.name, size = 40.dp, highlighted = isUser)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isUser) "${player.name} (вы)" else player.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isUser) DcRed else DcText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = player.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = DcTextMute
                            )
                        }
                        Text(
                            text = "${player.wins} побед • ${player.matches} матчей • ${player.winRate}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = player.points.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isUser) DcRed else DcText
                        )
                        Text("очков", style = MaterialTheme.typography.labelSmall, color = DcTextMute)
                    }
                }
            }
        } else {
            itemsIndexed(teams) { index, item ->
                val position = index + 1
                val team = item.team
                val membersCount = state.membersOf(team.id).size
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (item.isUser) DcRedSoft else DcSurface)
                        .border(1.dp, if (item.isUser) DcRed.copy(alpha = 0.5f) else DcStroke, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = position.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = when (position) {
                            1 -> DcAmber
                            2 -> DcTextDim
                            3 -> DcRed
                            else -> DcTextMute
                        },
                        modifier = Modifier.width(28.dp)
                    )
                    TeamEmblem(emblem = team.emblem, tag = team.tag, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = team.name + if (item.isUser) " (вы)" else "",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (item.isUser) DcRed else DcText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "[${team.tag}]",
                                style = MaterialTheme.typography.labelSmall,
                                color = DcTextMute
                            )
                        }
                        Text(
                            text = "${team.wins} побед • ${team.matches} матчей • состав ${membersCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = item.points.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (item.isUser) DcRed else DcText
                        )
                        Text("очков", style = MaterialTheme.typography.labelSmall, color = DcTextMute)
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DemoBadge("ТЕСТОВЫЕ ДАННЫЕ")
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Рейтинг демонстрационный и строится локально",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Очки игрока: 1000 + 40 за победу − 10 за поражение + 25 за турнир. Очки команды считаются по той же формуле без бонуса за турнир. Данные других игроков — тестовые, ваш профиль считается по реальным сохранённым матчам.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }
    }
}

@Composable
private fun PlayerPodium(top: List<PlayerRating>) {
    if (top.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        top.forEachIndexed { index, player ->
            val weight = if (index == 0) 1.2f else 1f
            Column(
                modifier = Modifier
                    .weight(weight)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (index == 0) DcSurfaceHigh else DcSurface)
                    .border(
                        1.dp,
                        if (index == 0) DcAmber.copy(alpha = 0.6f) else DcStroke,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MonogramAvatar(name = player.name, size = if (index == 0) 44.dp else 36.dp, highlighted = player.isUser)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = DcText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${player.points}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (index == 0) DcAmber else DcGreen
                )
                Text(
                    text = when (index) {
                        0 -> "1 место"
                        1 -> "2 место"
                        else -> "3 место"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DcTextMute
                )
            }
        }
    }
}
