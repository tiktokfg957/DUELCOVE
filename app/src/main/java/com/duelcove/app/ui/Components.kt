package com.duelcove.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duelcove.app.R
import com.duelcove.app.domain.AchievementId
import com.duelcove.app.domain.GameFormat
import com.duelcove.app.domain.MatchStatus
import com.duelcove.app.domain.NotificationType
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcBlue
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcRedDeep
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcSurfaceTop
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

// ------------------------------------------------------------------ Логотип

/** Оригинальный знак DUELCOVE: красный щит с белой V-образной кромкой. */
@Composable
fun DuelcoveLogo(modifier: Modifier = Modifier, logoSize: Dp = 44.dp) {
    Canvas(modifier = modifier.size(logoSize)) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.03f)
            lineTo(w * 0.93f, h * 0.19f)
            lineTo(w * 0.89f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.97f)
            lineTo(w * 0.11f, h * 0.60f)
            lineTo(w * 0.07f, h * 0.19f)
            close()
        }
        drawPath(
            path = shield,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF4350), Color(0xFFB4122A)),
                startY = 0f,
                endY = h
            )
        )
        val facet = Path().apply {
            moveTo(w * 0.50f, h * 0.72f)
            lineTo(w * 0.89f, h * 0.42f)
            lineTo(w * 0.89f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.97f)
            close()
        }
        drawPath(facet, Color(0x40000000))
        val v = Path().apply {
            moveTo(w * 0.26f, h * 0.34f)
            lineTo(w * 0.40f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.60f)
            lineTo(w * 0.60f, h * 0.34f)
            lineTo(w * 0.74f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.78f)
            close()
        }
        drawPath(v, Color.White)
        drawLine(
            color = Color(0xFF0B0C10),
            start = Offset(w * 0.15f, h * 0.22f),
            end = Offset(w * 0.27f, h * 0.17f),
            strokeWidth = w * 0.05f
        )
        drawLine(
            color = Color(0xFF0B0C10),
            start = Offset(w * 0.85f, h * 0.22f),
            end = Offset(w * 0.73f, h * 0.17f),
            strokeWidth = w * 0.05f
        )
    }
}

/** Блок логотипа + названия для шапок. */
@Composable
fun BrandRow(modifier: Modifier = Modifier, logoSize: Dp = 34.dp, subtitle: String? = "STANDOFF 2 ARENA") {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        DuelcoveLogo(logoSize = logoSize)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "DUELCOVE",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp,
                color = DcText
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = DcRed,
                    letterSpacing = 1.2.sp
                )
            }
        }
    }
}

// ------------------------------------------------------------------ Каркасные элементы

@Composable
fun DcHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (onBack != null) 8.dp else 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад", tint = DcText)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = DcText)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DcTextMute)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(DcRed)
        )
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = DcText, modifier = Modifier.weight(1f))
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = DcRed,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun DcCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = DcSurface,
    borderColor: Color = DcStroke,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val base = modifier
        .clip(shape)
        .background(color)
        .border(1.dp, borderColor, shape)
    if (onClick != null) {
        Box(base.clickable(onClick = onClick)) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    } else {
        Column(base.padding(contentPadding), content = content)
    }
}

// ------------------------------------------------------------------ Чипы и бейджи

@Composable
fun StatusChip(status: TournamentStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        TournamentStatus.DRAFT -> Color(0x2698A1B3) to DcTextDim
        TournamentStatus.REG_OPEN -> Color(0x2635D07F) to DcGreen
        TournamentStatus.QUALIFICATION -> Color(0x265B93FF) to DcBlue
        TournamentStatus.QUALIFICATION_FINISHED -> Color(0x26FFB224) to DcAmber
        TournamentStatus.MAIN -> Color(0x26FF3142) to DcRed
        TournamentStatus.FINISHED -> Color(0x2698A1B3) to DcTextDim
        TournamentStatus.CANCELLED -> Color(0x26FF3142) to DcRed
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(status.label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
    }
}

