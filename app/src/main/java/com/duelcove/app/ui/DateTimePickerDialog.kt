package com.duelcove.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Диалог выбора даты и времени: сначала дата, затем время. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimePickerDialog(
    title: String,
    initialMillis: Long,
    confirmLabel: String = "Сохранить",
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val initial = Instant.ofEpochMilli(initialMillis).atZone(zone)
    var pickedDateMillis by remember {
        mutableStateOf(
            initial.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
    }
    var hour by remember { mutableStateOf(initial.hour) }
    var minute by remember { mutableStateOf(initial.minute) }
    var showTime by remember { mutableStateOf(false) }

    if (!showTime) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = pickedDateMillis)
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                DcPrimaryButton(
                    text = "Далее",
                    onClick = {
                        dateState.selectedDateMillis?.let { pickedDateMillis = it }
                        showTime = true
                    }
                )
            },
            dismissButton = {
                DcSecondaryButton(text = "Отмена", onClick = onDismiss)
            }
        ) {
            DatePicker(state = dateState, title = { Text(title, color = DcText) })
        }
    } else {
        val timeState = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = DcSurface,
            title = {
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = DcText)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Выберите время",
                        style = MaterialTheme.typography.bodySmall,
                        color = com.duelcove.app.ui.theme.DcTextMute
                    )
                }
            },
            text = {
                Column {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                DcPrimaryButton(
                    text = confirmLabel,
                    onClick = {
                        hour = timeState.hour
                        minute = timeState.minute
                        val date: LocalDate = Instant.ofEpochMilli(pickedDateMillis)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                        val millis = date.atTime(hour, minute)
                            .atZone(zone).toInstant().toEpochMilli()
                        onConfirm(millis)
                    }
                )
            },
            dismissButton = {
                DcSecondaryButton(text = "Назад", onClick = { showTime = false })
            }
        )
    }
}
