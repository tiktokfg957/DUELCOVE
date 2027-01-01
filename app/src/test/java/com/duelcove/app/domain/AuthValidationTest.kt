package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {

    @Test
    fun password_strength_rules() {
        assertNull(Validation.passwordError("Duelcove1"))
        assertNull(Validation.passwordError("strong-pass-9"))
        assertNotNull(Validation.passwordError(""))
        assertNotNull(Validation.passwordError("short1A"))
        assertNotNull(Validation.passwordError("NoDigitsHere"))
        assertNotNull(Validation.passwordError("123456789"))
        assertNotNull(Validation.passwordError("a".repeat(73) + "1"))
    }

    @Test
    fun passwordRepeat_mustMatch() {
        assertNull(Validation.passwordRepeatError("Duelcove1", "Duelcove1"))
        assertEquals("Повторите пароль", Validation.passwordRepeatError("Duelcove1", ""))
        assertEquals("Пароли не совпадают", Validation.passwordRepeatError("Duelcove1", "Duelcove2"))
    }

    @Test
    fun registration_requiresAllFieldsValid() {
        assertNull(Validation.registrationError("ShadowFox", "1234567890", "Duelcove1", "Duelcove1"))
        assertNotNull(Validation.registrationError("", "1234567890", "Duelcove1", "Duelcove1"))
        assertNotNull(Validation.registrationError("ab", "1234567890", "Duelcove1", "Duelcove1"))
        assertNotNull(Validation.registrationError("ShadowFox", "", "Duelcove1", "Duelcove1"))
        assertNotNull(Validation.registrationError("ShadowFox", "12", "Duelcove1", "Duelcove1"))
        assertNotNull(Validation.registrationError("ShadowFox", "1234567890", "weak", "weak"))
        assertNotNull(Validation.registrationError("ShadowFox", "1234567890", "Duelcove1", "Duelcove2"))
    }

    @Test
    fun nickname_allowsCyrillicAndDigits() {
        assertNull(Validation.nicknameError("Тень_777"))
        assertNotNull(Validation.nicknameError("имя с пробелом"))
        assertNotNull(Validation.nicknameError("a".repeat(21)))
    }

    @Test
    fun playerId_rules() {
        assertNull(Validation.playerIdError("1234567890"))
        assertNull(Validation.playerIdError("Player_ID-1"))
        assertNotNull(Validation.playerIdError("abc"))
        assertNotNull(Validation.playerIdError("id with space"))
        assertNotNull(Validation.playerIdError("a".repeat(21)))
    }

    @Test
    fun adminName_rules() {
        assertNull(Validation.adminNameError("Owner"))
        assertNull(Validation.adminNameError("Duelcove_Admin"))
        assertNotNull(Validation.adminNameError(""))
        assertNotNull(Validation.adminNameError("ab"))
        assertNotNull(Validation.adminNameError("a".repeat(33)))
    }
}
