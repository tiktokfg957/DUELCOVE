package com.duelcove.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.compose.material3.AlertDialog
import com.duelcove.app.ui.DcChip
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.theme.DcBlue
import com.duelcove.app.ui.theme.DcGreen
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun ContentCreatorsScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    var selectedTab by remember { mutableStateOf(0) }
    var platform by remember { mutableStateOf("YOUTUBE") }
    var subscribersText by remember { mutableStateOf("") }
    var confirmSend by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "DUELCOVE CONTENT CREATORS",
                subtitle = "Статусы создателей контента и команды",
                onBack = { nav.popBackStack() }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DcSecondaryButton(
                    text = "Контент-мейкеры",
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f),
                    contentColor = if (selectedTab == 0) DcRed else DcTextMute
                )
                DcSecondaryButton(
                    text = "Team DUELCOVE",
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f),
                    contentColor = if (selectedTab == 1) DcRed else DcTextMute
                )
            }
        }

        if (selectedTab == 0) {
            // Контент-мейкеры tab
            item { SectionHeader(title = "Rising Creator") }
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Фиолетовая галочка",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFF9C27B0)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "YouTube — от 500 подписчиков",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Text(
                        text = "Twitch — от 1 000 подписчиков",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Text(
                        text = "TikTok — от 2 000 подписчиков",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Достаточно выполнить порог хотя бы на одной платформе.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            item { SectionHeader(title = "Verified Creator") }
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Красная галочка",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcRed
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "YouTube — от 5 000 подписчиков",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Text(
                        text = "Twitch — от 5 000 подписчиков",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Text(
                        text = "TikTok — от 10 000 подписчиков",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Достаточно выполнить порог хотя бы на одной платформе.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            item { SectionHeader(title = "Elite Creator") }
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Золотая галочка",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFFFFD700)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "YouTube — от 25 000 подписчиков",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Text(
                        text = "Twitch — от 20 000 подписчиков",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Text(
                        text = "TikTok — от 50 000 подписчиков",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextDim
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Достаточно выполнить порог хотя бы на одной платформе.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    color = DcSurfaceHigh
                ) {
                    Text(
                        text = "Подача заявки",
                        style = MaterialTheme.typography.titleMedium,
                        color = DcText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Заявки проверяет администрация. Не выдается статус автоматически только на основании введённого числа подписчиков.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("YOUTUBE", "TWITCH", "TIKTOK").forEach { p ->
                            DcChip(text = p, selected = platform == p, onClick = { platform = p })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    DcTextField(
                        value = subscribersText,
                        onValueChange = { subscribersText = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = "Число подписчиков ($platform)",
                        placeholder = "Например, 500"
                    )
                    Spacer(Modifier.height(8.dp))
                    DcPrimaryButton(
                        text = "Подать заявку на проверку",
                        enabled = state.loggedIn && subscribersText.isNotBlank(),
                        onClick = { confirmSend = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val myApps = state.creatorApplications
                    if (myApps.isNotEmpty()) {
                        Text("Мои заявки", style = MaterialTheme.typography.titleSmall, color = DcText)
                        Spacer(Modifier.height(4.dp))
                        myApps.forEach { app ->
                            Text(
                                text = "${app.platform}: ${app.subscriberCount} — ${when (app.status) { "PENDING" -> "На проверке"; "APPROVED" -> "Одобрена"; "REJECTED" -> "Отклонена"; else -> app.status }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DcTextDim
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        text = "Есть вопросы? Напишите в Telegram",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                    Spacer(Modifier.height(6.dp))
                    DcSecondaryButton(
                        text = "Открыть Telegram @DUELCOVE",
                        onClick = {
                            // Open Telegram
                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/DUELCOVE"))
                            nav.context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            // Team DUELCOVE tab
            item { SectionHeader(title = "Moderator") }
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Розовая галочка",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFF9C27B0)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Статус назначается исключительно администрацией.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            item { SectionHeader(title = "Tester") }
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Зелёная галочка",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcGreen
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Статус назначается исключительно администрацией.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }

            item { SectionHeader(title = "Creator") }
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Синяя галочка",
                        style = MaterialTheme.typography.titleSmall,
                        color = DcBlue
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Статус назначается исключительно администрацией.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }
        }
    }

    if (confirmSend) {
        val count = subscribersText.toLongOrNull() ?: 0L
        AlertDialog(
            onDismissRequest = { confirmSend = false },
            containerColor = DcSurface,
            title = { Text("Отправить заявку?", style = MaterialTheme.typography.titleLarge, color = DcText) },
            text = {
                Text(
                    "Платформа: $platform\nПодписчиков: $count\n\nСтатус назначит администрация после проверки.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DcTextDim
                )
            },
            confirmButton = {
                DcPrimaryButton(text = "Отправить", onClick = {
                    viewModel.applyCreatorStatus(platform, count)
                    confirmSend = false
                })
            },
            dismissButton = {
                DcSecondaryButton(text = "Отмена", onClick = { confirmSend = false })
            }
        )
    }
}