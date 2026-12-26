# LuminaMail

**LuminaMail** is an independent Android email client built with Kotlin and Jetpack Compose.

## Project status

Current source baseline: **1.0.0-alpha6**.

The project is under active development. The alpha baseline includes:
- Multiple mail accounts with IMAP/POP3 receiving and SMTP sending foundations.
- Encrypted credential storage using Android security APIs.
- Local Room database and background synchronization with WorkManager.
- Message search, reply/forward, drafts and sent-mail local storage.
- Attachment sending and incoming attachment download/open foundations.
- Six visual themes and the Lumina mascot.
- Initial IMAP server flag synchronization and MOVE transport support.

## Important limitations

This is an alpha build. Google/Yandex OAuth, Firebase Cloud Messaging, full provider-specific archive/trash synchronization, and the AI provider integration are not complete. A successful Android/Gradle build has not yet been confirmed for alpha6.

## Build

Open the project in Android Studio and build the `app` debug variant. The project uses Gradle Kotlin DSL and Android Gradle Plugin 8.7.3.

## Repository

This repository is separate from Lumina GX. The browser and mail client have independent source histories.

## License

No license has been assigned yet. All rights reserved by the project owner unless a license is added explicitly.
