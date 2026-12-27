# Milestone 19 — AI mail assistance (alpha19)

## Added
- User-triggered mail summarization prompt helper.
- User-triggered reply draft helper with neutral, friendly and formal tone options.
- Source text is bounded to 18,000 characters before it is sent to the configured AI provider.
- Prompt instructions prohibit inventing dates, commitments or facts and explicitly prohibit sending mail.
- AI screen now offers quick actions to transform pasted mail text into a summary request or reply-draft request.
- Privacy disclosure explains that text is sent to the configured provider only after the user presses Send.

## Safety boundaries
- AI actions only prepare prompts and display provider responses.
- No message is sent, moved, deleted, marked read, or otherwise changed by AI helpers.
- The user must review any generated draft and send it separately through the mail composer.
- No provider API key is bundled in the application.

## Validation
- `AiMailActions.kt` compiles with Kotlin compiler.
- Android XML resources parse successfully.
- Full Android Gradle build remains pending in GitHub Actions / Android SDK environment.
