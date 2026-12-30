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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.duelcove.app.data.SeedData
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.data.db.UserMatchEntity
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.GameFormat
import com.duelcove.app.domain.MatchOutcome
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.ui.BrandRow
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcProgress
import com.duelcove.app.ui.DemoBadge
import com.duelcove.app.ui.DuelcoveLogo
import com.duelcove.app.ui.FormatBadge
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.MonogramAvatar
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.StatusChip
import com.duelcove.app.ui.achievementIcon
import com.duelcove.app.ui.nearestTournament
import com.duelcove.app.ui.openTab
import com.duelcove.app.ui.participantsOf
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcSurfaceTop
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute
import com.duelcove.app.ui.theme.DcGreen

@Composable
fun HomeScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    // Экран работает только на чтение состояния; viewModel оставлен для единой сигнатуры экранов.
    HomeContent(state, nav)
}

@Composable
private fun HomeContent(state: MainUiState, nav: NavHostController) {
    val profile = state.profile
    val nearest = state.nearestTournament()
    val myMatches = state.snapshot.userMatches.sortedByDescending { it.playedAt }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item { HomeTopBar(state) { nav.navigate("notifications") } }

        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = if (profile != null) "Привет, ${profile.nickname}!" else "Привет, боец!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DcText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (profile != null) "ID: ${profile.playerId} • указан пользователем" else "Профиль не создан",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }

        item { Spacer(Modifier.height(14.dp)) }

        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                if (nearest != null) {
                    NearestTournamentCard(
                        tournament = nearest,
                        participantCount = state.participantsOf(nearest.id).size,
                        onClick = { nav.navigate("tournament/${nearest.id}") }
                    )
                } else {
                    DcCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Турниров пока нет", style = MaterialTheme.typography.titleMedium, color = DcText)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Создайте свой турнир в разделе «Турниры».",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            }
        }

        item { QuickActionsRow(nav) }

        item {
            SectionHeader(
                title = "Достижения",
                actionText = "Все",
                onAction = { nav.navigate("achievements") }
            )
        }
        item {
            AchievementsBlock(
                state = state,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) { nav.navigate("achievements") }
        }

        item {
            SectionHeader(
                title = "Рейтинг игроков",
                actionText = "Весь рейтинг",
                onAction = { nav.openTab("rating") }
            )
        }
        item {
            RatingBlock(
                state = state,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) { nav.openTab("rating") }
        }

        item {
            SectionHeader(
                title = "Популярные турниры",
                actionText = "Все турниры",
                onAction = { nav.openTab("tournaments") }
            )
        }
        item {
            PopularTournaments(
                state = state,
                onOpen = { nav.navigate("tournament/$it") }
            )
        }

        item { SectionHeader(title = "Последние результаты") }
        item {
            RecentResults(
                myMatches = myMatches,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        item { SectionHeader(title = "Новости сообщества") }
        items(SeedData.news) { news ->
            NewsCard(news = news, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        }

        item {
            Text(
                text = "DUELCOVE 0.1.0 • демо-данные и профиль хранятся на устройстве",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            )
        }
    }
}

@Composable
private fun HomeTopBar(state: MainUiState, onBell: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandRow(modifier = Modifier.weight(1f))
        Box {
            IconButton(onClick = onBell) {
                Icon(Icons.Rounded.Notifications, contentDescription = "Уведомления", tint = DcText)
            }
            if (state.unreadNotifications > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(DcRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.unreadNotifications > 9) "9+" else state.unreadNotifications.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun NearestTournamentCard(tournament: TournamentEntity, participantCount: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF4A0D18), Color(0xFF1A1016), DcSurface)
                )
            )
            .border(1.dp, Color(0x55FF3142), shape)
            .clickable(onClick = onClick)
    ) {
        DuelcoveLogo(
            logoSize = 150.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 2.dp)
                .alpha(0.90f)
        )
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "БЛИЖАЙШИЙ ТУРНИР",
                    style = MaterialTheme.typography.labelSmall,
                    color = DcRed,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.weight(1f))
                StatusChip(TournamentStatus.parse(tournament.status))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = tournament.title,
                style = MaterialTheme.typography.headlineSmall,
                color = DcText,
                modifier = Modifier.fillMaxWidth(0.68f)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${DateFormat.dateTime(tournament.startAt)} • ${DateFormat.timeUntil(tournament.startAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim,
                modifier = Modifier.fillMaxWidth(0.72f)
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FormatBadge(GameFormat.parse(tournament.format))
                Spacer(Modifier.width(8.dp))
                DemoBadge(if (tournament.isDemo) "ДЕМО" else "ЛОКАЛЬНЫЙ")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Участников: $participantCount из ${tournament.maxTeams}",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
            Spacer(Modifier.height(14.dp))
            DcPrimaryButton(text = "Открыть турнир", onClick = onClick)
        }
    }
}

@Composable
private fun QuickActionsRow(nav: NavHostController) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        QuickAction("Турниры", Icons.Rounded.EmojiEvents, Modifier.weight(1f)) { nav.openTab("tournaments") }
        QuickAction("Команды", Icons.Rounded.Groups, Modifier.weight(1f)) { nav.openTab("teams") }
        QuickAction("Рейтинг", Icons.Rounded.Leaderboard, Modifier.weight(1f)) { nav.openTab("rating") }
        QuickAction("Награды", Icons.Rounded.WorkspacePremium, Modifier.weight(1f)) { nav.navigate("achievements") }
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(DcSurfaceHigh)
                .border(1.dp, DcStroke, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = DcRed, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = DcTextDim, maxLines = 1)
    }
}

