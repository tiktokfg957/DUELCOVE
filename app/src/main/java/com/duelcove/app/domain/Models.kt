package com.duelcove.app.domain

/** Статус турнира. Турниры DUELCOVE проводятся только между командами 5 на 5. */
enum class TournamentStatus(val label: String) {
    REG_OPEN("Регистрация открыта"),
    QUALIFICATION("Квалификация"),
    MAIN("Основной турнир"),
    FINISHED("Завершён");

    companion object {
        fun parse(raw: String): TournamentStatus = when (raw) {
            "LIVE" -> MAIN
            "SOON", "REG_CLOSED" -> REG_OPEN
            else -> entries.firstOrNull { it.name == raw } ?: REG_OPEN
        }
    }
}

/** Формат матча DUELCOVE. Поддерживается только командный формат 5 на 5. */
enum class GameFormat(val label: String, val teamSize: Int) {
    FIVE_V_FIVE("5 на 5", 5);

    companion object {
        fun parse(raw: String): GameFormat = FIVE_V_FIVE
    }
}

/** Статус команды в турнире. */
enum class ParticipantStatus(val label: String) {
    IN_QUALIFICATION("Участвует в квалификации"),
    QUALIFIED("Прошла дальше"),
    ELIMINATED("Выбыла"),
    WILDCARD("Место организатора"),
    CHAMPION("Чемпион");

    companion object {
        fun parse(raw: String): ParticipantStatus =
            entries.firstOrNull { it.name == raw } ?: IN_QUALIFICATION
    }
}

/** Статус матча сетки. */
enum class MatchStatus(val label: String) {
    PENDING("Ожидает"),
    LIVE("Идёт"),
    FINISHED("Завершён");

    companion object {
        fun parse(raw: String): MatchStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

/** Этап турнира. */
enum class TournamentStage(val label: String) {
    QUALIFICATION("Квалификация"),
    MAIN("Основной турнир");

    companion object {
        fun parse(raw: String): TournamentStage =
            entries.firstOrNull { it.name == raw } ?: MAIN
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
