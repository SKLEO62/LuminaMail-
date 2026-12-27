# Milestone 15 — Durable operation queue

Version: 1.0.0-alpha15 (versionCode 24)

- Pending operations now have explicit `PENDING` / `FAILED` states.
- Retries stop after 12 attempts instead of cycling forever.
- Retry attempts are persisted exactly once per failure; the previous worker path could double-increment the counter.
- The queue stores only the latest desired operation for a given account, message and operation kind.
- Failed operations can be re-queued by the repository/UI through `retryFailedOperations(accountId)`.
- Room migration 7→8 adds the status field and a due-operation index.
- Failed operations no longer block normal message/attachment reconciliation.

Still pending: provider-aware OAuth, confirmed IMAP MOVE reconciliation across folders, device QA, and a complete Gradle build.
