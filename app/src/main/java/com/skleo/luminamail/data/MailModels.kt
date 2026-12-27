package com.skleo.luminamail.data

enum class AccountProvider { GOOGLE, YANDEX, IMAP, POP3 }
enum class IncomingProtocol { IMAP, POP3 }

data class AccountConfig(
    val id: String,
    val email: String,
    val displayName: String,
    val provider: AccountProvider,
    val incomingProtocol: IncomingProtocol,
    val incomingHost: String,
    val incomingPort: Int,
    val outgoingHost: String,
    val outgoingPort: Int,
    val tlsRequired: Boolean = true,
    val syncEnabled: Boolean = true
)

data class MessageSummary(
    val id: String,
    val accountId: String,
    val folder: String,
    val sender: String,
    val subject: String,
    val snippet: String,
    val body: String = "",
    val receivedAt: Long,
    val unread: Boolean,
    val starred: Boolean,
    val hasAttachments: Boolean,
    val htmlBody: String = "",
    val rfcMessageId: String = "",
    val remoteUidValidity: Long = 0L,
    val remoteUid: Long = 0L
)

/** Stable local key for a remote message. UIDVALIDITY is part of IMAP identity because
 * servers may reuse UIDs after a mailbox is recreated or restored. */
fun buildRemoteMessageId(accountId: String, folder: String, uidValidity: Long, uid: Long, fallbackMessageNumber: Int): String {
    val safeAccount = accountId.trim()
    val safeFolder = folder.trim()
    require(safeAccount.isNotEmpty()) { "accountId must not be blank" }
    require(safeFolder.isNotEmpty()) { "folder must not be blank" }
    return if (uid > 0L && uidValidity > 0L) {
        "$safeAccount:$safeFolder:uv$uidValidity:$uid"
    } else {
        require(fallbackMessageNumber > 0) { "fallback message number must be positive" }
        "$safeAccount:$safeFolder:msg:$fallbackMessageNumber"
    }
}

/** Parses the IMAP UIDVALIDITY embedded in a local remote-message key. */
fun remoteUidValidityFromMessageId(messageId: String): Long? =
    Regex(":uv(\\d+):\\d+$").find(messageId)?.groupValues?.getOrNull(1)?.toLongOrNull()

/** Extracts the final numeric remote token from an IMAP or POP3 local key. */
fun remoteMessageTokenFromId(messageId: String): Long? =
    Regex(":(?:uv\\d+|msg):(\\d+)$").find(messageId)?.groupValues?.getOrNull(1)?.toLongOrNull()
