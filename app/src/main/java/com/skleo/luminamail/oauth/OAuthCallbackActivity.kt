package com.skleo.luminamail.oauth

import androidx.fragment.app.FragmentActivity
import android.os.Bundle
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.skleo.luminamail.data.AccountConfig
import com.skleo.luminamail.data.AccountProvider
import com.skleo.luminamail.data.IncomingProtocol
import com.skleo.luminamail.domain.AddAccountResult
import com.skleo.luminamail.domain.MailAccountRepository
import com.skleo.luminamail.security.CredentialVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Receives the system-browser redirect. The pending state/verifier are Keystore-encrypted. */
class OAuthCallbackActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val label = TextView(this).apply {
            text = "Завершаем защищённое подключение LuminaMail…"
            textSize = 17f
            setPadding(32, 48, 32, 32)
        }
        setContentView(label)
        if (savedInstanceState != null) return
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { completeOAuth() }
            label.text = result
            label.postDelayed({ finish() }, 2200L)
        }
    }

    private suspend fun completeOAuth(): String {
        val vault = CredentialVault(applicationContext)
        val pending = vault.getPendingOAuth() ?: return "Запрос авторизации не найден. Вернитесь в LuminaMail и повторите подключение."
        return try {
            val uri = intent?.data ?: error("OAuth callback URL отсутствует")
            require(uri.scheme == "com.skleo.luminamail" && uri.host == "oauth" && uri.path == "/callback")
            require(pending.state.isNotBlank() && uri.getQueryParameter("state") == pending.state) {
                "OAuth state mismatch"
            }
            val providerError = uri.getQueryParameter("error")
            if (!providerError.isNullOrBlank()) error("Провайдер отклонил авторизацию: $providerError")
            val code = OAuthPkce.validateCallback(pending.state, uri.getQueryParameter("state"), uri.getQueryParameter("code"))
            val tokenClient = OAuthTokenClient(vault)
            val session = tokenClient.exchangeAuthorizationCode(
                accountId = pending.accountId, provider = pending.provider, clientId = pending.clientId,
                redirectUri = pending.redirectUri, code = code, codeVerifier = pending.codeVerifier,
                clientSecret = pending.clientSecret
            )
            val email = tokenClient.fetchEmail(pending.provider, session.accessToken)
            val identified = session.copy(username = email)
            vault.saveOAuthSession(pending.accountId, identified)
            val account = AccountConfig(
                id = pending.accountId, email = email,
                displayName = pending.displayName.ifBlank { email.substringBefore('@') },
                provider = if (pending.provider == OAuthProvider.GOOGLE) AccountProvider.GOOGLE else AccountProvider.YANDEX,
                incomingProtocol = IncomingProtocol.IMAP,
                incomingHost = if (pending.provider == OAuthProvider.GOOGLE) "imap.gmail.com" else "imap.yandex.com",
                incomingPort = 993,
                outgoingHost = if (pending.provider == OAuthProvider.GOOGLE) "smtp.gmail.com" else "smtp.yandex.com",
                outgoingPort = 465, tlsRequired = true
            )
            when (val added = MailAccountRepository(applicationContext).addAccountWithOAuth(account, identified)) {
                AddAccountResult.Added -> "Аккаунт $email подключён. Синхронизация запланирована."
                is AddAccountResult.Rejected -> {
                    vault.delete(pending.accountId)
                    "Не удалось подключить почту: ${added.reason}"
                }
            }
        } catch (error: Exception) {
            vault.deletePendingOAuth()
            "Ошибка OAuth: ${error.message?.take(180) ?: "не удалось завершить авторизацию"}"
        } finally {
            vault.clearPendingOAuth()
        }
    }
}
