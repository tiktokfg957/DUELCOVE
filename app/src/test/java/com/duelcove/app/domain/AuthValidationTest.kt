package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {

    @Test
    fun email_validValues_pass() {
        assertNull(Validation.emailError("player@example.com"))
        assertNull(Validation.emailError("  Player.One+tag@mail.ru  "))
    }

    @Test
    fun email_emptyOrBad_fail() {
        assertNotNull(Validation.emailError(""))
        assertNotNull(Validation.emailError("player"))
        assertNotNull(Validation.emailError("player@"))
        assertNotNull(Validation.emailError("player@example"))
        assertNotNull(Validation.emailError("player @example.com"))
    }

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
    fun otpCode_requiresSixDigits() {
        assertNull(Validation.otpCodeError("123456"))
        assertNull(Validation.otpCodeError(" 654321 "))
        assertNotNull(Validation.otpCodeError(""))
        assertNotNull(Validation.otpCodeError("12345"))
        assertNotNull(Validation.otpCodeError("1234567"))
        assertNotNull(Validation.otpCodeError("12a456"))
    }

    @Test
    fun adminName_rules() {
        assertNull(Validation.adminNameError("Owner"))
        assertNull(Validation.adminNameError("Duelcove_Admin"))
        assertNotNull(Validation.adminNameError(""))
        assertNotNull(Validation.adminNameError("ab"))
        assertNotNull(Validation.adminNameError("a".repeat(33)))
    }

    @Test
    fun maskEmail_hidesLocalPart() {
        assertEquals("p***@example.com", Validation.maskEmail("player@example.com"))
        assertEquals("a***@mail.ru", Validation.maskEmail("ab@mail.ru"))
        assertEquals("***", Validation.maskEmail(""))
    }
}
