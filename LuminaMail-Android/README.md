# LuminaMail for Android

Native Android mail client built with Kotlin, Jetpack Compose, Room, WorkManager and JavaMail. This repository is independent from Lumina GX.

## Current source snapshot
**1.0.0-alpha24** (`versionCode 33`). The app includes multi-account IMAP/POP3 foundations, SMTP sending, Android Keystore-backed encrypted credentials, Room-backed mail, WorkManager sync, local notifications, attachment workflows, six Aurora Essence themes, the original Lumina mascot, queued IMAP flag/move operations, an OpenAI-compatible AI chat endpoint, and account-scoped remote message identity metadata (RFC Message-ID, UIDVALIDITY, UID), UIDVALIDITY-aware local message keys, atomic attachment metadata replacement, and optional app lock with a salted PBKDF2 PIN hash plus AndroidX BiometricPrompt (fingerprint/device credential).

See [implementation status](docs/IMPLEMENTATION_STATUS.md) and [milestones](docs/).

## Build
Requires JDK 17, Android SDK 35 and Gradle 8.9. From this directory run:

```bash
gradle testDebugUnitTest assembleDebug
```

GitHub Actions runs XML validation, unit tests and a debug APK build on push, pull request or manual dispatch. The source archive itself is not a compiled APK.

## AI configuration
Open Lumina Assistant settings and provide an OpenAI-compatible HTTPS Chat Completions endpoint, model identifier and optional API key. Configuration is encrypted using Android Keystore AES-GCM. The endpoint must be controlled by the user. No model or API key is bundled. The assistant does not send or modify mail.

## Known limitations
- Google/Yandex OAuth browser flow with PKCE, encrypted pending state, callback validation, profile lookup, token refresh, and IMAP/SMTP XOAUTH2 integration are implemented in source. Real provider registration, consent verification, and device-level sign-in tests are still required.
- Provider-specific Gmail archive labels, server Sent/Drafts reconciliation and permanent-delete behavior are incomplete.
- FCM is not configured; WorkManager periodic sync and local notifications do not require Firebase.
- Local model runtime is not bundled; connect a local model only through a compatible HTTPS gateway.
- Full MIME rendering, full Gradle build, and real-device QA remain pending.

## Security
TLS certificate validation is enabled. Account and AI secrets are encrypted with Android Keystore. Do not commit credentials, `google-services.json`, signing keys or local configuration.


## Alpha 12 reliability update

- IMAP local message keys now include mailbox UIDVALIDITY as well as UID, preventing a reused UID after mailbox recreation from colliding with an older local message.
- Remote move, attachment lookup, and attachment download reject stale IMAP identities when UIDVALIDITY no longer matches.
- Attachment metadata is replaced transactionally and is not erased while a local server mutation is pending.
- Added unit tests for stable IMAP keys, UIDVALIDITY changes, and POP3 fallback identity.


Alpha16 adds conservative recovery for ambiguous IMAP MOVE results using RFC Message-ID and transactional local identity/attachment remapping. It remains an alpha source snapshot; no verified APK is included.


### Alpha18 privacy controls

The app lock supports a configurable inactivity timeout, optional notification preview redaction, and app-wide screenshot/screen-recording protection. These controls are available under Настройки → Безопасность приложения.


### Alpha20 authentication foundation

The mail transport now supports password and XOAUTH2 authentication modes independently for IMAP/POP3 and SMTP. OAuth access tokens are stored encrypted in Android Keystore-backed storage. Browser-based Google/Yandex OAuth sign-in, PKCE, token refresh, and account UI are still pending; this release does not claim full OAuth sign-in.


### Alpha22 OAuth2 lifecycle
Google/Yandex OAuth2 token sessions are encrypted in Android Keystore-backed storage and now feed the shared IMAP/SMTP XOAUTH2 credential provider. Access tokens refresh shortly before expiry; a still-valid token is retained during temporary refresh failures. Interactive browser callback and provider app registration remain required; see `docs/MILESTONE_22.md`.


## Alpha23 OAuth browser flow

Google/Yandex account setup now exposes a system-browser OAuth flow with PKCE, encrypted pending transaction state, custom URI callback validation, profile email lookup, and IMAP/SMTP connection verification. Provider-side OAuth client registration and redirect URI configuration are required.

See [OAuth setup](docs/OAUTH_SETUP.md) for provider registration, redirect URI, requested scopes, and release caveats.


### Alpha24 release-preparation pass

- Updated settings copy to reflect the implemented browser-based OAuth/PKCE flow and clearly state provider Client ID/redirect requirements.
- Corrected release metadata and README version drift.
- Added CI checks for application ID/version metadata and prohibited local secret files before running the Android build.
- This is still a source snapshot; no APK is claimed until GitHub Actions completes successfully.
