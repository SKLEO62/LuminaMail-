# Milestone 12 — UIDVALIDITY-aware sync identity

## Delivered
- IMAP local message IDs now encode account, mailbox, UIDVALIDITY, and UID.
- A reused UID after mailbox reset produces a different local identity.
- Remote MOVE, attachment lookup, and attachment download validate the embedded UIDVALIDITY before using the UID.
- Attachment metadata is replaced in a Room transaction after successful retrieval.
- Existing attachment metadata is preserved while a message has queued local operations.
- Unit tests cover stable IDs, UIDVALIDITY rollover, parser behavior, and POP3 fallback.

## Not claimed as complete
- Full cross-folder deduplication/reconciliation is not implemented. RFC Message-ID is not globally unique and must not be used as a blind merge key.
- Remote restore after MOVE still needs durable post-move identity mapping.
- Full Android build and device validation remain pending.
