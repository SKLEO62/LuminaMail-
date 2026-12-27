# Milestone 21 — OAuth2 foundation

- Added provider metadata for Google and Yandex OAuth authorization/token endpoints and mail scopes.
- Added Authorization Code + PKCE request construction (S256), cryptographically random state/verifier, and strict callback state/code validation.
- Added OAuth authorization-code exchange and refresh-token client using HTTPS OkHttp requests.
- OAuth access/refresh tokens and client metadata (including an optional provider client secret) are persisted encrypted with Android Keystore AES-GCM in CredentialVault; removing an account removes its OAuth session too.
- Fixed account validation to accept OAuth access tokens in XOAUTH2 mode instead of incorrectly requiring password fields.

## Not yet complete

- Provider client IDs/redirect registrations must be supplied by the app owner.
- Browser launch/deep-link callback UI and account setup flow are not wired yet.
- Provider-specific consent/refresh behavior must be verified with registered Google/Yandex applications.
- OAuthTokenClient must be called from Dispatchers.IO; token refresh is not yet automatically injected into MailCredentialProvider/WorkManager.
- No real provider credentials are included.
