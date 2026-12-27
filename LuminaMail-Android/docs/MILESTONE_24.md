# Milestone 24 — Integration cleanup and release preparation

- Corrected Settings screen copy: browser OAuth 2.0 + PKCE is implemented in source, while provider-side Client ID/redirect registration remains user-configured.
- Updated README and implementation status to alpha24 / versionCode 33.
- CI validates Android application ID and version metadata against the Gradle configuration.
- CI rejects accidentally committed local OAuth/Firebase/signing secret files.
- CI continues with XML validation, Gradle task configuration, unit tests, and debug APK assembly.

## Still required for Beta 1

- Run CI on the complete source repository and resolve any compiler/test failures.
- Test real Google and Yandex OAuth clients and mailbox IMAP/SMTP access.
- Test attachment open/save/share, account removal, token revocation/expiry, and app-lock behavior on Android devices.
- Verify full MIME rendering and provider-specific Gmail archive/Sent/Drafts behavior.
