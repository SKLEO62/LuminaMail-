package com.skleo.luminamail.oauth

import org.junit.Assert.*
import org.junit.Test

class OAuthPkceTest {
    @Test fun googleAuthorizationUrlUsesPkceAndOfflineAccess() {
        val request = OAuthPkce.create(OAuthProvider.GOOGLE, "client-id", "com.skleo.luminamail://oauth/callback")
        assertTrue(request.authorizationUrl.contains("code_challenge_method=S256"))
        assertTrue(request.authorizationUrl.contains("access_type=offline"))
        assertTrue(request.authorizationUrl.contains("https%3A%2F%2Fmail.google.com%2F"))
        assertEquals(43, request.verifier.length)
    }

    @Test fun yandexScopesIncludeImapAndSmtp() {
        assertEquals(listOf("mail:imap_full", "mail:smtp"), OAuthProvider.YANDEX.scopes)
    }

    @Test fun callbackRejectsStateMismatch() {
        try {
            OAuthPkce.validateCallback("expected", "attacker", "auth-code")
            fail("Expected state validation failure")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun callbackRequiresAuthorizationCode() {
        try {
            OAuthPkce.validateCallback("same", "same", null)
            fail("Expected missing code failure")
        } catch (_: IllegalArgumentException) { }
    }
}
