package com.duelcove.app.domain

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

/**
 * Одно eliminación (single elimination) для команд.
 * Движок чистый: не зависит от Android и базы данных, поэтому его легко тестировать.
 * Победители определяются только подтверждёнными результатами или решением администратора.
 * Случайная симуляция матчей в движке отсутствует.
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
     * Применяет подтверждённый результат матча: фиксирует победителя, счёт и передаёт
     * победителя в следующий раунд. Если матч финальный, возвращает обновлённую сетку.
     */
    fun applyResult(
        tournamentId: Long,
        stage: String,
        matches: List<BracketMatch>,
        matchId: String,
        winnerId: Long,
        scoreA: Int,
        scoreB: Int
    ): List<BracketMatch> {
        val byId = matches.associateBy { it.id }.toMutableMap()
        val current = byId[matchId] ?: return matches
        if (current.finished) return matches
        val valid = winnerId == current.teamAId || winnerId == current.teamBId
        if (!valid) return matches
        byId[matchId] = current.copy(
            scoreA = scoreA,
            scoreB = scoreB,
            finished = true,
            winnerId = winnerId,
            status = MatchStatus.FINISHED.name
        )
        val rounds = matches.maxOfOrNull { it.round } ?: current.round
        propagate(tournamentId, stage, rounds, byId)
        return byId.values.sortedWith(compareBy({ it.round }, { it.slot }))
    }

    /**
     * Откатывает участника из следующего раунда (для переигровки матча).
     * Если следующий матч уже завершён или начат, откат невозможен.
     */
    fun canReplay(matches: List<BracketMatch>, matchId: String): Boolean {
        val current = matches.firstOrNull { it.id == matchId } ?: return false
        if (!current.finished || current.winnerId == null) return true
        val next = matches.firstOrNull { it.round == current.round + 1 && it.slot == current.slot / 2 }
            ?: return true
        if (next.finished) return false
        // Следующий матч ещё не организован: переигровка безопасна.
        return next.status == MatchStatus.PENDING.name ||
            next.teamAId == null || next.teamBId == null
    }

    /** Победители указанного раунда (для определения прошедших квалификацию). */
    fun winnersOfRound(matches: List<BracketMatch>, round: Int): List<Long> =
        matches.filter { it.round == round && it.finished }
            .sortedBy { it.slot }
            .mapNotNull { it.winnerId }

    private fun settle(
        tournamentId: Long,
        stage: String,
        list: List<BracketMatch>
    ): List<BracketMatch> {
        if (list.isEmpty()) return list
        val rounds = list.maxOf { it.round }
        val byId = list.associateBy { it.id }.toMutableMap()
        propagate(tournamentId, stage, rounds, byId)
        return byId.values.sortedWith(compareBy({ it.round }, { it.slot }))
    }

    private fun propagate(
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
                val withStatus = if (updated != next) {
                    updated.copy(status = MatchStatus.PENDING.name)
                } else {
                    updated
                }
                if (withStatus != next) {
                    byId[nextId] = withStatus
                    changed = true
                }
            }

            if (!changed) break
        }
    }
}
