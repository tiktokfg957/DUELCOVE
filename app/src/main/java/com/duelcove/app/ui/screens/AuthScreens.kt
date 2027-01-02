package com.duelcove.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duelcove.app.data.AuthScreen
import com.duelcove.app.domain.Validation
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.DuelcoveLogo
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.theme.DcAmber
import com.duelcove.app.ui.theme.DcBg
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

private const val SUPPORT_URL = "https://t.me/DUELCOVE"

/** Открывает техническую поддержку: Telegram, если установлен, иначе браузер. */
private fun openSupport(context: Context) {
    val uri = Uri.parse(SUPPORT_URL)
    val telegram = Intent(Intent.ACTION_VIEW, uri).apply { setPackage("org.telegram.messenger") }
    val openedTelegram = runCatching { context.startActivity(telegram); true }.getOrDefault(false)
    if (openedTelegram) return
    val browser = Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    val openedBrowser = runCatching { context.startActivity(browser); true }.getOrDefault(false)
    if (!openedBrowser) {
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://web.telegram.org/k/"))
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(web) }
    }
}

@Composable
fun AuthFlowScreen(state: MainUiState, viewModel: MainViewModel) {
    when (state.authScreen) {
        AuthScreen.Login -> LoginScreen(state, viewModel)
        AuthScreen.Register -> RegisterScreen(state, viewModel)
        AuthScreen.AdminLogin -> AdminLoginScreen(state, viewModel)
    }
}

@Composable
private fun AuthShell(
    title: String,
    subtitle: String,
    adminStyle: Boolean = false,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF22090F), DcBg, DcBg)))
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(40.dp))
        DuelcoveLogo(logoSize = 76.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (adminStyle) "DUELCOVE ADMIN" else "DUELCOVE",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp,
            color = if (adminStyle) DcAmber else DcText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (adminStyle) "ПАНЕЛЬ ВЛАДЕЛЬЦА ПРОЕКТА" else "АРЕНА ЛЮБИТЕЛЬСКИХ ТУРНИРОВ STANDOFF 2",
            style = MaterialTheme.typography.labelSmall,
            color = DcRed,
            letterSpacing = 1.3.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        DcCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = DcText)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
            Spacer(Modifier.height(14.dp))
            content()
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Версия 0.5.0 • DUELCOVE",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun AuthMessageBox(message: String?, busy: Boolean) {
    if (message.isNullOrBlank() && !busy) return
    val positive = message?.contains("отправлен", true) == true ||
        message?.contains("принята", true) == true ||
        message?.contains("изменён", true) == true ||
        message?.contains("обновлён", true) == true
    Spacer(Modifier.height(10.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (positive) Color(0x1435D07F) else Color(0x16FF3142))
            .border(
                1.dp,
                if (positive) Color(0x3335D07F) else Color(0x33FF3142),
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (busy) {
                CircularProgressIndicator(
                    color = DcRed,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = if (busy && message.isNullOrBlank()) "Подождите…" else message.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
        }
    }
}

@Composable
private fun RememberRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(
                checkedColor = DcRed,
                uncheckedColor = DcTextMute,
                checkmarkColor = Color.White
            )
        )
        Spacer(Modifier.width(4.dp))
        Column {
            Text("Запомнить меня", style = MaterialTheme.typography.bodyMedium, color = DcText)
            Text(
                if (checked) "Сессия сохранится в защищённом хранилище устройства. Пароль не сохраняется."
                else "Вход действует до полного закрытия приложения. Пароль не сохраняется.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute
            )
        }
    }
}

