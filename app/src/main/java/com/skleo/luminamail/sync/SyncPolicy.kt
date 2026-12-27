package com.skleo.luminamail.sync

/**
 * Sync strategy contract:
 * - IMAP IDLE when server and Android process lifecycle allow it.
 * - WorkManager periodic sync as a battery-aware fallback.
 * - POP3 polling only; POP3 has no folder/state synchronization.
 *
 * Actual workers and transport implementation are a subsequent milestone.
 */
object SyncPolicy {
    const val PERIODIC_SYNC_MINUTES = 15L
    const val CONNECT_TIMEOUT_SECONDS = 20
    const val READ_TIMEOUT_SECONDS = 30
    const val REQUIRE_TLS = true
}
