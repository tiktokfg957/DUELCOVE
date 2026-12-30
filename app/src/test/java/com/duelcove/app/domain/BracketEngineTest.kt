package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BracketEngineTest {

    private val teams = (1L..8L).toList()

    @Test
    fun sizing_helpers() {
        assertEquals(2, BracketEngine.bracketSize(2))
        assertEquals(4, BracketEngine.bracketSize(3))
        assertEquals(4, BracketEngine.bracketSize(4))
        assertEquals(8, BracketEngine.bracketSize(5))
        assertEquals(8, BracketEngine.bracketSize(8))
        assertEquals(16, BracketEngine.bracketSize(9))
        assertEquals(3, BracketEngine.roundCount(8))
        assertEquals("Финал", BracketEngine.roundTitle(3, 3))
        assertEquals("Полуфинал", BracketEngine.roundTitle(2, 3))
        assertEquals("1/4 финала", BracketEngine.roundTitle(1, 3))
        assertEquals(listOf(1, 8, 4, 5, 2, 7, 3, 6), BracketEngine.seedingOrder(8))
    }

    @Test
    fun generate_eightTeams_createsPendingBracketWithoutSimulation() {
        val matches = BracketEngine.generate(1L, teams)
        assertEquals(7, matches.size)
        assertEquals(4, matches.count { it.round == 1 })
        assertEquals(2, matches.count { it.round == 2 })
        assertEquals(1, matches.count { it.round == 3 })
        assertTrue(matches.none { it.finished })
        val round1 = matches.filter { it.round == 1 }.sortedBy { it.slot }
        assertEquals(1L, round1[0].teamAId)
        assertEquals(8L, round1[0].teamBId)
        assertEquals(4L, round1[1].teamAId)
        assertEquals(2L, round1[2].teamAId)
        assertEquals(3L, round1[3].teamAId)
        // Матчи с двумя командами ждут организации, а не «идут» автоматически.
        assertTrue(round1.all { it.status == MatchStatus.PENDING.name })
        assertTrue(matches.none { it.winnerId != null })
    }

    @Test
    fun generate_sixTeams_givesByesToTopSeeds() {
        val matches = BracketEngine.generate(2L, teams.take(6))
        assertEquals(7, matches.size)
        val round1 = matches.filter { it.round == 1 }.sortedBy { it.slot }
        assertTrue(round1[0].finished)
        assertEquals(1L, round1[0].winnerId)
        assertTrue(round1[2].finished)
        assertEquals(2L, round1[2].winnerId)
        assertFalse(round1[1].finished)
        assertFalse(round1[3].finished)
        val round2 = matches.filter { it.round == 2 }.sortedBy { it.slot }
        assertEquals(1L, round2[0].teamAId)
        assertEquals(2L, round2[1].teamAId)
    }

    @Test
    fun stageIsPartOfMatchId() {
        val qual = BracketEngine.generate(3L, teams.take(4), TournamentStage.QUALIFICATION.name)
        val main = BracketEngine.generate(3L, teams.take(4), TournamentStage.MAIN.name)
        assertTrue(qual.all { it.stage == TournamentStage.QUALIFICATION.name })
        assertTrue(main.all { it.stage == TournamentStage.MAIN.name })
        assertTrue(qual.map { it.id }.intersect(main.map { it.id }.toSet()).isEmpty())
    }

    @Test
    fun qualifierFinalRound_dependsOnBracketSizeAndQualifiers() {
        assertEquals(1, BracketEngine.qualifierFinalRound(8, 4))
        assertEquals(2, BracketEngine.qualifierFinalRound(16, 4))
        assertEquals(1, BracketEngine.qualifierFinalRound(4, 2))
        assertNull(BracketEngine.qualifierFinalRound(8, 8))
        assertNull(BracketEngine.qualifierFinalRound(8, 3))
    }

    @Test
    fun applyResult_advancesWinnerOnlyAfterConfirmedResult() {
        val bracket = BracketEngine.generate(4L, teams.take(4))
        val r1 = bracket.filter { it.round == 1 }.sortedBy { it.slot }
        val first = r1[0]
        val updated = BracketEngine.applyResult(
            4L, TournamentStage.MAIN.name, bracket, first.id, first.teamAId!!, 13, 7
        )
        val played = updated.first { it.id == first.id }
        assertTrue(played.finished)
        assertEquals(MatchStatus.FINISHED.name, played.status)
        assertEquals(13, played.scoreA)
        assertEquals(7, played.scoreB)
        assertEquals(first.teamAId, played.winnerId)
        val semi = updated.first { it.round == 2 && it.slot == 0 }
        assertEquals(first.teamAId, semi.teamAId)
        assertNull(semi.teamBId)
        assertFalse(semi.finished)
        // Повторное применение результата к тому же матчу ничего не меняет.
        val again = BracketEngine.applyResult(
            4L, TournamentStage.MAIN.name, updated, first.id, first.teamBId!!, 13, 0
        )
        assertEquals(updated, again)
    }

    @Test
    fun applyResult_fullTournament_producesChampion() {
        var bracket = BracketEngine.generate(4L, teams)
        for (round in 1..3) {
            val pending = bracket.filter { it.round == round && !it.finished }.sortedBy { it.slot }
            for (m in pending) {
                bracket = BracketEngine.applyResult(
                    4L, TournamentStage.MAIN.name, bracket, m.id, m.teamAId!!, 2, 1
                )
            }
        }
        val finalMatch = bracket.first { it.round == 3 }
        assertTrue(finalMatch.finished)
        assertNotNull(finalMatch.winnerId)
        assertEquals(MatchStatus.FINISHED.name, finalMatch.status)
        assertEquals(7, bracket.count { it.finished })
        assertEquals(4, bracket.count { it.round == 1 })
        // Все матчи завершены, финал определил чемпиона.
        assertTrue(bracket.all { it.finished })
    }

    @Test
    fun qualification_sixteenTeamsToFourQualifiers_hasTwoRoundsAndWinners() {
        var bracket = BracketEngine.generate(7L, (1L..16L).toList(), TournamentStage.QUALIFICATION.name)
        val target = BracketEngine.qualifierFinalRound(16, 4)
        assertEquals(2, target)
        val firstRound = bracket.filter { it.round == 1 }.sortedBy { it.slot }
        for (m in firstRound) {
            bracket = BracketEngine.applyResult(
                7L, TournamentStage.QUALIFICATION.name, bracket, m.id, m.teamAId!!, 13, 5
            )
        }
        assertEquals(8, bracket.count { it.finished && it.round == 1 })
        val secondRound = bracket.filter { it.round == 2 }.sortedBy { it.slot }
        assertTrue(secondRound.all { it.teamAId != null && it.teamBId != null })
        for (m in secondRound) {
            bracket = BracketEngine.applyResult(
                7L, TournamentStage.QUALIFICATION.name, bracket, m.id, m.teamAId!!, 13, 9
            )
        }
        val winners = BracketEngine.winnersOfRound(bracket, 2)
        assertEquals(4, winners.size)
        assertEquals(4, winners.distinct().size)
    }

    @Test
    fun canReplay_isFalseWhenNextMatchAlreadyPlayed() {
        var bracket = BracketEngine.generate(8L, teams.take(4))
        val first = bracket.filter { it.round == 1 }.sortedBy { it.slot }[0]
        bracket = BracketEngine.applyResult(8L, TournamentStage.MAIN.name, bracket, first.id, first.teamAId!!, 13, 0)
        assertTrue(BracketEngine.canReplay(bracket, first.id))
        val semi = bracket.first { it.round == 2 }
        // Если следующий матч уже начали/завершили, переигровка предыдущего запрещена.
        val semiFinished = BracketEngine.applyResult(
            8L, TournamentStage.MAIN.name, bracket, semi.id, semi.teamAId!!, 13, 2
        )
        assertFalse(BracketEngine.canReplay(semiFinished, first.id))
    }
}
