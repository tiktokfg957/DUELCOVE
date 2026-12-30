package com.duelcove.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.R
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.domain.MapInfo
import com.duelcove.app.domain.MapPool
import com.duelcove.app.domain.MatchStatus
import com.duelcove.app.domain.VetoActionType
import com.duelcove.app.domain.VetoEngine
import com.duelcove.app.domain.VetoFormat
import com.duelcove.app.domain.VetoSide
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcProgress
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.matchById
import com.duelcove.app.ui.theme.DcAmber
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
import com.duelcove.app.ui.teamById
import com.duelcove.app.ui.vetoActionsOf
import com.duelcove.app.ui.vetoSessionOf

fun mapDrawableRes(mapId: String): Int = when (mapId) {
    "sandstone" -> R.drawable.map_sandstone
    "province" -> R.drawable.map_province
    "rust" -> R.drawable.map_rust
    "breeze" -> R.drawable.map_breeze
    "dune" -> R.drawable.map_dune
    "hanami" -> R.drawable.map_hanami
    "prison" -> R.drawable.map_prison
    else -> R.drawable.map_sandstone
}

@Composable
fun VetoScreen(
    tournamentId: Long,
    matchId: String,
    state: MainUiState,
    viewModel: MainViewModel,
    nav: NavHostController
) {
    val tournament = state.snapshot.tournaments.firstOrNull { it.id == tournamentId }
    val match = state.matchById(matchId)

    LaunchedEffect(matchId) {
        if (match != null && !match.finished && match.teamAId != null && match.teamBId != null) {
            viewModel.startVeto(tournamentId, matchId)
        }
    }

    if (tournament == null || match == null) {
        Column(Modifier.fillMaxSize()) {
            DcHeader(title = "Veto карт", onBack = { nav.popBackStack() })
            EmptyState(
                icon = Icons.Rounded.EmojiEvents,
                title = "Матч не найден",
                text = "Возможно, сетка была обновлена."
            )
        }
        return
    }

    val teamA = state.teamById(match.teamAId)
    val teamB = state.teamById(match.teamBId)
    val session = state.vetoSessionOf(matchId)
    val format = VetoFormat.parse(session?.format ?: tournament.matchFormat)
    val actions = state.vetoActionsOf(matchId)
    val steps = VetoEngine.steps(format)
    val currentStep = session?.currentStep ?: 0
    val finished = session?.finished == true || match.finished || match.status == MatchStatus.FINISHED.name
    val step = if (!finished) VetoEngine.stepAt(format, currentStep) else null
    val takenBy = actions.associate { it.mapId to it }
    val totalSteps = steps.size
    val resultMapIds = when {
        match.mapIds.isNotBlank() -> match.mapIds.split(",").filter { it.isNotBlank() }
        session != null && session.finished && session.resultMaps.isNotBlank() ->
            session.resultMaps.split(",").filter { it.isNotBlank() }
        else -> emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
    ) {
        DcHeader(
            title = "Veto карт",
            subtitle = "${tournament.title} • ${format.label}",
            onBack = { nav.popBackStack() }
        )

        // Матч и команды
        DcCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            borderColor = DcRed.copy(alpha = 0.35f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamSide(teamA, Modifier.weight(1f), Alignment.Start)
                Text(
                    "VS",
                    style = MaterialTheme.typography.labelMedium,
                    color = DcTextMute,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                TeamSide(teamB, Modifier.weight(1f), Alignment.End)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (resultMapIds.isEmpty()) "Маппул матча ещё не определён" else
                    "Маппул матча: ${resultMapIds.joinToString(", ") { MapPool.name(it) }}",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }

        if (finished && resultMapIds.isNotEmpty()) {
            itemResultBlock(resultMapIds, format, teamA, teamB)
            if (actions.isNotEmpty()) {
                SectionHeader(title = "История veto")
                HistoryBlock(actions = actions, state = state)
            }
            DcPrimaryButton(
                text = "Вернуться к турниру",
                icon = Icons.Rounded.CheckCircle,
                onClick = { nav.popBackStack() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
            return@Column
        }

        if (match.finished) {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Text(
                    "Матч уже завершён. Veto карт для него больше не проводится.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
            return@Column
        }

        // Текущий ход
        if (step != null && session != null) {
            val teamId = if (step.side == VetoSide.FIRST) session.firstTeamId else {
                listOfNotNull(match.teamAId, match.teamBId).firstOrNull { it != session.firstTeamId }
            }
            val turnTeam = state.teamById(teamId)
            val actionLabel = if (step.action == VetoActionType.BAN) "БАН КАРТЫ" else "ВЫБОР КАРТЫ"
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                color = DcSurfaceHigh,
                borderColor = if (step.action == VetoActionType.BAN) DcRed.copy(alpha = 0.5f) else DcGreen.copy(alpha = 0.5f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TeamEmblem(
                        emblem = turnTeam?.emblem ?: 0,
                        tag = turnTeam?.tag ?: "??",
                        size = 42.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "ХОД КОМАНДЫ • $actionLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (step.action == VetoActionType.BAN) DcRed else DcGreen
                        )
                        Text(
                            text = turnTeam?.name ?: "Команда",
                            style = MaterialTheme.typography.titleMedium,
                            color = DcText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Капитан: ${turnTeam?.captainName ?: "—"} • шаг ${currentStep + 1} из $totalSteps",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                DcProgress(
                    fraction = if (totalSteps == 0) 0f else currentStep.toFloat() / totalSteps,
                    height = 6.dp,
                    color = if (step.action == VetoActionType.BAN) DcRed else DcGreen
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when (format) {
                        VetoFormat.BO1 -> "BO1: команды поочерёдно банят по 3 карты. Оставшаяся карта станет картой матча."
                        VetoFormat.BO3 -> "BO3: по бану, два пика, ещё по бану. Оставшаяся карта — решающая."
                        VetoFormat.BO5 -> "BO5: по бану, затем по два пика. Оставшаяся карта — решающая."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
            }
        }

        SectionHeader(
            title = if (finished) "Итоговый маппул" else "Карты турнирного пула (${MapPool.maps.size})"
        )

        if (finished && resultMapIds.isNotEmpty()) {
            // На случай если сессия завершена, но match.mapIds ещё пуст.
            itemResultBlock(resultMapIds, format, teamA, teamB)
        } else {
            MapGrid(
                takenBy = takenBy,
                state = state,
                enabled = step != null && session != null,
                bannedHighlight = step?.action == VetoActionType.BAN,
                onSelect = { mapId -> viewModel.vetoChoose(matchId, mapId) }
            )
        }

        if (actions.isNotEmpty()) {
            SectionHeader(title = "История действий")
            HistoryBlock(actions = actions, state = state)
        }

        DcSecondaryButton(
            text = "К сетке турнира",
            onClick = { nav.popBackStack() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun TeamSide(team: TeamEntity?, modifier: Modifier = Modifier, alignment: Alignment.Horizontal) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        TeamEmblem(emblem = team?.emblem ?: 0, tag = team?.tag ?: "??", size = 40.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = team?.name ?: "Ожидается",
            style = MaterialTheme.typography.titleSmall,
            color = if (team == null) DcTextMute else DcText,
            maxLines = 1,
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
    }
}

@Composable
private fun itemResultBlock(
    resultMapIds: List<String>,
    format: VetoFormat,
    teamA: TeamEntity?,
    teamB: TeamEntity?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        DcCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = DcGreen.copy(alpha = 0.5f),
            color = DcSurfaceHigh
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = DcGreen,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "VETO ЗАВЕРШЕНО",
                        style = MaterialTheme.typography.labelSmall,
                        color = DcGreen
                    )
                    Text(
                        text = "${teamA?.name ?: "Команда A"} — ${teamB?.name ?: "Команда B"} • ${format.label}",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcText
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Итоговый маппул матча сохранён. DUELCOVE не управляет игровым лобби Standoff 2: команды играют только выбранные карты.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
        }
        Spacer(Modifier.height(10.dp))
        resultMapIds.forEachIndexed { index, mapId ->
            val map = MapPool.byId(mapId) ?: return@forEachIndexed
            val isDecider = index == resultMapIds.lastIndex
            Column(Modifier.padding(bottom = 12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            1.dp,
                            if (isDecider) DcAmber.copy(alpha = 0.7f) else DcGreen.copy(alpha = 0.5f),
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(mapDrawableRes(map.id)),
                        contentDescription = map.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC0B0C10))
                                )
                            )
                    )
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = when {
                                resultMapIds.size == 1 -> "КАРТА МАТЧА"
                                isDecider -> "РЕШАЮЩАЯ КАРТА (${index + 1})"
                                else -> "КАРТА ${index + 1}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDecider) DcAmber else DcGreen
                        )
                        Text(
                            text = map.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = DcText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapGrid(
    takenBy: Map<String, com.duelcove.app.data.db.VetoActionEntity>,
    state: MainUiState,
    enabled: Boolean,
    bannedHighlight: Boolean,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        MapPool.maps.chunked(2).forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { map ->
                    MapCard(
                        map = map,
                        action = takenBy[map.id],
                        state = state,
                        enabled = enabled && takenBy[map.id] == null,
                        bannedHighlight = bannedHighlight,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelect(map.id) }
                    )
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MapCard(
    map: MapInfo,
    action: com.duelcove.app.data.db.VetoActionEntity?,
    state: MainUiState,
    enabled: Boolean,
    bannedHighlight: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val banned = action?.action == VetoActionType.BAN.name
    val picked = action?.action == VetoActionType.PICK.name
    val borderColor = when {
        banned -> DcRed.copy(alpha = 0.55f)
        picked -> DcGreen
        enabled -> if (bannedHighlight) DcRed.copy(alpha = 0.55f) else DcStroke
        else -> DcStroke
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(150.dp)
            .clip(shape)
            .border(if (picked) 2.dp else 1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Image(
            painter = painterResource(mapDrawableRes(map.id)),
            contentDescription = map.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (banned) 0.35f else 1f)
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x220B0C10), Color(0xDD0B0C10))
                    )
                )
        )
        if (banned) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x660B0C10)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ЗАБАН",
                    style = MaterialTheme.typography.titleMedium,
                    color = DcRed,
                    fontWeight = FontWeight.Black,
                    letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = map.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (banned) DcTextMute else DcText,
                maxLines = 1
            )
            val who = action?.let { state.teamById(it.teamId) }
            when {
                banned -> Text(
                    text = "Бан: ${who?.name ?: "команда"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DcRed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                picked -> Text(
                    text = "Выбор: ${who?.name ?: "команда"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DcGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                enabled -> Text(
                    text = if (bannedHighlight) "Нажмите, чтобы забанить" else "Нажмите, чтобы выбрать",
                    style = MaterialTheme.typography.labelSmall,
                    color = DcTextDim,
                    maxLines = 1
                )
                else -> Text(
                    text = "Ожидает выбора",
                    style = MaterialTheme.typography.labelSmall,
                    color = DcTextMute,
                    maxLines = 1
                )
            }
        }
        if (picked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DcGreen)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("ВЫБРАНА", style = MaterialTheme.typography.labelSmall, color = Color.Black)
            }
        }
    }
}

@Composable
private fun HistoryBlock(
    actions: List<com.duelcove.app.data.db.VetoActionEntity>,
    state: MainUiState
) {
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        contentPadding = 10.dp,
        color = DcSurface
    ) {
        actions.forEachIndexed { index, action ->
            val team = state.teamById(action.teamId)
            val isBan = action.action == VetoActionType.BAN.name
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = DcTextMute,
                    modifier = Modifier.width(20.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isBan) DcRedSoft else Color(0x2635D07F))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isBan) "БАН" else "ПИК",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBan) DcRed else DcGreen
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = MapPool.name(action.mapId),
                        style = MaterialTheme.typography.titleSmall,
                        color = DcText
                    )
                    Text(
                        text = team?.name ?: "Команда",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (index < actions.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(DcSurfaceTop)
                )
            }
        }
    }
}
