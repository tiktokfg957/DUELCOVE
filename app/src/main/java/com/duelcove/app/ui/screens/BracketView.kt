package com.duelcove.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.duelcove.app.data.db.BracketMatchEntity
import com.duelcove.app.data.db.TeamEntity
import com.duelcove.app.domain.BracketEngine
import com.duelcove.app.domain.MapPool
import com.duelcove.app.domain.MatchStatus
import com.duelcove.app.domain.TournamentStage
import com.duelcove.app.ui.TeamEmblem
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcBlue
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

private val CardWidth = 218.dp
private val CardHeight = 96.dp
private val CardGap = 18.dp
private val ConnectorWidth = 28.dp
private val HeaderHeight = 34.dp

/**
 * Киберспортивная турнирная сетка: колонки раундов, соединительные линии,
 * команды с эмблемами, счёт, статусы и горизонтальная прокрутка на телефоне.
 */
@Composable
fun TeamBracket(
    tournamentId: Long,
    stage: TournamentStage,
    matches: List<BracketMatchEntity>,
    teamsById: Map<Long, TeamEntity>,
    userTeamId: Long?,
    onMatchClick: (BracketMatchEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (matches.isEmpty()) return
    val maxRound = matches.maxOf { it.round }
    val firstRoundCount = matches.count { it.round == 1 }.coerceAtLeast(1)
    val unitHeight = CardHeight + CardGap
    val totalHeight = HeaderHeight + unitHeight * firstRoundCount
    val bundle = BracketMetrics(
        cardWidth = CardWidth,
        cardHeight = CardHeight,
        gap = CardGap,
        connectorWidth = ConnectorWidth,
        headerHeight = HeaderHeight
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Row {
            for (round in 1..maxRound) {
                val roundMatches = matches.filter { it.round == round }.sortedBy { it.slot }
                val factor = 1 shl (round - 1)
                val columnWidth = CardWidth + if (round < maxRound) ConnectorWidth else 0.dp
                Box(
                    modifier = Modifier
                        .width(columnWidth)
                        .height(totalHeight)
                ) {
                    Text(
                        text = BracketEngine.roundTitle(round, maxRound),
                        style = MaterialTheme.typography.labelMedium,
                        color = DcRed,
                        modifier = Modifier.padding(start = 2.dp, top = 6.dp)
                    )
                    if (round < maxRound) {
                        Canvas(Modifier.fillMaxSize()) {
                            val nextFactor = factor * 2
                            val stroke = 1.5.dp.toPx()
                            for (m in roundMatches) {
                                val y1 = bundle.centerYPx(m.slot, factor, density)
                                val nextSlot = m.slot / 2
                                val y2 = bundle.centerYPx(nextSlot, nextFactor, density)
                                val x0 = CardWidth.toPx()
                                val xm = (CardWidth + ConnectorWidth / 2).toPx()
                                val x1 = (CardWidth + ConnectorWidth).toPx()
                                val color = when {
                                    m.finished && m.winnerId != null -> DcRed.copy(alpha = 0.45f)
                                    m.status == MatchStatus.IN_PROGRESS.name -> DcTextDim.copy(alpha = 0.6f)
                                    else -> DcStroke
                                }
                                drawLine(color, Offset(x0, y1), Offset(xm, y1), stroke)
                                drawLine(color, Offset(xm, y1), Offset(xm, y2), stroke)
                                drawLine(color, Offset(xm, y2), Offset(x1, y2), stroke)
                            }
                        }
                    }
                    roundMatches.forEach { match ->
                        val y = HeaderHeight + unitHeight * (match.slot * factor + (factor - 1) / 2f)
                        BracketMatchCard(
                            match = match,
                            teamsById = teamsById,
                            userTeamId = userTeamId,
                            isFinal = round == maxRound,
                            modifier = Modifier
                                .offset(x = 0.dp, y = y)
                                .width(CardWidth)
                                .height(CardHeight),
                            onClick = { onMatchClick(match) }
                        )
                    }
                }
            }
        }
    }
}

private data class BracketMetrics(
    val cardWidth: Dp,
    val cardHeight: Dp,
    val gap: Dp,
    val connectorWidth: Dp,
    val headerHeight: Dp
) {
    fun centerYPx(slot: Int, factor: Int, density: Float): Float {
        val unit = (cardHeight + gap).value
        val top = headerHeight.value + (slot * factor) * unit + (((factor - 1) * unit) / 2f)
        return (top + cardHeight.value / 2f) * density
    }
}

@Composable
private fun BracketMatchCard(
    match: BracketMatchEntity,
    teamsById: Map<Long, TeamEntity>,
    userTeamId: Long?,
    isFinal: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val clickable = match.teamAId != null && match.teamBId != null
    val hasUserTeam = userTeamId != null && (match.teamAId == userTeamId || match.teamBId == userTeamId)
    val border = when {
        hasUserTeam && match.status == MatchStatus.IN_PROGRESS.name -> DcRed.copy(alpha = 0.75f)
        isFinal -> DcRed.copy(alpha = 0.45f)
        else -> DcStroke
    }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (hasUserTeam) DcSurfaceHigh else DcSurface)
            .border(1.dp, border, shape)
            .clickable(enabled = clickable, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        TeamScoreRow(
            team = teamsById[match.teamAId],
            teamId = match.teamAId,
            score = match.scoreA,
            finished = match.finished,
            won = match.finished && match.winnerId != null && match.winnerId == match.teamAId,
            lost = match.finished && match.winnerId != null && match.winnerId != match.teamAId,
            isUser = userTeamId != null && match.teamAId == userTeamId
        )
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .height(1.dp)
                .background(DcStroke)
        )
        TeamScoreRow(
            team = teamsById[match.teamBId],
            teamId = match.teamBId,
            score = match.scoreB,
            finished = match.finished,
            won = match.finished && match.winnerId != null && match.winnerId == match.teamBId,
            lost = match.finished && match.winnerId != null && match.winnerId != match.teamBId,
            isUser = userTeamId != null && match.teamBId == userTeamId
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val status = MatchStatus.parse(match.status)
            val statusColor = when (status) {
                MatchStatus.PENDING, MatchStatus.SCHEDULING -> DcTextMute
                MatchStatus.READY -> DcGreen
                MatchStatus.IN_PROGRESS, MatchStatus.DISPUTED, MatchStatus.NOT_PLAYED -> DcRed
                MatchStatus.AWAITING_RESULT -> DcBlue
                MatchStatus.RESULT_SUBMITTED, MatchStatus.ADMIN_REVIEW -> DcAmber
                MatchStatus.FINISHED -> DcGreen
            }
            Text(
                text = status.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor
            )
            Spacer(Modifier.weight(1f))
            val mapText = if (match.mapIds.isNotBlank()) {
                match.mapIds.split(",").joinToString(" / ") { MapPool.name(it) }
            } else if (clickable) {
                "МАТЧ-КОМНАТА"
            } else {
                ""
            }
            if (mapText.isNotEmpty()) {
                Text(
                    text = mapText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (match.mapIds.isNotBlank()) DcTextDim else DcTextMute,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TeamScoreRow(
    team: TeamEntity?,
    teamId: Long?,
    score: Int,
    finished: Boolean,
    won: Boolean,
    lost: Boolean,
    isUser: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (team != null) {
            TeamEmblem(emblem = team.emblem, tag = team.tag, size = 22.dp)
            Spacer(Modifier.width(6.dp))
        } else {
            Box(
                Modifier
                    .width(22.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(DcSurfaceTop)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = team?.name ?: "Ожидается",
            style = MaterialTheme.typography.bodySmall,
            color = when {
                team == null -> DcTextMute
                lost -> DcTextMute
                isUser -> DcRed
                won -> DcText
                else -> DcTextDim
            },
            fontWeight = if (won) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (finished) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = if (won) DcGreen else DcTextMute,
                fontWeight = if (won) FontWeight.Bold else FontWeight.Normal
            )
        }
        if (won) {
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .width(4.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DcGreen)
            )
        }
    }
}
