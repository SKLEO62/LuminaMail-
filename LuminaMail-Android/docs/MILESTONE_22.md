# Milestone 22 — OAuth token lifecycle integration

## Delivered
- OAuth session schema v3 stores mailbox username alongside encrypted provider/client/token fields.
- Existing v2 encrypted OAuth sessions remain readable.
- The shared `MailCredentialProvider` now resolves OAuth sessions first and supplies XOAUTH2 credentials to the existing JavaMail IMAP/SMTP transport.
- Access tokens are refreshed shortly before expiry using the stored refresh token. Refresh runs on `Dispatchers.IO`; tokens are never put into Room or WorkManager input data.
- A still-valid access token can be used if a refresh attempt fails temporarily; expired tokens fail closed.
- `MailAccountRepository.addAccountWithOAuth` validates the provider email and token expiry, then performs real IMAP and SMTP XOAUTH2 connection checks before persisting account metadata and scheduling sync.
- Added unit tests for refresh timing and refresh-failure fallback policy.

## Remaining before provider-ready OAuth
- Interactive browser authorization and verified redirect callback.
- Provider-specific registered client IDs, redirect URI validation, and consent verification.
- End-to-end tests against Google and Yandex test accounts.
- Full Gradle build and device validation.

No client IDs, client secrets, access tokens, or refresh tokens are bundled in this source package.
