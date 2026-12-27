package com.skleo.luminamail.sync

import com.skleo.luminamail.data.MailMessageEntity
import com.skleo.luminamail.data.MessageSummary
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveReconciliationTest {
    private fun original(messageId: String = "<abc@example.test>") = MailMessageEntity(
        id = "acct:INBOX:uv1:10", accountId = "acct", folder = "INBOX", sender = "sender@example.test",
        recipients = "", subject = "Hello", snippet = "Hi", receivedAt = 1000L, unread = true,
        starred = false, hasAttachments = false, rfcMessageId = messageId
    )

    private fun candidate(messageId: String, accountId: String = "acct") = MessageSummary(
        id = "acct:Archive:uv2:44", accountId = accountId, folder = "Archive", sender = "sender@example.test",
        subject = "Hello", snippet = "Hi", receivedAt = 1000L, unread = true, starred = false,
        hasAttachments = false, rfcMessageId = messageId, remoteUidValidity = 2L, remoteUid = 44L
    )

    @Test fun matchesSameRfcIdAcrossFolderAndUidChange() {
        assertTrue(isSameMovedMessage(original(), candidate("abc@example.test")))
    }

    @Test fun refusesBlankMessageId() {
        assertFalse(isSameMovedMessage(original(""), candidate("")))
    }

    @Test fun refusesDifferentAccount() {
        assertFalse(isSameMovedMessage(original(), candidate("abc@example.test", "other")))
    }

    @Test fun refusesDifferentMessageId() {
        assertFalse(isSameMovedMessage(original(), candidate("different@example.test")))
    }
}
