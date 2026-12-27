# Milestone 14 — Durable operation retry policy

Version: 1.0.0-alpha14 (versionCode 23)

## Changes
- Added Room migration 6 → 7 for `nextAttemptAt` and a sanitized `lastError` label on queued server mutations.
- Pending operations are selected only when their retry deadline has elapsed.
- Failed operations use bounded exponential backoff (60 seconds after the first failed attempt, capped at six hours).
- The stored error is a short exception class or generic rejection label; credentials, server response bodies, and message content are not persisted.
- Added unit tests for backoff growth, bounds, negative attempts, and clock calculation.

## Limitations
- A remote `false` result is treated as an unsuccessful operation and remains queued. This avoids silently discarding a mutation, but it does not prove whether a server performed an operation before a connection failure.
- Exactly-once IMAP MOVE is not guaranteed. A later milestone must reconcile source/destination folders using RFC Message-ID and refreshed folder state before retrying ambiguous moves.
- Full Android Gradle build and device validation are still required.
