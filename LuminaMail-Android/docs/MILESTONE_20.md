# Milestone 20 — OAuth-capable transport foundation

## Delivered
- `MailAuthMode.PASSWORD` and `MailAuthMode.XOAUTH2`.
- Independent incoming/outgoing auth configuration.
- IMAPS and SMTP XOAUTH2 SASL properties with password mechanisms disabled in XOAUTH2 mode.
- Encrypted token persistence through the existing Android Keystore AES-GCM vault.
- Backward-compatible read path for legacy credential records.
- Four unit tests covering auth selection and validation.

## Not delivered yet
- OAuth browser sign-in / authorization-code + PKCE.
- Google and Yandex client registration/configuration.
- Refresh-token exchange, rotation, expiry handling and revocation.
- UI to connect/disconnect an OAuth account.

Do not label this milestone as completed Google/Yandex OAuth. It is the secure mail-transport foundation required before that integration.
