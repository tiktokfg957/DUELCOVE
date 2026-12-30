package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DateFormatTest {
    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour

    @Test
    fun timeUntil_formatsFutureIntervals() {
        val now = 1_000_000_000_000L
        assertEquals("уже начался", DateFormat.timeUntil(now - 1, now))
        assertEquals("через 5 мин", DateFormat.timeUntil(now + 5 * minute, now))
        assertEquals("через 2 ч 30 мин", DateFormat.timeUntil(now + 2 * hour + 30 * minute, now))
        assertEquals("через 2 д 4 ч", DateFormat.timeUntil(now + 2 * day + 4 * hour, now))
    }

    @Test
    fun timeAgo_formatsPastIntervals() {
        val now = 1_000_000_000_000L
        assertEquals("только что", DateFormat.timeAgo(now - 20_000, now))
        assertEquals("5 мин назад", DateFormat.timeAgo(now - 5 * minute, now))
        assertEquals("3 ч назад", DateFormat.timeAgo(now - 3 * hour, now))
        assertEquals("вчера", DateFormat.timeAgo(now - day - hour, now))
        assertEquals("3 дн назад", DateFormat.timeAgo(now - 3 * day, now))
    }

    @Test
    fun dateFormats_haveExpectedShape() {
        val millis = 1_800_000_000_000L
        assertTrue(Regex("""\d{1,2} [а-я]{3}, \d{2}:\d{2}""").matches(DateFormat.dateTime(millis)))
        assertTrue(Regex("""\d{2}\.\d{2}\.\d{4}""").matches(DateFormat.numericDate(millis)))
        assertTrue(Regex("""\d{1,2} [а-я]{3}""").matches(DateFormat.dayMonth(millis)))
    }
}
