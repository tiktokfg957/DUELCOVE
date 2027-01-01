package com.duelcove.app.domain

/** Отношения текущего пользователя с найденным игроком. */
enum class FriendRelation {
    NONE,
    OUTGOING,
    INCOMING,
    FRIEND,
    SELF;

    companion object {
        fun parse(raw: String): FriendRelation =
            entries.firstOrNull { it.name == raw.trim().uppercase() } ?: NONE
    }
}

/** Открытые данные друга (без почты и других закрытых полей). */
data class FriendUser(
    val userId: String,
    val nickname: String,
    val playerId: String,
    val since: Long = 0L
)

/** Заявка в друзья (входящая или исходящая). */
data class FriendRequest(
    val id: Long,
    val userId: String,
    val nickname: String,
    val playerId: String,
    val createdAt: Long = 0L
)

/** Результат серверного поиска игрока по Standoff 2 ID. */
data class FriendSearchResult(
    val found: Boolean,
    val userId: String = "",
    val nickname: String = "",
    val playerId: String = "",
    val relation: FriendRelation = FriendRelation.NONE,
    val requestId: Long = 0L
)

/** Правила интерфейса друзей (чистые функции, покрыты тестами). */
object FriendsRules {
    fun actionLabel(relation: FriendRelation): String = when (relation) {
        FriendRelation.NONE -> "Добавить в друзья"
        FriendRelation.OUTGOING -> "Заявка отправлена"
        FriendRelation.INCOMING -> "Заявка уже отправлена вам"
        FriendRelation.FRIEND -> "Уже в друзьях"
        FriendRelation.SELF -> "Это ваш профиль"
    }

    fun canSendRequest(relation: FriendRelation): Boolean = relation == FriendRelation.NONE

    fun canRespond(relation: FriendRelation): Boolean = relation == FriendRelation.INCOMING

    fun statusLabel(relation: FriendRelation): String = when (relation) {
        FriendRelation.OUTGOING -> "Заявка отправлена"
        FriendRelation.INCOMING -> "Входящая заявка"
        FriendRelation.FRIEND -> "В друзьях"
        FriendRelation.SELF -> "Вы"
        FriendRelation.NONE -> ""
    }
}
