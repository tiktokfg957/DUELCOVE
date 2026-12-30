package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VetoEngineTest {

    private val pool = MapPool.ids

    @Test
    fun bo1_hasSixAlternatingBans() {
        val steps = VetoEngine.steps(VetoFormat.BO1)
        assertEquals(6, steps.size)
        assertTrue(steps.all { it.action == VetoActionType.BAN })
        assertEquals(VetoSide.FIRST, steps[0].side)
        assertEquals(VetoSide.SECOND, steps[1].side)
        assertEquals(VetoSide.FIRST, steps[2].side)
        assertEquals(VetoSide.SECOND, steps[3].side)
        assertEquals(VetoSide.FIRST, steps[4].side)
        assertEquals(VetoSide.SECOND, steps[5].side)
    }

    @Test
    fun bo3_hasBansPicksAndDecider() {
        val steps = VetoEngine.steps(VetoFormat.BO3)
        assertEquals(6, steps.size)
        assertEquals(
            listOf(
                VetoActionType.BAN,
                VetoActionType.BAN,
                VetoActionType.PICK,
                VetoActionType.PICK,
                VetoActionType.BAN,
                VetoActionType.BAN
            ),
            steps.map { it.action }
        )
        val taken = listOf("sandstone", "province", "rust", "breeze", "dune", "hanami")
        val result = VetoEngine.resultMaps(VetoFormat.BO3, pool, steps.map { it.action }, taken)
        // Два пика (rust, breeze) + оставшаяся карта (prison).
        assertEquals(listOf("rust", "breeze", "prison"), result)
    }

    @Test
    fun bo5_hasTwoPicksPerSideAndDecider() {
        val steps = VetoEngine.steps(VetoFormat.BO5)
        assertEquals(6, steps.size)
        assertEquals(
            listOf(
                VetoActionType.BAN,
                VetoActionType.BAN,
                VetoActionType.PICK,
                VetoActionType.PICK,
                VetoActionType.PICK,
                VetoActionType.PICK
            ),
            steps.map { it.action }
        )
        val taken = listOf("sandstone", "province", "rust", "breeze", "dune", "hanami")
        val result = VetoEngine.resultMaps(VetoFormat.BO5, pool, steps.map { it.action }, taken)
        assertEquals(listOf("rust", "breeze", "dune", "hanami", "prison"), result)
    }

    @Test
    fun bo1_deciderIsLastRemainingMap() {
        val taken = listOf("sandstone", "province", "rust", "breeze", "dune", "hanami")
        val result = VetoEngine.resultMaps(
            VetoFormat.BO1,
            pool,
            List(6) { VetoActionType.BAN },
            taken
        )
        assertEquals(listOf("prison"), result)
        assertEquals(listOf("prison"), VetoEngine.deciderMapIds(pool, taken))
    }

    @Test
    fun smallPool_neverRunsOutOfMaps() {
        // BO3 на пуле из 5 карт: 2 бана + 2 пика + решающая = 5 карт.
        val smallPool = pool.take(5)
        val steps = VetoEngine.steps(VetoFormat.BO3, smallPool.size)
        assertEquals(4, steps.size)
        assertEquals(2, steps.count { it.action == VetoActionType.BAN })
        assertEquals(2, steps.count { it.action == VetoActionType.PICK })
        assertEquals(4, VetoEngine.stepCount(VetoFormat.BO3, 5))
        val taken = listOf("sandstone", "province", "rust", "breeze")
        val result = VetoEngine.resultMaps(VetoFormat.BO3, smallPool, steps.map { it.action }, taken)
        assertEquals(3, result.size)
        assertEquals(3, result.distinct().size)
        assertTrue(result.all { it in smallPool })
        assertEquals(listOf("dune"), result.drop(2))
    }

    @Test
    fun bo5_onFiveMapPool_picksFourMapsAndDecider() {
        val smallPool = pool.take(5)
        val steps = VetoEngine.steps(VetoFormat.BO5, smallPool.size)
        assertEquals(4, steps.size)
        assertTrue(steps.all { it.action == VetoActionType.PICK })
        val taken = listOf("sandstone", "province", "rust", "breeze")
        val result = VetoEngine.resultMaps(VetoFormat.BO5, smallPool, steps.map { it.action }, taken)
        assertEquals(5, result.size)
        assertEquals(5, result.distinct().size)
        assertTrue(result.all { it in smallPool })
    }

    @Test
    fun poolValidation_requiresEnoughMapsForFormat() {
        assertTrue(VetoEngine.isPoolValid(VetoFormat.BO1, 3))
        assertTrue(VetoEngine.isPoolValid(VetoFormat.BO3, 5))
        assertTrue(VetoEngine.isPoolValid(VetoFormat.BO5, 5))
        assertTrue(VetoEngine.isPoolValid(VetoFormat.BO5, 7))
        assertFalse(VetoEngine.isPoolValid(VetoFormat.BO3, 2))
        assertFalse(VetoEngine.isPoolValid(VetoFormat.BO5, 4))
        assertTrue(VetoEngine.steps(VetoFormat.BO5, 4).isEmpty())
    }

    @Test
    fun mapAvailability_forbidsRepeatedChoiceAndOutsidePool() {
        assertTrue(VetoEngine.isAvailable("rust", listOf("sandstone"), pool))
        assertFalse(VetoEngine.isAvailable("rust", listOf("rust"), pool))
        assertFalse(VetoEngine.isAvailable("unknown", emptyList(), pool))
        assertFalse(VetoEngine.isAvailable("rust", emptyList(), pool.take(2)))
    }

    @Test
    fun stepAt_returnsNullAfterEnd() {
        assertNotNull(VetoEngine.stepAt(VetoFormat.BO1, 0))
        assertNotNull(VetoEngine.stepAt(VetoFormat.BO1, 5))
        assertNull(VetoEngine.stepAt(VetoFormat.BO1, 6))
        assertEquals(6, VetoEngine.stepCount(VetoFormat.BO1))
        assertEquals(6, VetoEngine.stepCount(VetoFormat.BO3))
        assertEquals(6, VetoEngine.stepCount(VetoFormat.BO5))
    }

    @Test(expected = IllegalArgumentException::class)
    fun resultMaps_requiresCompletedVeto() {
        VetoEngine.resultMaps(VetoFormat.BO1, pool, listOf(VetoActionType.BAN), listOf("rust"))
    }

    @Test
    fun mapPool_parsesOnlyKnownMapsAndFallsBackToDefault() {
        assertEquals(listOf("sandstone", "prison"), MapPool.parsePool("sandstone,prison,unknown"))
        assertEquals(MapPool.defaultPool, MapPool.parsePool("unknown"))
        assertEquals(7, MapPool.defaultPool.size)
    }

    @Test
    fun mapScoresCodec_roundTrip() {
        val scores = listOf(
            MapScore("rust", 13, 9),
            MapScore("prison", 7, 13)
        )
        val encoded = MapScoresCodec.encode(scores)
        assertEquals(scores, MapScoresCodec.decode(encoded))
        assertTrue(MapScoresCodec.decode("").isEmpty())
        assertTrue(MapScoresCodec.decode("bad").isEmpty())
    }
}
