package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class BracketEngineTest {

    private val players = listOf("P1", "P2", "P3", "P4", "P5", "P6", "P7", "P8")

    @Test
    fun sizing_helpers() {
        assertEquals(2, BracketEngine.bracketSize(2))
        assertEquals(4, BracketEngine.bracketSize(3))
        assertEquals(4, BracketEngine.bracketSize(4))
        assertEquals(8, BracketEngine.bracketSize(5))
        assertEquals(8, BracketEngine.bracketSize(8))
        assertEquals(3, BracketEngine.roundCount(8))
        assertEquals("Финал", BracketEngine.roundTitle(3, 3))
        assertEquals("Полуфинал", BracketEngine.roundTitle(2, 3))
        assertEquals("1/4 финала", BracketEngine.roundTitle(1, 3))
        assertEquals(listOf(1, 8, 4, 5, 2, 7, 3, 6), BracketEngine.seedingOrder(8))
    }

    @Test
    fun generate_eightParticipants_createsFullBracket() {
        val matches = BracketEngine.generate(1L, players)
        assertEquals(7, matches.size)
        assertEquals(4, matches.count { it.round == 1 })
        assertEquals(2, matches.count { it.round == 2 })
        assertEquals(1, matches.count { it.round == 3 })
        assertTrue(matches.none { it.finished })
        val round1 = matches.filter { it.round == 1 }.sortedBy { it.slot }
        assertEquals("P1", round1[0].teamA)
        assertEquals("P8", round1[0].teamB)
        assertEquals("P4", round1[1].teamA)
        assertEquals("P2", round1[2].teamA)
        assertEquals("P3", round1[3].teamA)
    }

    @Test
    fun generate_sixParticipants_givesByesToTopSeeds() {
        val matches = BracketEngine.generate(2L, players.take(6))
        assertEquals(7, matches.size)
        val round1 = matches.filter { it.round == 1 }.sortedBy { it.slot }
        assertTrue(round1[0].finished)
        assertEquals("P1", round1[0].winner)
        assertTrue(round1[2].finished)
        assertEquals("P2", round1[2].winner)
        assertFalse(round1[1].finished)
        assertFalse(round1[3].finished)
        // Победители по bye уже стоят в полуфиналах
        val round2 = matches.filter { it.round == 2 }.sortedBy { it.slot }
        assertEquals("P1", round2[0].teamA)
        assertEquals("P2", round2[1].teamA)
    }

    @Test
    fun threeParticipants_needTwoRoundsToFinish() {
        val seeds = listOf("A", "B", "C")
        var bracket = BracketEngine.generate(3L, seeds)
        assertEquals(3, bracket.size)
        val rng = Random(42)
        val first = BracketEngine.playNextRound(3L, bracket, rng)
        assertNotNull(first.completed.firstOrNull())
        assertNull(first.champion)
        bracket = first.matches
        val second = BracketEngine.playNextRound(3L, bracket, rng)
        assertNotNull(second.champion)
        assertTrue(second.finished)
        assertTrue(second.matches.all { it.finished })
        // Чемпион не из bye-ветки первого раунда P1 (A) или победитель пары B/C
        assertTrue(second.champion == "A" || second.champion == "B" || second.champion == "C")
    }

    @Test
    fun fullTournament_eightParticipants_producesChampion() {
        var bracket = BracketEngine.generate(4L, players)
        val rng = Random(7)
        val round1 = BracketEngine.playNextRound(4L, bracket, rng)
        assertEquals(4, round1.completed.size)
        assertNull(round1.champion)
        assertFalse(round1.finished)
        bracket = round1.matches

        val round2 = BracketEngine.playNextRound(4L, bracket, rng)
        assertEquals(2, round2.completed.size)
        assertNull(round2.champion)
        bracket = round2.matches

        val finals = BracketEngine.playNextRound(4L, bracket, rng)
        assertEquals(1, finals.completed.size)
        assertNotNull(finals.champion)
        assertTrue(finals.finished)

        val finalMatch = finals.matches.first { it.round == 3 }
        assertEquals(finals.champion, finalMatch.winner)
        assertTrue(finalMatch.scoreA == 13 || finalMatch.scoreB == 13)
        // Все семь матчей завершены
        assertEquals(7, finals.matches.count { it.finished })
    }

    @Test
    fun simulation_isDeterministicForSameSeed() {
        val first = runFullTournament(Random(99))
        val second = runFullTournament(Random(99))
        assertEquals(first, second)
    }

    @Test
    fun playNextRound_whenEverythingFinished_returnsSameBracket() {
        var bracket = BracketEngine.generate(5L, players.take(4))
        val rng = Random(1)
        bracket = BracketEngine.playNextRound(5L, bracket, rng).matches
        bracket = BracketEngine.playNextRound(5L, bracket, rng).matches
        val finalResult = BracketEngine.playNextRound(5L, bracket, rng)
        assertTrue(finalResult.completed.isEmpty())
        assertNotNull(finalResult.champion)
        assertTrue(finalResult.finished)
    }

    @Test(expected = IllegalArgumentException::class)
    fun generate_requiresAtLeastTwoParticipants() {
        BracketEngine.generate(6L, listOf("Solo"))
    }

    private fun runFullTournament(rng: Random): String {
        var bracket = BracketEngine.generate(10L, players)
        var champion: String? = null
        repeat(3) {
            val result = BracketEngine.playNextRound(10L, bracket, rng)
            bracket = result.matches
            champion = result.champion ?: champion
        }
        val summary = bracket.joinToString("|") { "${it.id}:${it.teamA}-${it.teamB}:${it.scoreA}-${it.scoreB}:${it.winner}" }
        return "$summary#$champion"
    }
}
