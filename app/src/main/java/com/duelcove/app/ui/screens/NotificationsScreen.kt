package com.duelcove.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.data.db.NotificationEntity
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.NotificationType
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.SyncNote
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.notificationIcon
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun NotificationsScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    val notifications = state.snapshot.notifications
    LaunchedEffect(Unit) { viewModel.refreshOnline() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Уведомления",
                subtitle = if (state.unreadNotifications > 0) "Непрочитанных: ${state.unreadNotifications}" else "Все прочитано",
                onBack = { nav.popBackStack() }
            )
        }
        item {
            SyncNote(
                online = state.snapshot.online,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
        if (notifications.isNotEmpty() && state.unreadNotifications > 0) {
            item {
                DcSecondaryButton(
                    text = "Прочитать все",
                    icon = Icons.Rounded.DoneAll,
                    onClick = { viewModel.markAllNotificationsRead() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }
        }
        if (notifications.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Notifications,
                    title = "Уведомлений нет",
                    text = "Здесь появятся заявки в друзья, новости о турнирах, матчах и достижениях."
                )
            }
        } else {
            items(notifications, key = { it.id }) { notification ->
                NotificationCard(
                    notification = notification,
                    onClick = { viewModel.markNotificationRead(notification.id) }
                )
            }
        }
    }
}

@Composable
private fun NotificationCard(notification: NotificationEntity, onClick: () -> Unit) {
    val unread = !notification.isRead
    val typeLabel = NotificationType.entries.firstOrNull { it.name == notification.type }?.label ?: "Событие"
    val shape = RoundedCornerShape(18.dp)
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .clip(shape)
                .background(if (unread) DcSurfaceHigh else DcSurface)
                .border(1.dp, if (unread) DcRed.copy(alpha = 0.35f) else DcStroke, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (unread) DcRedSoft else DcSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = notificationIcon(notification.type),
                    contentDescription = typeLabel,
                    tint = if (unread) DcRed else DcTextMute,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = typeLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unread) DcRed else DcTextMute
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = DateFormat.dateTime(notification.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = notification.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = DcText
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextDim
                )
            }
            if (unread) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(DcRed)
                )
            }
        }
    }
}
