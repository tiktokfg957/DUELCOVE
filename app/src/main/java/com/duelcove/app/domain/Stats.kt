package com.duelcove.app.domain

import kotlin.math.roundToInt

enum class MatchOutcome { WIN, LOSS }

/** Запись о матче для расчёта статистики. */
data class UserMatchRecord(
    val outcome: MatchOutcome,
    val playedAt: Long
)

/** Статистика игрока. Все значения рассчитываются из сохранённых матчей. */
data class UserStats(
    val tournaments: Int = 0,
    val matches: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val winRate: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val ratingPoints: Int = 1000
)

object StatsCalculator {
    /**
     * Считает статистику по истории матчей.
     * [tournaments] — количество турниров, в которых игрок реально сыграл хотя бы один матч.
     */
    fun compute(records: List<UserMatchRecord>, tournaments: Int = 0): UserStats {
        val sorted = records.sortedBy { it.playedAt }
        var wins = 0
        var losses = 0
        var current = 0
        var best = 0
        for (record in sorted) {
            if (record.outcome == MatchOutcome.WIN) {
                wins++
                current++
                if (current > best) best = current
            } else {
                losses++
                current = 0
            }
        }
        val matches = wins + losses
        val winRate = if (matches == 0) 0 else (wins * 100.0 / matches).roundToInt()
        return UserStats(
            tournaments = tournaments,
            matches = matches,
            wins = wins,
            losses = losses,
            winRate = winRate,
            currentStreak = current,
            bestStreak = best,
            ratingPoints = ratingPoints(wins, losses, tournaments)
        )
    }

    /** Очки рейтинга игрока. */
    fun ratingPoints(wins: Int, losses: Int, tournaments: Int): Int =
        1000 + wins * 40 - losses * 10 + tournaments * 25

    /** Очки рейтинга команды. */
    fun teamRatingPoints(wins: Int, matches: Int): Int {
        val losses = (matches - wins).coerceAtLeast(0)
        return 1000 + wins * 40 - losses * 10
    }
}
