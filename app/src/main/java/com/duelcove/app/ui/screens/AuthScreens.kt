package com.duelcove.app.ui.screens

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
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun AuthFlowScreen(state: MainUiState, viewModel: MainViewModel) {
    when (val screen = state.authScreen) {
        AuthScreen.Login -> LoginScreen(state, viewModel)
        AuthScreen.Register -> RegisterScreen(state, viewModel)
        is AuthScreen.Otp -> OtpScreen(screen, state, viewModel)
        AuthScreen.Forgot -> ForgotScreen(state, viewModel)
        is AuthScreen.ResetCode -> ResetCodeScreen(screen, state, viewModel)
        AuthScreen.ResetDone -> ResetDoneScreen(state, viewModel)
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
            "Версия 0.3.1 • DUELCOVE",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun AuthMessageBox(message: String?, busy: Boolean) {
    if (message.isNullOrBlank() && !busy) return
    Spacer(Modifier.height(10.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (message?.contains("отправлен", true) == true || message?.contains("изменён", true) == true || message?.contains("обновлён", true) == true) Color(0x1435D07F) else Color(0x16FF3142))
            .border(
                1.dp,
                if (message?.contains("отправлен", true) == true || message?.contains("изменён", true) == true) Color(0x3335D07F) else Color(0x33FF3142),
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
                "Сессия сохранится на устройстве. Пароль не сохраняется.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute
            )
        }
    }
}

@Composable
private fun LoginScreen(state: MainUiState, viewModel: MainViewModel) {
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Забыл пароль?",
                style = MaterialTheme.typography.labelMedium,
                color = DcRed,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { viewModel.openAuthScreen(AuthScreen.Forgot) }
                    .padding(6.dp)
            )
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
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var remember by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    AuthShell(
        title = "Регистрация",
        subtitle = "Создайте аккаунт DUELCOVE. Google OAuth не используется."
    ) {
        DcTextField(
            value = nickname,
            onValueChange = { nickname = it; localError = null },
            label = "Игровой ник",
            placeholder = "3–20 символов",
            error = localError?.takeIf { it.contains("ник", true) }
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = playerId,
            onValueChange = { playerId = it; localError = null },
            label = "ID игрока Standoff 2",
            placeholder = "Например, 1234567890",
            error = localError?.takeIf { it.contains("ID", true) || it.contains("ID игрока", true) }
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = email,
            onValueChange = { email = it; localError = null },
            label = "Электронная почта",
            placeholder = "player@example.com",
            error = localError?.takeIf { it.contains("почт", true) }
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = password,
            onValueChange = { password = it; localError = null },
            label = "Пароль",
            placeholder = "Минимум 8 символов, буквы и цифры",
            password = true,
            error = localError?.takeIf { it.contains("Пароль", true) }
        )
        Spacer(Modifier.height(6.dp))
        RememberRow(checked = remember, onChange = { remember = it })
        Text(
            "ID Standoff 2 указывается вами и не проверяется через игру. DUELCOVE не запрашивает данные аккаунта Standoff 2.",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
        AuthMessageBox(state.authMessage ?: localError, state.authBusy)
        Spacer(Modifier.height(14.dp))
        DcPrimaryButton(
            text = "Подтвердить регистрацию",
            enabled = !state.authBusy,
            onClick = {
                val err = Validation.nicknameError(nickname)
                    ?: Validation.playerIdError(playerId)
                    ?: Validation.emailError(email)
                    ?: Validation.passwordError(password)
                if (err != null) {
                    localError = err
                } else {
                    localError = null
                    viewModel.submitRegistration(nickname, playerId, email, password, remember)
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
private fun OtpScreen(screen: AuthScreen.Otp, state: MainUiState, viewModel: MainViewModel) {
    var code by remember { mutableStateOf("") }
    AuthShell(
        title = "Подтверждение почты",
        subtitle = "Регистрация почти завершена."
    ) {
        Text(
            text = "Код подтверждения отправлен на ${screen.maskedEmail}",
            style = MaterialTheme.typography.bodyMedium,
            color = DcText
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Введите 6-значный код из письма. Код действует 10 минут. Профиль станет активен только после подтверждения.",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
        Spacer(Modifier.height(12.dp))
        DcTextField(
            value = code,
            onValueChange = { code = it.filter { ch -> ch.isDigit() }.take(6) },
            label = "Код подтверждения",
            placeholder = "000000"
        )
        AuthMessageBox(state.authMessage, state.authBusy)
        Spacer(Modifier.height(14.dp))
        DcPrimaryButton(
            text = "Подтвердить код",
            enabled = !state.authBusy && code.length == 6,
            onClick = { viewModel.verifyEmailCode(code) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        DcSecondaryButton(
            text = "Отправить код повторно",
            enabled = !state.authBusy,
            onClick = { viewModel.resendEmailCode() },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        DcSecondaryButton(
            text = "Назад к регистрации",
            onClick = { viewModel.backToRegister() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ForgotScreen(state: MainUiState, viewModel: MainViewModel) {
    var email by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    AuthShell(
        title = "Восстановление пароля",
        subtitle = "Укажите почту аккаунта — отправим код восстановления."
    ) {
        DcTextField(
            value = email,
            onValueChange = { email = it; localError = null },
            label = "Электронная почта",
            placeholder = "player@example.com",
            error = localError
        )
        AuthMessageBox(state.authMessage, state.authBusy)
        Spacer(Modifier.height(14.dp))
        DcPrimaryButton(
            text = "Отправить код",
            enabled = !state.authBusy,
            onClick = {
                val err = Validation.emailError(email)
                if (err != null) localError = err
                else {
                    localError = null
                    viewModel.requestPasswordReset(email)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        DcSecondaryButton(
            text = "Назад к входу",
            onClick = { viewModel.backToLogin() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ResetCodeScreen(screen: AuthScreen.ResetCode, state: MainUiState, viewModel: MainViewModel) {
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordRepeat by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    AuthShell(
        title = "Новый пароль",
        subtitle = "Письмо отправлено на ${screen.maskedEmail}."
    ) {
        DcTextField(
            value = code,
            onValueChange = { code = it.filter { ch -> ch.isDigit() }.take(6) },
            label = "Код из письма",
            placeholder = "000000"
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = password,
            onValueChange = { password = it; localError = null },
            label = "Новый пароль",
            placeholder = "Минимум 8 символов, буквы и цифры",
            password = true
        )
        Spacer(Modifier.height(10.dp))
        DcTextField(
            value = passwordRepeat,
            onValueChange = { passwordRepeat = it; localError = null },
            label = "Повторите пароль",
            password = true,
            error = localError
        )
        AuthMessageBox(state.authMessage, state.authBusy)
        Spacer(Modifier.height(14.dp))
        DcPrimaryButton(
            text = "Сменить пароль",
            enabled = !state.authBusy && code.length == 6,
            onClick = {
                val err = Validation.passwordError(password)
                    ?: if (password != passwordRepeat) "Пароли не совпадают" else null
                if (err != null) localError = err
                else {
                    localError = null
                    viewModel.confirmPasswordReset(code, password)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        DcSecondaryButton(
            text = "Отправить код повторно",
            enabled = !state.authBusy,
            onClick = { viewModel.resendResetCode() },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        DcSecondaryButton(
            text = "Назад к входу",
            onClick = { viewModel.backToLogin() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ResetDoneScreen(state: MainUiState, viewModel: MainViewModel) {
    AuthShell(
        title = "Пароль изменён",
        subtitle = "Теперь войдите в DUELCOVE с новым паролем."
    ) {
        Text(
            text = state.authMessage ?: "Пароль успешно изменён.",
            style = MaterialTheme.typography.bodyMedium,
            color = DcGreen
        )
        Spacer(Modifier.height(14.dp))
        DcPrimaryButton(
            text = "Войти",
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
