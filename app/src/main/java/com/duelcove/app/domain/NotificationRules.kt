package com.duelcove.app.domain

/** Правила уведомлений (чистые функции, покрыты тестами). */
object NotificationRules {
    fun typeLabel(raw: String): String =
        NotificationType.entries.firstOrNull { it.name == raw }?.label ?: "Событие"

    fun unreadCount(items: List<Boolean>): Int = items.count { !it }

    fun isFriendType(raw: String): Boolean =
        raw == NotificationType.FRIEND_REQUEST.name ||
            raw == NotificationType.FRIEND_ACCEPTED.name ||
            raw == NotificationType.FRIEND_DECLINED.name
}
