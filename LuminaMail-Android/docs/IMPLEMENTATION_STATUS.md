# Implementation status — LuminaMail 1.0.0-alpha24

| Area | Status | Notes |
|---|---|---|
| Compose UI and Lumina mascot | Implemented foundation | Aurora visual direction; original envelope mascot and launcher resources |
| Account setup | Partial | IMAP/POP3 and SMTP TLS with app-password credentials |
| Credential security | Implemented foundation | Account secrets and AI provider configuration encrypted with Android Keystore AES-GCM |
| IMAP/POP3 transport | Implemented foundation | TLS folder/message fetching; bounded fetch window |
| SMTP send and attachments | Implemented foundation | TO/CC/BCC; SAF attachments, up to 10 files and 20 MiB per file |
| Room inbox and search | Implemented foundation | Local messages, folders, unread/starred and text search |
| Message detail and attachments | Partial | Restricted HTML reader, attachment metadata/download/open; full MIME support pending |
| Drafts and sent | Partial | Local drafts and locally stored sent copies; server reconciliation pending |
| Background sync | Implemented foundation | WorkManager periodic sync; durable queue retries supported IMAP flags/moves |
| Remote flags | Implemented foundation | IMAP SEEN/FLAGGED; POP3 remains local-only |
| Remote Archive/Trash | Partial | Uses only server-reported folders and IMAP MOVE; Gmail label-based archive and provider-specific delete semantics pending |
| Folder resolution | Implemented foundation | Localized aliases; never creates a folder implicitly |
| Themes and mascot animation | Implemented foundation | Six themes and animated assistant mascot |
| AI assistant | Functional provider foundation | OpenAI-compatible HTTPS chat endpoint; encrypted endpoint/model/key; no email action permissions |
| Google/Yandex OAuth 2.0 | Implemented foundation | Browser Authorization Code + PKCE, encrypted pending state, callback validation, profile lookup, token refresh, and XOAUTH2 transport; provider registration and real-account QA required |
| FCM remote push | Not configured | Requires Firebase project and `google-services.json`; periodic sync/local notifications work independently |
| Local model runtime | Not bundled | Can be connected through an HTTPS OpenAI-compatible gateway; on-device runtime remains future work |
| App lock and privacy | Implemented foundation | PBKDF2 PIN, AndroidX biometric, configurable inactivity lock, notification redaction, FLAG_SECURE; device QA pending |
| APK build | Not verified | CI workflow is configured; successful Gradle build and device QA are still required |

This is an alpha source snapshot, not a production-ready release. ZIP and static checks do not replace Gradle compilation and device QA.


## Alpha11 update

- Room schema 6 stores RFC Message-ID, IMAP UIDVALIDITY, and remote UID separately from the local message key.
- Added account-scoped RFC Message-ID lookup for future move reconciliation.
- This is identity groundwork only: reliable server-side restore, UID remapping after MOVE, and duplicate reconciliation are still pending.


## Alpha 12
- IMAP message identity includes UIDVALIDITY + UID; stale identities are rejected for remote move and attachment operations.
- Attachment metadata replacement is transactional and skipped while queued local mutations exist.
- Unit coverage added for remote identity stability and UIDVALIDITY rollover.
- Full Android Gradle build/device QA remains pending.

## Alpha 13
- Remote message token parsing is centralized and accepts only structured IMAP/POP3 keys.
- IMAP flag updates, MOVE, attachment listing, and attachment download validate UIDVALIDITY before using a UID.
- Legacy or malformed IMAP keys fail closed and require a fresh sync rather than risking a mutation against a reused UID.
- POP3 keeps its weaker message-number behavior, explicitly separate from IMAP identity guarantees.

## Alpha14 update
- Added due-time scheduling and bounded exponential backoff for durable FLAGS/MOVE operations.
- Room schema version 7 stores retry deadline and a sanitized diagnostic label.
- Added pure unit tests for retry timing. Remote MOVE ambiguity and exactly-once reconciliation remain open work.


## Alpha15 update
- Durable pending-operation states (`PENDING` / `FAILED`) and bounded retry attempts.
- Queue coalesces superseded FLAGS/MOVE requests for the same message.
- Room migration 7→8.
- Failed queue entries no longer prevent ordinary message reconciliation.


