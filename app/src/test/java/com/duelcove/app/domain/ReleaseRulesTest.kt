package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseRulesTest {

    @Test
    fun statikFormatPadsToSixDigits() {
        assertEquals("STATIK#000001", Statik.format(1))
        assertEquals("STATIK#000042", Statik.format(42))
        assertEquals("STATIK#999999", Statik.format(999999))
    }

    @Test
    fun statikFormatGrowsAutomatically() {
        assertEquals("STATIK#1000000", Statik.format(1_000_000))
    }

    @Test
    fun statikInvalidValues() {
        assertEquals("—", Statik.format(null))
        assertEquals("—", Statik.format(0))
        assertEquals("—", Statik.format(-5))
    }

    @Test
    fun statikParseRoundTrip() {
        assertEquals(1L, Statik.parseNumber("STATIK#000001"))
        assertEquals(123456L, Statik.parseNumber(" statik#123456 "))
        assertNull(Statik.parseNumber("STATIK#"))
        assertNull(Statik.parseNumber("STATIK#abc"))
        assertNull(Statik.parseNumber("000001"))
        assertNull(Statik.parseNumber("STATIK#0"))
    }

    @Test
    fun statikValidation() {
        assertTrue(Statik.isValidCode("STATIK#000007"))
        assertFalse(Statik.isValidCode("STATIK#00000X"))
        assertFalse(Statik.isValidCode(""))
    }

    @Test
    fun supportRulesClosedTicket() {
        assertEquals("Ожидание", TicketStatus.OPEN.label)
        assertEquals("Работаем над вашим вопросом", TicketStatus.IN_PROGRESS.label)
        assertEquals("Закрыто", TicketStatus.CLOSED.label)
        assertEquals(TicketStatus.CLOSED, TicketStatus.parse("RESOLVED"))
        assertEquals(TicketStatus.IN_PROGRESS, TicketStatus.parse("IN_PROGRESS"))
        assertEquals(TicketStatus.OPEN, TicketStatus.parse("UNKNOWN"))
        assertTrue(SupportRules.canUserReply("OPEN"))
        assertTrue(SupportRules.canUserReply("IN_PROGRESS"))
        assertFalse(SupportRules.canUserReply("CLOSED"))
        assertTrue(SupportRules.canReopen("CLOSED"))
        assertFalse(SupportRules.canReopen("OPEN"))
    }

    @Test
    fun supportRulesValidation() {
        assertNull(SupportRules.subjectError(""))
        assertNull(SupportRules.messageError("Здравствуйте"))
        assertEquals("Введите сообщение", SupportRules.messageError("   "))
        assertTrue(SupportRules.subjectError("x".repeat(SupportRules.MAX_SUBJECT + 1)) != null)
        assertTrue(SupportRules.messageError("x".repeat(SupportRules.MAX_TEXT + 1)) != null)
    }

    @Test
    fun supportUnreadCountsOnlyOtherSide() {
        val messages = listOf(
            "USER" to false,
            "ADMIN" to false,
            "ADMIN" to true,
            "USER" to true
        )
        assertEquals(1, SupportRules.unreadCount(messages, viewerIsAdmin = false))
        assertEquals(1, SupportRules.unreadCount(messages, viewerIsAdmin = true))
        val more = messages + listOf("USER" to false, "ADMIN" to false)
        assertEquals(2, SupportRules.unreadCount(more, viewerIsAdmin = false))
        assertEquals(2, SupportRules.unreadCount(more, viewerIsAdmin = true))
    }

    @Test
    fun teamRulesOneTeamOnly() {
        assertEquals(
            "Вы уже состоите в команде. Чтобы вступить в другую, сначала покиньте текущую команду",
            TeamRules.ALREADY_IN_TEAM
        )
        assertTrue(TeamRules.canCreateTeam(null))
        assertFalse(TeamRules.canCreateTeam(5L))
        assertTrue(TeamRules.canJoinTeam(null, 7L))
        assertTrue(TeamRules.canJoinTeam(7L, 7L))
        assertFalse(TeamRules.canJoinTeam(5L, 7L))
    }

    @Test
    fun teamRulesCaptainRestrictions() {
        assertFalse(TeamRules.canLeaveTeam(isCaptain = true))
        assertTrue(TeamRules.canLeaveTeam(isCaptain = false))
        assertTrue(TeamRules.canDeleteTeam(isCaptain = true))
        assertFalse(TeamRules.canDeleteTeam(isCaptain = false))
        assertTrue(TeamRules.canTransferCaptain(isCaptain = true, targetIsSelf = false, targetIsMember = true))
        assertFalse(TeamRules.canTransferCaptain(isCaptain = true, targetIsSelf = true, targetIsMember = true))
        assertFalse(TeamRules.canTransferCaptain(isCaptain = true, targetIsSelf = false, targetIsMember = false))
        assertFalse(TeamRules.canTransferCaptain(isCaptain = false, targetIsSelf = false, targetIsMember = true))
    }

    @Test
    fun adminHasNineSections() {
        assertEquals(9, AdminSection.entries.size)
        assertEquals(
            listOf("Обзор", "Турниры", "Команды", "Пользователи", "Обращения", "Блокировки", "Галочки и статусы", "Журнал", "Настройки"),
            AdminSection.entries.map { it.label }
        )
    }

    @Test
    fun notificationTypesForReleasePresent() {
        val names = NotificationType.entries.map { it.name }
        listOf(
            "SUPPORT_NEW", "SUPPORT_REPLY", "SUPPORT_STATUS",
            "TEAM_DELETED", "TEAM_MEMBER_LEFT", "TEAM_CAPTAIN",
            "ACCOUNT_BLOCKED", "ACCOUNT_UNBLOCKED", "TOURNAMENT", "MATCH"
        ).forEach { assertTrue("Нет типа $it", it in names) }
    }
}
