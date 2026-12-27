package com.skleo.luminamail.mail

/** Authentication mode selected independently for incoming and outgoing servers. */
enum class MailAuthMode { PASSWORD, XOAUTH2 }

/** Credentials are supplied at call time from the encrypted vault, never stored in Room. */
data class MailCredentials(
    val incomingUsername: String,
    val incomingPassword: String,
    val outgoingUsername: String = incomingUsername,
    val outgoingPassword: String = incomingPassword,
    val incomingAuthMode: MailAuthMode = MailAuthMode.PASSWORD,
    val outgoingAuthMode: MailAuthMode = incomingAuthMode,
    val incomingAccessToken: String = "",
    val outgoingAccessToken: String = incomingAccessToken
) {
    fun incomingSecret(): String = if (incomingAuthMode == MailAuthMode.XOAUTH2) incomingAccessToken else incomingPassword
    fun outgoingSecret(): String = if (outgoingAuthMode == MailAuthMode.XOAUTH2) outgoingAccessToken else outgoingPassword
    fun validateForIncoming() {
        require(incomingUsername.isNotBlank()) { "Не задан логин входящей почты" }
        require(incomingSecret().isNotBlank()) { "Не задан пароль или OAuth access token для входящей почты" }
    }
    fun validateForOutgoing() {
        require(outgoingUsername.isNotBlank()) { "Не задан логин исходящей почты" }
        require(outgoingSecret().isNotBlank()) { "Не задан пароль или OAuth access token для исходящей почты" }
    }
}

fun interface MailCredentialProvider {
    suspend fun get(accountId: String): MailCredentials?
}
