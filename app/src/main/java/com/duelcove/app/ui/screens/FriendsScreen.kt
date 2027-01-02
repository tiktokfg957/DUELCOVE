package com.duelcove.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.FriendRequest
import com.duelcove.app.domain.FriendSearchResult
import com.duelcove.app.domain.FriendUser
import com.duelcove.app.domain.FriendsRules
import com.duelcove.app.domain.Validation
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.BadgeIcon
import com.duelcove.app.ui.MonogramAvatar
import com.duelcove.app.ui.UserAvatar
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.SyncNote
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun FriendsScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    var playerId by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var profileToShow by remember { mutableStateOf<FriendUser?>(null) }
    var friendToRemove by remember { mutableStateOf<FriendUser?>(null) }

    LaunchedEffect(Unit) { viewModel.refreshOnline() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Друзья",
                subtitle = if (state.incomingFriendRequestCount > 0) {
                    "Входящих заявок: ${state.incomingFriendRequestCount}"
                } else {
                    "Поиск и заявки в друзья"
                },
                onBack = { nav.popBackStack() }
            )
        }
        item {
            SyncNote(
                online = state.snapshot.online,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }

        item { SectionHeader(title = "Добавить друга") }
        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Text(
                    "Введите Standoff 2 ID игрока. Поиск выполняется на сервере DUELCOVE.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = playerId,
                    onValueChange = {
                        playerId = it
                        localError = null
                        if (state.friendSearch != null || state.friendsMessage != null) {
                            viewModel.clearFriendSearch()
                        }
                    },
                    label = "Standoff 2 ID игрока",
                    placeholder = "Например, 1234567890",
                    error = localError
                )
                Spacer(Modifier.height(10.dp))
                DcPrimaryButton(
                    text = if (state.friendSearching) "Поиск…" else "Найти",
                    icon = Icons.Rounded.Search,
                    enabled = !state.friendSearching && !state.friendsBusy,
                    onClick = {
                        val err = Validation.playerIdError(playerId)
                        if (err != null) {
                            localError = err
                        } else {
                            localError = null
                            viewModel.searchFriend(playerId)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                state.friendSearch?.let { result ->
                    Spacer(Modifier.height(12.dp))
                    SearchResultCard(
                        result = result,
                        busy = state.friendsBusy,
                        badgeKey = state.badgeKeyOf(result.userId),
                        avatarUrl = state.avatarUrlOf(result.userId),
                        onAdd = { viewModel.sendFriendRequest(result.playerId) }
                    )
                }
            }
        }

        if (!state.friendsMessage.isNullOrBlank()) {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    color = DcSurfaceHigh
                ) {
                    Text(
                        text = state.friendsMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DcText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Скрыть",
                        style = MaterialTheme.typography.labelMedium,
                        color = DcRed,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clickableNoRipple { viewModel.clearFriendsMessage() }
                    )
                }
            }
        }

        if (state.friendRequestsIncoming.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Входящие заявки",
                    actionText = "${state.friendRequestsIncoming.size}"
                )
            }
            items(state.friendRequestsIncoming, key = { "in-${it.id}" }) { request ->
                IncomingRequestCard(
                    request = request,
                    busy = state.friendsBusy,
                    onAccept = { viewModel.respondFriendRequest(request.id, true) },
                    onDecline = { viewModel.respondFriendRequest(request.id, false) }
                )
            }
        }

        if (state.friendRequestsOutgoing.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Исходящие заявки",
                    actionText = "${state.friendRequestsOutgoing.size}"
                )
            }
            items(state.friendRequestsOutgoing, key = { "out-${it.id}" }) { request ->
                OutgoingRequestCard(request)
            }
        }

        item {
            SectionHeader(
                title = "Мои друзья",
                actionText = "${state.friends.size}"
            )
        }
        if (state.friends.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Group,
                    title = "Друзей пока нет",
                    text = "Найдите игрока по Standoff 2 ID и отправьте заявку. После принятия он появится в списке друзей."
                )
            }
        } else {
            items(state.friends, key = { it.userId }) { friend ->
                FriendCard(
                    friend = friend,
                    busy = state.friendsBusy,
                    badgeKey = state.badgeKeyOf(friend.userId),
                    avatarUrl = state.avatarUrlOf(friend.userId),
                    onProfile = { profileToShow = friend },
                    onRemove = { friendToRemove = friend }
                )
            }
        }
    }

    profileToShow?.let { friend ->
        AlertDialog(
            onDismissRequest = { profileToShow = null },
            containerColor = DcSurface,
            title = { Text("Профиль игрока", style = MaterialTheme.typography.titleLarge, color = DcText) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    UserAvatar(name = friend.nickname, avatarUrl = state.avatarUrlOf(friend.userId), size = 72.dp, highlighted = true)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(friend.nickname, style = MaterialTheme.typography.titleLarge, color = DcText)
                        val badgeKey = state.badgeKeyOf(friend.userId)
                        if (badgeKey.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            BadgeIcon(key = badgeKey, size = 20.dp)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Standoff 2 ID: ${friend.playerId}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DcTextDim
                    )
                    if (friend.since > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "В друзьях с ${DateFormat.numericDate(friend.since)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextMute
                        )
                    }
                }
            },
            confirmButton = {
                DcPrimaryButton(text = "Закрыть", onClick = { profileToShow = null })
            }
        )
    }

    friendToRemove?.let { friend ->
        AlertDialog(
            onDismissRequest = { friendToRemove = null },
            containerColor = DcSurface,
            title = { Text("Удалить из друзей?", style = MaterialTheme.typography.titleLarge, color = DcText) },
            text = {
                Text(
                    "Игрок ${friend.nickname} (ID: ${friend.playerId}) будет удалён из списка друзей.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DcTextDim
                )
            },
            confirmButton = {
                DcPrimaryButton(
                    text = "Удалить",
                    onClick = {
                        viewModel.removeFriend(friend.userId)
                        friendToRemove = null
                    }
                )
            },
            dismissButton = {
                DcSecondaryButton(text = "Отмена", onClick = { friendToRemove = null })
            }
        )
    }
}

