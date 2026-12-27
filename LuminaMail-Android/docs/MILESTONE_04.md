# Milestone 0.4 — mail transport and sync

This milestone replaces the previous always-retry sync placeholder with a first working protocol layer.

### Flow
1. Account metadata is read from Room.
2. `CredentialVault` retrieves the account secret from Android Keystore-backed encrypted storage.
3. `JavaMailTransport` opens IMAPS or POP3S with TLS verification and bounded timeouts.
4. Folders and up to 100 newest messages per folder are retrieved.
5. Message summaries are persisted through Room.
6. WorkManager retries transient failures and supports manual/periodic requests.

### Account lifecycle
`MailAccountRepository` validates the server details, temporarily stores credentials in the encrypted vault, tests both incoming and outgoing connections, and only then saves non-secret account metadata in Room and schedules sync. Failed connection tests remove the temporary secret.

### Account setup UI
A native Compose screen now collects provider, address, app password and server details. It calls the repository, tests both protocols and reports the result. The form scrolls on phone-sized screens. OAuth sign-in is clearly marked as not yet available.

### SMTP
SMTP uses implicit TLS on the configured port, authenticates with the outgoing credentials, and sends plain-text or HTML messages. Attachments are explicitly rejected until the secure attachment pipeline is implemented.

### Remaining gates before real-user mail use
- Implement OAuth2 for Google and Yandex and validate provider-specific scopes.
- Wire the account-add flow to Room and CredentialVault.
- Add message-detail/body storage and HTML sanitization.
- Add attachment import/export with MIME limits and content URI grants.
- Add notifications after successful persistence, deduplication and user-controlled channel settings.
- Run CI, install the APK on Android 14 and execute provider test accounts.

## Milestone 0.5 — Lumina mascot and notification identity

- Replaced the previous mascot artwork with the Lumina fox holding a sealed envelope.
- Added adaptive launcher artwork, legacy launcher raster fallbacks, and a monochrome status-bar notification glyph.
- Added Android 12+ splash-screen artwork using the new mascot identity.
- Added a welcome hero banner to the inbox and updated the header/assistant presentation.
- Added a notification helper with Lumina as the large notification icon and an email-style small status icon.
- Connected new unread messages discovered after the account creation baseline to local Android notifications.
- Added the Android 13+ notification permission prompt.

Note: these are local notifications produced by the app's sync worker. Firebase/remote push delivery is not configured in this milestone. The Android project has not yet been compiled in this environment.