@Composable
private fun AchievementsBlock(state: MainUiState, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val total = state.achievements.size
    val preview = state.achievements.sortedByDescending { it.unlocked }.take(5)
    DcCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${state.unlockedCount} из $total",
                style = MaterialTheme.typography.titleLarge,
                color = DcText
            )
            Spacer(Modifier.width(8.dp))
            Text("открыто", style = MaterialTheme.typography.bodySmall, color = DcTextMute)
            Spacer(Modifier.weight(1f))
            Text(
                text = "${total - state.unlockedCount} впереди",
                style = MaterialTheme.typography.bodySmall,
                color = DcRed
            )
        }
        Spacer(Modifier.height(10.dp))
        DcProgress(if (total == 0) 0f else state.unlockedCount.toFloat() / total)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            preview.forEach { item ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (item.unlocked) DcRedSoft else DcSurfaceTop)
                        .border(
                            1.dp,
                            if (item.unlocked) DcRed.copy(alpha = 0.5f) else DcStroke,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = achievementIcon(item.def.id.iconKey),
                        contentDescription = item.def.title,
                        tint = if (item.unlocked) DcRed else DcTextMute,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        val next = state.achievements.firstOrNull { !it.unlocked }
        if (next != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Следующая цель: ${next.def.title} (${next.current}/${next.target})",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
        }
    }
}

@Composable
private fun RatingBlock(state: MainUiState, modifier: Modifier = Modifier, onClick: () -> Unit) {
    DcCard(modifier = modifier, onClick = onClick) {
        val top = state.topPlayers.take(5)
        top.forEachIndexed { index, player ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (index == 0) DcAmber else DcTextMute,
                    modifier = Modifier.width(24.dp)
                )
                MonogramAvatar(name = player.name, size = 34.dp, highlighted = player.isUser)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (player.isUser) "${player.name} (вы)" else player.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (player.isUser) DcRed else DcText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${player.tag} • ${player.wins} побед",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
                Text(
                    text = "${player.points}",
                    style = MaterialTheme.typography.titleMedium,
                    color = DcText
                )
            }
            if (index < top.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(DcStroke)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        DemoBadge("ТЕСТОВЫЕ ДАННЫЕ")
    }
}

@Composable
private fun PopularTournaments(state: MainUiState, onOpen: (Long) -> Unit) {
    val list = state.snapshot.tournaments.filter {
        it.status == TournamentStatus.LIVE.name || it.status == TournamentStatus.REG_OPEN.name
    }.sortedBy { it.startAt }.take(6)
    if (list.isEmpty()) {
        DcCard(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text("Активных турниров нет", style = MaterialTheme.typography.bodyMedium, color = DcTextMute)
        }
        return
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(list, key = { it.id }) { tournament ->
            DcCard(
                modifier = Modifier.width(258.dp),
                onClick = { onOpen(tournament.id) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(TournamentStatus.parse(tournament.status))
                    Spacer(Modifier.weight(1f))
                    DemoBadge(if (tournament.isDemo) "ДЕМО" else "ЛОКАЛЬНЫЙ")
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tournament.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = DcText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tournament.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FormatBadge(GameFormat.parse(tournament.format))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${state.participantsOf(tournament.id).size}/${tournament.maxTeams}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = DateFormat.dateTime(tournament.startAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
            }
        }
    }
}

@Composable
private fun RecentResults(myMatches: List<UserMatchEntity>, modifier: Modifier = Modifier) {
    if (myMatches.isNotEmpty()) {
        DcCard(modifier = modifier) {
            myMatches.take(3).forEachIndexed { index, match ->
                val win = match.result == MatchOutcome.WIN.name
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${match.scoreFor} : ${match.scoreAgainst}",
                            style = MaterialTheme.typography.titleMedium,
                            color = DcText
                        )
                        Text(
                            text = if (win) "ПОБЕДА" else "ПОРАЖЕНИЕ",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (win) DcGreen else DcRed
                        )
                    }
                }
                if (index < myMatches.take(3).lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(DcStroke)
                    )
                }
            }
        }
        return
    }

    DcCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ваших матчей пока нет", style = MaterialTheme.typography.titleSmall, color = DcText)
            Spacer(Modifier.weight(1f))
            DemoBadge("ТЕСТОВЫЕ ДАННЫЕ")
        }
        Spacer(Modifier.height(8.dp))
        SeedData.demoResults.forEach { result ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${result.teamA} — ${result.teamB}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DcText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(result.tournament, style = MaterialTheme.typography.bodySmall, color = DcTextMute)
                }
                Text(
                    text = "${result.scoreA} : ${result.scoreB}",
                    style = MaterialTheme.typography.titleSmall,
                    color = DcTextDim
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Зарегистрируйтесь на турнир и сыграйте матч, чтобы увидеть свою статистику.",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
    }
}

@Composable
private fun NewsCard(news: SeedData.NewsItem, modifier: Modifier = Modifier) {
    DcCard(modifier = modifier, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(DcRedSoft)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(news.tag, style = MaterialTheme.typography.labelSmall, color = DcRed)
            }
            Spacer(Modifier.width(8.dp))
            Text(news.date, style = MaterialTheme.typography.bodySmall, color = DcTextMute)
        }
        Spacer(Modifier.height(8.dp))
        Text(news.title, style = MaterialTheme.typography.titleSmall, color = DcText)
        Spacer(Modifier.height(4.dp))
        Text(news.body, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
    }
}
