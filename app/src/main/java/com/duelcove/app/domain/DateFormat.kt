package com.duelcove.app.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** Форматирование дат и времени на русском языке. */
object DateFormat {
    private val monthsShort = listOf(
        "янв", "фев", "мар", "апр", "мая", "июн",
        "июл", "авг", "сен", "окт", "ноя", "дек"
    )

    private fun toLocal(millis: Long): LocalDateTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())

    /** Пример: "29 дек, 18:40". */
    fun dateTime(millis: Long): String {
        val dt = toLocal(millis)
        return "%d %s, %02d:%02d".format(
            Locale.US, dt.dayOfMonth, monthsShort[dt.monthValue - 1], dt.hour, dt.minute
        )
    }

    /** Пример: "29 дек". */
    fun dayMonth(millis: Long): String {
        val dt = toLocal(millis)
        return "${dt.dayOfMonth} ${monthsShort[dt.monthValue - 1]}"
    }

    /** Пример: "29.12.2026". */
    fun numericDate(millis: Long): String {
        val dt = toLocal(millis)
        return "%02d.%02d.%d".format(Locale.US, dt.dayOfMonth, dt.monthValue, dt.year)
    }

    /** Время до события: "через 2 д 4 ч", "через 5 ч", "через 12 мин", "уже начался". */
    fun timeUntil(targetMillis: Long, now: Long = System.currentTimeMillis()): String {
        val diff = targetMillis - now
        if (diff <= 0) return "уже начался"
        val minutes = diff / 60_000
        val hours = minutes / 60
        val days = hours / 24
        return when {
            days >= 1 -> "через $days д ${hours % 24} ч"
            hours >= 1 -> "через $hours ч ${minutes % 60} мин"
            minutes >= 1 -> "через $minutes мин"
            else -> "меньше чем через минуту"
        }
    }

    /** Прошедшее время: "5 мин назад", "2 ч назад", "вчера", "3 дн назад". */
    fun timeAgo(millis: Long, now: Long = System.currentTimeMillis()): String {
        val diff = now - millis
        if (diff < 60_000) return "только что"
        val minutes = diff / 60_000
        if (minutes < 60) return "$minutes мин назад"
        val hours = minutes / 60
        if (hours < 24) return "$hours ч назад"
        val days = hours / 24
        return if (days == 1L) "вчера" else "$days дн назад"
    }
}
