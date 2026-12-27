# Milestone 0.3 — persistence and sync foundations

Added:
- Room entities for mail accounts and message metadata.
- DAO for account/message observation and updates.
- Room database singleton.
- WorkManager CoroutineWorker entry point.

Important:
- The worker intentionally returns retry until authenticated account retrieval and a concrete protocol adapter are connected.
- Account passwords, OAuth tokens and app passwords must not be stored in Room.
- Database migrations and schema export configuration are required before a production release.
- The current mail UI still uses sample inbox content; it is not connected to Room yet.
