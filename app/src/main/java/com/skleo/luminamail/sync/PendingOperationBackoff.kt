package com.skleo.luminamail.sync

/** Bounded exponential retry delay for durable mail mutations. */
object PendingOperationBackoff {
    const val BASE_DELAY_MS = 30_000L
    const val MAX_DELAY_MS = 6 * 60 * 60 * 1000L

    fun delayMillis(attempts: Int): Long {
        val exponent = attempts.coerceAtLeast(0).coerceAtMost(10)
        return (BASE_DELAY_MS * (1L shl exponent)).coerceAtMost(MAX_DELAY_MS)
    }

    fun nextAttemptAt(nowMillis: Long, attempts: Int): Long =
        nowMillis.coerceAtLeast(0L) + delayMillis(attempts)
}
