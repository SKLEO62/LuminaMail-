# Milestone 18 — App lock and privacy hardening (alpha18)

- Added configurable app-lock inactivity timeout: immediately, 30 seconds, 1 minute, or 5 minutes.
- The background timestamp is persisted so a process recreation can still evaluate the timeout.
- Returning before the timeout clears the background marker without prompting; after expiry the app requires its configured unlock method.
- Added a unit-tested, pure Kotlin lock-timeout policy.
- Added an option to hide sender, subject, and message preview from new-mail notifications.
- Added a privacy option to block screenshots and screen recording with Android `FLAG_SECURE` across the app, not only on the lock overlay.
- Disabling PIN protection now preserves independent privacy preferences.

## Validation notes

The unit tests and Android Gradle build must run in CI with Android SDK 35 and JDK 17. This source snapshot does not claim a device test or a successful APK build until CI reports it.
