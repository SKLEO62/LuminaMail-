package com.skleo.luminamail.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MailDao {

    /** Keep only the newest desired state for the same message and operation kind. */
    @Transaction
    suspend fun enqueuePendingOperation(operation: MailPendingOperationEntity) {
        deletePendingOperationForMessageAndType(operation.accountId, operation.messageId, operation.operation)
        insertPendingOperation(operation.copy(status = "PENDING", attempts = 0, nextAttemptAt = 0L, lastError = ""))
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingOperation(operation: MailPendingOperationEntity)

    @Query("DELETE FROM mail_pending_operations WHERE accountId = :accountId AND messageId = :messageId AND operation = :operation")
    suspend fun deletePendingOperationForMessageAndType(accountId: String, messageId: String, operation: String)

    @Query("SELECT * FROM mail_pending_operations WHERE accountId = :accountId AND status = 'PENDING' AND nextAttemptAt <= :now ORDER BY createdAt ASC LIMIT :limit")
    suspend fun getPendingOperations(accountId: String, now: Long = System.currentTimeMillis(), limit: Int = 100): List<MailPendingOperationEntity>

    @Query("SELECT COUNT(*) FROM mail_pending_operations WHERE messageId = :messageId AND status = 'PENDING'")
    suspend fun countPendingOperationsForMessage(messageId: String): Int

    @Query("DELETE FROM mail_pending_operations WHERE id = :operationId")
    suspend fun deletePendingOperation(operationId: String)

    @Query("UPDATE mail_pending_operations SET attempts = :attempts, nextAttemptAt = :nextAttemptAt, lastError = :lastError WHERE id = :operationId AND status = 'PENDING'")
    suspend fun schedulePendingOperationRetry(operationId: String, attempts: Int, nextAttemptAt: Long, lastError: String)

    @Query("UPDATE mail_pending_operations SET status = 'FAILED', attempts = :attempts, lastError = :lastError WHERE id = :operationId")
    suspend fun markPendingOperationFailed(operationId: String, attempts: Int, lastError: String)

    @Query("UPDATE mail_pending_operations SET status = 'PENDING', attempts = 0, nextAttemptAt = 0, lastError = '' WHERE accountId = :accountId AND status = 'FAILED'")
    suspend fun retryFailedOperations(accountId: String)

    @Query("SELECT COUNT(*) FROM mail_pending_operations WHERE accountId = :accountId AND status = 'FAILED'")
    suspend fun countFailedOperations(accountId: String): Int

    @Query("SELECT COUNT(*) FROM mail_pending_operations WHERE accountId = :accountId")
    suspend fun countPendingOperations(accountId: String): Int

    @Query("DELETE FROM mail_pending_operations WHERE accountId = :accountId")
    suspend fun deletePendingOperationsForAccount(accountId: String)

    @Query("SELECT * FROM mail_accounts ORDER BY createdAt DESC")
    fun observeAccounts(): Flow<List<MailAccountEntity>>

    @Query("SELECT * FROM mail_accounts WHERE id = :accountId LIMIT 1")
    suspend fun getAccount(accountId: String): MailAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: MailAccountEntity)

    @Query("DELETE FROM mail_accounts WHERE id = :accountId")
    suspend fun deleteAccount(accountId: String)

    @Query("UPDATE mail_accounts SET syncEnabled = :enabled WHERE id = :accountId")
    suspend fun setSyncEnabled(accountId: String, enabled: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttachments(items: List<MailAttachmentEntity>)

    /** Replace attachment metadata atomically after a successful server fetch. */
    @Transaction
    suspend fun replaceAttachmentsForMessage(messageId: String, items: List<MailAttachmentEntity>) {
        deleteAttachmentsForMessage(messageId)
        if (items.isNotEmpty()) upsertAttachments(items)
    }

    @Query("SELECT * FROM mail_attachments WHERE messageId = :messageId ORDER BY fileName")
    suspend fun getAttachments(messageId: String): List<MailAttachmentEntity>

    @Query("UPDATE mail_attachments SET downloadedPath = :path WHERE id = :attachmentId")
    suspend fun setAttachmentPath(attachmentId: String, path: String)

    @Query("DELETE FROM mail_attachments WHERE messageId = :messageId")
    suspend fun deleteAttachmentsForMessage(messageId: String)

    @Query("DELETE FROM mail_attachments WHERE accountId = :accountId")
    suspend fun deleteAttachmentsForAccount(accountId: String)

    @Query("DELETE FROM mail_messages WHERE accountId = :accountId")
    suspend fun deleteMessagesForAccount(accountId: String)

    @Query("SELECT * FROM mail_messages ORDER BY receivedAt DESC LIMIT 300")
    fun observeAllMessages(): Flow<List<MailMessageEntity>>

    @Query("SELECT * FROM mail_messages WHERE accountId = :accountId AND folder = :folder ORDER BY receivedAt DESC LIMIT :limit")
    fun observeFolder(accountId: String, folder: String, limit: Int = 100): Flow<List<MailMessageEntity>>

    @Query("SELECT * FROM mail_messages WHERE accountId = :accountId AND unread = 1 ORDER BY receivedAt DESC")
    fun observeUnread(accountId: String): Flow<List<MailMessageEntity>>

    @Query("SELECT * FROM mail_messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessage(messageId: String): MailMessageEntity?

    @Query("SELECT * FROM mail_messages WHERE accountId = :accountId AND rfcMessageId = :rfcMessageId ORDER BY receivedAt DESC LIMIT 10")
    suspend fun findMessagesByRfcMessageId(accountId: String, rfcMessageId: String): List<MailMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<MailMessageEntity>)

    /** Atomically remap a locally cached message after the server confirms an IMAP MOVE. */
    @Transaction
    suspend fun reconcileMovedMessage(oldMessageId: String, updated: MailMessageEntity) {
        if (oldMessageId != updated.id) {
            deleteMessage(oldMessageId)
            upsertMessages(listOf(updated))
            remapAttachmentMessageId(oldMessageId, updated.id, updated.accountId)
        } else {
            upsertMessages(listOf(updated))
        }
    }

    @Query("UPDATE mail_attachments SET messageId = :newMessageId, accountId = :accountId WHERE messageId = :oldMessageId")
    suspend fun remapAttachmentMessageId(oldMessageId: String, newMessageId: String, accountId: String)

    @Query("UPDATE mail_messages SET unread = :unread WHERE id = :messageId")
    suspend fun setUnread(messageId: String, unread: Boolean)

    @Query("UPDATE mail_messages SET starred = :starred WHERE id = :messageId")
    suspend fun setStarred(messageId: String, starred: Boolean)

    @Query("UPDATE mail_messages SET folder = :folder WHERE id = :messageId")
    suspend fun moveMessage(messageId: String, folder: String)

    @Query("DELETE FROM mail_messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    @Query("DELETE FROM mail_messages WHERE id = :messageId AND folder = 'DRAFTS'")
    suspend fun deleteDraft(messageId: String)

    @Query("SELECT * FROM mail_messages WHERE folder = :folder ORDER BY receivedAt DESC LIMIT 300")
    fun observeMessagesInFolder(folder: String): Flow<List<MailMessageEntity>>

    @Query("DELETE FROM mail_messages WHERE accountId = :accountId AND folder = :folder")
    suspend fun clearFolder(accountId: String, folder: String)
}
