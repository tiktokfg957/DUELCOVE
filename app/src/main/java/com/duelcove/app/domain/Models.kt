package com.duelcove.app.domain

/** Статус турнира. */
enum class TournamentStatus(val label: String) {
    SOON("Скоро начнётся"),
    REG_OPEN("Регистрация открыта"),
    REG_CLOSED("Регистрация закрыта"),
    LIVE("Идёт турнир"),
    FINISHED("Завершён");

    companion object {
        fun parse(raw: String): TournamentStatus =
            entries.firstOrNull { it.name == raw } ?: REG_OPEN
    }
}

/** Формат турнира. */
enum class GameFormat(val label: String, val teamSize: Int) {
    ONE_V_ONE("1 на 1", 1),
    TWO_V_TWO("2 на 2", 2),
    FIVE_V_FIVE("5 на 5", 5);

    companion object {
        fun parse(raw: String): GameFormat =
            entries.firstOrNull { it.name == raw } ?: ONE_V_ONE
    }
}

/** Тип уведомления. */
enum class NotificationType(val label: String) {
    ACHIEVEMENT("Достижение"),
    TOURNAMENT("Турнир"),
    MATCH("Матч"),
    TEAM("Команда"),
    SYSTEM("Система")
}

/** Данные профиля пользователя (хранятся в DataStore). */
data class UserProfile(
    val nickname: String,
    val playerId: String,
    val registeredAt: Long
)
