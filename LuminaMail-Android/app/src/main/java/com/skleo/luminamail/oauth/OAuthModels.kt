package com.skleo.luminamail.oauth

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Provider endpoints and least-privilege mail scopes. Client IDs must be supplied by the app owner. */
enum class OAuthProvider(
    val authorizationEndpoint: String,
    val tokenEndpoint: String,
    val scopes: List<String>
) {
    GOOGLE(
        "https://accounts.google.com/o/oauth2/v2/auth",
        "https://oauth2.googleapis.com/token",
        listOf("https://mail.google.com/", "openid", "email", "profile")
    ),
    YANDEX(
        "https://oauth.yandex.com/authorize",
        "https://oauth.yandex.com/token",
        listOf("mail:imap_full", "mail:smtp", "login:email", "login:info")
    )
}

data class OAuthPkceRequest(
    val state: String,
    val verifier: String,
    val challenge: String,
    val authorizationUrl: String
)

data class OAuthSession(
    val provider: OAuthProvider,
    val clientId: String,
    val clientSecret: String,
    val refreshToken: String,
    val accessToken: String,
    val expiresAtEpochSeconds: Long,
    val scope: String,
    val username: String = ""
)

object OAuthPkce {
    fun create(provider: OAuthProvider, clientId: String, redirectUri: String, extraScopes: List<String> = emptyList(), loginHint: String = ""): OAuthPkceRequest {
        require(clientId.isNotBlank()) { "OAuth client ID is required" }
        require(redirectUri.startsWith("https://") || redirectUri.startsWith("com.skleo.luminamail://")) {
            "Redirect URI must use HTTPS or the app's private scheme"
        }
        val verifierBytes = ByteArray(32).also(SecureRandom()::nextBytes)
        val verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(verifierBytes)
        val challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(StandardCharsets.US_ASCII))
        )
        val stateBytes = ByteArray(24).also(SecureRandom()::nextBytes)
        val state = Base64.getUrlEncoder().withoutPadding().encodeToString(stateBytes)
        val scopes = (provider.scopes + extraScopes).distinct().joinToString(" ")
        val params = linkedMapOf(
            "client_id" to clientId,
            "redirect_uri" to redirectUri,
            "response_type" to "code",
            "scope" to scopes,
            "state" to state,
            "code_challenge" to challenge,
            "code_challenge_method" to "S256"
        )
        if (provider == OAuthProvider.GOOGLE) {
            params["access_type"] = "offline"
            params["prompt"] = "consent"
        }
        if (loginHint.isNotBlank()) params["login_hint"] = loginHint.trim()
        val query = params.entries.joinToString("&") { (key, value) ->
            "${encode(key)}=${encode(value)}"
        }
        return OAuthPkceRequest(state, verifier, challenge, "${provider.authorizationEndpoint}?$query")
    }

    fun validateCallback(expectedState: String, returnedState: String?, code: String?): String {
        require(expectedState.isNotBlank() && returnedState == expectedState) { "OAuth state mismatch" }
        require(!code.isNullOrBlank()) { "OAuth authorization code is missing" }
        return code
    }

    private fun encode(value: String) = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
}
