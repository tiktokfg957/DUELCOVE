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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.data.db.UserMatchEntity
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.MatchOutcome
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcProgress
import com.duelcove.app.ui.DemoBadge
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.StatTile
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceTop
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

private data class TournamentHistoryItem(
    val tournamentId: Long,
    val title: String,
    val matches: Int,
    val wins: Int,
    val lastPlayed: Long
)

@Composable
fun StatsScreen(state: MainUiState, nav: NavHostController) {
    val stats = state.stats
    val matches = state.snapshot.userMatches.sortedByDescending { it.playedAt }
    val history = matches.groupBy { it.tournamentId }.values.map { list ->
        val first = list.first()
        TournamentHistoryItem(
            tournamentId = first.tournamentId,
            title = first.tournamentTitle,
            matches = list.size,
            wins = list.count { it.result == MatchOutcome.WIN.name },
            lastPlayed = list.maxOf { it.playedAt }
        )
    }.sortedByDescending { it.lastPlayed }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Статистика",
                subtitle = "Рассчитана по сохранённым матчам",
                onBack = { nav.popBackStack() }
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Турниров", stats.tournaments.toString(), Modifier.weight(1f))
                    StatTile("Матчей", stats.matches.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Победы", stats.wins.toString(), Modifier.weight(1f), accent = DcGreen)
                    StatTile("Поражения", stats.losses.toString(), Modifier.weight(1f), accent = DcRed)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Процент побед", "${stats.winRate}%", Modifier.weight(1f), accent = DcAmber)
                    StatTile("Рейтинг", stats.ratingPoints.toString(), Modifier.weight(1f), accent = DcRed)
                }
            }
        }
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Процент побед", style = MaterialTheme.typography.titleSmall, color = DcText)
                    Spacer(Modifier.weight(1f))
                    Text("${stats.winRate}%", style = MaterialTheme.typography.titleMedium, color = DcRed)
                }
                Spacer(Modifier.height(8.dp))
                DcProgress(stats.winRate / 100f, height = 10.dp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Серия побед: ${stats.currentStreak} • лучшая серия: ${stats.bestStreak}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                }
            }
        }
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                onClick = { nav.navigate("achievements") }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Достижения", style = MaterialTheme.typography.titleSmall, color = DcText)
                        Text(
                            text = "Открыто ${state.unlockedCount} из ${state.achievements.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DcRedSoft)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Смотреть", style = MaterialTheme.typography.labelMedium, color = DcRed)
                    }
                }
                Spacer(Modifier.height(10.dp))
                DcProgress(
                    if (state.achievements.isEmpty()) 0f else state.unlockedCount.toFloat() / state.achievements.size
                )
            }
        }

        item { SectionHeader(title = "История матчей (${matches.size})") }
        if (matches.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.History,
                    title = "Матчей пока нет",
                    text = "Зарегистрируйтесь на турнир, запустите его и сыграйте раунд в демо-режиме."
                )
            }
        } else {
            items(matches, key = { it.id }) { match ->
                MatchHistoryRow(match)
            }
        }

        item { SectionHeader(title = "История турниров (${history.size})") }
        if (history.isEmpty()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Вы ещё не участвовали в турнирах. История появится после первых матчей.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }
        } else {
            items(history, key = { it.tournamentId }) { item ->
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    contentPadding = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = DcText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Матчей: ${item.matches} • Побед: ${item.wins} • ${DateFormat.numericDate(item.lastPlayed)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextMute
                            )
                        }
                        Text(
                            text = if (item.wins * 2 >= item.matches) "В плюсе" else "Есть над чем работать",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.wins * 2 >= item.matches) DcGreen else DcAmber
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DemoBadge("ЛОКАЛЬНЫЕ ДАННЫЕ")
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Все показатели рассчитаны из матчей, сохранённых на устройстве.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }
    }
}

@Composable
private fun MatchHistoryRow(match: UserMatchEntity) {
    val win = match.result == MatchOutcome.WIN.name
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(shape)
            .background(DcSurface)
            .border(1.dp, DcStroke, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (win) DcSurfaceTop else DcRedSoft)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (win) "ПОБЕДА" else "ПОРАЖЕНИЕ",
                style = MaterialTheme.typography.labelSmall,
                color = if (win) DcGreen else DcRed
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "${match.teamName} против ${match.opponent}",
                style = MaterialTheme.typography.titleSmall,
                color = DcText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${match.tournamentTitle} • ${DateFormat.dateTime(match.playedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${match.scoreFor} : ${match.scoreAgainst}",
            style = MaterialTheme.typography.titleMedium,
            color = DcText
        )
    }
}
