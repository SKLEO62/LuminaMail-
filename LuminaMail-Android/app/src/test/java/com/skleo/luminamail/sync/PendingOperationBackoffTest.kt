package com.skleo.luminamail.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class PendingOperationBackoffTest {
    @Test fun delayStartsAtOneMinuteAfterFirstFailure() {
        assertEquals(60_000L, PendingOperationBackoff.delayMillis(1))
    }

    @Test fun delayGrowsExponentially() {
        assertEquals(120_000L, PendingOperationBackoff.delayMillis(2))
        assertEquals(240_000L, PendingOperationBackoff.delayMillis(3))
    }

    @Test fun delayIsBoundedToSixHours() {
        assertEquals(PendingOperationBackoff.MAX_DELAY_MS, PendingOperationBackoff.delayMillis(20))
    }

    @Test fun negativeAttemptsUseBaseDelay() {
        assertEquals(PendingOperationBackoff.BASE_DELAY_MS, PendingOperationBackoff.delayMillis(-5))
    }

    @Test fun nextAttemptUsesSuppliedClock() {
        assertEquals(160_000L, PendingOperationBackoff.nextAttemptAt(100_000L, 1))
    }
}
