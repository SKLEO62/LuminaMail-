# Milestone 10 — alpha10 integration snapshot

- Integrated the remote operation queue, server-reported folder mapping and AI chat foundation into one alpha snapshot.
- Added unit tests for localized folder resolution and the rule that no absent server folder is fabricated.
- Added clear AI configuration guidance and encrypted key storage.
- Version set to `1.0.0-alpha10` (versionCode 19).

## Still required before beta/release

- Google and Yandex OAuth 2.0 authorization-code flows, refresh-token lifecycle and XOAUTH2 support in IMAP/SMTP. Provider client IDs and redirect configuration are not available in this source snapshot.
- Full provider-specific archive semantics (including Gmail label removal), server-side sent/drafts reconciliation and permanent delete semantics.
- Full MIME parser, inline image/CID rendering and comprehensive attachment lifecycle.
- FCM remote push requires a Firebase project and `google-services.json`; it is not configured and is not required for periodic sync.
- Local model runtime integration is not bundled. The current AI module uses an OpenAI-compatible HTTPS endpoint.
- Clean Gradle build, unit tests, instrumented tests and real-device QA.

No APK build is claimed by this source-only milestone.
