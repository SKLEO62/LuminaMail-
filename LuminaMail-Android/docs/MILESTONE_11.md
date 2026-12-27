# Milestone 11 — alpha11 remote identity foundation

- Room database upgraded from schema 5 to 6 with a safe additive migration.
- Messages now retain RFC `Message-ID`, IMAP `UIDVALIDITY`, and remote UID independently from the local database key.
- Added an account-scoped lookup for RFC Message-ID values to support later move reconciliation and duplicate diagnostics.
- IMAP fetch captures UIDVALIDITY for the opened folder and reads the RFC Message-ID header without treating it as a globally unique database key.
- Existing local message IDs and queued operations remain unchanged, so this milestone does not claim that cross-folder restore or MOVE reconciliation is solved.
- POP3 messages retain zero values for IMAP-only identity fields.

## Verification limits

Source-level checks and archive integrity are performed for this milestone. A full Android Gradle build still requires a Gradle 8.9+ environment, Android SDK 35, and JDK 17; no APK is claimed from this source-only package.
