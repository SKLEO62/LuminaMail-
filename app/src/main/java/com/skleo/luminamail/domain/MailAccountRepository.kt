package com.skleo.luminamail.domain

import android.content.Context
import com.skleo.luminamail.data.AccountConfig
import com.skleo.luminamail.data.MailAccountEntity
import com.skleo.luminamail.data.LuminaMailDatabase
import com.skleo.luminamail.mail.ConnectionResult
import com.skleo.luminamail.mail.JavaMailTransport
import com.skleo.luminamail.mail.MailCredentials
import com.skleo.luminamail.mail.MailAuthMode
import com.skleo.luminamail.oauth.OAuthSession
import com.skleo.luminamail.security.CredentialVault
import com.skleo.luminamail.sync.MailSyncScheduler

sealed interface AddAccountResult {
    data object Added : AddAccountResult
    data class Rejected(val reason: String) : AddAccountResult
}

/** Coordinates credential validation, encrypted secret storage, Room metadata and sync scheduling. */
class MailAccountRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = LuminaMailDatabase.get(appContext).mailDao()
    private val vault = CredentialVault(appContext)
    private val transport = JavaMailTransport(vault)

    suspend fun addAccount(account: AccountConfig, credentials: MailCredentials): AddAccountResult {
        val validation = validate(account, credentials)
        if (validation != null) return AddAccountResult.Rejected(validation)

        // Temporary vault write allows authentication without passing secrets through Room
        // or WorkManager input data. A failed connection test removes the temporary secret.
        return try {
            vault.save(account.id, credentials)
            val incoming = transport.testIncomingConnection(account)
            if (incoming is ConnectionResult.Failed) {
                vault.delete(account.id)
                return AddAccountResult.Rejected("Входящая почта: ${incoming.safeMessage}")
            }
            val outgoing = transport.testOutgoingConnection(account)
            if (outgoing is ConnectionResult.Failed) {
                vault.delete(account.id)
                return AddAccountResult.Rejected("Исходящая почта: ${outgoing.safeMessage}")
            }
            try {
                dao.upsertAccount(account.toEntity())
            } catch (error: Exception) {
                vault.delete(account.id)
                throw error
            }
            if (account.syncEnabled) runCatching {
                MailSyncScheduler.schedulePeriodic(appContext, account.id)
            }
            AddAccountResult.Added
        } catch (_: Exception) {
            vault.delete(account.id)
            AddAccountResult.Rejected("Не удалось добавить аккаунт. Проверьте параметры и повторите попытку.")
        }
    }

    /** Adds an account backed by a previously exchanged OAuth session. The session remains
     * the source of truth; the access token is never copied into Room or WorkManager data. */
    suspend fun addAccountWithOAuth(account: AccountConfig, session: OAuthSession): AddAccountResult {
        if (session.username.isBlank() || !session.username.contains('@')) {
            return AddAccountResult.Rejected("OAuth-провайдер не вернул корректный адрес почты")
        }
        if (!session.expiresAtEpochSeconds.let { it > System.currentTimeMillis() / 1000L }) {
            return AddAccountResult.Rejected("OAuth access token уже истёк. Подключите аккаунт повторно.")
        }
        if (session.username.trim().equals(account.email.trim(), ignoreCase = true).not()) {
            return AddAccountResult.Rejected("Адрес OAuth-аккаунта не совпадает с указанным адресом")
        }
        vault.saveOAuthSession(account.id, session)
        val credentials = MailCredentials(
            incomingUsername = session.username, incomingPassword = "",
            outgoingUsername = session.username, outgoingPassword = "",
            incomingAuthMode = MailAuthMode.XOAUTH2,
            outgoingAuthMode = MailAuthMode.XOAUTH2,
            incomingAccessToken = session.accessToken,
            outgoingAccessToken = session.accessToken
        )
        return addAccount(account, credentials)
    }

    suspend fun removeAccount(accountId: String) {
        MailSyncScheduler.cancel(appContext, accountId)
        vault.delete(accountId)
        dao.deleteAttachmentsForAccount(accountId)
        dao.deletePendingOperationsForAccount(accountId)
        dao.deleteMessagesForAccount(accountId)
        dao.deleteAccount(accountId)
    }

    private fun validate(account: AccountConfig, credentials: MailCredentials): String? = when {
        account.id.isBlank() -> "Не задан идентификатор аккаунта"
        !account.email.contains('@') -> "Проверьте адрес электронной почты"
        account.incomingHost.isBlank() || account.outgoingHost.isBlank() -> "Укажите адреса входящего и исходящего серверов"
        account.incomingPort !in 1..65535 || account.outgoingPort !in 1..65535 -> "Порт сервера должен быть от 1 до 65535"
        !account.tlsRequired -> "LuminaMail требует защищённое TLS-подключение"
        credentials.incomingUsername.isBlank() || credentials.incomingSecret().isBlank() -> "Заполните пароль или OAuth-токен входящей почты"
        credentials.outgoingUsername.isBlank() || credentials.outgoingSecret().isBlank() -> "Заполните пароль или OAuth-токен SMTP-авторизации"
        else -> null
    }

    private fun AccountConfig.toEntity() = MailAccountEntity(
        id = id, email = email.trim(), displayName = displayName, provider = provider.name,
        incomingProtocol = incomingProtocol.name, incomingHost = incomingHost.trim(), incomingPort = incomingPort,
        outgoingHost = outgoingHost.trim(), outgoingPort = outgoingPort,
        tlsRequired = tlsRequired, syncEnabled = syncEnabled
    )
}
