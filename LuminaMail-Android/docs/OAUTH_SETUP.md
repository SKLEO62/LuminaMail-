# OAuth setup for LuminaMail

## In the app

1. Open Settings → Add mail account and choose Google or Yandex.
2. Register an OAuth application with the provider and configure the redirect URI exactly as:
   `com.skleo.luminamail://oauth/callback`
3. Enter the provider-issued Client ID. Enter a Client Secret only if the provider issued one for the selected client type.
4. Tap **Sign in with Google/Yandex**. LuminaMail opens the system browser; do not enter credentials into an embedded web view.
5. Approve access. The callback validates the one-time `state`, exchanges the authorization code using PKCE, resolves the mailbox address, and tests IMAP/SMTP before storing the account.

## Requested access

- Google: `https://mail.google.com/`, `openid`, `email`, `profile`.
- Yandex: `mail:imap_full`, `mail:smtp`, `login:email`, `login:info`.

Tokens and the pending PKCE verifier/state are encrypted with Android Keystore AES-GCM. The pending browser transaction is removed after callback processing.

## Provider setup notes

- Provider-side app registration, consent configuration, and an exact redirect URI match are mandatory. The source archive does not contain client IDs or secrets.
- Google OAuth projects may remain in Testing until the app is verified; Gmail scopes are sensitive/restricted and may require Google's review for public distribution.
- For a native Android public client, do not rely on a bundled client secret as a security boundary. PKCE is the protection for the authorization code.
- Yandex may require additional platform/package/signing-fingerprint configuration in its OAuth application settings.
- A successful browser callback is not proof of mail access: LuminaMail still tests IMAP and SMTP XOAUTH2. Some provider account types or policies may reject those protocols even when OAuth consent succeeds.

## Release checklist

- Test with real Google and Yandex OAuth client registrations.
- Verify exact redirect handling on Android 8 through current Android versions.
- Run `gradle clean testDebugUnitTest assembleDebug` in CI.
- Test account removal, token refresh, revoked consent, expired refresh tokens, and interrupted browser flows.
