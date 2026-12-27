# Milestone 0.7 — Message reading and account management

- Persist full extracted plain-text message content (bounded to 100 KB) in Room.
- Added Room migration 1 → 2 for the message body column without destructive database recreation.
- Added message detail screen with sender, subject, date, body, folder and star control.
- Added account management screen, per-account manual sync and confirmed account deletion.
- Folder screen now derives server folder names from locally synchronized messages.

## Remaining before production

- Verify Gradle build and install/run tests on a physical Android device.
- Implement OAuth 2.0 for Google and provider-specific modern authentication.
- Implement attachment download/upload with scoped storage and MIME safety.
- Add FCM remote push after Firebase project configuration is supplied.
- Improve server-side flag synchronization and folder actions (archive, spam, trash).
- Add robust HTML rendering, reply/forward, search, drafts and sent-mail persistence.
