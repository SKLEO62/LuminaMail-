package com.skleo.luminamail.oauth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OAuthTokenPolicyTest {
    @Test fun tokenWithMoreThanLeewayDoesNotRefresh() {
        assertFalse(OAuthTokenPolicy.shouldRefresh(1_301L, 1_000L))
    }

    @Test fun tokenInsideLeewayRefreshes() {
        assertTrue(OAuthTokenPolicy.shouldRefresh(1_120L, 1_000L))
    }

    @Test fun expiredTokenRefreshes() {
        assertTrue(OAuthTokenPolicy.shouldRefresh(900L, 1_000L))
    }

    @Test fun stillValidTokenCanSurviveTemporaryRefreshFailure() {
        assertTrue(OAuthTokenPolicy.isUsableAfterRefreshFailure(1_001L, 1_000L))
        assertFalse(OAuthTokenPolicy.isUsableAfterRefreshFailure(1_000L, 1_000L))
    }
}