@Composable
fun MatchStatusChip(status: MatchStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        MatchStatus.PENDING, MatchStatus.SCHEDULING -> Color(0x2698A1B3) to DcTextDim
        MatchStatus.READY -> Color(0x2635D07F) to DcGreen
        MatchStatus.IN_PROGRESS -> Color(0x26FF3142) to DcRed
        MatchStatus.AWAITING_RESULT -> Color(0x265B93FF) to DcBlue
        MatchStatus.RESULT_SUBMITTED -> Color(0x26FFB224) to DcAmber
        MatchStatus.DISPUTED -> Color(0x26FF3142) to DcRed
        MatchStatus.ADMIN_REVIEW -> Color(0x26FFB224) to DcAmber
        MatchStatus.FINISHED -> Color(0x2635D07F) to DcGreen
        MatchStatus.NOT_PLAYED -> Color(0x26FF3142) to DcRed
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(status.label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
    }
}

@Composable
fun FormatBadge(format: GameFormat, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(DcSurfaceTop)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(format.label, style = MaterialTheme.typography.labelSmall, color = DcTextDim)
    }
}

@Composable
fun DcChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) DcRed else DcSurfaceHigh)
            .border(1.dp, if (selected) DcRed else DcStroke, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else DcTextDim,
            maxLines = 1
        )
    }
}

// ------------------------------------------------------------------ Аватары и эмблемы

val EmblemPalettes: List<List<Color>> = listOf(
    listOf(Color(0xFFFF4350), Color(0xFF8E0E22)),
    listOf(Color(0xFF7A5CFF), Color(0xFF3A1E9E)),
    listOf(Color(0xFF2ED3B7), Color(0xFF0E6B78)),
    listOf(Color(0xFFFFA62B), Color(0xFFB45309)),
    listOf(Color(0xFF4C8DFF), Color(0xFF1B3FA8)),
    listOf(Color(0xFFB9C2D6), Color(0xFF4B5568))
)

@Composable
fun TeamEmblem(emblem: Int, tag: String, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val palette = EmblemPalettes[Math.floorMod(emblem, EmblemPalettes.size)]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(palette)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tag.take(3).ifEmpty { "DC" },
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.30f).sp,
            letterSpacing = 0.4.sp,
            maxLines = 1
        )
    }
}

@Composable
fun MonogramAvatar(name: String, size: Dp = 44.dp, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val palette = if (highlighted) listOf(DcRed, DcRedDeep) else EmblemPalettes[Math.floorMod(name.hashCode(), EmblemPalettes.size)]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(palette)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().take(1).uppercase().ifEmpty { "?" },
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.42f).sp
        )
    }
}

/** Настоящая графическая галочка (VectorDrawable) цвета статуса. */
@Composable
fun BadgeIcon(key: String, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    val res = when (key) {
        "purple", "RISING" -> R.drawable.checkbox_purple
        "red", "VERIFIED" -> R.drawable.checkbox_red
        "gold", "ELITE" -> R.drawable.checkbox_gold
        "pink", "MODERATOR" -> R.drawable.checkbox_pink
        "green", "TESTER" -> R.drawable.checkbox_green
        "blue", "CREATOR" -> R.drawable.checkbox_blue
        else -> return
    }
    Image(
        painter = painterResource(id = res),
        contentDescription = "Галочка статуса",
        modifier = modifier.size(size)
    )
}

/** Аватар пользователя: фото из Supabase Storage или монограмма, если фото нет. */
@Composable
fun UserAvatar(
    name: String,
    avatarUrl: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    var bitmap by remember(avatarUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(avatarUrl) {
        bitmap = if (avatarUrl.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val conn = URL(avatarUrl).openConnection()
                conn.connectTimeout = 5000
                conn.readTimeout = 8000
                conn.getInputStream().use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape)
        )
    } else {
        MonogramAvatar(name = name, size = size, modifier = modifier, highlighted = highlighted)
    }
}

// ------------------------------------------------------------------ Прогресс, плитки, поля, кнопки

@Composable
fun DcProgress(fraction: Float, modifier: Modifier = Modifier, height: Dp = 8.dp, color: Color = DcRed) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height))
            .background(DcSurfaceTop)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(height))
                .background(Brush.horizontalGradient(listOf(color, Color(0xFFFF6B5E))))
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = DcText
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(DcSurfaceHigh)
            .border(1.dp, DcStroke, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = DcTextMute, maxLines = 2)
    }
}

