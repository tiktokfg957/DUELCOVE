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
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.SectionHeader
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

@Composable
fun StoreScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            DcHeader(
                title = "Магазин DUELCOVE",
                subtitle = "Рамки, баннеры, никнеймы и услуги",
                onBack = { nav.popBackStack() }
            )
        }

        item {
            DcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                color = DcSurfaceHigh
            ) {
                Text(
                    text = "Магазин в разработке",
                    style = MaterialTheme.typography.titleMedium,
                    color = DcText
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Цены, валюту и правила приобретения предоставит администратор позже. Покупки пока не доступны.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
            }
        }

        val categories = listOf(
            "FRAMES" to "Рамки",
            "BANNERS" to "Баннеры",
            "NICKNAMES" to "Никнеймы",
            "SERVICES" to "Услуги"
        )
        categories.forEach { (key, title) ->
            val items = state.storeItems.filter { it.category == key }
            item { SectionHeader(title = title) }
            if (items.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.ShoppingCart,
                        title = "Скоро",
                        text = "$title: товары появятся позже"
                    )
                }
            } else {
                items(items, key = { it.id }) { storeItem ->
                    DcCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(storeItem.name, style = MaterialTheme.typography.titleSmall, color = DcText)
                                if (storeItem.description.isNotBlank()) {
                                    Text(storeItem.description, style = MaterialTheme.typography.bodySmall, color = DcTextDim)
                                }
                            }
                            Text(
                                text = storeItem.price.ifBlank { "Скоро" },
                                style = MaterialTheme.typography.labelMedium,
                                color = DcRed
                            )
                        }
                    }
                }
            }
        }
    }
}