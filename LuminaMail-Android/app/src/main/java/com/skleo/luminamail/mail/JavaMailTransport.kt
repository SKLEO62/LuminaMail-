package com.skleo.luminamail.mail

import android.content.Context
import android.net.Uri
import com.skleo.luminamail.data.AccountConfig
import com.skleo.luminamail.data.IncomingProtocol
import com.skleo.luminamail.data.MessageSummary
import com.skleo.luminamail.data.buildRemoteMessageId
import com.skleo.luminamail.data.remoteUidValidityFromMessageId
import com.skleo.luminamail.data.remoteMessageTokenFromId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.Properties
import javax.mail.Address
import javax.mail.Folder
import javax.mail.Message
import javax.mail.Multipart
import javax.mail.Part
import javax.mail.Session
import javax.mail.Store
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMultipart
import javax.activation.DataHandler
import javax.mail.util.ByteArrayDataSource
import javax.mail.UIDFolder

/**
 * Real TLS mail transport. Credentials are requested only when an operation starts.
 * It deliberately never disables certificate validation or logs credentials/message bodies.
 */
class JavaMailTransport(
    private val credentials: MailCredentialProvider,
    private val context: Context? = null,
    private val connectTimeoutMs: Int = 20_000,
    private val readTimeoutMs: Int = 30_000
) : MailTransport {

    override suspend fun testIncomingConnection(account: AccountConfig): ConnectionResult = withContext(Dispatchers.IO) {
        val secret = credentials.get(account.id)
            ?: return@withContext ConnectionResult.Failed("Для аккаунта не сохранены данные авторизации")
        var store: Store? = null
        try {
            store = openStore(account, secret)
            ConnectionResult.Connected
        } catch (e: Exception) {
            ConnectionResult.Failed(safeError(e))
        } finally {
            runCatching { store?.close() }
        }
    }

    override suspend fun testOutgoingConnection(account: AccountConfig): ConnectionResult = withContext(Dispatchers.IO) {
        val secret = credentials.get(account.id)
            ?: return@withContext ConnectionResult.Failed("Для аккаунта не сохранены данные авторизации")
        var transport: Transport? = null
        try {
            secret.validateForOutgoing()
            val session = Session.getInstance(smtpProperties(account, secret.outgoingAuthMode))
            transport = session.getTransport("smtp")
            transport.connect(account.outgoingHost, account.outgoingPort, secret.outgoingUsername, secret.outgoingSecret())
            ConnectionResult.Connected
        } catch (e: Exception) {
            ConnectionResult.Failed(safeError(e))
        } finally {
            runCatching { transport?.close() }
        }
    }

    override suspend fun fetchFolders(account: AccountConfig): List<MailFolder> = withContext(Dispatchers.IO) {
        val secret = credentials.get(account.id) ?: error("Не настроена авторизация аккаунта")
        var store: Store? = null
        try {
            store = openStore(account, secret)
            val folders = if (account.incomingProtocol == IncomingProtocol.POP3) {
                listOf(store.getFolder("INBOX"))
            } else {
                store.defaultFolder.list()
                    .filter { (it.type and Folder.HOLDS_MESSAGES) != 0 }
                    .toList()
            }
            folders.map { folder ->
                runCatching { folder.open(Folder.READ_ONLY) }
                val unread = runCatching { folder.unreadMessageCount }.getOrDefault(0).coerceAtLeast(0)
                MailFolder(folder.fullName, folder.name, unread).also {
                    runCatching { if (folder.isOpen) folder.close(false) }
                }
            }
        } finally {
            runCatching { store?.close() }
        }
    }

    override suspend fun fetchMessages(account: AccountConfig, folder: String, limit: Int): List<MessageSummary> = withContext(Dispatchers.IO) {
        require(limit in 1..500) { "Лимит загрузки должен быть от 1 до 500" }
        val secret = credentials.get(account.id) ?: error("Не настроена авторизация аккаунта")
        var store: Store? = null
        var opened: Folder? = null
        try {
            store = openStore(account, secret)
            opened = store.getFolder(if (account.incomingProtocol == IncomingProtocol.POP3) "INBOX" else folder)
            opened.open(Folder.READ_ONLY)
            val total = opened.messageCount
            if (total <= 0) return@withContext emptyList()
            val start = (total - limit + 1).coerceAtLeast(1)
            val messages = opened.getMessages(start, total).reversed()
            val uidFolder = opened as? UIDFolder
            val uidValidity = if (uidFolder != null) runCatching { uidFolder.getUIDValidity() }.getOrDefault(0L) else 0L
            messages.map { message ->
                val sender = message.from?.firstOrNull()?.toDisplayAddress().orEmpty().ifBlank { "Неизвестный отправитель" }
                val date = (message.receivedDate ?: message.sentDate ?: Date(0)).time
                val uid = if (uidFolder != null) runCatching { uidFolder.getUID(message) }.getOrNull() else null
                val rfcMessageId = runCatching { message.getHeader("Message-ID")?.firstOrNull()?.trim()?.take(998) }.getOrNull().orEmpty()
                val id = buildRemoteMessageId(account.id, opened.fullName, uidValidity, uid ?: 0L, message.messageNumber)
                MessageSummary(
                    id = id,
                    accountId = account.id,
                    folder = opened.fullName,
                    sender = sender,
                    subject = message.subject.orEmpty().ifBlank { "(без темы)" },
                    snippet = extractText(message).replace(Regex("\\s+"), " ").take(240),
                    body = extractText(message).take(100_000),
                    htmlBody = extractHtml(message).take(500_000),
                    receivedAt = date,
                    unread = !message.isSet(FlagsHolder.SEEN),
                    starred = message.isSet(FlagsHolder.FLAGGED),
                    hasAttachments = hasAttachment(message),
                    rfcMessageId = rfcMessageId,
                    remoteUidValidity = uidValidity,
                    remoteUid = uid ?: 0L
                )
            }
        } finally {
            runCatching { if (opened?.isOpen == true) opened.close(false) }
            runCatching { store?.close() }
        }
    }

    override suspend fun send(account: AccountConfig, message: OutgoingMessage): SendResult = withContext(Dispatchers.IO) {
        if (message.to.isEmpty()) return@withContext SendResult.Failed("Укажите хотя бы одного получателя")
        val secret = credentials.get(account.id)
            ?: return@withContext SendResult.Failed("Для аккаунта не сохранены данные авторизации")
        try {
            secret.validateForOutgoing()
            val props = smtpProperties(account, secret.outgoingAuthMode)
            val session = Session.getInstance(props)
            val mime = MimeMessage(session).apply {
                setFrom(InternetAddress(account.email, account.displayName, "UTF-8"))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(message.to.joinToString(","), true))
                if (message.cc.isNotEmpty()) setRecipients(Message.RecipientType.CC, InternetAddress.parse(message.cc.joinToString(","), true))
                if (message.bcc.isNotEmpty()) setRecipients(Message.RecipientType.BCC, InternetAddress.parse(message.bcc.joinToString(","), true))
                setSubject(message.subject, "UTF-8")
                if (message.attachmentUris.isEmpty()) {
                    if (message.html != null) setContent(message.html, "text/html; charset=UTF-8")
                    else setText(message.plainText, "UTF-8")
                } else {
                    val appContext = context ?: error("Файловые вложения недоступны в этом контексте")
                    val mixed = MimeMultipart("mixed")
                    val bodyPart = MimeBodyPart()
                    if (message.html != null) bodyPart.setContent(message.html, "text/html; charset=UTF-8")
                    else bodyPart.setText(message.plainText, "UTF-8")
                    mixed.addBodyPart(bodyPart)
                    message.attachmentUris.forEach { rawUri ->
                        val uri = Uri.parse(rawUri)
                        val bytes = appContext.contentResolver.openInputStream(uri)?.use { input ->
                            val output = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 20 * 1024 * 1024) { "Вложение превышает лимит 20 МБ" }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("Не удалось прочитать файл вложения")
                        val name = appContext.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        } ?: "attachment"
                        val mimeType = appContext.contentResolver.getType(uri) ?: "application/octet-stream"
                        val attachment = MimeBodyPart().apply {
                            dataHandler = DataHandler(ByteArrayDataSource(bytes, mimeType))
                            fileName = name
                            disposition = Part.ATTACHMENT
                        }
                        mixed.addBodyPart(attachment)
                    }
                    setContent(mixed)
                }
                sentDate = Date()
            }
            val smtp = session.getTransport("smtp")
            try {
                smtp.connect(account.outgoingHost, account.outgoingPort, secret.outgoingUsername, secret.outgoingSecret())
                smtp.sendMessage(mime, mime.allRecipients)
            } finally {
                runCatching { smtp.close() }
            }
            SendResult.Sent
        } catch (e: Exception) {
            SendResult.Failed(safeError(e))
        }
    }


    /** Updates server-side IMAP flags. POP3 has no portable read/star flag support. */
    override suspend fun updateRemoteFlags(
        account: AccountConfig,
        folder: String,
        messageId: String,
        unread: Boolean?,
        starred: Boolean?
    ): Boolean = withContext(Dispatchers.IO) {
        if (account.incomingProtocol != IncomingProtocol.IMAP) return@withContext false
        val secret = credentials.get(account.id) ?: error("Не настроена авторизация аккаунта")
        val store = openStore(account, secret)
        var opened: Folder? = null
        try {
            opened = store.getFolder(folder)
            opened.open(Folder.READ_WRITE)
            val uidFolder = opened as? UIDFolder ?: return@withContext false
            val expectedValidity = remoteUidValidityFromMessageId(messageId) ?: return@withContext false
            val currentValidity = runCatching { uidFolder.getUIDValidity() }.getOrDefault(0L)
            if (currentValidity <= 0L || currentValidity != expectedValidity) return@withContext false
            val uid = remoteMessageTokenFromId(messageId) ?: return@withContext false
            val message = uidFolder.getMessageByUID(uid) ?: return@withContext false
            if (unread != null) message.setFlag(javax.mail.Flags.Flag.SEEN, !unread)
            if (starred != null) message.setFlag(javax.mail.Flags.Flag.FLAGGED, starred)
            true
        } finally {
            runCatching { if (opened?.isOpen == true) opened.close(false) }
            runCatching { store.close() }
        }
    }

    /** Moves one IMAP message server-side using the provider's MOVE extension when available. */
    override suspend fun moveRemoteMessage(
        account: AccountConfig,
        sourceFolder: String,
        messageId: String,
        destinationFolder: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (account.incomingProtocol != IncomingProtocol.IMAP) return@withContext false
        require(sourceFolder.isNotBlank() && destinationFolder.isNotBlank() && sourceFolder != destinationFolder)
        val secret = credentials.get(account.id) ?: error("Не настроена авторизация аккаунта")
        val store = openStore(account, secret)
        var source: Folder? = null
        try {
            source = store.getFolder(sourceFolder)
            source.open(Folder.READ_WRITE)
            val uidFolder = source as? UIDFolder ?: return@withContext false
            val expectedValidity = remoteUidValidityFromMessageId(messageId) ?: return@withContext false
            val currentValidity = runCatching { uidFolder.getUIDValidity() }.getOrDefault(0L)
            if (currentValidity <= 0L || currentValidity != expectedValidity) return@withContext false
            val uid = remoteMessageTokenFromId(messageId) ?: return@withContext false
            val message = uidFolder.getMessageByUID(uid) ?: return@withContext false
            val target = store.getFolder(destinationFolder)
            if (!target.exists() || (target.type and Folder.HOLDS_MESSAGES) == 0) return@withContext false
            if (source is com.sun.mail.imap.IMAPFolder) {
                source.moveMessages(arrayOf(message), target)
                true
            } else false
        } finally {
            runCatching { if (source?.isOpen == true) source.close(false) }
            runCatching { store.close() }
        }
    }

    override suspend fun fetchAttachments(account: AccountConfig, folder: String, messageId: String): List<MailAttachmentInfo> = withContext(Dispatchers.IO) {
        val secret = credentials.get(account.id) ?: error("Не настроена авторизация аккаунта")
        val store = openStore(account, secret)
        var opened: Folder? = null
        try {
            opened = store.getFolder(if (account.incomingProtocol == IncomingProtocol.POP3) "INBOX" else folder)
            opened.open(Folder.READ_ONLY)
            val activeFolder = opened
            val expectedValidity = remoteUidValidityFromMessageId(messageId)
            val uidFolder = activeFolder as? UIDFolder
            if (account.incomingProtocol == IncomingProtocol.IMAP) {
                if (expectedValidity == null || uidFolder == null) return@withContext emptyList()
                val currentValidity = runCatching { uidFolder.getUIDValidity() }.getOrDefault(0L)
                if (currentValidity <= 0L || currentValidity != expectedValidity) return@withContext emptyList()
            }
            val token = remoteMessageTokenFromId(messageId) ?: return@withContext emptyList()
            val message = (if (activeFolder is UIDFolder && account.incomingProtocol == IncomingProtocol.IMAP) activeFolder.getMessageByUID(token) else activeFolder.getMessage(token.toInt()))
                ?: return@withContext emptyList()
            val found = mutableListOf<MailAttachmentInfo>()
            collectAttachments(message, "", found)
            found
        } finally {
            runCatching { if (opened?.isOpen == true) opened.close(false) }
            runCatching { store.close() }
        }
    }

    override suspend fun downloadAttachment(account: AccountConfig, folder: String, messageId: String, partId: String, maxBytes: Long): ByteArray = withContext(Dispatchers.IO) {
        require(maxBytes in 1..(50L * 1024 * 1024)) { "Недопустимый лимит загрузки" }
        val secret = credentials.get(account.id) ?: error("Не настроена авторизация аккаунта")
        val store = openStore(account, secret)
        var opened: Folder? = null
        try {
            opened = store.getFolder(if (account.incomingProtocol == IncomingProtocol.POP3) "INBOX" else folder)
            opened.open(Folder.READ_ONLY)
            val expectedValidity = remoteUidValidityFromMessageId(messageId)
            val uidFolder = opened as? UIDFolder
            if (account.incomingProtocol == IncomingProtocol.IMAP) {
                if (expectedValidity == null || uidFolder == null) error("Идентификатор IMAP устарел; обновите список писем")
                val currentValidity = runCatching { uidFolder.getUIDValidity() }.getOrDefault(0L)
                if (currentValidity <= 0L || currentValidity != expectedValidity) error("Папка почты изменилась; обновите список писем")
            }
            val token = remoteMessageTokenFromId(messageId) ?: error("Некорректный идентификатор письма")
            val message = (if (uidFolder != null && account.incomingProtocol == IncomingProtocol.IMAP) uidFolder.getMessageByUID(token) else opened.getMessage(token.toInt())) ?: error("Письмо не найдено")
            val part = findPart(message, partId) ?: error("Вложение не найдено")
            val input = part.inputStream
            input.use { stream ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= maxBytes) { "Вложение превышает допустимый размер" }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
        } finally {
            runCatching { if (opened?.isOpen == true) opened.close(false) }
            runCatching { store.close() }
        }
    }

    private fun collectAttachments(part: Part, prefix: String, out: MutableList<MailAttachmentInfo>) {
        if (part.isMimeType("multipart/*")) {
            val mp = part.content as Multipart
            for (i in 0 until mp.count) collectAttachments(mp.getBodyPart(i), if (prefix.isEmpty()) i.toString() else "$prefix.$i", out)
        } else if (Part.ATTACHMENT.equals(part.disposition, true) || !part.fileName.isNullOrBlank()) {
            val size = runCatching { part.size.toLong() }.getOrDefault(-1L).coerceAtLeast(0L)
            out += MailAttachmentInfo(prefix.ifBlank { "0" }, part.fileName?.let { javax.mail.internet.MimeUtility.decodeText(it) } ?: "attachment", part.contentType.substringBefore(';'), size)
        }
    }

    private fun findPart(part: Part, wanted: String, prefix: String = ""): Part? {
        if (prefix == wanted) return part
        if (!part.isMimeType("multipart/*")) return null
        val mp = part.content as Multipart
        for (i in 0 until mp.count) {
            val key = if (prefix.isEmpty()) i.toString() else "$prefix.$i"
            val found = findPart(mp.getBodyPart(i), wanted, key)
            if (found != null) return found
        }
        return null
    }

    private fun openStore(account: AccountConfig, secret: MailCredentials): Store {
        require(account.tlsRequired) { "Небезопасное подключение без TLS запрещено" }
        secret.validateForIncoming()
        require(secret.incomingAuthMode != MailAuthMode.XOAUTH2 || account.incomingProtocol == IncomingProtocol.IMAP) {
            "XOAUTH2 для POP3 не поддерживается; используйте IMAP"
        }
        val protocol = if (account.incomingProtocol == IncomingProtocol.IMAP) "imaps" else "pop3s"
        val props = Properties().apply {
            put("mail.$protocol.ssl.enable", "true")
            put("mail.$protocol.ssl.checkserveridentity", "true")
            put("mail.$protocol.connectiontimeout", connectTimeoutMs.toString())
            put("mail.$protocol.timeout", readTimeoutMs.toString())
            put("mail.$protocol.writetimeout", readTimeoutMs.toString())
            put("mail.$protocol.auth", "true")
            if (secret.incomingAuthMode == MailAuthMode.XOAUTH2) {
                put("mail.$protocol.auth.mechanisms", "XOAUTH2")
                put("mail.$protocol.auth.login.disable", "true")
                put("mail.$protocol.auth.plain.disable", "true")
                put("mail.$protocol.auth.xoauth2.disable", "false")
            }
        }
        val session = Session.getInstance(props)
        return session.getStore(protocol).apply {
            connect(account.incomingHost, account.incomingPort, secret.incomingUsername, secret.incomingSecret())
        }
    }

    private fun smtpProperties(account: AccountConfig, authMode: MailAuthMode) = Properties().apply {
        put("mail.smtp.auth", "true")
        if (authMode == MailAuthMode.XOAUTH2) {
            put("mail.smtp.auth.mechanisms", "XOAUTH2")
            put("mail.smtp.auth.login.disable", "true")
            put("mail.smtp.auth.plain.disable", "true")
            put("mail.smtp.auth.xoauth2.disable", "false")
        }
        put("mail.smtp.ssl.enable", "true")
        put("mail.smtp.ssl.checkserveridentity", "true")
        put("mail.smtp.connectiontimeout", connectTimeoutMs.toString())
        put("mail.smtp.timeout", readTimeoutMs.toString())
        put("mail.smtp.writetimeout", readTimeoutMs.toString())
        put("mail.smtp.host", account.outgoingHost)
        put("mail.smtp.port", account.outgoingPort.toString())
    }

    private fun Address.toDisplayAddress(): String = when (this) {
        is InternetAddress -> personal?.let { "$it <${address.orEmpty()}>" } ?: address.orEmpty()
        else -> toString()
    }

    private fun extractText(part: Part): String = try {
        when {
            part.isMimeType("text/plain") -> part.content?.toString().orEmpty()
            part.isMimeType("text/html") -> part.content?.toString().orEmpty().replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ").replace(Regex("<[^>]+>"), " ")
            part.isMimeType("multipart/*") -> {
                val multipart = part.content as Multipart
                (0 until multipart.count).asSequence()
                    .map { extractText(multipart.getBodyPart(it)) }
                    .firstOrNull { it.isNotBlank() }.orEmpty()
            }
            else -> ""
        }
    } catch (_: Exception) { "" }

    private fun extractHtml(part: Part): String = try {
        when {
            part.isMimeType("text/html") -> part.content?.toString().orEmpty()
            part.isMimeType("multipart/*") -> {
                val multipart = part.content as Multipart
                (0 until multipart.count).asSequence()
                    .filter { !Part.ATTACHMENT.equals(multipart.getBodyPart(it).disposition, ignoreCase = true) }
                    .map { extractHtml(multipart.getBodyPart(it)) }
                    .firstOrNull { it.isNotBlank() }.orEmpty()
            }
            else -> ""
        }
    } catch (_: Exception) { "" }

    private fun hasAttachment(part: Part): Boolean = try {
        if (Part.ATTACHMENT.equals(part.disposition, ignoreCase = true) || part.fileName != null) true
        else if (part.isMimeType("multipart/*")) {
            val mp = part.content as Multipart
            (0 until mp.count).any { hasAttachment(mp.getBodyPart(it)) }
        } else false
    } catch (_: Exception) { false }

    private fun safeError(error: Exception): String {
        val message = error.message.orEmpty()
        return when {
            message.contains("authentication", true) || message.contains("password", true) || message.contains("credentials", true) -> "Ошибка авторизации. Проверьте пароль приложения или OAuth-доступ."
            message.contains("certificate", true) || message.contains("ssl", true) || message.contains("tls", true) -> "Не удалось установить защищённое TLS-соединение."
            message.contains("connect", true) || message.contains("timeout", true) -> "Сервер недоступен или соединение превысило время ожидания."
            else -> "Почтовая операция не выполнена. Проверьте настройки сервера и подключение к интернету."
        }
    }

    private object FlagsHolder {
        val SEEN = javax.mail.Flags.Flag.SEEN
        val FLAGGED = javax.mail.Flags.Flag.FLAGGED
    }
}
