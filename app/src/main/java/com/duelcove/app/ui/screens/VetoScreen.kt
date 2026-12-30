package com.duelcove.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duelcove.app.R
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.data.db.VetoActionEntity
import com.duelcove.app.domain.MapInfo
import com.duelcove.app.domain.MapPool
import com.duelcove.app.domain.MatchStatus
import com.duelcove.app.domain.VetoActionType
import com.duelcove.app.domain.VetoEngine
import com.duelcove.app.domain.VetoFormat
import com.duelcove.app.domain.VetoSide
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcProgress
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.canActForTeam
import com.duelcove.app.ui.teamById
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

/** Секция Ban/Pick внутри матч-комнаты. Ход принадлежит капитану команды по правилам формата. */
@Composable
fun VetoSection(
    tournament: TournamentEntity,
    match: BracketMatchEntity,
    state: MainUiState,
    viewModel: MainViewModel
) {
    val matchId = match.matchId
    val teamA = state.teamById(match.teamAId)
    val teamB = state.teamById(match.teamBId)
    val session = state.vetoSessionOf(matchId)
    val pool = MapPool.parsePool(tournament.mapPool)
    val poolMaps = pool.mapNotNull { MapPool.byId(it) }
    val format = VetoFormat.parse(session?.format ?: tournament.matchFormat)
    val actions = state.vetoActionsOf(matchId)
    val steps = VetoEngine.steps(format, pool.size)
    val currentStep = session?.currentStep ?: 0
    val matchClosed = match.finished || MatchStatus.parse(match.status) == MatchStatus.NOT_PLAYED
    val finished = session?.finished == true || match.mapIds.isNotBlank()
    val step = if (!finished && session != null && !matchClosed) VetoEngine.stepAt(format, currentStep, pool.size) else null
    val takenBy = actions.associate { it.mapId to it }
    val totalSteps = steps.size
    val resultMapIds = when {
        match.mapIds.isNotBlank() -> match.mapIds.split(",").filter { it.isNotBlank() }
        session != null && session.finished && session.resultMaps.isNotBlank() ->
            session.resultMaps.split(",").filter { it.isNotBlank() }
        else -> emptyList()
    }

    val turnTeamId = step?.let { s ->
        if (s.side == VetoSide.FIRST) session?.firstTeamId
        else listOfNotNull(match.teamAId, match.teamBId).firstOrNull { it != session?.firstTeamId }
    }
    val canActNow = turnTeamId != null && state.canActForTeam(turnTeamId)
    val canStartVeto = !matchClosed && match.teamAId != null && match.teamBId != null &&
        !finished && session == null &&
        (state.canActForTeam(match.teamAId) || state.canActForTeam(match.teamBId))

    SectionHeader(title = "Ban/Pick карт • ${format.label}")

    if (resultMapIds.isEmpty() && session == null) {
        DcCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            color = DcSurfaceHigh
        ) {
            Text(
                text = "Пул турнира: ${poolMaps.joinToString(", ") { it.name }}. Порядок ходов определяется форматом ${format.label}.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
            Spacer(Modifier.height(10.dp))
            if (matchClosed) {
                Text(
                    "Матч закрыт: Ban/Pick не проводился.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            } else if (canStartVeto) {
                DcPrimaryButton(
                    text = "Начать Ban/Pick",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.startVeto(matchId) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Карты банят и выбирают команды по очереди. Забаненную карту нельзя выбрать повторно. Результат сохраняется на сервере.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            } else {
                Text(
                    text = "Ожидает запуска Ban/Pick капитаном одной из команд.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }
    }

    if (step != null && session != null) {
        val turnTeam = state.teamById(turnTeamId)
        val actionLabel = if (step.action == VetoActionType.BAN) "БАН КАРТЫ" else "ВЫБОР КАРТЫ"
        DcCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            color = DcSurfaceHigh,
            borderColor = if (step.action == VetoActionType.BAN) DcRed.copy(alpha = 0.5f) else DcGreen.copy(alpha = 0.5f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamEmblem(emblem = turnTeam?.emblem ?: 0, tag = turnTeam?.tag ?: "??", size = 40.dp)
                Spacer(Modifier.width(10.dp))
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
            Spacer(Modifier.height(8.dp))
            DcProgress(
                fraction = if (totalSteps == 0) 0f else currentStep.toFloat() / totalSteps,
                height = 6.dp,
                color = if (step.action == VetoActionType.BAN) DcRed else DcGreen
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (canActNow) {
                    "Ваш ход. Нажмите на карту, чтобы ${if (step.action == VetoActionType.BAN) "забанить" else "выбрать"} её."
                } else {
                    "Ожидает действий капитана команды «${turnTeam?.name ?: "—"}»."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (canActNow) DcText else DcAmber
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when (format) {
                    VetoFormat.BO1 -> "BO1: команды поочерёдно банят карты, оставшаяся карта станет картой матча."
                    VetoFormat.BO3 -> "BO3: баны, два пика, ещё баны; оставшаяся карта — решающая. Итог — 3 карты."
                    VetoFormat.BO5 -> "BO5: баны, затем четыре пика; оставшаяся карта — решающая. Итог — 5 карт."
                },
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute
            )
        }
    }

    if (finished && resultMapIds.isNotEmpty()) {
        ResultMapsBlock(resultMapIds, teamA, teamB)
    } else if (session != null && !matchClosed) {
        SectionHeader(title = if (session.finished) "Итоговый маппул" else "Карты турнирного пула (${poolMaps.size})")
        MapGrid(
            maps = poolMaps,
            takenBy = takenBy,
            state = state,
            enabled = step != null && canActNow,
            bannedHighlight = step?.action == VetoActionType.BAN,
            onSelect = { mapId -> viewModel.vetoChoose(matchId, mapId) }
        )
        if (actions.isEmpty()) {
            Text(
                text = "Ходы ещё не сделаны. Карты пула: ${poolMaps.joinToString(", ") { it.name }}.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }
    }

    if (actions.isNotEmpty()) {
        SectionHeader(title = "История Ban/Pick")
        HistoryBlock(actions = actions, state = state)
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
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ResultMapsBlock(resultMapIds: List<String>, teamA: TeamEntity?, teamB: TeamEntity?) {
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
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DcGreen, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("BAN/PICK ЗАВЕРШЕНО", style = MaterialTheme.typography.labelSmall, color = DcGreen)
                    Text(
                        text = "${teamA?.name ?: "Команда A"} — ${teamB?.name ?: "Команда B"}",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcText
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Итоговый набор карт сохранён. DUELCOVE не управляет игровым лобби Standoff 2: карты выставляют игроки вручную.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
        }
        Spacer(Modifier.height(10.dp))
        resultMapIds.forEachIndexed { index, mapId ->
            val map = MapPool.byId(mapId) ?: return@forEachIndexed
            val isDecider = index == resultMapIds.lastIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .height(140.dp)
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
                        .background(Brush.verticalGradient(listOf(Color(0x330B0C10), Color(0xDD0B0C10))))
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
                    Text(map.name, style = MaterialTheme.typography.headlineSmall, color = DcText)
                }
            }
        }
    }
}

@Composable
private fun MapGrid(
    maps: List<MapInfo>,
    takenBy: Map<String, VetoActionEntity>,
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
        maps.chunked(2).forEach { row ->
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
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MapCard(
    map: MapInfo,
    action: VetoActionEntity?,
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
        enabled -> if (bannedHighlight) DcRed.copy(alpha = 0.55f) else DcGreen.copy(alpha = 0.6f)
        else -> DcStroke
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(140.dp)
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
                .background(Brush.verticalGradient(listOf(Color(0x220B0C10), Color(0xDD0B0C10))))
        )
        if (banned) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x660B0C10)),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = DcRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "ЗАБАН",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcRed,
                        fontWeight = FontWeight.Black
                    )
                }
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
                    color = DcGreen,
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
private fun HistoryBlock(actions: List<VetoActionEntity>, state: MainUiState) {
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
                    Text(MapPool.name(action.mapId), style = MaterialTheme.typography.titleSmall, color = DcText)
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
