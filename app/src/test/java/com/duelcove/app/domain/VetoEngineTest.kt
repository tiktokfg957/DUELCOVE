package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VetoEngineTest {

    @Test
    fun mapPool_containsSevenStandoff2Maps() {
        assertEquals(
            listOf("Sandstone", "Province", "Rust", "Breeze", "Dune", "Hanami", "Prison"),
            MapPool.maps.map { it.name }
        )
        assertEquals(7, MapPool.ids.distinct().size)
    }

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
        val result = VetoEngine.resultMaps(
            VetoFormat.BO3,
            steps.map { it.action },
            listOf("sandstone", "province", "rust", "breeze", "dune", "hanami")
        )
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
        val result = VetoEngine.resultMaps(
            VetoFormat.BO5,
            steps.map { it.action },
            listOf("sandstone", "province", "rust", "breeze", "dune", "hanami")
        )
        assertEquals(listOf("rust", "breeze", "dune", "hanami", "prison"), result)
    }

    @Test
    fun bo1_deciderIsLastRemainingMap() {
        val order = listOf("sandstone", "province", "rust", "breeze", "dune", "hanami")
        val result = VetoEngine.resultMaps(
            VetoFormat.BO1,
            List(6) { VetoActionType.BAN },
            order
        )
        assertEquals(listOf("prison"), result)
        assertEquals(listOf("prison"), VetoEngine.deciderMapIds(order))
    }

    @Test
    fun mapAvailability_forbidsRepeatedChoice() {
        assertTrue(VetoEngine.isAvailable("rust", listOf("sandstone")))
        assertFalse(VetoEngine.isAvailable("rust", listOf("rust")))
        assertFalse(VetoEngine.isAvailable("unknown", emptyList()))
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
        VetoEngine.resultMaps(VetoFormat.BO1, listOf(VetoActionType.BAN), listOf("rust"))
    }
}
