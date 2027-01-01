package com.duelcove.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendsTest {

    @Test
    fun relation_parse_acceptsServerValues() {
        assertEquals(FriendRelation.NONE, FriendRelation.parse("NONE"))
        assertEquals(FriendRelation.OUTGOING, FriendRelation.parse("outgoing"))
        assertEquals(FriendRelation.INCOMING, FriendRelation.parse("INCOMING"))
        assertEquals(FriendRelation.FRIEND, FriendRelation.parse("FRIEND"))
        assertEquals(FriendRelation.SELF, FriendRelation.parse("SELF"))
        assertEquals(FriendRelation.NONE, FriendRelation.parse("unknown"))
    }

    @Test
    fun onlyNoneRelation_allowsNewRequest() {
        assertTrue(FriendsRules.canSendRequest(FriendRelation.NONE))
        assertFalse(FriendsRules.canSendRequest(FriendRelation.OUTGOING))
        assertFalse(FriendsRules.canSendRequest(FriendRelation.INCOMING))
        assertFalse(FriendsRules.canSendRequest(FriendRelation.FRIEND))
        assertFalse(FriendsRules.canSendRequest(FriendRelation.SELF))
    }

    @Test
    fun actionLabels_areRussianAndCoverAllStates() {
        assertEquals("Добавить в друзья", FriendsRules.actionLabel(FriendRelation.NONE))
        assertEquals("Заявка отправлена", FriendsRules.actionLabel(FriendRelation.OUTGOING))
        assertEquals("Уже в друзьях", FriendsRules.actionLabel(FriendRelation.FRIEND))
        assertEquals("Это ваш профиль", FriendsRules.actionLabel(FriendRelation.SELF))
        assertTrue(FriendsRules.actionLabel(FriendRelation.INCOMING).isNotBlank())
    }

    @Test
    fun onlyIncomingRelation_canBeResponded() {
        assertTrue(FriendsRules.canRespond(FriendRelation.INCOMING))
        assertFalse(FriendsRules.canRespond(FriendRelation.NONE))
        assertFalse(FriendsRules.canRespond(FriendRelation.OUTGOING))
        assertFalse(FriendsRules.canRespond(FriendRelation.FRIEND))
    }

    @Test
    fun searchResult_defaultsAreSafe() {
        val empty = FriendSearchResult(found = false)
        assertFalse(empty.found)
        assertEquals(FriendRelation.NONE, empty.relation)
        assertEquals(0L, empty.requestId)
    }
}