@Composable
private fun SearchResultCard(result: FriendSearchResult, busy: Boolean, badgeKey: String, avatarUrl: String, onAdd: () -> Unit) {
    DcCard(modifier = Modifier.fillMaxWidth(), color = DcSurfaceHigh) {
        if (!result.found) {
            Text(
                text = "Пользователь не найден",
                style = MaterialTheme.typography.titleSmall,
                color = DcText
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Проверьте Standoff 2 ID и попробуйте снова.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute
            )
            return@DcCard
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(name = result.nickname, avatarUrl = avatarUrl, size = 52.dp, highlighted = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(result.nickname, style = MaterialTheme.typography.titleMedium, color = DcText)
                    if (badgeKey.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        BadgeIcon(key = badgeKey, size = 18.dp)
                    }
                }
                Text(
                    "Standoff 2 ID: ${result.playerId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                val status = FriendsRules.statusLabel(result.relation)
                if (status.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (result.relation.name == "FRIEND") DcGreen else DcRed
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (FriendsRules.canSendRequest(result.relation)) {
            DcPrimaryButton(
                text = FriendsRules.actionLabel(result.relation),
                icon = Icons.Rounded.PersonAdd,
                enabled = !busy,
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            DcSecondaryButton(
                text = FriendsRules.actionLabel(result.relation),
                enabled = false,
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun IncomingRequestCard(
    request: FriendRequest,
    busy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonogramAvatar(name = request.nickname, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(request.nickname, style = MaterialTheme.typography.titleSmall, color = DcText)
                Text(
                    "Standoff 2 ID: ${request.playerId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
                Text(
                    "Хочет добавить вас в друзья",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DcSecondaryButton(
                text = "Отклонить",
                enabled = !busy,
                onClick = onDecline,
                modifier = Modifier.weight(1f)
            )
            DcPrimaryButton(
                text = "Принять",
                enabled = !busy,
                onClick = onAccept,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun OutgoingRequestCard(request: FriendRequest) {
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonogramAvatar(name = request.nickname, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(request.nickname, style = MaterialTheme.typography.titleSmall, color = DcText)
                Text(
                    "Standoff 2 ID: ${request.playerId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
            }
            Text(
                text = "Заявка отправлена",
                style = MaterialTheme.typography.labelSmall,
                color = DcRed
            )
        }
    }
}

@Composable
private fun FriendCard(
    friend: FriendUser,
    busy: Boolean,
    badgeKey: String,
    avatarUrl: String,
    onProfile: () -> Unit,
    onRemove: () -> Unit
) {
    DcCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(name = friend.nickname, avatarUrl = avatarUrl, size = 46.dp, highlighted = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(friend.nickname, style = MaterialTheme.typography.titleSmall, color = DcText)
                    if (badgeKey.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        BadgeIcon(key = badgeKey, size = 16.dp)
                    }
                }
                Text(
                    "Standoff 2 ID: ${friend.playerId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DcSecondaryButton(
                text = "Профиль",
                onClick = onProfile,
                modifier = Modifier.weight(1f)
            )
            DcSecondaryButton(
                text = "Удалить",
                contentColor = DcRed,
                enabled = !busy,
                onClick = onRemove,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Кликабельная текстовая ссылка без ripple-индикации. */
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)
