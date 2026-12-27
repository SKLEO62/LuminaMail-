package com.skleo.luminamail.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "mail_accounts", indices = [Index(value = ["email"], unique = true)])
data class MailAccountEntity(
    @PrimaryKey val id: String,
    val email: String,
    val displayName: String,
    val provider: String,
    val incomingProtocol: String,
    val incomingHost: String,
    val incomingPort: Int,
    val outgoingHost: String,
    val outgoingPort: Int,
    val tlsRequired: Boolean = true,
    val syncEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "mail_messages",
    indices = [
        Index(value = ["accountId", "folder"]),
        Index(value = ["accountId", "receivedAt"]),
        Index(value = ["accountId", "rfcMessageId"])
    ]
)
data class MailMessageEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val folder: String,
    val sender: String,
    val recipients: String,
    val subject: String,
    val snippet: String,
    @ColumnInfo(defaultValue = "''") val body: String = "",
    val receivedAt: Long,
    val unread: Boolean,
    val starred: Boolean,
    val hasAttachments: Boolean,
    @ColumnInfo(defaultValue = "''") val htmlBody: String = "",
    @ColumnInfo(defaultValue = "''") val rfcMessageId: String = "",
    @ColumnInfo(defaultValue = "0") val remoteUidValidity: Long = 0L,
    @ColumnInfo(defaultValue = "0") val remoteUid: Long = 0L
)

@Entity(tableName = "mail_attachments", indices = [Index(value = ["messageId"])])
data class MailAttachmentEntity(
    @PrimaryKey val id: String,
    val messageId: String,
    val accountId: String,
    val partId: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val downloadedPath: String? = null
)


@Entity(tableName = "mail_pending_operations", indices = [Index(value = ["accountId", "createdAt"]), Index(value = ["messageId"]), Index(value = ["accountId", "status", "nextAttemptAt"])])
data class MailPendingOperationEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val messageId: String,
    val folder: String,
    val operation: String,
    val unread: Boolean? = null,
    val starred: Boolean? = null,
    val destinationFolder: String? = null,
    val attempts: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val nextAttemptAt: Long = 0L,
    @ColumnInfo(defaultValue = "''") val lastError: String = "",
    @ColumnInfo(defaultValue = "'PENDING'") val status: String = "PENDING"
)
