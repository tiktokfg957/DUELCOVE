package com.duelcove.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duelcove.app.domain.Validation
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.DuelcoveLogo
import com.duelcove.app.ui.theme.DcBg
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

/** Простая регистрация: только никнейм и игровой ID. */
@Composable
fun OnboardingScreen(onSubmit: (String, String, Boolean) -> Unit) {
    var nickname by remember { mutableStateOf("") }
    var playerId by remember { mutableStateOf("") }
    var nickError by remember { mutableStateOf<String?>(null) }
    var idError by remember { mutableStateOf<String?>(null) }
    var isOrganizer by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF22090F), DcBg, DcBg)))
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(52.dp))
        DuelcoveLogo(logoSize = 92.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "DUELCOVE",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            letterSpacing = 5.sp,
            color = DcText
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "АРЕНА ЛЮБИТЕЛЬСКИХ ТУРНИРОВ STANDOFF 2",
            style = MaterialTheme.typography.labelSmall,
            color = DcRed,
            letterSpacing = 1.4.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(36.dp))

        DcCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
            Text("Создать профиль бойца", style = MaterialTheme.typography.titleLarge, color = DcText)
            Spacer(Modifier.height(4.dp))
            Text(
                "Два поля — и вы на арене. Без почты, телефона и пароля.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
            Spacer(Modifier.height(16.dp))
            DcTextField(
                value = nickname,
                onValueChange = {
                    nickname = it
                    if (nickError != null) nickError = Validation.nicknameError(it)
                },
                label = "Игровой никнейм",
                placeholder = "Например, ShadowFox",
                error = nickError
            )
            Spacer(Modifier.height(12.dp))
            DcTextField(
                value = playerId,
                onValueChange = {
                    playerId = it
                    if (idError != null) idError = Validation.playerIdError(it)
                },
                label = "ID игрока Standoff 2",
                placeholder = "Например, 1234567890",
                error = idError
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "ID указываете вы сами. DUELCOVE не проверяет его через Standoff 2.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute
            )
            Spacer(Modifier.height(12.dp))
            com.duelcove.app.ui.DcChip(
                text = if (isOrganizer) "Роль: организатор турниров" else "Роль: игрок (нажмите, если вы организатор)",
                selected = isOrganizer,
                onClick = { isOrganizer = !isOrganizer },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Организатор создаёт турниры, запускает этапы и рассматривает споры. Игрок участвует в матчах и не может менять чужие результаты. В онлайн-режиме права подтверждает сервер.",
                style = MaterialTheme.typography.bodySmall,
                color = DcTextMute
            )
            Spacer(Modifier.height(18.dp))
            DcPrimaryButton(
                text = "Войти на арену",
                onClick = {
                    val newNickError = Validation.nicknameError(nickname)
                    val newIdError = Validation.playerIdError(playerId)
                    nickError = newNickError
                    idError = newIdError
                    if (newNickError == null && newIdError == null) {
                        onSubmit(nickname, playerId, isOrganizer)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Версия 0.4.0 • DUELCOVE",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
        )
        Spacer(Modifier.height(28.dp))
    }
}
