package com.duelcove.app.domain

import java.util.Random

/** Матч турнирной сетки (модель без привязки к базе данных). */
data class BracketMatch(
    val id: String,
    val stage: String = TournamentStage.MAIN.name,
    val round: Int,
    val slot: Int,
    val teamAId: Long? = null,
    val teamBId: Long? = null,
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val finished: Boolean = false,
    val winnerId: Long? = null,
    val status: String = MatchStatus.PENDING.name,
    val mapIds: String = ""
)

data class BracketRoundResult(
    val matches: List<BracketMatch>,
    val completed: List<BracketMatch>,
    val championId: Long?,
    val finished: Boolean
)

/**
 * Одно eliminación (single elimination) для команд.
 * Движок чистый: не зависит от Android и базы данных, поэтому его легко тестировать.
 * Одна и та же сетка используется и для квалификации, и для основного турнира.
 */
object BracketEngine {
    fun matchId(tournamentId: Long, stage: String, round: Int, slot: Int): String =
        "$tournamentId:$stage:$round:$slot"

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

    /**
     * Раунд, после которого в квалификации остаётся ровно [qualifiers] команд.
     * Возвращает null, если квалификация не требуется или число проходящих не степень двойки.
     */
    fun qualifierFinalRound(bracketSize: Int, qualifiers: Int): Int? {
        if (qualifiers <= 0 || qualifiers >= bracketSize) return null
        if (qualifiers and (qualifiers - 1) != 0) return null
        var remaining = bracketSize
        var round = 0
        while (remaining > qualifiers) {
            remaining /= 2
            round++
        }
        return round
    }

    /** Создаёт полную сетку. Команды расставляются по посеву, пустые слоты дают проход без игры. */
    fun generate(
        tournamentId: Long,
        seeds: List<Long>,
        stage: String = TournamentStage.MAIN.name
    ): List<BracketMatch> {
        require(seeds.size >= 2) { "Для сетки нужно минимум 2 команды" }
        require(seeds.distinct().size == seeds.size) { "Команды в сетке не должны повторяться" }
        val size = bracketSize(seeds.size)
        val rounds = roundCount(size)
        val order = seedingOrder(size)
        val slots: List<Long?> = order.map { seedNumber -> seeds.getOrNull(seedNumber - 1) }
        val list = mutableListOf<BracketMatch>()
        for (i in 0 until size / 2) {
            list += BracketMatch(
                id = matchId(tournamentId, stage, 1, i),
                stage = stage,
                round = 1,
                slot = i,
                teamAId = slots[i * 2],
                teamBId = slots[i * 2 + 1]
            )
        }
        for (r in 2..rounds) {
            for (i in 0 until (size shr r)) {
                list += BracketMatch(
                    id = matchId(tournamentId, stage, r, i),
                    stage = stage,
                    round = r,
                    slot = i
                )
            }
        }
        return settle(tournamentId, stage, list)
    }

    /**
     * Проводит следующий раунд: доигрывает все матчи самого раннего раунда,
     * где есть готовые пары, и передаёт победителей дальше.
     * [seriesFormat] — формат серии (BO1/BO3/BO5), от него зависит счёт.
     */
    fun playNextRound(
        tournamentId: Long,
        matches: List<BracketMatch>,
        rng: Random,
        stage: String = TournamentStage.MAIN.name,
        seriesFormat: VetoFormat = VetoFormat.BO1
    ): BracketRoundResult {
        val rounds = matches.maxOfOrNull { it.round } ?: 0
        if (rounds == 0) return BracketRoundResult(matches, emptyList(), null, false)

        val byId = matches.associateBy { it.id }.toMutableMap()
        settleMap(tournamentId, stage, rounds, byId)

        val pending = byId.values
            .filter { !it.finished && it.teamAId != null && it.teamBId != null }
            .sortedWith(compareBy({ it.round }, { it.slot }))
        val completed = mutableListOf<BracketMatch>()

        if (pending.isNotEmpty()) {
            val round = pending.first().round
            for (m in pending.filter { it.round == round }) {
                val aWins = rng.nextBoolean()
                val (winnerScore, loserScore) = seriesScore(seriesFormat, rng)
                val done = m.copy(
                    scoreA = if (aWins) winnerScore else loserScore,
                    scoreB = if (aWins) loserScore else winnerScore,
                    finished = true,
                    winnerId = if (aWins) m.teamAId else m.teamBId,
                    status = MatchStatus.FINISHED.name
                )
                byId[done.id] = done
                completed += done
            }
            settleMap(tournamentId, stage, rounds, byId)
        }

        val champion = byId[matchId(tournamentId, stage, rounds, 0)]?.winnerId
        val sorted = byId.values.sortedWith(compareBy({ it.round }, { it.slot }))
        val finished = champion != null && sorted.all { it.finished }
        return BracketRoundResult(sorted, completed, champion, finished)
    }

