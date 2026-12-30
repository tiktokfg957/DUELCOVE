package com.duelcove.app.domain

import java.util.Random

/** Матч турнирной сетки (модель без привязки к базе данных). */
data class BracketMatch(
    val id: String,
    val round: Int,
    val slot: Int,
    val teamA: String? = null,
    val teamB: String? = null,
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val finished: Boolean = false,
    val winner: String? = null
)

data class BracketRoundResult(
    val matches: List<BracketMatch>,
    val completed: List<BracketMatch>,
    val champion: String?,
    val finished: Boolean
)

/**
 * Одно eliminación (single elimination) на 2, 4 или 8 участников.
 * Движок чистый: не зависит от Android и базы данных, поэтому его легко тестировать.
 */
object BracketEngine {
    fun matchId(tournamentId: Long, round: Int, slot: Int): String = "$tournamentId:$round:$slot"

    fun bracketSize(participants: Int): Int {
        var size = 2
        while (size < participants) size *= 2
        return size
    }

    fun roundCount(size: Int): Int {
        var rounds = 0
        var s = size
        while (s > 1) {
            s /= 2
            rounds++
        }
        return rounds
    }

    fun roundTitle(round: Int, totalRounds: Int): String = when (totalRounds - round) {
        0 -> "Финал"
        1 -> "Полуфинал"
        2 -> "1/4 финала"
        3 -> "1/8 финала"
        else -> "Раунд $round"
    }

    /** Порядок посева: сильные участники встречаются как можно позже. */
    fun seedingOrder(size: Int): List<Int> {
        var order = listOf(1)
        while (order.size < size) {
            val m = order.size * 2 + 1
            order = order.flatMap { listOf(it, m - it) }
        }
        return order
    }

    /** Создаёт полную сетку. Участники расставляются по посеву, пустые слоты дают проход без игры. */
    fun generate(tournamentId: Long, seeds: List<String>): List<BracketMatch> {
        require(seeds.size >= 2) { "Для сетки нужно минимум 2 участника" }
        val size = bracketSize(seeds.size)
        val rounds = roundCount(size)
        val order = seedingOrder(size)
        val slots: List<String?> = order.map { seedNumber -> seeds.getOrNull(seedNumber - 1) }
        val list = mutableListOf<BracketMatch>()
        for (i in 0 until size / 2) {
            list += BracketMatch(
                id = matchId(tournamentId, 1, i),
                round = 1,
                slot = i,
                teamA = slots[i * 2],
                teamB = slots[i * 2 + 1]
            )
        }
        for (r in 2..rounds) {
            for (i in 0 until (size shr r)) {
                list += BracketMatch(id = matchId(tournamentId, r, i), round = r, slot = i)
            }
        }
        return settle(tournamentId, list)
    }

    /**
     * Проводит следующий раунд: доигрывает все матчи самого раннего раунда,
     * где есть готовые пары, и передаёт победителей дальше.
     */
    fun playNextRound(tournamentId: Long, matches: List<BracketMatch>, rng: Random): BracketRoundResult {
        val rounds = matches.maxOfOrNull { it.round } ?: 0
        if (rounds == 0) return BracketRoundResult(matches, emptyList(), null, false)

        val byId = matches.associateBy { it.id }.toMutableMap()
        settleMap(tournamentId, rounds, byId)

        val pending = byId.values
            .filter { !it.finished && it.teamA != null && it.teamB != null }
            .sortedWith(compareBy({ it.round }, { it.slot }))
        val completed = mutableListOf<BracketMatch>()

        if (pending.isNotEmpty()) {
            val round = pending.first().round
            for (m in pending.filter { it.round == round }) {
                val aWins = rng.nextBoolean()
                val high = 13
                val low = rng.nextInt(12)
                val done = m.copy(
                    scoreA = if (aWins) high else low,
                    scoreB = if (aWins) low else high,
                    finished = true,
                    winner = if (aWins) m.teamA else m.teamB
                )
                byId[done.id] = done
                completed += done
            }
            settleMap(tournamentId, rounds, byId)
        }

        val champion = byId[matchId(tournamentId, rounds, 0)]?.winner
        val sorted = byId.values.sortedWith(compareBy({ it.round }, { it.slot }))
        val finished = champion != null && sorted.all { it.finished }
        return BracketRoundResult(sorted, completed, champion, finished)
    }

    private fun settle(tournamentId: Long, list: List<BracketMatch>): List<BracketMatch> {
        if (list.isEmpty()) return list
        val rounds = list.maxOf { it.round }
        val byId = list.associateBy { it.id }.toMutableMap()
        settleMap(tournamentId, rounds, byId)
        return byId.values.sortedWith(compareBy({ it.round }, { it.slot }))
    }

    private fun settleMap(tournamentId: Long, rounds: Int, byId: MutableMap<String, BracketMatch>) {
        var guard = 0
        while (guard++ < 16) {
            var changed = false

            // Проход без игры в первом раунде, если соперник отсутствует.
            for (m in byId.values.toList()) {
                if (m.round != 1 || m.finished) continue
                val a = m.teamA
                val b = m.teamB
                if (a != null && b == null) {
                    byId[m.id] = m.copy(finished = true, winner = a, scoreA = 2, scoreB = 0)
                    changed = true
                } else if (a == null && b != null) {
                    byId[m.id] = m.copy(finished = true, winner = b, scoreA = 0, scoreB = 2)
                    changed = true
                }
            }

            // Передача победителей в следующий раунд.
            for (m in byId.values.toList()) {
                if (!m.finished || m.winner == null || m.round >= rounds) continue
                val nextId = matchId(tournamentId, m.round + 1, m.slot / 2)
                val next = byId[nextId] ?: continue
                val updated = if (m.slot % 2 == 0) next.copy(teamA = m.winner) else next.copy(teamB = m.winner)
                if (updated != next) {
                    byId[nextId] = updated
                    changed = true
                }
            }

            if (!changed) break
        }
    }
}
