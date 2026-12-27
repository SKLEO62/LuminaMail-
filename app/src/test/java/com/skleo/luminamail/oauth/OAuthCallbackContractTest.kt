package com.skleo.luminamail.oauth

import org.junit.Assert.*
import org.junit.Test

class OAuthCallbackContractTest {
    @Test fun callbackRequiresExactStateAndCode() {
        assertEquals("auth-code", OAuthPkce.validateCallback("state-1", "state-1", "auth-code"))
    }
    @Test(expected = IllegalArgumentException::class)
    fun callbackRejectsStateMismatch() { OAuthPkce.validateCallback("state-1", "state-2", "auth-code") }
    @Test(expected = IllegalArgumentException::class)
    fun callbackRejectsMissingCode() { OAuthPkce.validateCallback("state-1", "state-1", null) }
}
