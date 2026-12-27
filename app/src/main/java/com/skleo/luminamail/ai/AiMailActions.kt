package com.skleo.luminamail.ai

/** Explicit, user-triggered email assistance prompts. No mail is sent or changed by these helpers. */
object AiMailActions {
    private const val MAX_SOURCE_CHARS = 18_000

    fun summarize(sender: String, subject: String, body: String): String {
        val source = boundedSource(sender, subject, body)
        return "Проанализируй письмо ниже. Дай краткое резюме в 3-5 пунктах, выдели сроки, " +
            "обязательства и вопросы, требующие ответа. Не выполняй никаких действий.\n\n$source"
    }

    fun draftReply(sender: String, subject: String, body: String, tone: ReplyTone = ReplyTone.NEUTRAL): String {
        val source = boundedSource(sender, subject, body)
        return "Подготовь черновик ответа на письмо ниже. Тон: ${tone.label}. " +
            "Не выдумывай факты, даты или обещания. Если данных не хватает, используй [уточнить]. " +
            "Верни только текст черновика и не отправляй письмо.\n\n$source"
    }

    private fun boundedSource(sender: String, subject: String, body: String): String {
        require(body.isNotBlank()) { "Добавьте текст письма для анализа" }
        val header = "Отправитель: ${sender.take(300)}\nТема: ${subject.take(300)}\n\n"
        return header + body.take((MAX_SOURCE_CHARS - header.length).coerceAtLeast(0))
    }
}

enum class ReplyTone(val label: String) { NEUTRAL("нейтральный деловой"), FRIENDLY("дружелюбный"), FORMAL("официальный") }
