package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StatsCalculatorTest {

    private fun win(at: Long) = UserMatchRecord(MatchOutcome.WIN, at)
    private fun loss(at: Long) = UserMatchRecord(MatchOutcome.LOSS, at)

    @Test
    fun emptyHistory_givesZeroStats() {
        val stats = StatsCalculator.compute(emptyList())
        assertEquals(0, stats.matches)
        assertEquals(0, stats.wins)
        assertEquals(0, stats.losses)
        assertEquals(0, stats.winRate)
        assertEquals(0, stats.currentStreak)
        assertEquals(0, stats.bestStreak)
        assertEquals(1000, stats.ratingPoints)
    }

    @Test
    fun countsWinsLossesAndWinRate() {
        val stats = StatsCalculator.compute(
            listOf(win(1), loss(2), win(3), win(4), loss(5)),
            tournaments = 2
        )
        assertEquals(5, stats.matches)
        assertEquals(3, stats.wins)
        assertEquals(2, stats.losses)
        assertEquals(60, stats.winRate)
        assertEquals(0, stats.currentStreak)
        assertEquals(2, stats.bestStreak)
        assertEquals(2, stats.tournaments)
        // 1000 + 3*40 - 2*10 + 2*25 = 1150
        assertEquals(1150, stats.ratingPoints)
    }

    @Test
    fun streakIsCalculatedInTimeOrder() {
        val stats = StatsCalculator.compute(
            listOf(win(30), win(10), win(20), loss(40), win(50), win(60), win(70))
        )
        assertEquals(3, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
    }

    @Test
    fun allWins_fullWinRate() {
        val stats = StatsCalculator.compute(listOf(win(1), win(2), win(3)))
        assertEquals(100, stats.winRate)
        assertEquals(3, stats.currentStreak)
    }

    @Test
    fun teamRatingPoints_formula() {
        assertEquals(1000, StatsCalculator.teamRatingPoints(0, 0))
        assertEquals(1000 + 14 * 40 - 6 * 10, StatsCalculator.teamRatingPoints(14, 20))
        assertEquals(980, StatsCalculator.teamRatingPoints(0, 2))
    }
}
