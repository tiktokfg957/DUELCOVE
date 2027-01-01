package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationsTest {

    @Test
    fun friendNotificationTypes_haveRussianLabels() {
        assertEquals("Заявка в друзья", NotificationRules.typeLabel("FRIEND_REQUEST"))
        assertEquals("Друзья", NotificationRules.typeLabel("FRIEND_ACCEPTED"))
        assertEquals("Друзья", NotificationRules.typeLabel("FRIEND_DECLINED"))
        assertEquals("Матч", NotificationRules.typeLabel("MATCH"))
        assertEquals("Событие", NotificationRules.typeLabel("UNKNOWN"))
    }

    @Test
    fun unreadCount_countsOnlyUnread() {
        assertEquals(0, NotificationRules.unreadCount(emptyList()))
        assertEquals(0, NotificationRules.unreadCount(listOf(true, true)))
        assertEquals(2, NotificationRules.unreadCount(listOf(false, true, false)))
    }

    @Test
    fun friendTypes_areDetected() {
        assertTrue(NotificationRules.isFriendType("FRIEND_REQUEST"))
        assertTrue(NotificationRules.isFriendType("FRIEND_ACCEPTED"))
        assertTrue(NotificationRules.isFriendType("FRIEND_DECLINED"))
        assertFalse(NotificationRules.isFriendType("MATCH"))
        assertFalse(NotificationRules.isFriendType("SYSTEM"))
    }

    @Test
    fun notificationEnum_containsFriendEvents() {
        val names = NotificationType.entries.map { it.name }
        assertTrue("FRIEND_REQUEST" in names)
        assertTrue("FRIEND_ACCEPTED" in names)
        assertTrue("FRIEND_DECLINED" in names)
    }
}
