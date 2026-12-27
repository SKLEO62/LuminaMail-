package com.skleo.luminamail.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.skleo.luminamail.mail.MailCredentialProvider
import com.skleo.luminamail.mail.MailCredentials
import com.skleo.luminamail.oauth.OAuthProvider
import com.skleo.luminamail.oauth.OAuthSession
import com.skleo.luminamail.oauth.OAuthTokenClient
import com.skleo.luminamail.oauth.OAuthTokenPolicy
import com.skleo.luminamail.mail.MailAuthMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Per-device AES-256-GCM vault backed by Android Keystore. Secrets never enter Room or logs. */
class CredentialVault(context: Context) : MailCredentialProvider {
    private val prefs = context.applicationContext.getSharedPreferences("lumina_secure_vault", Context.MODE_PRIVATE)
    private val keyAlias = "com.skleo.luminamail.credentials.v1"

    @Synchronized
    fun save(accountId: String, credentials: MailCredentials) {
        require(accountId.isNotBlank())
        val payload = listOf(
            "2", credentials.incomingUsername, credentials.incomingPassword,
            credentials.outgoingUsername, credentials.outgoingPassword,
            credentials.incomingAuthMode.name, credentials.outgoingAuthMode.name,
            credentials.incomingAccessToken, credentials.outgoingAccessToken
        ).joinToString("\u0000")
        val encrypted = encrypt(payload.toByteArray(Charsets.UTF_8))
        check(prefs.edit().putString(storageKey(accountId), Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit()) {
            "Не удалось сохранить данные авторизации"
        }
    }

    override suspend fun get(accountId: String): MailCredentials? {
        // OAuth credentials take precedence over a legacy password record. Refresh before
        // expiry so WorkManager and interactive sends use the same current token.
        val oauth = getOAuthSession(accountId)
        if (oauth != null) {
            val now = System.currentTimeMillis() / 1000L
            val active = if (OAuthTokenPolicy.shouldRefresh(oauth.expiresAtEpochSeconds, now) && oauth.refreshToken.isNotBlank()) {
                runCatching { withContext(Dispatchers.IO) { OAuthTokenClient(this@CredentialVault).refresh(accountId) } }
                    .getOrElse { oauth.takeIf { OAuthTokenPolicy.isUsableAfterRefreshFailure(it.expiresAtEpochSeconds, now) } ?: return null }
            } else oauth
            val username = active.username.ifBlank { return null }
            return MailCredentials(
                incomingUsername = username, incomingPassword = "",
                outgoingUsername = username, outgoingPassword = "",
                incomingAuthMode = MailAuthMode.XOAUTH2,
                outgoingAuthMode = MailAuthMode.XOAUTH2,
                incomingAccessToken = active.accessToken,
                outgoingAccessToken = active.accessToken
            )
        }
        val encoded = prefs.getString(storageKey(accountId), null) ?: return null
        return try {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            val fields = decrypt(bytes).toString(Charsets.UTF_8).split('\u0000')
            when {
                fields.size == 4 -> MailCredentials(fields[0], fields[1], fields[2], fields[3]) // legacy vault payload
                fields.size == 9 && fields[0] == "2" -> MailCredentials(
                    incomingUsername = fields[1], incomingPassword = fields[2],
                    outgoingUsername = fields[3], outgoingPassword = fields[4],
                    incomingAuthMode = runCatching { com.skleo.luminamail.mail.MailAuthMode.valueOf(fields[5]) }.getOrDefault(com.skleo.luminamail.mail.MailAuthMode.PASSWORD),
                    outgoingAuthMode = runCatching { com.skleo.luminamail.mail.MailAuthMode.valueOf(fields[6]) }.getOrDefault(com.skleo.luminamail.mail.MailAuthMode.PASSWORD),
                    incomingAccessToken = fields[7], outgoingAccessToken = fields[8]
                )
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** OAuth refresh/access tokens are encrypted with the same per-device AES-GCM key. */
    @Synchronized
    fun saveOAuthSession(accountId: String, session: OAuthSession) {
        require(accountId.isNotBlank())
        val payload = listOf(
            "3", session.provider.name, session.clientId, session.clientSecret, session.refreshToken,
            session.accessToken, session.expiresAtEpochSeconds.toString(), session.scope, session.username
        ).joinToString("\u0000")
        val encrypted = encrypt(payload.toByteArray(Charsets.UTF_8))
        check(prefs.edit().putString(oauthStorageKey(accountId), Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit()) {
            "Не удалось сохранить OAuth-сессию"
        }
    }

    @Synchronized
    fun getOAuthSession(accountId: String): OAuthSession? {
        val encoded = prefs.getString(oauthStorageKey(accountId), null) ?: return null
        return runCatching {
            val fields = decrypt(Base64.decode(encoded, Base64.NO_WRAP)).toString(Charsets.UTF_8).split('\u0000')
            if (!((fields.size == 8 && fields[0] == "2") || (fields.size == 9 && fields[0] == "3"))) return@runCatching null
            OAuthSession(
                provider = OAuthProvider.valueOf(fields[1]), clientId = fields[2], clientSecret = fields[3],
                refreshToken = fields[4], accessToken = fields[5],
                expiresAtEpochSeconds = fields[6].toLong(), scope = fields[7],
                username = fields.getOrNull(8).orEmpty()
            )
        }.getOrNull()
    }

    @Synchronized
    fun deleteOAuthSession(accountId: String) {
        prefs.edit().remove(oauthStorageKey(accountId)).commit()
    }

    /** Stores the one-time browser OAuth transaction encrypted with Android Keystore. */
    @Synchronized
    fun savePendingOAuth(flow: PendingOAuthFlow) {
        val payload = listOf(
            "1", flow.provider.name, flow.accountId, flow.clientId, flow.clientSecret,
            flow.redirectUri, flow.state, flow.codeVerifier, flow.emailHint, flow.displayName
        ).joinToString("\u0000")
        val encrypted = encrypt(payload.toByteArray(Charsets.UTF_8))
        check(prefs.edit().putString("oauth_pending", Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit()) {
            "Не удалось сохранить OAuth-транзакцию"
        }
    }

    @Synchronized
    fun getPendingOAuth(): PendingOAuthFlow? {
        val encoded = prefs.getString("oauth_pending", null) ?: return null
        return runCatching {
            val fields = decrypt(Base64.decode(encoded, Base64.NO_WRAP)).toString(Charsets.UTF_8).split('\u0000')
            if (fields.size != 10 || fields[0] != "1") return@runCatching null
            PendingOAuthFlow(
                provider = OAuthProvider.valueOf(fields[1]), accountId = fields[2], clientId = fields[3],
                clientSecret = fields[4], redirectUri = fields[5], state = fields[6],
                codeVerifier = fields[7], emailHint = fields[8], displayName = fields[9]
            )
        }.getOrNull()
    }

    @Synchronized
    fun clearPendingOAuth() { prefs.edit().remove("oauth_pending").commit() }

    private fun oauthStorageKey(accountId: String) = "oauth_${storageKey(accountId)}"

    @Synchronized
    fun saveAiConfig(config: AiSecureConfig) {
        val payload = listOf(config.endpoint, config.model, config.apiKey).joinToString("\u0000")
        val encrypted = encrypt(payload.toByteArray(Charsets.UTF_8))
        check(prefs.edit().putString("ai_provider_config", Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit()) {
            "Не удалось сохранить настройки ИИ"
        }
    }

    @Synchronized
    fun getAiConfig(): AiSecureConfig? {
        val encoded = prefs.getString("ai_provider_config", null) ?: return null
        return runCatching {
            val fields = decrypt(Base64.decode(encoded, Base64.NO_WRAP)).toString(Charsets.UTF_8).split('\u0000')
            if (fields.size != 3) null else AiSecureConfig(fields[0], fields[1], fields[2])
        }.getOrNull()
    }

    @Synchronized
    fun deleteAiConfig() {
        prefs.edit().remove("ai_provider_config").apply()
    }

    @Synchronized
    fun delete(accountId: String) {
        prefs.edit().remove(storageKey(accountId)).remove(oauthStorageKey(accountId)).apply()
    }

    private fun storageKey(accountId: String) = "account_${Base64.encodeToString(accountId.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)}"

    private fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain)
        return byteArrayOf(iv.size.toByte()) + iv + encrypted
    }

    private fun decrypt(payload: ByteArray): ByteArray {
        require(payload.isNotEmpty())
        val ivSize = payload[0].toInt() and 0xff
        require(ivSize in 12..16 && payload.size > ivSize + 1)
        val iv = payload.copyOfRange(1, 1 + ivSize)
        val encrypted = payload.copyOfRange(1 + ivSize, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(encrypted)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(keyAlias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }
}

/** Encrypted OpenAI-compatible provider settings. */
data class AiSecureConfig(val endpoint: String, val model: String, val apiKey: String)

/** Encrypted, short-lived OAuth browser transaction. */
data class PendingOAuthFlow(
    val provider: OAuthProvider, val accountId: String, val clientId: String,
    val clientSecret: String, val redirectUri: String, val state: String,
    val codeVerifier: String, val emailHint: String, val displayName: String
)
