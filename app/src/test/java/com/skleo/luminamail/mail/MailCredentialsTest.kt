package com.skleo.luminamail.mail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MailCredentialsTest {
    @Test fun passwordModeUsesPasswordForBothDirections() {
        val credentials = MailCredentials("user@example.com", "incoming-secret", "user@example.com", "outgoing-secret")
        assertEquals("incoming-secret", credentials.incomingSecret())
        assertEquals("outgoing-secret", credentials.outgoingSecret())
    }

    @Test fun oauthModeUsesAccessTokensInsteadOfPasswordFields() {
        val credentials = MailCredentials(
            incomingUsername = "user@example.com", incomingPassword = "legacy-password",
            outgoingUsername = "user@example.com", outgoingPassword = "legacy-password",
            incomingAuthMode = MailAuthMode.XOAUTH2, outgoingAuthMode = MailAuthMode.XOAUTH2,
            incomingAccessToken = "imap-token", outgoingAccessToken = "smtp-token"
        )
        assertEquals("imap-token", credentials.incomingSecret())
        assertEquals("smtp-token", credentials.outgoingSecret())
    }

    @Test fun oauthModeRejectsMissingToken() {
        val credentials = MailCredentials("user@example.com", "", incomingAuthMode = MailAuthMode.XOAUTH2)
        assertThrows(IllegalArgumentException::class.java) { credentials.validateForIncoming() }
    }

    @Test fun incomingAndOutgoingAuthenticationCanDiffer() {
        val credentials = MailCredentials(
            incomingUsername = "user@example.com", incomingPassword = "", outgoingUsername = "user@example.com",
            outgoingPassword = "smtp-password", incomingAuthMode = MailAuthMode.XOAUTH2,
            outgoingAuthMode = MailAuthMode.PASSWORD, incomingAccessToken = "imap-token"
        )
        credentials.validateForIncoming()
        credentials.validateForOutgoing()
        assertEquals("imap-token", credentials.incomingSecret())
        assertEquals("smtp-password", credentials.outgoingSecret())
    }
}
