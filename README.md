![LuminaMail Aurora Essence banner](assets/luminamail-banner.svg)

# ✉️ LuminaMail

<p align="center">
  <strong>Aurora Essence · Android email, with a little personality.</strong><br/>
  Kotlin · Jetpack Compose · Material 3 · Android
</p>

<p align="center">
  <img alt="Android CI" src="https://github.com/SKLEO62/LuminaMail-/actions/workflows/android.yml/badge.svg?branch=main" />
  <img alt="Version" src="https://img.shields.io/badge/version-1.0.0--alpha24-8B75D7" />
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white" />
  <img alt="Language" src="https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white" />
</p>

**LuminaMail** is an independent Android mail client designed around a calm Aurora-inspired interface and the original Lumina fox mascot. It is a separate product from [Lumina GX](https://github.com/SKLEO62/Lumina).

> **Current development baseline: 1.0.0-alpha24**  
> This is pre-release software. Provider authentication, synchronization and device-specific behavior still require real-device testing. Do not use it as the only copy of important mail.

## ✨ Product direction

- Multiple mail accounts.
- IMAP / POP3 receiving and SMTP sending foundations.
- Google and Yandex OAuth 2.0 browser flow using PKCE.
- Encrypted credential and token storage backed by Android Keystore.
- Local Room database and background synchronization with WorkManager.
- Six visual themes: Aurora, Midnight, Pearl, Ocean, Sakura and Emerald.
- Optional app lock with PIN and biometric authentication.
- AI-assisted message summaries and reply drafts through an OpenAI-compatible HTTPS endpoint.
- Original Lumina mascot and Aurora Essence visual language.

## 🧭 Current implementation notes

| Area | Status |
|---|---|
| Android UI and theme foundation | Implemented |
| Local mail data and migrations | Implemented foundation |
| IMAP / POP3 / SMTP transport | Implemented foundation; provider QA ongoing |
| Encrypted credentials | Implemented |
| OAuth PKCE flow | Implemented foundation; live provider verification required |
| Background sync | WorkManager foundation |
| App lock | Implemented foundation |
| AI summaries and draft assistance | Implemented foundation |
| Push notifications via FCM | Not configured |
| Full provider-specific archive/trash parity | Incomplete |
| Full MIME rendering and attachment QA | Incomplete |
| Verified release APK | Not yet published |

Implementation status can change as the project is tested. See [the implementation notes](LuminaMail-Android/docs/IMPLEMENTATION_STATUS.md) once the source tree is present.

## 🏗️ Build with GitHub Actions

The Android CI workflow runs on pushes and pull requests to `main`, and can also be started manually from the **Actions** tab.

It is configured to:
1. Set up JDK 17 and Gradle 8.9.
2. Validate Android XML resources.
3. Run `testDebugUnitTest`.
4. Build the debug APK with `assembleDebug`.
5. Upload `app-debug.apk` as a workflow artifact.

After a successful run, open **Actions → Android CI → workflow run → Artifacts** to download the APK.

The workflow expects the Android project at `LuminaMail-Android/` in the repository root. The full source import is the next repository setup step; until that folder is present, CI cannot produce an APK.

## 🧰 Tech stack

- Kotlin 2.0.21
- Jetpack Compose / Material 3
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- Room 2.6.1
- WorkManager
- AndroidX Security / Android Keystore
- OkHttp and JavaMail transport libraries

## 🔐 Security and configuration

No OAuth client secrets, API keys, signing keys, `google-services.json`, or local machine configuration should be committed. Configure provider credentials locally or through appropriately scoped GitHub secrets when a workflow genuinely needs them.

AI requests use a configured HTTPS-compatible endpoint. The app does not autonomously send or alter messages through AI actions.

## 🦊 Project identity

LuminaMail uses its own Aurora Essence design language and the original Lumina fox mascot. It shares the broader Lumina universe with Lumina GX, but has a separate codebase and release cycle.

## 📌 Repository

- Source: [SKLEO62/LuminaMail-](https://github.com/SKLEO62/LuminaMail-)
- Browser project: [SKLEO62/Lumina](https://github.com/SKLEO62/Lumina)

## 📄 License

No open-source license has been assigned. All rights reserved by the project owner unless a license is added explicitly.
