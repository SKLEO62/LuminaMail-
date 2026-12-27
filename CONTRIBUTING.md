# Contributing to LuminaMail

Thanks for helping improve LuminaMail.

## Before opening a change

1. Keep changes focused and explain the user-facing impact.
2. Do not commit credentials, OAuth client secrets, API keys, signing files, `google-services.json`, or local machine configuration.
3. Preserve the LuminaMail visual identity and the original Lumina mascot.
4. Avoid changing database schemas without a migration and migration tests.
5. Keep network, mail transport, and credential operations testable outside Compose UI code.

## Validation

From the Android project directory:

```bash
gradle clean testDebugUnitTest
gradle assembleDebug
```

A pull request should include:
- A concise description of the change.
- Screenshots for visible UI changes.
- Tests for new logic where practical.
- Any migration or provider-compatibility notes.

## Security issues

Do not publish exploitable vulnerabilities or secrets in public issues. Use GitHub's private vulnerability reporting if enabled for this repository, or contact the repository owner privately.

## Project scope

LuminaMail is a standalone Android mail client. Keep its source history and release process separate from Lumina GX.
