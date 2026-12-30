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
import com.duelcove.app.domain.MapPool
import com.duelcove.app.domain.ResultRule
import com.duelcove.app.domain.TournamentStatus
import com.duelcove.app.domain.Validation
import com.duelcove.app.domain.VetoEngine
import com.duelcove.app.domain.VetoFormat
import com.duelcove.app.ui.DcCard
import com.duelcove.app.ui.DcChip
import com.duelcove.app.ui.DcHeader
import com.duelcove.app.ui.DcPrimaryButton
import com.duelcove.app.ui.DcProgress
import com.duelcove.app.ui.DcSecondaryButton
import com.duelcove.app.ui.DcTextField
import com.duelcove.app.ui.DateTimePickerDialog
import com.duelcove.app.ui.EmptyState
import com.duelcove.app.ui.FormatBadge
import com.duelcove.app.ui.MainUiState
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.StatusChip
import com.duelcove.app.ui.SyncNote
import com.duelcove.app.ui.participantsOf
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcStroke
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextDim
import com.duelcove.app.ui.theme.DcTextMute

private val tournamentFilters = listOf(
    "ALL" to "Все",
    TournamentStatus.DRAFT.name to "Черновики",
    TournamentStatus.REG_OPEN.name to "Регистрация",
    TournamentStatus.QUALIFICATION.name to "Квалификация",
    TournamentStatus.QUALIFICATION_FINISHED.name to "Квалификация завершена",
    TournamentStatus.MAIN.name to "Основной турнир",
    TournamentStatus.FINISHED.name to "Завершён"
)

private fun statusOrder(status: String): Int = when (status) {
    TournamentStatus.QUALIFICATION.name -> 0
    TournamentStatus.MAIN.name -> 1
    TournamentStatus.QUALIFICATION_FINISHED.name -> 2
    TournamentStatus.REG_OPEN.name -> 3
    TournamentStatus.DRAFT.name -> 4
    else -> 5
}

/** Входные данные формы настроек турнира. */
data class TournamentSettingsInput(
    val title: String = "",
    val description: String = "",
    val maxTeams: Int = 8,
    val qualifierCount: Int = 4,
    val qualificationDays: Int = 3,
    val matchFormat: VetoFormat = VetoFormat.BO1,
    val mapPool: List<String> = MapPool.defaultPool,
    val resultRule: ResultRule = ResultRule.OPPONENT_CONFIRM,
    val resultRulesText: String = "",
    val startAt: Long = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
)

