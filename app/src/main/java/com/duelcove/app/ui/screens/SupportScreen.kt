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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.data.db.AdminTicketEntity
import com.duelcove.app.data.db.TicketMessageEntity
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.SupportRules
import com.duelcove.app.domain.TicketStatus
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcChip
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.SyncNote
import com.duelcove.app.ui.supportLastMessage
import com.duelcove.app.ui.supportUnreadFor
import com.duelcove.app.ui.ticketMessagesOf
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedSoft
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun statusColor(status: TicketStatus): Color = when (status) {
    TicketStatus.OPEN -> DcAmber
    TicketStatus.IN_PROGRESS -> Color(0xFF5B93FF)
    TicketStatus.CLOSED -> DcGreen
}

@Composable
fun TicketStatusChip(status: TicketStatus, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(status.label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

/** Раздел «Мои обращения»: список обращений пользователя и переписка с поддержкой. */
@Composable
fun SupportScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var showNew by remember { mutableStateOf(false) }
    val tickets = state.snapshot.tickets.sortedByDescending { it.lastMessageAt.coerceAtLeast(it.createdAt) }

    val openChat = selectedId
    if (openChat != null && tickets.any { it.id == openChat }) {
        SupportChatScreen(
            ticketId = openChat,
            state = state,
            viewModel = viewModel,
            isAdmin = false,
            onBack = { selectedId = null },
            onNewTicket = { selectedId = null; showNew = true }
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                DcHeader(
                    title = "Поддержка",
                    subtitle = "Мои обращения",
                    onBack = { nav.popBackStack() }
                )
            }
            item {
                SyncNote(
                    online = state.snapshot.online,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }
            item {
                DcPrimaryButton(
                    text = "Новое обращение",
                    icon = Icons.Rounded.Add,
                    onClick = { showNew = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            if (tickets.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.SupportAgent,
                        title = "Обращений пока нет",
                        text = "Опишите вопрос, жалобу или спорную ситуацию. Ответ придёт в этот раздел и в уведомления."
                    )
                }
            } else {
                items(tickets, key = { "sup-ticket-${it.id}" }) { ticket ->
                    val status = TicketStatus.parse(ticket.status)
                    val last = state.supportLastMessage(ticket)
                    val unread = state.supportUnreadFor(ticket, viewerIsAdmin = false)
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp),
                        onClick = { selectedId = ticket.id },
                        borderColor = if (unread > 0) DcAmber.copy(alpha = 0.6f) else DcStroke
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = ticket.subject.ifBlank { "Обращение №${ticket.id}" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DcText
                                )
                                Spacer(Modifier.height(2.dp))
                                TicketStatusChip(status)
                            }
                            if (unread > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(DcAmber)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Новых: $unread", style = MaterialTheme.typography.labelSmall, color = Color.Black)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = last?.let { (if (it.senderRole == "ADMIN") "Поддержка: " else "Вы: ") + it.text }
                                ?: ticket.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = DcTextDim,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Создано: ${DateFormat.dateTime(ticket.createdAt)} • Последнее сообщение: ${DateFormat.dateTime(last?.createdAt ?: ticket.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DcTextMute
                        )
                    }
                }
            }
        }
    }

    if (showNew) {
        SupportNewTicketDialog(
            onDismiss = { showNew = false },
            onSubmit = { subject, text ->
                viewModel.createSupportTicket(subject, text)
                showNew = false
            }
        )
    }
}

/** Диалог создания нового обращения. */
@Composable
fun SupportNewTicketDialog(onDismiss: () -> Unit, onSubmit: (String, String) -> Unit) {
    var subject by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var subjectError by remember { mutableStateOf<String?>(null) }
    var textError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = { Text("Новое обращение", style = MaterialTheme.typography.titleLarge, color = DcText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DcTextField(
                    value = subject,
                    onValueChange = { subject = it.take(SupportRules.MAX_SUBJECT); subjectError = null },
                    label = "Тема (необязательно)",
                    placeholder = "Например, проблема с матчем",
                    error = subjectError
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = text,
                    onValueChange = { text = it.take(SupportRules.MAX_TEXT); textError = null },
                    label = "Сообщение",
                    singleLine = false,
                    minLines = 4,
                    error = textError
                )
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Отправить",
                onClick = {
                    val sErr = SupportRules.subjectError(subject)
                    val tErr = SupportRules.messageError(text)
                    subjectError = sErr
                    textError = tErr
                    if (sErr == null && tErr == null) onSubmit(subject.trim(), text.trim())
                }
            )
        },
        dismissButton = { DcSecondaryButton(text = "Отмена", onClick = onDismiss) }
    )
}

