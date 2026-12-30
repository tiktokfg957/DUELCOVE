package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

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
    fun generate_eightTeams_createsFullBracket() {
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
        assertTrue(round1.all { it.status == MatchStatus.LIVE.name })
        assertTrue(matches.filter { it.round > 1 }.all { it.status == MatchStatus.PENDING.name })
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
    fun qualification_sixteamsToFourQualifiers_endsAfterTwoRounds() {
        var bracket = BracketEngine.generate(7L, (1L..16L).toList(), TournamentStage.QUALIFICATION.name)
        val target = BracketEngine.qualifierFinalRound(16, 4)
        assertEquals(2, target)
        val rng = Random(5)
        val first = BracketEngine.playNextRound(
            7L, bracket, rng, TournamentStage.QUALIFICATION.name, VetoFormat.BO1
        )
        bracket = first.matches
        assertEquals(8, first.completed.size)
        assertEquals(8, bracket.count { it.finished && it.round == 1 })
        assertEquals(2, BracketEngine.winnersOfRound(bracket, 2).size + 2)
        val second = BracketEngine.playNextRound(
            7L, bracket, rng, TournamentStage.QUALIFICATION.name, VetoFormat.BO1
        )
        assertEquals(4, second.completed.size)
        val winners = BracketEngine.winnersOfRound(second.matches, 2)
        assertEquals(4, winners.size)
        assertEquals(4, winners.distinct().size)
    }

    @Test
    fun fullTournament_eightTeams_producesChampion() {
        var bracket = BracketEngine.generate(4L, teams)
        val rng = Random(7)
        val round1 = BracketEngine.playNextRound(4L, bracket, rng)
        assertEquals(4, round1.completed.size)
        assertNull(round1.championId)
        assertFalse(round1.finished)
        bracket = round1.matches

        val round2 = BracketEngine.playNextRound(4L, bracket, rng)
        assertEquals(2, round2.completed.size)
        assertNull(round2.championId)
        bracket = round2.matches

        val finals = BracketEngine.playNextRound(4L, bracket, rng)
        assertEquals(1, finals.completed.size)
        assertNotNull(finals.championId)
        assertTrue(finals.finished)

        val finalMatch = finals.matches.first { it.round == 3 }
        assertEquals(finals.championId, finalMatch.winnerId)
        assertEquals(MatchStatus.FINISHED.name, finalMatch.status)
        assertTrue(finalMatch.scoreA == 13 || finalMatch.scoreB == 13)
        assertEquals(7, finals.matches.count { it.finished })
    }

    @Test
    fun seriesFormat_changesScoreScale() {
        val bo3 = BracketEngine.playNextRound(
            5L, BracketEngine.generate(5L, teams.take(4)), Random(3), seriesFormat = VetoFormat.BO3
        )
        assertTrue(bo3.completed.all {
            (it.scoreA == 2 && it.scoreB <= 1) || (it.scoreB == 2 && it.scoreA <= 1)
        })
        val bo5 = BracketEngine.playNextRound(
            6L, BracketEngine.generate(6L, teams.take(4)), Random(3), seriesFormat = VetoFormat.BO5
        )
        assertTrue(bo5.completed.all {
            (it.scoreA == 3 && it.scoreB <= 2) || (it.scoreB == 3 && it.scoreA <= 2)
        })
    }

    @Test
    fun simulation_isDeterministicForSameSeed() {
        val first = runFullTournament(Random(99))
        val second = runFullTournament(Random(99))
        assertEquals(first, second)
    }

    @Test
    fun playNextRound_whenEverythingFinished_returnsSameBracket() {
        var bracket = BracketEngine.generate(5L, teams.take(4))
        val rng = Random(1)
        bracket = BracketEngine.playNextRound(5L, bracket, rng).matches
        bracket = BracketEngine.playNextRound(5L, bracket, rng).matches
        val finalResult = BracketEngine.playNextRound(5L, bracket, rng)
        assertTrue(finalResult.completed.isEmpty())
        assertNotNull(finalResult.championId)
        assertTrue(finalResult.finished)
    }

    @Test(expected = IllegalArgumentException::class)
    fun generate_requiresAtLeastTwoTeams() {
        BracketEngine.generate(6L, listOf(10L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun generate_requiresUniqueTeams() {
        BracketEngine.generate(6L, listOf(10L, 10L))
    }

    private fun runFullTournament(rng: Random): String {
        var bracket = BracketEngine.generate(10L, teams)
        var champion: Long? = null
        repeat(3) {
            val result = BracketEngine.playNextRound(10L, bracket, rng)
            bracket = result.matches
            champion = result.championId ?: champion
        }
        val summary = bracket.joinToString("|") {
            "${it.id}:${it.teamAId}-${it.teamBId}:${it.scoreA}-${it.scoreB}:${it.winnerId}"
        }
        return "$summary#$champion"
    }
}
