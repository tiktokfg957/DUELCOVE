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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.duelcove.app.data.db.TournamentEntity
import com.duelcove.app.domain.DateFormat
import com.duelcove.app.domain.GameFormat
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.domain.Validation
import com.duelcove.app.domain.VetoFormat
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcChip
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcProgress
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.FormatBadge
import com.duelcove.app.ui.LocalModeNote
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.StatusChip
import com.duelcove.app.ui.participantsOf
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

private val tournamentFilters = listOf(
    "ALL" to "Все",
    TournamentStatus.REG_OPEN.name to "Регистрация",
    TournamentStatus.QUALIFICATION.name to "Квалификация",
    TournamentStatus.MAIN.name to "Основной турнир",
    TournamentStatus.FINISHED.name to "Завершён"
)

private fun statusOrder(status: String): Int = when (status) {
    TournamentStatus.QUALIFICATION.name -> 0
    TournamentStatus.MAIN.name -> 1
    TournamentStatus.REG_OPEN.name -> 2
    else -> 3
}

@Composable
fun TournamentsScreen(state: MainUiState, viewModel: MainViewModel, nav: NavHostController) {
    var filter by remember { mutableStateOf("ALL") }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = state.snapshot.tournaments.filter { filter == "ALL" || it.status == filter }
    val active = filtered.filter { it.status != TournamentStatus.FINISHED.name }
        .sortedWith(compareBy({ statusOrder(it.status) }, { it.startAt }))
    val finished = filtered.filter { it.status == TournamentStatus.FINISHED.name }.sortedByDescending { it.startAt }
    val visible = active + finished

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            DcHeader(
                title = "Турниры",
                subtitle = "Командные турниры Standoff 2 • 5 на 5",
                actions = {
                    IconButton(onClick = { showCreate = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Создать турнир", tint = DcRed)
                    }
                }
            )
        }
        item {
            LocalModeNote(
                text = "Локальный режим: турниры, сетки, veto карт и результаты хранятся только на этом устройстве.",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tournamentFilters) { (key, label) ->
                    DcChip(text = label, selected = filter == key, onClick = { filter = key })
                }
            }
        }
        item {
            DcPrimaryButton(
                text = "Создать командный турнир",
                icon = Icons.Rounded.Add,
                onClick = { showCreate = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }
        if (visible.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "Турниров нет",
                    text = "Создайте командный турнир 5 на 5 или выберите другой фильтр."
                )
            }
        } else {
            items(visible, key = { it.id }) { tournament ->
                TournamentCard(
                    tournament = tournament,
                    participantCount = state.participantsOf(tournament.id).size,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    onClick = { nav.navigate("tournament/${tournament.id}") }
                )
            }
        }
    }

    if (showCreate) {
        CreateTournamentDialog(
            onDismiss = { showCreate = false },
            onCreate = { title, description, maxTeams, qualifiers, format, startAt ->
                viewModel.createTournament(title, description, maxTeams, qualifiers, format, startAt)
                showCreate = false
            }
        )
    }
}

@Composable
private fun TournamentCard(
    tournament: TournamentEntity,
    participantCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val status = TournamentStatus.parse(tournament.status)
    val format = GameFormat.parse(tournament.format)
    val hasQualification = tournament.qualifierCount in 1 until tournament.maxTeams
    val capacity = tournament.maxTeams * 2
    DcCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = tournament.title,
                style = MaterialTheme.typography.titleMedium,
                color = DcText,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            StatusChip(status)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = tournament.description,
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FormatBadge(format)
            Spacer(Modifier.width(8.dp))
            Text(
                text = DateFormat.dateTime(tournament.startAt),
                style = MaterialTheme.typography.bodySmall,
                color = DcTextDim
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = VetoFormat.parse(tournament.matchFormat).label,
                style = MaterialTheme.typography.labelSmall,
                color = DcTextMute
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (hasQualification) {
                "Квалификация: проходят ${tournament.qualifierCount} • основной этап: ${tournament.maxTeams} команд"
            } else {
                "Основной турнир: ${tournament.maxTeams} команд • без квалификации"
            },
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            DcProgress(
                fraction = if (capacity == 0) 0f else participantCount.toFloat() / capacity,
                modifier = Modifier.weight(1f),
                height = 6.dp
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Команд: $participantCount / $capacity",
                style = MaterialTheme.typography.labelMedium,
                color = DcTextDim
            )
        }
    }
}

