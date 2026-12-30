package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {

    @Test
    fun definitions_containAllTenAchievements() {
        assertEquals(10, Achievements.all.size)
        assertEquals(10, Achievements.all.map { it.id }.distinct().size)
    }

    @Test
    fun emptyInput_nothingUnlocked() {
        val evaluation = Achievements.evaluate(AchievementInput(), emptySet())
        assertTrue(evaluation.newlyUnlocked.isEmpty())
        assertTrue(evaluation.progress.none { it.unlocked })
        assertEquals(10, evaluation.progress.size)
    }

    @Test
    fun registration_unlocksFirstStepOnly() {
        val evaluation = Achievements.evaluate(AchievementInput(registered = true), emptySet())
        assertEquals(listOf(AchievementId.FIRST_STEP), evaluation.newlyUnlocked)
        val firstStep = evaluation.progress.first { it.def.id == AchievementId.FIRST_STEP }
        assertTrue(firstStep.unlocked)
        assertEquals(1, firstStep.current)
    }

    @Test
    fun alreadyUnlockedAchievements_areNotReportedAgain() {
        val evaluation = Achievements.evaluate(
            AchievementInput(registered = true),
            setOf(AchievementId.FIRST_STEP.name)
        )
        assertTrue(evaluation.newlyUnlocked.isEmpty())
        assertTrue(evaluation.progress.first { it.def.id == AchievementId.FIRST_STEP }.unlocked)
    }

    @Test
    fun collectorUnlocksAtFiveBaseAchievements() {
        val four = AchievementInput(
            registered = true,
            tournamentsParticipated = 1,
            wins = 1,
            inTeam = true
        )
        var evaluation = Achievements.evaluate(four, emptySet())
        var collector = evaluation.progress.first { it.def.id == AchievementId.COLLECTOR }
        assertFalse(collector.unlocked)
        assertEquals(4, collector.current)

        val five = four.copy(isCaptain = true)
        evaluation = Achievements.evaluate(five, emptySet())
        collector = evaluation.progress.first { it.def.id == AchievementId.COLLECTOR }
        assertTrue(collector.unlocked)
        assertTrue(AchievementId.COLLECTOR in evaluation.newlyUnlocked)
        assertTrue(AchievementId.FIRST_STEP in evaluation.newlyUnlocked)
        assertTrue(AchievementId.CAPTAIN in evaluation.newlyUnlocked)
    }

    @Test
    fun legendUnlocksWhenAllOtherAchievementsUnlocked() {
        val maxed = AchievementInput(
            registered = true,
            tournamentsParticipated = 10,
            wins = 25,
            bestWinStreak = 5,
            matchesPlayed = 20,
            inTeam = true,
            isCaptain = true
        )
        val evaluation = Achievements.evaluate(maxed, emptySet())
        assertEquals(10, evaluation.newlyUnlocked.size)
        assertTrue(evaluation.progress.all { it.unlocked })
        val legend = evaluation.progress.first { it.def.id == AchievementId.LEGEND }
        assertEquals(9, legend.target)
        assertEquals(9, legend.current)
    }

    @Test
    fun progressIsCappedAtTarget() {
        val input = AchievementInput(
            registered = true,
            tournamentsParticipated = 15,
            wins = 30,
            bestWinStreak = 8,
            matchesPlayed = 40
        )
        val evaluation = Achievements.evaluate(input, emptySet())
        val veteran = evaluation.progress.first { it.def.id == AchievementId.VETERAN }
        assertEquals(10, veteran.current)
        assertEquals(10, veteran.target)
        val streak = evaluation.progress.first { it.def.id == AchievementId.WIN_STREAK }
        assertEquals(3, streak.current)
        val active = evaluation.progress.first { it.def.id == AchievementId.ACTIVE_PLAYER }
        assertEquals(20, active.current)
    }
}
