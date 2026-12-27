# LuminaMail roadmap

## Completed development foundations
- 0.5: envelope mascot, launcher/splash assets and local notification presentation.
- 0.6: Room-backed inbox foundation and SMTP compose/send wiring.
- 0.7: message detail and account management foundation.
- 0.8–0.9: reply/forward prefill, inbox search, attachment selection/send pipeline, manual sync and per-account sync controls.

## Next grouped milestones
1. Mail content: full MIME parsing, HTML-safe message rendering, attachment download/open/share, quoted reply and forward formatting.
2. Mail operations: move/archive/delete, mark read/unread, server-side star state, drafts and sent-folder persistence.
3. Identity and providers: Google OAuth 2.0, supported Yandex OAuth flow, provider-specific IMAP/SMTP configuration and token refresh.
4. Reliability: sync cursor/UID strategy, POP3 limitations, duplicate prevention, backoff, connectivity/error diagnostics and instrumentation tests.
5. Notifications: FCM remote push after Firebase project configuration, notification deep links and per-account controls.
6. AI: provider interface, user-configured cloud/local models, explicit privacy controls and on-device actions.
7. Release: Gradle wrapper, CI build, signing configuration, APK/AAB, accessibility and device QA.

No release is complete until a clean Gradle build and real-device tests pass.

## 1.0 alpha follow-up
- Implement safe HTML/MIME rendering with remote content blocked by default.
- Persist outgoing messages and drafts in Room; reconcile Sent folder with server state.
- Add incoming attachment metadata, download, open/share flow and size limits.
- Add provider OAuth flows only after redirect/client configuration is supplied securely.
- Add FCM only after a Firebase project configuration is supplied.
- Connect AI providers through explicit user-managed credentials and local model endpoints.

## Alpha2 completed
- Local draft autosave and manual save.
- Locally persisted sent-message copies after successful SMTP send.
- Folder shortcuts for drafts, sent, archive and trash.
- Six persistent visual themes.

## Next implementation batch
- Secure HTML message rendering with remote content blocked by default.
- Incoming MIME attachment extraction and safe open/save flow.
- Draft reopening/editing and attachment metadata persistence.
- IMAP server-side flag/folder synchronization and stronger error recovery.


## Следующий пакет после alpha3

1. Парсинг MIME-вложений с метаданными, ограничением размера и сохранением в приватное хранилище приложения.
2. Открытие/экспорт вложений через Android SAF с проверкой MIME-типа.
3. Загрузка HTML и текстовых частей с корректным выбором альтернативных MIME-частей.
4. Улучшение IMAP: UID-based синхронизация, обработка флагов и удалённых/перемещённых сообщений.
5. Затем — OAuth 2.0 для провайдеров, FCM и подключаемые AI-провайдеры при наличии пользовательских конфигураций.


## Alpha 4
- [x] Room attachment metadata table and migration.
- [x] Recursive MIME attachment discovery.
- [x] Bounded attachment download API.
- [x] Sync metadata persistence.
- [ ] Attachment UI, cache management and open-with integration.
- [ ] Server-side IMAP flags/move/delete mutations.
- [ ] OAuth and Firebase Cloud Messaging setup.


## Alpha 5 update
- Added message-detail attachment list sourced from Room metadata.
- Added bounded attachment download to app-private storage and Android FileProvider open-with flow.
- Added Android resource XML validation to GitHub Actions and runs unit-test task before debug APK build.
- Attachments remain private to the app until the user chooses an installed viewer; exported content uses a temporary content URI grant.
- IMAP server-side read/star/move mutations are still not completed in this milestone.


## Alpha6 update
- IMAP server flag synchronization for read/unread and starred state.
- IMAP MOVE transport primitive added; provider-specific archive/trash mapping remains pending.
- CI now validates resources and Gradle configuration before running tests and assembling the debug APK.
- Firebase remains optional; local WorkManager sync and notifications do not depend on Firebase.


## Alpha7 update — надёжность операций и папки провайдера
- Added a durable Room queue for remote IMAP flag and move operations, with retry on the next account sync.
- Pending local changes are protected from being overwritten by a stale server snapshot while their operation remains queued.
- Added a provider-neutral folder resolver that matches only folders actually returned by the server.
- IMAP MOVE no longer creates a missing destination folder automatically; unsupported or absent targets fail safely.
- Added Room migration 4→5 without deleting accounts, messages or attachment metadata.
- Firebase remains optional; periodic WorkManager sync continues to be the baseline.


## Alpha8–alpha10 completed source batches
- Alpha8: provider-aware remote folder resolution and queued IMAP moves for discoverable Archive/Trash folders.
- Alpha9: OpenAI-compatible AI client with HTTPS, bounded context and encrypted configuration.
- Alpha10: integrated snapshot, localized folder resolver unit tests and updated implementation status.

## Beta blockers
- Implement OAuth 2.0 with provider-owned client configuration and XOAUTH2.
- Complete provider-specific archive/trash/sent/drafts reconciliation.
- Run CI Gradle build and resolve compile/test failures; perform Android 14/15 device QA.
- Decide and configure FCM only if remote push is required; periodic WorkManager sync remains supported.


## Alpha11 completed source batch

- Added additive Room 5→6 migration for RFC Message-ID and IMAP UID metadata.
- Captured UIDVALIDITY and UID during IMAP message fetch.
- Added account-scoped lookup by RFC Message-ID.
- Kept local primary keys intact; cross-folder identity reconciliation remains a separate tested milestone.


## Alpha 12 completed
- Added UIDVALIDITY-aware IMAP local identity keys to avoid UID reuse collisions.
- Added stale-identity checks to server-side move and attachment operations.
- Made attachment metadata replacement atomic; queued local changes protect existing metadata during sync.
- Added unit tests for identity stability and POP3 fallback.

### Alpha14
- [x] Durable retry deadline for pending remote mutations
- [x] Bounded exponential backoff and sanitized retry diagnostics
- [ ] Reconcile ambiguous IMAP MOVE outcomes before retrying
- [ ] Full Gradle build, emulator/device integration tests


## Alpha15 completed
- [x] Bounded pending-operation retries and terminal failure state.
- [x] Coalesce superseded operations per message and operation type.
- [x] Room migration 7→8.
- [ ] IMAP MOVE reconciliation after ambiguous network failures.
- [ ] OAuth 2.0 provider flows and device-level QA.


## Alpha17 — App protection
- [x] Optional PIN lock (6–12 digits)
- [x] Salted PBKDF2-HMAC-SHA256 PIN verifier
- [x] AndroidX BiometricPrompt fingerprint/device credential unlock
- [x] Lock on app launch and background return
- [ ] Verify on physical Android devices and run full Gradle build


## Alpha18 completed

- Configurable inactivity lock policy.
- Notification privacy switch.
- App-wide screenshot protection switch.
- Unit tests for lock timeout behavior.

## Remaining before stable

- Provider OAuth 2.0 and XOAUTH2.
- Gmail label-based archive semantics.
- Full MIME rendering and reliable Sent/Drafts reconciliation.
- Firebase/FCM setup (optional, requires project configuration).
- Full CI APK build and physical-device regression testing.

## Next release gate
- Configure provider OAuth client IDs and redirect URIs before implementing end-to-end Google/Yandex OAuth.
- Add token refresh and XOAUTH2 transport only after provider authorization flow is configured and tested.
- Run CI debug build, unit tests, and install smoke test before Beta 1.
