package com.skleo.luminamail.mail

import java.util.Locale

/**
 * Resolves only folders that the server actually reported. Never creates a folder
 * as a side effect of an Archive/Trash action: provider folder semantics differ.
 */
object RemoteFolderResolver {
    enum class Kind { ARCHIVE, TRASH, SENT, DRAFTS }

    private val aliases = mapOf(
        Kind.ARCHIVE to listOf("archive", "archived", "архив", "archives", "all mail archive"),
        Kind.TRASH to listOf("trash", "deleted", "deleted items", "корзина", "удалённые", "удаленные", "[gmail]/trash", "[yandex]/trash", "spam/trash"),
        Kind.SENT to listOf("sent", "sent items", "sent mail", "отправленные", "отправленные письма", "[gmail]/sent mail", "[yandex]/sent"),
        Kind.DRAFTS to listOf("drafts", "черновики", "[gmail]/drafts", "[yandex]/drafts")
    )

    fun resolve(kind: Kind, folders: List<MailFolder>): MailFolder? {
        val candidates = aliases[kind].orEmpty().map(::normalize).toSet()
        return folders.firstOrNull { folder ->
            normalize(folder.fullName) in candidates || normalize(folder.displayName) in candidates
        }
    }

    private fun normalize(value: String): String = value
        .trim()
        .lowercase(Locale.ROOT)
        .replace('\\', '/')
        .replace(Regex("\\s+"), " ")
}
