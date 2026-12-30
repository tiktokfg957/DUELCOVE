package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationTest {

    @Test
    fun nickname_validValues_pass() {
        assertNull(Validation.nicknameError("ShadowFox"))
        assertNull(Validation.nicknameError("Тень_777"))
        assertNull(Validation.nicknameError("  pro-player  "))
    }

    @Test
    fun nickname_emptyShortLongOrBadChars_fail() {
        assertNotNull(Validation.nicknameError(""))
        assertNotNull(Validation.nicknameError("   "))
        assertNotNull(Validation.nicknameError("ab"))
        assertNotNull(Validation.nicknameError("a".repeat(21)))
        assertNotNull(Validation.nicknameError("bad nick"))
        assertNotNull(Validation.nicknameError("emoji😀"))
    }

    @Test
    fun playerId_validValues_pass() {
        assertNull(Validation.playerIdError("1234567890"))
        assertNull(Validation.playerIdError("SO2_user-1"))
    }

    @Test
    fun playerId_emptyShortLongOrBadChars_fail() {
        assertNotNull(Validation.playerIdError(""))
        assertNotNull(Validation.playerIdError("12"))
        assertNotNull(Validation.playerIdError("x".repeat(21)))
        assertNotNull(Validation.playerIdError("id with space"))
        assertNotNull(Validation.playerIdError("идентификатор"))
    }

    @Test
    fun teamFields_validate() {
        assertNull(Validation.teamNameError("Crimson Wolves"))
        assertNotNull(Validation.teamNameError(""))
        assertNotNull(Validation.teamNameError("ab"))
        assertNotNull(Validation.teamNameError("a".repeat(25)))

        assertNull(Validation.teamTagError("cw"))
        assertNull(Validation.teamTagError("CW2"))
        assertNotNull(Validation.teamTagError("c"))
        assertNotNull(Validation.teamTagError("TOO_LONG"))
        assertNotNull(Validation.teamTagError("ТЕГ"))

        assertNull(Validation.teamDescriptionError("короткое описание"))
        assertNotNull(Validation.teamDescriptionError("a".repeat(161)))
    }

    @Test
    fun tournamentFields_validate() {
        assertNull(Validation.tournamentTitleError("Кубок двора"))
        assertNotNull(Validation.tournamentTitleError(""))
        assertNotNull(Validation.tournamentTitleError("abc"))
        assertNotNull(Validation.tournamentTitleError("a".repeat(41)))
        assertNotNull(Validation.tournamentDescriptionError("a".repeat(241)))
    }

    @Test
    fun cleaners_trimAndUppercase() {
        assertEquals("ShadowFox", Validation.cleanNickname("  ShadowFox "))
        assertEquals("ABC", Validation.cleanTeamTag(" abc "))
    }
}
