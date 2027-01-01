package com.duelcove.app.domain

/**
 * Проверка пользовательского ввода.
 * Возвращает текст ошибки или null, если значение корректно.
 */
object Validation {
    const val NICK_MIN = 3
    const val NICK_MAX = 20
    const val ID_MIN = 4
    const val ID_MAX = 20
    const val TEAM_NAME_MIN = 3
    const val TEAM_NAME_MAX = 24
    const val TEAM_TAG_MIN = 2
    const val TEAM_TAG_MAX = 5

    private val nicknameRegex = Regex("^[\\p{L}\\p{N}_\\-]+$")
    private val playerIdRegex = Regex("^[A-Za-z0-9_\\-]+$")
    private val teamTagRegex = Regex("^[A-Z0-9]+$")

    fun cleanNickname(raw: String): String = raw.trim()
    fun cleanPlayerId(raw: String): String = raw.trim()
    fun cleanTeamTag(raw: String): String = raw.trim().uppercase()

    fun nicknameError(raw: String): String? {
        val v = raw.trim()
        return when {
            v.isEmpty() -> "Введите игровой никнейм"
            v.length < NICK_MIN -> "Никнейм слишком короткий: минимум $NICK_MIN символа"
            v.length > NICK_MAX -> "Никнейм слишком длинный: максимум $NICK_MAX символов"
            !nicknameRegex.matches(v) -> "Можно использовать буквы, цифры, дефис и подчёркивание"
            else -> null
        }
    }

    fun playerIdError(raw: String): String? {
        val v = raw.trim()
        return when {
            v.isEmpty() -> "Введите ID игрока Standoff 2"
            v.length < ID_MIN -> "ID слишком короткий: минимум $ID_MIN символа"
            v.length > ID_MAX -> "ID слишком длинный: максимум $ID_MAX символов"
            !playerIdRegex.matches(v) -> "ID может содержать только буквы, цифры, дефис и подчёркивание"
            else -> null
        }
    }

    fun teamNameError(raw: String): String? {
        val v = raw.trim()
        return when {
            v.isEmpty() -> "Введите название команды"
            v.length < TEAM_NAME_MIN -> "Название слишком короткое: минимум $TEAM_NAME_MIN символа"
            v.length > TEAM_NAME_MAX -> "Название слишком длинное: максимум $TEAM_NAME_MAX символов"
            else -> null
        }
    }

    fun teamTagError(raw: String): String? {
        val v = raw.trim().uppercase()
        return when {
            v.isEmpty() -> "Введите тег команды"
            v.length < TEAM_TAG_MIN -> "Тег слишком короткий: минимум $TEAM_TAG_MIN символа"
            v.length > TEAM_TAG_MAX -> "Тег слишком длинный: максимум $TEAM_TAG_MAX символов"
            !teamTagRegex.matches(v) -> "Тег: только латинские буквы и цифры"
            else -> null
        }
    }

    fun teamDescriptionError(raw: String): String? =
        if (raw.trim().length > 160) "Описание слишком длинное: максимум 160 символов" else null

    fun tournamentTitleError(raw: String): String? {
        val v = raw.trim()
        return when {
            v.isEmpty() -> "Введите название турнира"
            v.length < 4 -> "Название слишком короткое: минимум 4 символа"
            v.length > 40 -> "Название слишком длинное: максимум 40 символов"
            else -> null
        }
    }

    fun tournamentDescriptionError(raw: String): String? =
        if (raw.trim().length > 240) "Описание слишком длинное: максимум 240 символов" else null

    const val PASSWORD_MIN = 8
    const val OTP_LENGTH = 6
    private val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun emailError(raw: String): String? {
        val v = raw.trim()
        return when {
            v.isEmpty() -> "Введите адрес электронной почты"
            v.length > 254 || !emailRegex.matches(v) -> "Введите корректный адрес электронной почты"
            else -> null
        }
    }

    /** Проверка надёжности пароля: минимум 8 символов, буква и цифра. */
    fun passwordError(raw: String): String? {
        return when {
            raw.isEmpty() -> "Введите пароль"
            raw.length < PASSWORD_MIN -> "Пароль слишком короткий: минимум $PASSWORD_MIN символов"
            raw.length > 72 -> "Пароль слишком длинный: максимум 72 символа"
            raw.none { it.isLetter() } -> "Пароль должен содержать хотя бы одну букву"
            raw.none { it.isDigit() } -> "Пароль должен содержать хотя бы одну цифру"
            else -> null
        }
    }

    /** Проверка шестизначного кода из письма Supabase Auth. */
    fun otpCodeError(raw: String): String? {
        val v = raw.trim()
        return when {
            v.isEmpty() -> "Введите код из письма"
            v.length != OTP_LENGTH || v.any { !it.isDigit() } -> "Введите 6-значный код из письма"
            else -> null
        }
    }

    fun adminNameError(raw: String): String? {
        val v = raw.trim()
        return when {
            v.isEmpty() -> "Введите имя администратора"
            v.length < 3 -> "Имя администратора слишком короткое: минимум 3 символа"
            v.length > 32 -> "Имя администратора слишком длинное: максимум 32 символа"
            else -> null
        }
    }

    /** Маска адреса для экрана подтверждения: p***@example.com. */
    fun maskEmail(raw: String): String {
        val email = raw.trim()
        val at = email.indexOf('@')
        if (at <= 0) return "***"
        val name = email.substring(0, at)
        val domain = email.substring(at)
        val visible = name.take(1)
        return if (domain.length <= 1) "$visible***" else "$visible***$domain"
    }
}
