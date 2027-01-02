package com.duelcove.app.domain

/** Формат постоянного идентификатора STATIK. */
object Statik {
    const val PREFIX = "STATIK#"
    const val MIN_DIGITS = 6

    fun format(number: Long?): String {
        if (number == null || number <= 0) return "—"
        val digits = number.toString()
        val width = maxOf(MIN_DIGITS, digits.length)
        return PREFIX + digits.padStart(width, '0')
    }

    fun parseNumber(code: String): Long? {
        val raw = code.trim()
        if (!raw.startsWith(PREFIX, ignoreCase = true)) return null
        val digits = raw.substring(PREFIX.length)
        if (!digits.all { it.isDigit() } || digits.isEmpty()) return null
        return digits.toLongOrNull()?.takeIf { it > 0 }
    }

    fun isValidCode(code: String): Boolean = parseNumber(code) != null
}

/** Правила обращений в поддержку. */
object SupportRules {
    const val CLOSED_REPLY_ERROR = "Обращение закрыто. Создайте новое обращение."
    const val MAX_TEXT = 1000
    const val MAX_SUBJECT = 120

    fun canUserReply(status: String): Boolean = TicketStatus.parse(status) != TicketStatus.CLOSED
    fun canReopen(status: String): Boolean = TicketStatus.parse(status) == TicketStatus.CLOSED
    fun subjectError(raw: String): String? =
        if (raw.trim().length > MAX_SUBJECT) "Тема: максимум $MAX_SUBJECT символов" else null
    fun messageError(raw: String): String? = when {
        raw.isBlank() -> "Введите сообщение"
        raw.trim().length > MAX_TEXT -> "Сообщение: максимум $MAX_TEXT символов"
        else -> null
    }
    fun unreadCount(messages: List<Pair<String, Boolean>>, viewerIsAdmin: Boolean): Int {
        val other = if (viewerIsAdmin) "USER" else "ADMIN"
        return messages.count { (role, read) -> role == other && !read }
    }
}

/** Серверные правила команд (дублируют RPC-проверки для интерфейса). */
object TeamRules {
    const val ALREADY_IN_TEAM = "Вы уже состоите в команде. Чтобы вступить в другую, сначала покиньте текущую команду"
    const val CAPTAIN_CANNOT_LEAVE = "Капитан не может покинуть команду. Удалите команду или передайте капитанство"
    const val MAX_MEMBERS = 5

    fun canCreateTeam(currentTeamId: Long?): Boolean = currentTeamId == null
    fun canJoinTeam(currentTeamId: Long?, targetTeamId: Long): Boolean =
        currentTeamId == null || currentTeamId == targetTeamId
    fun canLeaveTeam(isCaptain: Boolean): Boolean = !isCaptain
    fun canDeleteTeam(isCaptain: Boolean): Boolean = isCaptain
    fun canTransferCaptain(isCaptain: Boolean, targetIsSelf: Boolean, targetIsMember: Boolean): Boolean =
        isCaptain && !targetIsSelf && targetIsMember
}

/** Разделы главной панели администратора. */
enum class AdminSection(val label: String) {
    OVERVIEW("Обзор"),
    TOURNAMENTS("Турниры"),
    TEAMS("Команды"),
    USERS("Пользователи"),
    SUPPORT("Обращения"),
    BANS("Блокировки"),
    BADGES("Галочки и статусы"),
    LOG("Журнал"),
    SETTINGS("Настройки")
}

enum class CreatorBadge(val label: String, val colorHex: String, val drawableRes: String) {
    RISING_CREATOR("Rising Creator", "#9C27B0", "checkbox_purple"),
    VERIFIED_CREATOR("Verified Creator", "#FF3142", "checkbox_red"),
    ELITE_CREATOR("Elite Creator", "#FFD700", "checkbox_gold"),
    MODERATOR("Moderator", "#E91E63", "checkbox_pink"),
    TESTER("Tester", "#4CAF50", "checkbox_green"),
    CREATOR("Creator", "#2196F3", "checkbox_blue")
}
