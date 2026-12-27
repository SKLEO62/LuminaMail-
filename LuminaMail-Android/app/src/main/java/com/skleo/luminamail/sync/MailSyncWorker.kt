package com.skleo.luminamail.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.skleo.luminamail.data.AccountConfig
import com.skleo.luminamail.data.AccountProvider
import com.skleo.luminamail.data.IncomingProtocol
import com.skleo.luminamail.data.LuminaMailDatabase
import com.skleo.luminamail.data.MailMessageEntity
import com.skleo.luminamail.mail.JavaMailTransport
import com.skleo.luminamail.security.CredentialVault

/** Performs one bounded inbox sync. WorkManager owns retries and network constraints. */
class MailSyncWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val accountId = inputData.getString(KEY_ACCOUNT_ID) ?: return Result.failure()
        return try {
            val dao = LuminaMailDatabase.get(applicationContext).mailDao()
            val entity = dao.getAccount(accountId) ?: return Result.failure()
            if (!entity.syncEnabled) return Result.success()
            val account = AccountConfig(
                id = entity.id,
                email = entity.email,
                displayName = entity.displayName,
                provider = runCatching { AccountProvider.valueOf(entity.provider) }.getOrDefault(AccountProvider.IMAP),
                incomingProtocol = runCatching { IncomingProtocol.valueOf(entity.incomingProtocol) }.getOrDefault(IncomingProtocol.IMAP),
                incomingHost = entity.incomingHost,
                incomingPort = entity.incomingPort,
                outgoingHost = entity.outgoingHost,
                outgoingPort = entity.outgoingPort,
                tlsRequired = entity.tlsRequired,
                syncEnabled = entity.syncEnabled
            )
            val transport = JavaMailTransport(CredentialVault(applicationContext), applicationContext)
            // Retry durable local changes before fetching server state. Failed operations remain queued.
            dao.getPendingOperations(accountId).forEach { pending ->
                val result = runCatching {
                    when (pending.operation) {
                        "FLAGS" -> transport.updateRemoteFlags(account, pending.folder, pending.messageId, pending.unread, pending.starred)
                        "MOVE" -> pending.destinationFolder?.let {
                            transport.moveRemoteMessage(account, pending.folder, pending.messageId, it)
                        } ?: false
                        else -> false
                    }
                }
                var applied = result.getOrDefault(false)
                // MOVE can succeed remotely while the response is lost. Before retrying,
                // inspect the destination by RFC Message-ID and reconcile the new UID/key.
                if (!applied && pending.operation == "MOVE" && !pending.destinationFolder.isNullOrBlank()) {
                    val original = dao.getMessage(pending.messageId)
                    val recovered = if (original != null && original.rfcMessageId.isNotBlank()) {
                        runCatching {
                            transport.fetchMessages(account, pending.destinationFolder, MAX_MESSAGES_PER_FOLDER)
                                .firstOrNull { isSameMovedMessage(original, it) }
                        }.getOrNull()
                    } else null
                    if (original != null && recovered != null) {
                        dao.reconcileMovedMessage(pending.messageId, MailMessageEntity(
                            id = recovered.id, accountId = recovered.accountId, folder = recovered.folder,
                            sender = recovered.sender, recipients = original.recipients, subject = recovered.subject,
                            snippet = recovered.snippet, body = recovered.body, htmlBody = recovered.htmlBody,
                            receivedAt = recovered.receivedAt, unread = recovered.unread, starred = recovered.starred,
                            hasAttachments = recovered.hasAttachments, rfcMessageId = recovered.rfcMessageId,
                            remoteUidValidity = recovered.remoteUidValidity, remoteUid = recovered.remoteUid
                        ))
                        applied = true
                    }
                }
                if (applied) {
                    dao.deletePendingOperation(pending.id)
                } else {
                    val attempts = pending.attempts + 1
                    val safeError = result.exceptionOrNull()?.javaClass?.simpleName
                        ?: "Remote operation was not accepted"
                    if (attempts >= MAX_OPERATION_ATTEMPTS) {
                        dao.markPendingOperationFailed(pending.id, attempts, safeError.take(120))
                    } else {
                        dao.schedulePendingOperationRetry(
                            pending.id,
                            attempts,
                            PendingOperationBackoff.nextAttemptAt(System.currentTimeMillis(), attempts),
                            safeError.take(120)
                        )
                    }
                }
            }
            val folders = transport.fetchFolders(account)
            folders.forEach { folder ->
                val messages = transport.fetchMessages(account, folder.fullName, MAX_MESSAGES_PER_FOLDER)
                messages.forEach { message ->
                    val isNew = dao.getMessage(message.id) == null
                    val hasQueuedChanges = dao.countPendingOperationsForMessage(message.id) > 0
                    if (!hasQueuedChanges) dao.upsertMessages(listOf(message.toEntity()))
                    // Do not touch attachment metadata while a local mutation is waiting for
                    // the server: a failed/partial sync must not erase the user's local view.
                    if (!hasQueuedChanges) {
                        val attachmentRows = if (message.hasAttachments) {
                            transport.fetchAttachments(account, folder.fullName, message.id).map { item ->
                                com.skleo.luminamail.data.MailAttachmentEntity(
                                    id = "${message.id}:${item.partId}", messageId = message.id, accountId = account.id,
                                    partId = item.partId, fileName = item.fileName, mimeType = item.mimeType, sizeBytes = item.sizeBytes
                                )
                            }
                        } else emptyList()
                        dao.replaceAttachmentsForMessage(message.id, attachmentRows)
                    }
                    if (isNew && message.unread && message.receivedAt > entity.createdAt) {
                        com.skleo.luminamail.notifications.NotificationChannels.showNewMail(
                            applicationContext,
                            sender = message.sender,
                            subject = message.subject,
                            message = message.snippet,
                            notificationId = message.id.hashCode()
                        )
                    }
                }
            }
            // A successful folder fetch does not mean every queued mutation succeeded.
            // WorkManager may finish this pass; later periodic/manual sync retries due operations.
            Result.success()
        } catch (_: SecurityException) {
            Result.failure()
        } catch (_: IllegalArgumentException) {
            Result.failure()
        } catch (_: Exception) {
            if (runAttemptCount >= MAX_RETRIES) Result.failure() else Result.retry()
        }
    }

    private fun com.skleo.luminamail.data.MessageSummary.toEntity() = MailMessageEntity(
        id = id, accountId = accountId, folder = folder, sender = sender,
        recipients = "", subject = subject, snippet = snippet, body = body, htmlBody = htmlBody, receivedAt = receivedAt,
        unread = unread, starred = starred, hasAttachments = hasAttachments,
        rfcMessageId = rfcMessageId, remoteUidValidity = remoteUidValidity, remoteUid = remoteUid
    )

    companion object {
        const val KEY_ACCOUNT_ID = "account_id"
        const val MAX_MESSAGES_PER_FOLDER = 100
        const val MAX_RETRIES = 5
        const val MAX_OPERATION_ATTEMPTS = 12
    }
}
