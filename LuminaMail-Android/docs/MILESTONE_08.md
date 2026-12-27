# Milestone 08 — provider-aware remote actions

- Connected message-detail Archive and Trash actions to the provider folder resolver and IMAP MOVE operation.
- Remote moves are attempted only when the server reports a matching destination folder.
- Failed supported moves are placed in the durable Room operation queue for WorkManager retry.
- If a provider has no discoverable Archive folder (common for Gmail label-based archive), the app preserves the local archive action and does not invent a server folder.
- POP3 remains local-only for move and flag operations.

This milestone does not claim complete Gmail label semantics or provider-specific permanent-delete behavior.
