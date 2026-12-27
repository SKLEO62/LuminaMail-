package com.skleo.luminamail.ai

import org.junit.Assert.*
import org.junit.Test

class AiMailActionsTest {
    @Test fun summaryIncludesContextAndNoActionInstruction() {
        val prompt = AiMailActions.summarize("a@example.com", "Сроки", "Отправьте отчёт до пятницы")
        assertTrue(prompt.contains("a@example.com"))
        assertTrue(prompt.contains("Сроки"))
        assertTrue(prompt.contains("до пятницы"))
        assertTrue(prompt.contains("Не выполняй никаких действий"))
    }

    @Test fun replyPromptDoesNotInventFacts() {
        val prompt = AiMailActions.draftReply("sender", "subject", "Нужен ответ", ReplyTone.FORMAL)
        assertTrue(prompt.contains("официальный"))
        assertTrue(prompt.contains("[уточнить]"))
        assertTrue(prompt.contains("не отправляй письмо"))
    }

    @Test fun sourceIsBounded() {
        val prompt = AiMailActions.summarize("s", "t", "x".repeat(50_000))
        assertTrue(prompt.length < 19_000)
    }

    @Test fun blankBodyIsRejected() {
        try { AiMailActions.summarize("s", "t", " "); fail("Expected validation") }
        catch (_: IllegalArgumentException) { }
    }
}
