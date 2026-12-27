# Milestone 16 — ambiguous IMAP MOVE recovery

Version: 1.0.0-alpha16 (versionCode 25)

- Before retrying a failed/ambiguous MOVE, sync inspects the destination folder for the same account-scoped RFC Message-ID.
- When the destination copy is found, the local message key, folder, remote UIDVALIDITY/UID, and attachment ownership are reconciled transactionally.
- Blank RFC Message-ID values are never used as identity, avoiding unsafe guesses.
- Removed a duplicated index creation statement from the 7→8 Room migration.
- Full Android build and device validation remain pending; this source snapshot must not be described as a verified APK.
