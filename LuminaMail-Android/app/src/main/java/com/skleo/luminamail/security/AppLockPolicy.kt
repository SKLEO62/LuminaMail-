package com.skleo.luminamail.security

/** Pure policy helper so inactivity-lock behavior can be unit tested without Android. */
object AppLockPolicy {
    fun shouldLock(lastBackgroundAtMs: Long, nowMs: Long, timeoutSeconds: Int): Boolean {
        if (lastBackgroundAtMs <= 0L) return false
        if (timeoutSeconds <= 0) return true
        val elapsed = (nowMs - lastBackgroundAtMs).coerceAtLeast(0L)
        return elapsed >= timeoutSeconds * 1_000L
    }
}
