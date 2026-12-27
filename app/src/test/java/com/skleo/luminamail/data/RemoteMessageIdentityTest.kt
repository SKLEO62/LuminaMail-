package com.skleo.luminamail.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RemoteMessageIdentityTest {
    @Test fun uidValidityIsPartOfImapIdentity() {
        val first = buildRemoteMessageId("acc", "INBOX", 100L, 7L, 7)
        val afterMailboxReset = buildRemoteMessageId("acc", "INBOX", 200L, 7L, 7)
        assertNotEquals(first, afterMailboxReset)
    }

    @Test fun sameRemoteUidInSameMailboxHasStableIdentity() {
        val first = buildRemoteMessageId("acc", "INBOX", 100L, 7L, 7)
        val second = buildRemoteMessageId("acc", "INBOX", 100L, 7L, 99)
        assertEquals(first, second)
    }

    @Test fun uidValidityCanBeReadBackFromIdentity() {
        val id = buildRemoteMessageId("acc", "INBOX", 1234L, 7L, 7)
        assertEquals(1234L, remoteUidValidityFromMessageId(id))
    }

    @Test fun popFallbackHasNoImapUidValidity() {
        assertEquals(null, remoteUidValidityFromMessageId("acc:INBOX:msg:3"))
    }

    @Test fun popFallbackUsesMessageNumber() {
        assertEquals("acc:INBOX:msg:3", buildRemoteMessageId("acc", "INBOX", 0L, 0L, 3))
    }

    @Test fun extractsImapUidOnlyFromStructuredIdentity() {
        assertEquals(987L, remoteMessageTokenFromId("acc:INBOX:uv123:987"))
        assertEquals(null, remoteMessageTokenFromId("acc:INBOX:uv123:not-a-uid"))
    }

    @Test fun extractsPopMessageNumberFromFallbackIdentity() {
        assertEquals(3L, remoteMessageTokenFromId("acc:INBOX:msg:3"))
        assertEquals(null, remoteMessageTokenFromId("acc:INBOX:3"))
    }
}