@Composable
private fun LoginScreen(state: MainUiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    var nickname by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var remember by remember { mutableStateOf(true) }
    AuthShell(
        title = "Вход в DUELCOVE",
        subtitle = "Войдите по игровому нику и паролю."
    ) {
        DcTextField(
            value = nickname,
            onValueChange = { nickname = it },
            label = "Игровой ник",
            placeholder = "Например, ShadowFox"
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = password,
            onValueChange = { password = it },
            label = "Пароль",
            password = true
        )
        Spacer(Modifier.height(6.dp))
        RememberRow(checked = remember, onChange = { remember = it })
        AuthMessageBox(state.authMessage, state.authBusy)
        Spacer(Modifier.height(14.dp))
        DcPrimaryButton(
            text = "Войти",
            enabled = !state.authBusy,
            onClick = { viewModel.login(Validation.cleanNickname(nickname), password, remember) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        DcSecondaryButton(
            text = "Техническая поддержка",
            icon = Icons.Rounded.SupportAgent,
            onClick = { openSupport(context) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Создать аккаунт",
                style = MaterialTheme.typography.labelMedium,
                color = DcRed,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { viewModel.openAuthScreen(AuthScreen.Register) }
                    .padding(6.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(DcSurfaceHigh)
        )
        Spacer(Modifier.height(12.dp))
        DcSecondaryButton(
            text = "DUELCOVE ADMIN",
            contentColor = DcAmber,
            onClick = { viewModel.openAuthScreen(AuthScreen.AdminLogin) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Отдельный вход владельца проекта. Обычные игроки не могут стать администраторами.",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
    }
}

@Composable
private fun RegisterScreen(state: MainUiState, viewModel: MainViewModel) {
    var nickname by remember { mutableStateOf("") }
    var playerId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordRepeat by remember { mutableStateOf("") }
    var remember by remember { mutableStateOf(true) }
    var nickError by remember { mutableStateOf<String?>(null) }
    var idError by remember { mutableStateOf<String?>(null) }
    var passError by remember { mutableStateOf<String?>(null) }
    var repeatError by remember { mutableStateOf<String?>(null) }

    AuthShell(
        title = "Регистрация",
        subtitle = "Создайте аккаунт по игровому нику, Standoff 2 ID и паролю. Почта не нужна."
    ) {
        DcTextField(
            value = nickname,
            onValueChange = { nickname = it; nickError = null },
            label = "Игровой никнейм",
            placeholder = "3–20 символов",
            error = nickError
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = playerId,
            onValueChange = { playerId = it; idError = null },
            label = "Standoff 2 ID",
            placeholder = "Например, 1234567890",
            error = idError
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = password,
            onValueChange = { password = it; passError = null; repeatError = null },
            label = "Пароль",
            placeholder = "Минимум 8 символов, буквы и цифры",
            password = true,
            error = passError
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = passwordRepeat,
            onValueChange = { passwordRepeat = it; repeatError = null },
            label = "Повтор пароля",
            password = true,
            error = repeatError
        )
        Spacer(Modifier.height(6.dp))
        RememberRow(checked = remember, onChange = { remember = it })
        Text(
            "Standoff 2 ID указывается вами и не проверяется через игру. DUELCOVE не запрашивает данные аккаунта Standoff 2.",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
        AuthMessageBox(state.authMessage, state.authBusy)
        Spacer(Modifier.height(14.dp))
        DcPrimaryButton(
            text = "Зарегистрироваться",
            enabled = !state.authBusy,
            onClick = {
                val nErr = Validation.nicknameError(nickname)
                val iErr = Validation.playerIdError(playerId)
                val pErr = Validation.passwordError(password)
                val rErr = Validation.passwordRepeatError(password, passwordRepeat)
                nickError = nErr
                idError = iErr
                passError = pErr
                repeatError = rErr
                if (nErr == null && iErr == null && pErr == null && rErr == null) {
                    viewModel.submitRegistration(nickname, playerId, password, passwordRepeat, remember)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        DcSecondaryButton(
            text = "У меня уже есть аккаунт",
            onClick = { viewModel.backToLogin() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AdminLoginScreen(state: MainUiState, viewModel: MainViewModel) {
    var adminName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    AuthShell(
        title = "Вход администратора",
        subtitle = "Только для владельца DUELCOVE. Вход по имени администратора и паролю, без почты.",
        adminStyle = true
    ) {
        DcTextField(
            value = adminName,
            onValueChange = { adminName = it; localError = null },
            label = "Имя администратора",
            error = localError
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = password,
            onValueChange = { password = it; localError = null },
            label = "Пароль администратора",
            password = true
        )
        Text(
            "Административная сессия не сохраняется на устройстве. Права проверяются сервером при каждой операции.",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
        AuthMessageBox(state.authMessage, state.authBusy)
        Spacer(Modifier.height(14.dp))
        DcPrimaryButton(
            text = "Войти в панель администратора",
            enabled = !state.authBusy,
            onClick = {
                val err = Validation.adminNameError(adminName)
                if (err != null) localError = err
                else if (password.isEmpty()) localError = "Введите пароль администратора"
                else {
                    localError = null
                    viewModel.adminLogin(adminName, password)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        DcSecondaryButton(
            text = "Назад к входу игрока",
            onClick = { viewModel.backToLogin() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