## Alpha16 update
- Ambiguous IMAP MOVE outcomes are reconciled by account-scoped RFC Message-ID before retrying.
- Successful reconciliation remaps the local message identity and attachment ownership in one Room transaction.
- Duplicate migration index creation removed.
- OAuth, provider-specific Gmail archive, FCM, on-device model runtime, full MIME support, and verified APK build remain outstanding.


## App lock (alpha17)

- Optional 6–12 digit PIN app lock.
- PIN is stored only as a salted PBKDF2-HMAC-SHA256 hash (210,000 iterations); the plaintext PIN is not persisted.
- Locks on app launch when previously enabled and when the activity leaves the foreground.
- Optional AndroidX BiometricPrompt using strong biometrics or device credential; PIN remains the fallback.
- Biometric availability is checked before offering the toggle.
- Device fingerprint enrollment and secure screen lock are managed by Android settings, not by the app.
- Device-level testing and full Gradle build remain pending.


## App lock and privacy (alpha18)

- Added configurable auto-lock inactivity timeout (immediate / 30 seconds / 1 minute / 5 minutes), persisted across activity/process recreation.
- Added optional notification preview redaction for newly delivered mail notifications.
- Added app-wide FLAG_SECURE preference to block screenshots and screen recording.
- PIN disable preserves independent privacy settings.
- Added pure Kotlin timeout-policy tests.
- Android build, actual fingerprint operation, notification rendering, and device QA still require CI/device verification.

## Alpha19 update
- Added explicit AI mail summarization and reply-draft prompt actions.
- Added bounded input handling and user-facing disclosure before sending mail text to the configured AI provider.
- AI helper does not send or modify mail.
- Full Android build/device QA remains pending.

## Alpha20 — OAuth-capable mail transport foundation

- Added separate PASSWORD / XOAUTH2 authentication modes for incoming and outgoing connections.
- JavaMail IMAPS and SMTP configure XOAUTH2 exclusively when selected; LOGIN/PLAIN fallback is disabled in that mode.
- Access tokens are stored in the existing AES-GCM Android Keystore vault, not in Room or logs.
- Vault payload is versioned and reads legacy four-field credentials without data loss.
- Incoming and outgoing authentication can use different modes and tokens.
- Added unit tests for password mode, XOAUTH2 token selection, missing-token rejection, and mixed auth modes.
- This is transport and secure-storage groundwork only. Browser OAuth authorization-code flow, PKCE, refresh-token rotation, provider client IDs, and account UI are not yet implemented. Expired tokens must be refreshed by a future OAuth session manager; this package does not claim complete Google/Yandex sign-in.


## Alpha21
OAuth2 foundation added: Google/Yandex provider endpoints and scopes, PKCE S256/state validation, authorization-code exchange and refresh client, encrypted token session storage, and XOAUTH2-aware account validation. Browser callback UI and automatic token refresh integration remain pending.

## Alpha21
OAuth2 foundation added: Google/Yandex PKCE and state validation, authorization-code exchange and refresh client, encrypted token-session storage, and XOAUTH2-aware account validation. Browser callback UI and automatic token refresh integration remain pending.


## Alpha22 update
- OAuth session records now retain the mailbox username and use a versioned encrypted payload (v3); v2 records remain readable.
- `CredentialVault.get(accountId)` prefers a saved OAuth session, refreshes the access token within a 120-second expiry window on `Dispatchers.IO`, and returns XOAUTH2 credentials for both IMAP and SMTP.
- If refresh fails transiently, a still-valid access token may be used; an expired token is not returned.
- Added pure expiry-policy tests.
- Interactive OAuth browser callback/account onboarding and provider client registration remain outstanding.
- Full Android Gradle build has not yet been run in this environment.


## Alpha24 release-preparation pass

- Settings now accurately describe the Google/Yandex browser OAuth + PKCE flow and provider registration requirements.
- README and implementation status version labels aligned to 1.0.0-alpha24 / versionCode 33.
- CI now validates application ID, version metadata, Android XML, and absence of local secret/config files before Gradle tests and APK assembly.
- No provider credentials or signing keys are included.