@Composable
private fun CreateTournamentDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Int, Int, VetoFormat, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var mainTeams by remember { mutableStateOf(8) }
    var qualifiers by remember { mutableStateOf(4) }
    var matchFormat by remember { mutableStateOf(VetoFormat.BO1) }
    var days by remember { mutableStateOf(1) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = {
            Text("Новый турнир 5 на 5", style = MaterialTheme.typography.titleLarge, color = DcText)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Турнир создаётся локально. Участвуют только команды из 5 игроков. Бесплатно, без взносов и денежных призов.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
                Spacer(Modifier.height(12.dp))
                DcTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null) titleError = Validation.tournamentTitleError(it)
                    },
                    label = "Название",
                    placeholder = "Например, Кубок двора",
                    error = titleError
                )
                Spacer(Modifier.height(10.dp))
                DcTextField(
                    value = description,
                    onValueChange = {
                        description = it
                        if (descriptionError != null) descriptionError = Validation.tournamentDescriptionError(it)
                    },
                    label = "Описание (необязательно)",
                    singleLine = false,
                    minLines = 2,
                    error = descriptionError
                )
                Spacer(Modifier.height(12.dp))
                Text("Формат", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DcChip(text = "5 на 5 • команды", selected = true, onClick = {})
                }
                Spacer(Modifier.height(12.dp))
                Text("Команд в основном этапе", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 8).forEach { item ->
                        DcChip(
                            text = item.toString(),
                            selected = mainTeams == item,
                            onClick = {
                                mainTeams = item
                                if (qualifiers > item) qualifiers = item
                            }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Проходят из квалификации", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = if (mainTeams == 4) listOf(2, 4) else listOf(2, 4, 8)
                    options.forEach { item ->
                        DcChip(
                            text = if (item == mainTeams) "Все $item" else item.toString(),
                            selected = qualifiers == item,
                            onClick = { qualifiers = item }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val wildcardSlots = mainTeams - qualifiers
                Text(
                    text = if (qualifiers >= mainTeams) {
                        "Квалификация не проводится: все зарегистрированные команды сразу попадают в основной турнир."
                    } else {
                        "Мест организатора в основном этапе: $wildcardSlots. Такие команды можно допустить напрямую до старта квалификации."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
                Spacer(Modifier.height(12.dp))
                Text("Формат серии и veto карт", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VetoFormat.entries.forEach { item ->
                        DcChip(
                            text = item.label,
                            selected = matchFormat == item,
                            onClick = { matchFormat = item }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Старт", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "Через день", 3 to "Через 3 дня", 7 to "Через неделю").forEach { (d, label) ->
                        DcChip(text = label, selected = days == d, onClick = { days = d })
                    }
                }
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = "Создать",
                onClick = {
                    val newTitleError = Validation.tournamentTitleError(title)
                    val newDescriptionError = Validation.tournamentDescriptionError(description)
                    titleError = newTitleError
                    descriptionError = newDescriptionError
                    if (newTitleError == null && newDescriptionError == null) {
                        val startAt = System.currentTimeMillis() + days * 24L * 60L * 60L * 1000L
                        onCreate(title, description, mainTeams, qualifiers, matchFormat, startAt)
                    }
                }
            )
        },
        dismissButton = {
            DcSecondaryButton(text = "Отмена", onClick = onDismiss)
        }
    )
}
