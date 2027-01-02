package com.duelcove.app.domain

/** Статус турнира. Турниры DUELCOVE проводятся только между командами 5 на 5. */
enum class TournamentStatus(val label: String) {
    DRAFT("Черновик"),
    REG_OPEN("Регистрация"),
    QUALIFICATION("Квалификация"),
    QUALIFICATION_FINISHED("Квалификация завершена"),
    MAIN("Основной турнир"),
    FINISHED("Завершён"),
    CANCELLED("Отменён");

    companion object {
        fun parse(raw: String): TournamentStatus = when (raw) {
            "LIVE" -> MAIN
            "SOON", "REG_CLOSED" -> REG_OPEN
            else -> entries.firstOrNull { it.name == raw } ?: DRAFT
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
    DISQUALIFIED("Исключена"),
    CHAMPION("Чемпион");

    companion object {
        fun parse(raw: String): ParticipantStatus = when (raw) {
            "WILDCARD" -> QUALIFIED
            else -> entries.firstOrNull { it.name == raw } ?: IN_QUALIFICATION
        }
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

/**
 * Статус матча (и его матч-комнаты).
 * Победитель назначается только подтверждённым результатом или решением администратора.
 */
enum class MatchStatus(val label: String, val shortLabel: String) {
    PENDING("Ожидает", "ОЖИДАЕТ"),
    SCHEDULING("Договорённость", "ДОГОВОР"),
    READY("Готов к игре", "ГОТОВ"),
    IN_PROGRESS("Идёт матч", "ИДЁТ"),
    AWAITING_RESULT("Ожидает результат", "ЖДЁТ РЕЗУЛЬТАТ"),
    RESULT_SUBMITTED("Результат отправлен", "НА ПОДТВЕРЖДЕНИИ"),
    DISPUTED("Спорный результат", "СПОР"),
    ADMIN_REVIEW("Рассматривается администратором", "АДМИНИСТРАТОР"),
    FINISHED("Завершён", "ЗАВЕРШЁН"),
    NOT_PLAYED("Не сыгран", "НЕ СЫГРАН");

    companion object {
        fun parse(raw: String): MatchStatus = when (raw) {
            "LIVE" -> IN_PROGRESS
            else -> entries.firstOrNull { it.name == raw } ?: PENDING
        }
    }
}

/** Правила подтверждения результатов матча. */
enum class ResultRule(val label: String, val hint: String) {
    OPPONENT_CONFIRM(
        "Подтверждение соперником",
        "Команда отправляет результат, соперник подтверждает или оспаривает его. Спор решает администратор."
    ),
    ADMIN_CONFIRM(
        "Проверка администратором",
        "Отправленный результат поступает администратору и продвигает команду только после его решения."
    );

    companion object {
        fun parse(raw: String): ResultRule =
            entries.firstOrNull { it.name == raw } ?: OPPONENT_CONFIRM
    }
}

/** Тип уведомления. */
enum class NotificationType(val label: String) {
    ACHIEVEMENT("Достижение"),
    TOURNAMENT("Турнир"),
    MATCH("Матч"),
    TEAM("Команда"),
    FRIEND_REQUEST("Заявка в друзья"),
    FRIEND_ACCEPTED("Друзья"),
    FRIEND_DECLINED("Друзья"),
    SUPPORT_NEW("Обращения"),
    SUPPORT_REPLY("Поддержка"),
    SUPPORT_STATUS("Поддержка"),
    TEAM_MEMBER_LEFT("Команда"),
    TEAM_DELETED("Команда"),
    TEAM_CAPTAIN("Команда"),
    TEAM_REMOVED("Команда"),
    ACCOUNT_BLOCKED("Блокировка"),
    ACCOUNT_UNBLOCKED("Блокировка"),
    SYSTEM("Система")
}

/** Тип сообщения в чате матч-комнаты. */
enum class MessageKind { CHAT, SYSTEM }

/** Роль отправителя сообщения в матч-комнате. */
enum class MessageRole { CAPTAIN, ADMIN, SYSTEM }

/** Статус обращения в поддержку. */
enum class TicketStatus(val label: String) {
    OPEN("Ожидание"),
    IN_PROGRESS("Работаем над вашим вопросом"),
    CLOSED("Закрыто");

    companion object {
        fun parse(raw: String): TicketStatus = when (raw) {
            "RESOLVED" -> CLOSED
            else -> entries.firstOrNull { it.name == raw } ?: OPEN
        }
    }
}

/** Счёт одной карты матча. */
data class MapScore(val mapId: String, val scoreA: Int, val scoreB: Int)

/** Данные профиля пользователя (хранятся в DataStore и на сервере). */
data class UserProfile(
    val nickname: String,
    val playerId: String,
    val registeredAt: Long,
    val userId: String = "",
    val isAdmin: Boolean = false,
    val statikCode: String = "",
    val avatarUrl: String = ""
)

/** Кодирование результатов карт в строку для хранения. */
object MapScoresCodec {
    fun encode(scores: List<MapScore>): String =
        scores.joinToString(";") { "${it.mapId}:${it.scoreA}-${it.scoreB}" }

    fun decode(raw: String): List<MapScore> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { part ->
            val mapId = part.substringBefore(":", "")
            val score = part.substringAfter(":", "")
            val a = score.substringBefore("-").toIntOrNull()
            val b = score.substringAfter("-", "").toIntOrNull()
            if (mapId.isBlank() || a == null || b == null) null else MapScore(mapId, a, b)
        }
    }
}
