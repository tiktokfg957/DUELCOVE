package com.duelcove.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.domain.AchievementProgress
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcProgress
import com.duelcove.app.ui.LocalModeNote
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.achievementIcon
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcSurfaceTop
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun AchievementsScreen(state: MainUiState, nav: NavHostController) {
    val total = state.achievements.size
    val unlocked = state.unlockedCount
    val sorted = state.achievements.sortedWith(
        compareByDescending<AchievementProgress> { it.unlocked }.thenBy { it.def.id.ordinal }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Достижения",
                subtitle = "Открыто $unlocked из $total",
                onBack = { nav.popBackStack() }
            )
        }
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                borderColor = DcRed.copy(alpha = 0.35f)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = unlocked.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = DcRed
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "из $total открыто",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DcTextDim,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                DcProgress(if (total == 0) 0f else unlocked.toFloat() / total, height = 10.dp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Достижения открываются автоматически, когда выполнено условие. Прогресс сохраняется после перезапуска приложения.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }
        item {
            LocalModeNote(
                text = "Достижения считаются по вашим локальным данным: профилю, командам и сыгранным матчам.",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
        items(sorted, key = { it.def.id.name }) { item ->
            AchievementCard(item)
        }
    }
}

@Composable
private fun AchievementCard(item: AchievementProgress) {
    val unlocked = item.unlocked
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
        borderColor = if (unlocked) DcRed.copy(alpha = 0.45f) else DcStroke,
        color = if (unlocked) DcSurfaceHigh else com.duelcove.app.ui.theme.DcSurface
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) DcRedSoft else DcSurfaceTop)
                    .border(1.dp, if (unlocked) DcRed.copy(alpha = 0.5f) else DcStroke, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = achievementIcon(item.def.id.iconKey),
                    contentDescription = item.def.title,
                    tint = if (unlocked) DcRed else DcTextMute,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.def.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (unlocked) DcText else DcTextDim,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = if (unlocked) "Открыто" else "Закрыто",
                        tint = if (unlocked) DcGreen else DcTextMute,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.def.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (unlocked) DcTextDim else DcTextMute
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Условие: ${item.def.condition}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DcProgress(
                        fraction = item.fraction,
                        modifier = Modifier.weight(1f),
                        height = 6.dp,
                        color = if (unlocked) DcGreen else DcRed
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "${item.current} / ${item.target}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (unlocked) DcGreen else DcTextDim
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when {
                        unlocked && item.unlockedAt != null ->
                            "Получено: ${DateFormat.dateTime(item.unlockedAt)}"
                        unlocked -> "Получено"
                        else -> "Состояние: закрыто"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) DcGreen else DcTextMute
                )
            }
        }
    }
}
