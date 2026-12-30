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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.Validation
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.LocalModeNote
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.MonogramAvatar
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.StatTile
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun ProfileScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    val profile = state.profile ?: return
    var showEdit by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            DcHeader(
                title = "Профиль",
                subtitle = "Локальный профиль бойца",
                actions = {
                    IconButton(onClick = { showEdit = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Изменить профиль", tint = DcRed)
                    }
                }
            )
        }

        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                borderColor = DcRed.copy(alpha = 0.35f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonogramAvatar(name = profile.nickname, size = 72.dp, highlighted = true)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = profile.nickname,
                            style = MaterialTheme.typography.headlineSmall,
                            color = DcText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "ID игрока: ${profile.playerId}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DcTextDim
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DcRedSoft)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ID УКАЗАН ПОЛЬЗОВАТЕЛЕМ",
                                style = MaterialTheme.typography.labelSmall,
                                color = DcRed
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "В DUELCOVE с ${DateFormat.numericDate(profile.registeredAt)}. ID не подтверждается через Standoff 2: официальной интеграции пока нет.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("Турниры", state.stats.tournaments.toString(), Modifier.weight(1f))
                StatTile("Матчи", state.stats.matches.toString(), Modifier.weight(1f))
                StatTile("Победы", state.stats.wins.toString(), Modifier.weight(1f), accent = DcGreen)
                StatTile("Винрейт", "${state.stats.winRate}%", Modifier.weight(1f), accent = DcRed)
            }
        }

        item { SectionHeader(title = "Разделы") }
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                contentPadding = 6.dp
            ) {
                MenuRow(
                    icon = Icons.Rounded.History,
                    title = "Статистика и история",
                    subtitle = "Матчи, турниры и достижения",
                    onClick = { nav.navigate("stats") }
                )
                MenuRow(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "Достижения",
                    subtitle = "Открыто ${state.unlockedCount} из ${state.achievements.size}",
                    onClick = { nav.navigate("achievements") }
                )
                MenuRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Уведомления",
                    subtitle = if (state.unreadNotifications > 0) "Непрочитанных: ${state.unreadNotifications}" else "Новых нет",
                    onClick = { nav.navigate("notifications") }
                )
                MenuRow(
                    icon = Icons.Rounded.Info,
                    title = "О приложении",
                    subtitle = "DUELCOVE 0.1.0",
                    showDivider = false,
                    onClick = { showAbout = true }
                )
            }
        }

        item {
            LocalModeNote(
                text = "Локальный режим: профиль, команды, результаты и достижения хранятся на этом устройстве. Они не синхронизируются с другими игроками.",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        item {
            Text(
                text = "DUELCOVE 0.1.0 • локальная командная сборка",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }

    if (showEdit) {
        EditProfileDialog(
            initialNickname = profile.nickname,
            initialPlayerId = profile.playerId,
            onDismiss = { showEdit = false },
            onSave = { nickname, playerId ->
                viewModel.updateProfile(nickname, playerId)
                showEdit = false
            }
        )
    }
    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(DcRedSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = DcRed, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = DcText)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DcTextMute)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = DcTextMute)
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(1.dp)
                    .background(DcSurfaceHigh)
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialNickname: String,
    initialPlayerId: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var nickname by remember { mutableStateOf(initialNickname) }
    var playerId by remember { mutableStateOf(initialPlayerId) }
    var nickError by remember { mutableStateOf<String?>(null) }
    var idError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = {
            Text("Изменить профиль", style = MaterialTheme.typography.titleLarge, color = DcText)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DcTextField(
                    value = nickname,
                    onValueChange = {
                        nickname = it
                        if (nickError != null) nickError = Validation.nicknameError(it)
                    },
                    label = "Игровой никнейм",
                    error = nickError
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
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ID указывается вами и не проверяется через Standoff 2.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Сохранить",
                onClick = {
                    val newNickError = Validation.nicknameError(nickname)
                    val newIdError = Validation.playerIdError(playerId)
                    nickError = newNickError
                    idError = newIdError
                    if (newNickError == null && newIdError == null) {
                        onSave(Validation.cleanNickname(nickname), Validation.cleanPlayerId(playerId))
                    }
                }
            )
        },
        dismissButton = {
            DcSecondaryButton(text = "Отмена", onClick = onDismiss)
        }
    )
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = {
            Text("О DUELCOVE", style = MaterialTheme.typography.titleLarge, color = DcText)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Версия 0.1.0", style = MaterialTheme.typography.titleSmall, color = DcRed)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "DUELCOVE — платформа для сообщества Standoff 2: командные турниры 5 на 5 с квалификацией, основным этапом, сетками, veto карт, рейтингами, статистикой и достижениями. Участие бесплатное, без взносов и денежных призов.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Приложение работает локально: турниры, команды, сетки, veto и результаты хранятся только на этом устройстве (Room и DataStore) и не синхронизируются с другими устройствами. Это не онлайн-платформа и не подключение к Standoff 2.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "ID игрока Standoff 2 вводится вручную и не подтверждается официальной интеграцией. Системные push-уведомления не отправляются: уведомления внутренние.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Архитектура готова к подключению сервера: все операции проходят через репозиторий данных.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(text = "Понятно", onClick = onDismiss)
        }
    )
}