/** Полноценный чат обращения. Используется пользователем и администратором. */
@Composable
fun SupportChatScreen(
    ticketId: Long,
    state: MainUiState,
    viewModel: MainViewModel,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onNewTicket: (() -> Unit)? = null
) {
    val ticket = state.snapshot.tickets.firstOrNull { it.id == ticketId }
    if (ticket == null) {
        Column(Modifier.fillMaxSize()) {
            DcHeader(title = "Обращение", onBack = onBack)
            EmptyState(
                icon = Icons.Rounded.SupportAgent,
                title = "Обращение не найдено",
                text = "Возможно, данные ещё загружаются или обращение недоступно."
            )
        }
        return
    }
    val messages = state.ticketMessagesOf(ticketId)
    val unread = state.supportUnreadFor(ticket, viewerIsAdmin = isAdmin)
    val status = TicketStatus.parse(ticket.status)
    LaunchedEffect(ticketId, unread) {
        if (unread > 0) viewModel.markTicketRead(ticketId)
    }
    var reply by remember(ticketId) { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) runCatching { listState.animateScrollToItem(messages.lastIndex) }
    }
    val author = if (isAdmin) state.adminUsers.firstOrNull { it.userId == ticket.createdByUserId } else null
    val canReply = isAdmin || SupportRules.canUserReply(ticket.status)

    Column(Modifier.fillMaxSize()) {
        DcHeader(
            title = ticket.subject.ifBlank { "Обращение №${ticket.id}" },
            subtitle = if (isAdmin) {
                listOfNotNull(
                    author?.statikCode?.takeIf { it.isNotBlank() },
                    author?.nickname ?: ticket.createdByName.ifBlank { "Пользователь" },
                    author?.playerId?.takeIf { it.isNotBlank() }?.let { "ID: $it" }
                ).joinToString(" • ")
            } else "Поддержка DUELCOVE",
            onBack = onBack
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TicketStatusChip(status)
            Text(
                text = "№${ticket.id} • создано ${DateFormat.dateTime(ticket.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = DcTextMute
            )
        }
        if (isAdmin) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TicketStatus.entries.forEach { option ->
                    DcChip(
                        text = option.label,
                        selected = status == option,
                        onClick = { viewModel.setTicketStatus(ticket.id, option) }
                    )
                }
            }
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        text = ticket.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DcTextDim,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            items(messages, key = { "tm-${it.id}" }) { message ->
                SupportMessageBubble(message = message, isAdminViewer = isAdmin)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DcSurface)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (!canReply) {
                Text(
                    text = SupportRules.CLOSED_REPLY_ERROR,
                    style = MaterialTheme.typography.bodySmall,
                    color = DcAmber
                )
                Spacer(Modifier.height(6.dp))
                DcPrimaryButton(
                    text = "Создать новое обращение",
                    icon = Icons.Rounded.Add,
                    onClick = { onNewTicket?.invoke() },
                    enabled = onNewTicket != null,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                DcTextField(
                    value = reply,
                    onValueChange = { reply = it.take(SupportRules.MAX_TEXT) },
                    label = if (isAdmin) "Ответ пользователю" else "Ваше сообщение",
                    singleLine = false,
                    minLines = 1
                )
                Spacer(Modifier.height(6.dp))
                DcSecondaryButton(
                    text = "Отправить",
                    enabled = reply.trim().isNotEmpty(),
                    onClick = {
                        val text = reply.trim()
                        if (text.isNotEmpty()) {
                            viewModel.sendTicketMessage(ticket.id, text)
                            reply = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SupportMessageBubble(message: TicketMessageEntity, isAdminViewer: Boolean) {
    val fromSupport = message.senderRole == "ADMIN"
    val own = if (isAdminViewer) fromSupport else !fromSupport
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (own) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (fromSupport) DcSurfaceHigh else DcRedSoft)
                .border(1.dp, if (fromSupport) DcStroke else DcRed.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (fromSupport) "Поддержка DUELCOVE" else (message.senderName.ifBlank { "Пользователь" }),
                style = MaterialTheme.typography.labelSmall,
                color = if (fromSupport) DcRed else DcTextDim,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(3.dp))
            Text(message.text, style = MaterialTheme.typography.bodyMedium, color = DcText)
            Spacer(Modifier.height(4.dp))
            Text(
                text = DateFormat.dateTime(message.createdAt) + " • " +
                    if (message.isRead) "Прочитано" else "Не прочитано",
                style = MaterialTheme.typography.labelSmall,
                color = DcTextMute
            )
        }
    }
}
