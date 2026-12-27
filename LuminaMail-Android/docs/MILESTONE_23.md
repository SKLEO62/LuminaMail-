# Milestone 23 — Browser OAuth callback integration

- Added encrypted one-time pending OAuth transaction storage (state + PKCE verifier + provider/client metadata).
- Added external system-browser authorization action to Google/Yandex account setup.
- Added exported, narrowly scoped custom-scheme callback activity.
- Callback validates scheme/host/path and OAuth state before exchanging the authorization code.
- Added provider profile lookup to resolve the authenticated email address.
- Creates the account only after token exchange and IMAP/SMTP connection checks.
- Access/refresh tokens remain in the Android Keystore-backed CredentialVault.

Provider client registration and exact redirect URI configuration remain required. Device and Gradle integration tests are still required before release.
