package com.skleo.luminamail.mail

import com.skleo.luminamail.data.AccountConfig
import com.skleo.luminamail.data.MessageSummary

/**
 * Protocol boundary. Concrete IMAP/POP3/SMTP adapters must implement this
 * interface with TLS validation, bounded timeouts and cancellation support.
 */
interface MailTransport {
    suspend fun testIncomingConnection(account: AccountConfig): ConnectionResult
    suspend fun testOutgoingConnection(account: AccountConfig): ConnectionResult
    suspend fun fetchFolders(account: AccountConfig): List<MailFolder>
    suspend fun fetchMessages(account: AccountConfig, folder: String, limit: Int): List<MessageSummary>
    suspend fun send(account: AccountConfig, message: OutgoingMessage): SendResult
    suspend fun fetchAttachments(account: AccountConfig, folder: String, messageId: String): List<MailAttachmentInfo> = emptyList()
    suspend fun downloadAttachment(account: AccountConfig, folder: String, messageId: String, partId: String, maxBytes: Long = 20L * 1024 * 1024): ByteArray = throw UnsupportedOperationException("Загрузка вложений не поддерживается транспортом")
    suspend fun updateRemoteFlags(account: AccountConfig, folder: String, messageId: String, unread: Boolean? = null, starred: Boolean? = null): Boolean = false
    suspend fun moveRemoteMessage(account: AccountConfig, sourceFolder: String, messageId: String, destinationFolder: String): Boolean = false
}

data class MailFolder(
    val fullName: String,
    val displayName: String,
    val unreadCount: Int
)

data class OutgoingMessage(
    val to: List<String>,
    val cc: List<String> = emptyList(),
    val bcc: List<String> = emptyList(),
    val subject: String,
    val plainText: String,
    val html: String? = null,
    val attachmentUris: List<String> = emptyList()
)

sealed interface ConnectionResult {
    data object Connected : ConnectionResult
    data class Failed(val safeMessage: String) : ConnectionResult
}

sealed interface SendResult {
    data object Sent : SendResult
    data class Failed(val safeMessage: String) : SendResult
}


data class MailAttachmentInfo(
    val partId: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long
)
