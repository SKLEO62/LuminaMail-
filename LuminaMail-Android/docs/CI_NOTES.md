# CI notes

The Java/XML rewrite uses Gradle 8.9, JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. The repository-level workflow installs these SDK packages explicitly before running `:app:assembleDebug`.
