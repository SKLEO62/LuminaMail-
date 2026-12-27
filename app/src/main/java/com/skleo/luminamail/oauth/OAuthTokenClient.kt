package com.skleo.luminamail.oauth

import com.skleo.luminamail.security.CredentialVault
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** OAuth token exchange/refresh. Invoke from Dispatchers.IO; tokens are persisted only in Keystore-backed vault. */
class OAuthTokenClient(
    private val vault: CredentialVault,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    fun exchangeAuthorizationCode(
        accountId: String,
        provider: OAuthProvider,
        clientId: String,
        redirectUri: String,
        code: String,
        codeVerifier: String,
        clientSecret: String = "",
        username: String = ""
    ): OAuthSession {
        require(accountId.isNotBlank() && clientId.isNotBlank() && code.isNotBlank() && codeVerifier.isNotBlank())
        val body = FormBody.Builder()
            .add("grant_type", "authorization_code")
            .add("client_id", clientId)
            .add("redirect_uri", redirectUri)
            .add("code", code)
            .add("code_verifier", codeVerifier)
            .apply { if (clientSecret.isNotBlank()) add("client_secret", clientSecret) }
            .build()
        val session = execute(provider, body, clientId, clientSecret, null).copy(username = username.trim())
        require(session.refreshToken.isNotBlank()) { "Provider did not return a refresh token; reconnect with offline access" }
        vault.saveOAuthSession(accountId, session)
        return session
    }

    fun refresh(accountId: String): OAuthSession {
        val old = vault.getOAuthSession(accountId) ?: throw IllegalStateException("OAuth session not found")
        val body = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("client_id", old.clientId)
            .add("refresh_token", old.refreshToken)
            .apply { if (old.clientSecret.isNotBlank()) add("client_secret", old.clientSecret) }
            .build()
        val refreshed = execute(old.provider, body, old.clientId, old.clientSecret, old)
        val merged = refreshed.copy(refreshToken = refreshed.refreshToken.ifBlank { old.refreshToken })
        vault.saveOAuthSession(accountId, merged)
        return merged
    }

    /** Resolve the authenticated mailbox address using the provider's user-info endpoint. */
    fun fetchEmail(provider: OAuthProvider, accessToken: String): String {
        require(accessToken.isNotBlank())
        val url = when (provider) {
            OAuthProvider.GOOGLE -> "https://openidconnect.googleapis.com/v1/userinfo"
            OAuthProvider.YANDEX -> "https://login.yandex.ru/info?format=json"
        }
        val request = Request.Builder().url(url).get()
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json").build()
        http.newCall(request).execute().use { response ->
            val payload = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("OAuth profile endpoint returned HTTP ${response.code}")
            val json = JSONObject(payload)
            val email = when (provider) {
                OAuthProvider.GOOGLE -> json.optString("email")
                OAuthProvider.YANDEX -> json.optString("default_email").ifBlank {
                    json.optJSONArray("emails")?.let { emails ->
                        (0 until emails.length()).asSequence().mapNotNull { emails.optString(it).takeIf(String::isNotBlank) }.firstOrNull().orEmpty()
                    }.orEmpty()
                }
            }
            if (!email.contains('@')) throw IOException("OAuth provider did not return a valid email address")
            return email.trim()
        }
    }

    private fun execute(provider: OAuthProvider, body: FormBody, clientId: String, clientSecret: String, previous: OAuthSession?): OAuthSession {
        val request = Request.Builder().url(provider.tokenEndpoint).post(body).header("Accept", "application/json").build()
        http.newCall(request).execute().use { response ->
            val payload = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("OAuth token endpoint returned HTTP ${response.code}")
            val json = JSONObject(payload)
            val access = json.optString("access_token")
            if (access.isBlank()) throw IOException("OAuth provider returned no access token")
            val expiresIn = json.optLong("expires_in", 3600L).coerceIn(60L, 86_400L)
            return OAuthSession(
                provider = provider,
                clientId = clientId,
                clientSecret = clientSecret,
                refreshToken = json.optString("refresh_token", previous?.refreshToken.orEmpty()),
                accessToken = access,
                expiresAtEpochSeconds = System.currentTimeMillis() / 1000L + expiresIn,
                scope = json.optString("scope", previous?.scope.orEmpty()),
                username = previous?.username.orEmpty()
            )
        }
    }
}
