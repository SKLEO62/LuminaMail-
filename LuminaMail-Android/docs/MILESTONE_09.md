# Milestone 09 — AI provider foundation

- Added an OpenAI-compatible Chat Completions client over HTTPS.
- Added configurable endpoint, model name and optional API key.
- AI provider settings are encrypted with the existing Android Keystore AES-GCM vault.
- Added bounded conversation context (last 20 turns, 12,000 characters per turn) and request timeouts.
- Added a functional Lumina Assistant chat screen, busy state, error feedback and clear-chat action.
- AI is explicitly not authorized to send, delete, move or modify email.

The configured service must expose an OpenAI-compatible `/v1/chat/completions` endpoint. A local model is supported only when reachable through a user-configured HTTPS gateway. No model is bundled and no API key is supplied by the app.