@Composable
fun DcTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    password: Boolean = false
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            placeholder = if (placeholder != null) ({ Text(placeholder, color = DcTextMute) }) else null,
            isError = error != null,
            singleLine = singleLine,
            minLines = minLines,
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = if (password) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = DcText,
                unfocusedTextColor = DcText,
                focusedContainerColor = DcSurfaceHigh,
                unfocusedContainerColor = DcSurfaceHigh,
                errorContainerColor = DcSurfaceHigh,
                cursorColor = DcRed,
                focusedBorderColor = DcRed,
                unfocusedBorderColor = DcStroke,
                errorBorderColor = Color(0xFFFF5A5F),
                focusedLabelColor = DcRed,
                unfocusedLabelColor = DcTextMute,
                errorLabelColor = Color(0xFFFF5A5F)
            )
        )
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFF6B70),
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun DcPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DcRed,
            contentColor = Color.White,
            disabledContainerColor = DcSurfaceTop,
            disabledContentColor = DcTextMute
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun DcSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentColor: Color = DcText
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DcStroke),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = DcSurfaceHigh,
            contentColor = contentColor,
            disabledContainerColor = DcSurface,
            disabledContentColor = DcTextMute
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

// ------------------------------------------------------------------ Иконки по смыслу

fun achievementIcon(key: String): ImageVector = when (key) {
    AchievementId.FIRST_STEP.iconKey -> Icons.Rounded.Flag
    AchievementId.ARENA_FIGHTER.iconKey -> Icons.Rounded.Shield
    AchievementId.FIRST_WIN.iconKey -> Icons.Rounded.EmojiEvents
    AchievementId.VETERAN.iconKey -> Icons.Rounded.MilitaryTech
    AchievementId.WIN_STREAK.iconKey -> Icons.Rounded.LocalFireDepartment
    AchievementId.TEAM_PLAYER.iconKey -> Icons.Rounded.Groups
    AchievementId.CAPTAIN.iconKey -> Icons.Rounded.WorkspacePremium
    AchievementId.COLLECTOR.iconKey -> Icons.Rounded.CollectionsBookmark
    AchievementId.ACTIVE_PLAYER.iconKey -> Icons.Rounded.Bolt
    else -> Icons.Rounded.EmojiEvents
}

fun notificationIcon(type: String): ImageVector = when (type) {
    NotificationType.ACHIEVEMENT.name -> Icons.Rounded.EmojiEvents
    NotificationType.TOURNAMENT.name -> Icons.Rounded.Flag
    NotificationType.MATCH.name -> Icons.Rounded.Bolt
    NotificationType.TEAM.name -> Icons.Rounded.Groups
    NotificationType.FRIEND_REQUEST.name,
    NotificationType.FRIEND_ACCEPTED.name,
    NotificationType.FRIEND_DECLINED.name -> Icons.Rounded.PersonAdd
    NotificationType.SUPPORT_NEW.name,
    NotificationType.SUPPORT_REPLY.name,
    NotificationType.SUPPORT_STATUS.name -> Icons.Rounded.SupportAgent
    NotificationType.ACCOUNT_BLOCKED.name,
    NotificationType.ACCOUNT_UNBLOCKED.name -> Icons.Rounded.Shield
    else -> Icons.Rounded.Shield
}

// ------------------------------------------------------------------ Пустое состояние

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    text: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(DcSurfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = DcRed, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = DcText)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = DcTextMute)
    }
}

/** Строка-подсказка о локальном демо-режиме. */
@Composable
fun LocalModeNote(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x14FFB224))
            .border(1.dp, Color(0x33FFB224), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Shield, contentDescription = null, tint = DcAmber, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
    }
}

fun formatDateShort(millis: Long): String = com.duelcove.app.domain.DateFormat.dateTime(millis)

/** Честная пометка о режиме работы: онлайн-синхронизация или локальный режим. */
@Composable
fun SyncNote(online: com.duelcove.app.data.online.OnlineState, modifier: Modifier = Modifier) {
    val connected = online.configured && online.connected
    val bg = if (connected) Color(0x1435D07F) else Color(0x14FFB224)
    val borderColor = if (connected) Color(0x3335D07F) else Color(0x33FFB224)
    val iconTint = if (connected) DcGreen else DcAmber
    val text = if (connected) online.message
    else if (online.configured) online.message.ifBlank { "Онлайн-режим: подключение…" }
    else online.message
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (connected) Icons.Rounded.CloudDone else Icons.Rounded.Shield,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
    }
}
