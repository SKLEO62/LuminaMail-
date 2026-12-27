# Milestone 13 — Strict remote identity validation

- Added a structured remote-token parser for IMAP UID and POP3 message-number identities.
- IMAP flag updates now require a structured identity containing UIDVALIDITY and reject stale mailbox generations before touching a message.
- IMAP MOVE now rejects legacy/unstructured identities instead of treating a trailing number as a current UID.
- IMAP attachment listing and download reject identities without a valid UIDVALIDITY match.
- POP3 retains message-number fallback behavior; it does not pretend to provide IMAP UID guarantees.
- Added parser tests for valid, malformed, and POP3 fallback keys.

This milestone reduces the risk of modifying the wrong message after server-side mailbox recreation. It does not solve post-MOVE UID remapping or RFC Message-ID reconciliation; those require a durable remote-operation result model and provider-aware duplicate policy.
