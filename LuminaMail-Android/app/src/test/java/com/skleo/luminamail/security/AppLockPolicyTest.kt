package com.skleo.luminamail.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {
    @Test fun noBackgroundTimestampDoesNotLock() {
        assertFalse(AppLockPolicy.shouldLock(0L, 10_000L, 0))
    }

    @Test fun zeroTimeoutLocksImmediately() {
        assertTrue(AppLockPolicy.shouldLock(10_000L, 10_000L, 0))
    }

    @Test fun delayedTimeoutWaitsUntilDeadline() {
        assertFalse(AppLockPolicy.shouldLock(10_000L, 39_999L, 30))
        assertTrue(AppLockPolicy.shouldLock(10_000L, 40_000L, 30))
    }

    @Test fun clockRollbackDoesNotCausePrematureLock() {
        assertFalse(AppLockPolicy.shouldLock(40_000L, 10_000L, 30))
    }
}
