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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SupportAgent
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
import com.duelcove.app.ui.SyncNote
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.MonogramAvatar
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.StatTile
import com.duelcove.app.ui.theme.DcAmber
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
    var showTicket by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            DcHeader(
                title = "Профиль",
                subtitle = if (state.onlineConfigured) "Онлайн-профиль бойца" else "Локальный профиль бойца",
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
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (profile.isAdmin) DcAmber.copy(alpha = 0.2f) else DcSurfaceHigh)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (profile.isAdmin) "ОРГАНИЗАТОР" else "ИГРОК",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (profile.isAdmin) DcAmber else DcTextDim
                                )
                            }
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
                if (profile.isAdmin) {
                    MenuRow(
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = "Административная панель",
                        subtitle = "Турниры, матчи, споры и технические победы",
                        onClick = { nav.navigate("admin") }
                    )
                }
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
                    icon = Icons.Rounded.PersonAdd,
                    title = "Друзья",
                    subtitle = if (state.incomingFriendRequestCount > 0) "Входящих заявок: ${state.incomingFriendRequestCount}" else "Найти друга по Standoff 2 ID",
                    onClick = { nav.navigate("friends") }
                )
                MenuRow(
                    icon = Icons.Rounded.SupportAgent,
                    title = "Обращение к администратору",
                    subtitle = "Вопрос, жалоба или спорная ситуация",
                    onClick = { showTicket = true }
                )
                MenuRow(
                    icon = Icons.Rounded.Info,
                    title = "О приложении",
                    subtitle = "DUELCOVE 0.4.0",
                    showDivider = false,
                    onClick = { showAbout = true }
                )
            }
        }

        item {
            SyncNote(
                online = state.snapshot.online,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        item {
            DcSecondaryButton(
                text = "Выйти из аккаунта",
                icon = Icons.Rounded.Logout,
                onClick = { viewModel.logout() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }

        item {
            Text(
                text = "DUELCOVE 0.4.0 • командные турниры Standoff 2",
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
            requirePassword = state.onlineConfigured,
            onDismiss = { showEdit = false },
            onSave = { nickname, playerId, password ->
                viewModel.updateProfile(nickname, playerId, password)
                showEdit = false
            }
        )
    }
    if (showTicket) {
        GeneralTicketDialog(
            onDismiss = { showTicket = false },
            onConfirm = { text ->
                viewModel.sendGeneralTicket(text)
                showTicket = false
            }
        )
    }
    if (showAbout) {
        AboutDialog(onlineConfigured = state.onlineConfigured, onDismiss = { showAbout = false })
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
    requirePassword: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit
) {
    var nickname by remember { mutableStateOf(initialNickname) }
    var playerId by remember { mutableStateOf(initialPlayerId) }
    var password by remember { mutableStateOf("") }
    var nickError by remember { mutableStateOf<String?>(null) }
    var idError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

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
                    text = "ID указывается вами и не проверяется через Standoff 2. Изменение ID в онлайн-режиме требует подтверждения паролем.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
                if (requirePassword) {
                    Spacer(Modifier.height(10.dp))
                    DcTextField(
                        value = password,
                        onValueChange = { password = it; passwordError = null },
                        label = "Текущий пароль для подтверждения",
                        password = true,
                        error = passwordError
                    )
                }
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Сохранить",
                onClick = {
                    val newNickError = Validation.nicknameError(nickname)
                    val newIdError = Validation.playerIdError(playerId)
                    val newPassError = if (requirePassword && password.isEmpty()) "Введите текущий пароль" else null
                    nickError = newNickError
                    idError = newIdError
                    passwordError = newPassError
                    if (newNickError == null && newIdError == null && newPassError == null) {
                        onSave(Validation.cleanNickname(nickname), Validation.cleanPlayerId(playerId), password.ifBlank { null })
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
private fun GeneralTicketDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Обращение к администратору", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Опишите вопрос, жалобу или спорную ситуацию. Ответ придёт в уведомления.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = text,
                    onValueChange = { text = it.take(500) },
                    label = "Текст обращения",
                    singleLine = false,
                    minLines = 3
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Отправить",
                enabled = text.trim().length >= 5,
                onClick = { onConfirm(text.trim()) }
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}

@Composable
private fun AboutDialog(onlineConfigured: Boolean, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = {
            Text("О DUELCOVE", style = MaterialTheme.typography.titleLarge, color = DcText)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Версия 0.4.0", style = MaterialTheme.typography.titleSmall, color = DcRed)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "DUELCOVE — платформа организации командных турниров Standoff 2 5 на 5: квалификация с отдельной сеткой и сроком 1–5 дней, основной турнир, матч-комнаты, чат командиров, Ban/Pick карт, выбор создателя лобби, подтверждение результатов и административная панель. Участие бесплатное, без взносов и денежных призов.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (onlineConfigured) "Онлайн-режим: регистрация и вход по игровому нику и паролю (без почты), друзья, заявки, уведомления, команды, турниры, матч-комнаты, чат, Ban/Pick, результаты и обращения синхронизируются через Supabase. Отдельный вход администратора. Room — локальный кэш. Матчи проводятся вручную в Standoff 2." else "Локальный режим: сервер не настроен (нет ключей Supabase в сборке). Турниры, чат и результаты хранятся только на этом устройстве и не видны другим игрокам. Это не онлайн-синхронизация.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "DUELCOVE не запускает Standoff 2, не добавляет игроков в друзья и не создаёт игровое лобби. Игровые ID вводятся вручную и не подтверждаются официальной интеграцией. Уведомления внутренние, push-уведомления не отправляются.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )

            }
        },
        confirmButton = {
            DcPrimaryButton(text = "Понятно", onClick = onDismiss)
        }
    )
}
