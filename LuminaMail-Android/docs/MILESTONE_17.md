# Milestone 17 — Application lock

LuminaMail now offers an optional application-level lock. Users can configure a 6–12 digit PIN and optionally enable Android biometric unlock. The PIN is never stored in plaintext: a random 128-bit salt and PBKDF2-HMAC-SHA256 (210,000 iterations) verifier are stored in private app preferences. PIN input is cleared after verification. Five failed attempts trigger a temporary lockout (30 seconds initially, then 2 minutes).

The lock screen covers the mail UI at startup and after the app activity leaves the foreground. BiometricPrompt accepts strong biometrics or the device credential where supported; PIN remains available as fallback. If biometric authentication is unavailable, the PIN lock remains functional.

Not yet verified: physical-device behavior across OEM biometric implementations, full Gradle build, and APK installation.