    /** Победители указанного раунда (для определения прошедших квалификацию). */
    fun winnersOfRound(matches: List<BracketMatch>, round: Int): List<Long> =
        matches.filter { it.round == round && it.finished }
            .sortedBy { it.slot }
            .mapNotNull { it.winnerId }

    private fun seriesScore(format: VetoFormat, rng: Random): Pair<Int, Int> = when (format) {
        VetoFormat.BO1 -> 13 to rng.nextInt(12)
        VetoFormat.BO3 -> 2 to rng.nextInt(2)
        VetoFormat.BO5 -> 3 to rng.nextInt(3)
    }

    private fun settle(
        tournamentId: Long,
        stage: String,
        list: List<BracketMatch>
    ): List<BracketMatch> {
        if (list.isEmpty()) return list
        val rounds = list.maxOf { it.round }
        val byId = list.associateBy { it.id }.toMutableMap()
        settleMap(tournamentId, stage, rounds, byId)
        return byId.values.sortedWith(compareBy({ it.round }, { it.slot }))
    }

    private fun settleMap(
        tournamentId: Long,
        stage: String,
        rounds: Int,
        byId: MutableMap<String, BracketMatch>
    ) {
        var guard = 0
        while (guard++ < 32) {
            var changed = false

            // Проход без игры в первом раунде, если соперник отсутствует.
            for (m in byId.values.toList()) {
                if (m.round != 1 || m.finished) continue
                val a = m.teamAId
                val b = m.teamBId
                if (a != null && b == null) {
                    byId[m.id] = m.copy(
                        finished = true,
                        winnerId = a,
                        scoreA = 13,
                        scoreB = 0,
                        status = MatchStatus.FINISHED.name
                    )
                    changed = true
                } else if (a == null && b != null) {
                    byId[m.id] = m.copy(
                        finished = true,
                        winnerId = b,
                        scoreA = 0,
                        scoreB = 13,
                        status = MatchStatus.FINISHED.name
                    )
                    changed = true
                }
            }

            // Передача победителей в следующий раунд.
            for (m in byId.values.toList()) {
                if (!m.finished || m.winnerId == null || m.round >= rounds) continue
                val nextId = matchId(tournamentId, stage, m.round + 1, m.slot / 2)
                val next = byId[nextId] ?: continue
                val updated = if (m.slot % 2 == 0) {
                    next.copy(teamAId = m.winnerId)
                } else {
                    next.copy(teamBId = m.winnerId)
                }
                val withStatus = if (
                    !updated.finished && updated.teamAId != null && updated.teamBId != null
                ) {
                    updated.copy(status = MatchStatus.LIVE.name)
                } else {
                    updated
                }
                if (withStatus != next) {
                    byId[nextId] = withStatus
                    changed = true
                }
            }
            // Матчи с двумя командами и без результата считаются идущими.
            for (m in byId.values.toList()) {
                if (!m.finished && m.teamAId != null && m.teamBId != null && m.status != MatchStatus.LIVE.name) {
                    byId[m.id] = m.copy(status = MatchStatus.LIVE.name)
                    changed = true
                }
                if (!m.finished && (m.teamAId == null || m.teamBId == null) && m.status != MatchStatus.PENDING.name) {
                    byId[m.id] = m.copy(status = MatchStatus.PENDING.name)
                    changed = true
                }
            }

            if (!changed) break
        }
    }
}
