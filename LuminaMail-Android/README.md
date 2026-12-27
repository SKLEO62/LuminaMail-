# LuminaMail 2.0 · Java/XML
Native Android rewrite using Java 17 and XML Views. Kotlin and Jetpack Compose are not used in this project. The original Lumina mascot is retained.

Design: Midnight Navy `#0B1020`, Ice Cyan `#78DDF2`, Electric Lavender `#9B8CFF`.

Alpha1 foundation includes the inbox shell, sample mail cards, message preview, compose dialog, navigation placeholders for Lumina AI and accounts, Java data models, provider server presets, encrypted credential-store foundation and CI workflow.

This is not yet a feature-complete mail client: live IMAP/SMTP, OAuth flows, Room persistence, background sync, notifications, attachments and AI integrations remain staged for implementation and device testing.

Build: JDK 17 + Android SDK Platform 35 + Gradle 8.9; run `gradle :app:assembleDebug`.