fun TournamentEntity.toSettingsInput(): TournamentSettingsInput = TournamentSettingsInput(
    title = title,
    description = description,
    maxTeams = maxTeams,
    qualifierCount = qualifierCount,
    qualificationDays = qualificationDays.coerceIn(1, 5),
    matchFormat = VetoFormat.parse(matchFormat),
    mapPool = MapPool.parsePool(mapPool),
    resultRule = ResultRule.parse(resultRule),
    resultRulesText = resultRulesText,
    startAt = startAt
)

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
                    if (state.isAdmin) {
                        IconButton(onClick = { showCreate = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Создать турнир", tint = DcRed)
                        }
                    }
                }
            )
        }
        item {
            SyncNote(
                online = state.snapshot.online,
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
        if (state.isAdmin) {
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
        } else {
            item {
                DcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Создание турниров доступно организатору. Игроки регистрируют команды на турниры и участвуют в матчах.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DcTextMute
                    )
                }
            }
        }
        if (visible.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "Турниров нет",
                    text = if (state.isAdmin) "Создайте командный турнир 5 на 5 или выберите другой фильтр."
                    else "Организатор ещё не создал турниры. Выберите другой фильтр."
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
        TournamentSettingsDialog(
            title = "Новый турнир 5 на 5",
            initial = TournamentSettingsInput(),
            isEdit = false,
            confirmLabel = "Создать черновик",
            onDismiss = { showCreate = false },
            onConfirm = { input ->
                viewModel.createTournament(
                    title = input.title,
                    description = input.description,
                    maxTeams = input.maxTeams,
                    qualifierCount = input.qualifierCount,
                    qualificationDays = input.qualificationDays,
                    matchFormat = input.matchFormat,
                    mapPool = input.mapPool,
                    resultRule = input.resultRule,
                    resultRulesText = input.resultRulesText,
                    startAt = input.startAt
                )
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
    val pool = MapPool.parsePool(tournament.mapPool)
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
                "Квалификация ${tournament.qualificationDays} дн.: проходят ${tournament.qualifierCount} • основной этап: ${tournament.maxTeams} команд"
            } else {
                "Основной турнир: ${tournament.maxTeams} команд • без квалификации"
            },
            style = MaterialTheme.typography.bodySmall,
            color = DcTextDim
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Карт в пуле: ${pool.size} • ${ResultRule.parse(tournament.resultRule).label}",
            style = MaterialTheme.typography.bodySmall,
            color = DcTextMute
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

/** Единый диалог создания турнира и изменения настроек до запуска квалификации. */
@Composable
fun TournamentSettingsDialog(
    title: String,
    initial: TournamentSettingsInput,
    isEdit: Boolean,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (TournamentSettingsInput) -> Unit
) {
    var eventTitle by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var mainTeams by remember { mutableStateOf(initial.maxTeams) }
    var qualifiers by remember { mutableStateOf(initial.qualifierCount) }
    var days by remember { mutableStateOf(initial.qualificationDays.coerceIn(1, 5)) }
    var matchFormat by remember { mutableStateOf(initial.matchFormat) }
    var pool by remember { mutableStateOf(initial.mapPool.toSet()) }
    var resultRule by remember { mutableStateOf(initial.resultRule) }
    var resultRulesText by remember { mutableStateOf(initial.resultRulesText) }
    var startAt by remember { mutableStateOf(initial.startAt) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }
    var poolError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DcSurface,
        title = {
            Text(title, style = MaterialTheme.typography.titleLarge, color = DcText)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (!isEdit) {
                    DcTextField(
                        value = eventTitle,
                        onValueChange = {
                            eventTitle = it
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
                }
                Text("Формат команд", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DcChip(text = "5 на 5 • команды", selected = true, onClick = {})
                }
                Spacer(Modifier.height(12.dp))
                if (!isEdit) {
                    Text("Команд в основном турнире", style = MaterialTheme.typography.titleSmall, color = DcText)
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
                }
                Text("Количество команд, проходящих квалификацию", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = if (mainTeams == 4) listOf(2, 4) else listOf(2, 4, 8)
                    options.forEach { item ->
                        DcChip(
                            text = if (item == mainTeams) "Без квалификации ($item)" else "Проходят $item",
                            selected = qualifiers == item,
                            onClick = { qualifiers = item }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val wildcardSlots = mainTeams - qualifiers
                Text(
                    text = if (qualifiers >= mainTeams) {
                        "Квалификация не проводится: зарегистрированные команды сразу попадают в основной турнир."
                    } else {
                        "Мест организатора в основном турнире: $wildcardSlots. Их можно выдать командам напрямую."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
                Spacer(Modifier.height(12.dp))
                Text("Длительность квалификации", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { item ->
                        DcChip(
                            text = "$item дн.",
                            selected = days == item,
                            onClick = { days = item }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Формат матчей и veto карт", style = MaterialTheme.typography.titleSmall, color = DcText)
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
                Text(
                    "Турнирный пул карт (${pool.size} из ${MapPool.maps.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = DcText
                )
                Spacer(Modifier.height(6.dp))
                MapPool.maps.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { map ->
                            DcChip(
                                text = map.name,
                                selected = map.id in pool,
                                onClick = {
                                    pool = if (map.id in pool) pool - map.id else pool + map.id
                                    poolError = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                val minMaps = matchFormat.mapsInSeries
                Text(
                    text = "Для ${matchFormat.label} нужно минимум $minMaps карт в пуле. Лишние баны отбрасываются автоматически, карты не заканчиваются раньше итогового набора.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
                if (poolError != null) {
                    Text(poolError ?: "", style = MaterialTheme.typography.bodySmall, color = DcRed)
                }
                Spacer(Modifier.height(12.dp))
                Text("Правила подтверждения результатов", style = MaterialTheme.typography.titleSmall, color = DcText)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ResultRule.entries.forEach { rule ->
                        DcChip(
                            text = rule.label,
                            selected = resultRule == rule,
                            onClick = { resultRule = rule },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    resultRule.hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = DcTextMute
                )
                Spacer(Modifier.height(8.dp))
                DcTextField(
                    value = resultRulesText,
                    onValueChange = { resultRulesText = it },
                    label = "Текст правил для участников (необязательно)",
                    singleLine = false,
                    minLines = 2
                )
                if (!isEdit) {
                    Spacer(Modifier.height(12.dp))
                    Text("Дата и время начала турнира", style = MaterialTheme.typography.titleSmall, color = DcText)
                    Spacer(Modifier.height(6.dp))
                    DcSecondaryButton(
                        text = DateFormat.dateTime(startAt),
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            DcPrimaryButton(
                text = confirmLabel,
                onClick = {
                    val newTitleError = if (isEdit) null else Validation.tournamentTitleError(eventTitle)
                    val newDescriptionError = if (isEdit) null else Validation.tournamentDescriptionError(description)
                    val poolValid = VetoEngine.isPoolValid(matchFormat, pool.size)
                    val minMaps = matchFormat.mapsInSeries
                    titleError = newTitleError
                    descriptionError = newDescriptionError
                    poolError = if (poolValid) null else "Выберите минимум $minMaps карт для ${matchFormat.label}"
                    if (newTitleError == null && newDescriptionError == null && poolValid) {
                        onConfirm(
                            TournamentSettingsInput(
                                title = eventTitle,
                                description = description,
                                maxTeams = mainTeams,
                                qualifierCount = qualifiers,
                                qualificationDays = days,
                                matchFormat = matchFormat,
                                mapPool = MapPool.ids.filter { it in pool },
                                resultRule = resultRule,
                                resultRulesText = resultRulesText,
                                startAt = startAt
                            )
                        )
                    }
                }
            )
        },
        dismissButton = {
            DcSecondaryButton(text = "Отмена", onClick = onDismiss)
        }
    )

    if (showDatePicker) {
        DateTimePickerDialog(
            title = "Дата и время начала",
            initialMillis = startAt,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                startAt = it
                showDatePicker = false
            }
        )
    }
}
