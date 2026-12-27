package com.skleo.luminamail.mail

import com.skleo.luminamail.data.AccountProvider
import com.skleo.luminamail.data.IncomingProtocol

data class MailServerPreset(
    val provider: AccountProvider,
    val incomingProtocol: IncomingProtocol,
    val incomingHost: String,
    val incomingPort: Int,
    val outgoingHost: String,
    val outgoingPort: Int
)

object MailServerPresets {
    val google = MailServerPreset(AccountProvider.GOOGLE, IncomingProtocol.IMAP,
        "imap.gmail.com", 993, "smtp.gmail.com", 465)
    val yandex = MailServerPreset(AccountProvider.YANDEX, IncomingProtocol.IMAP,
        "imap.yandex.com", 993, "smtp.yandex.com", 465)

    /** Custom IMAP/POP3 accounts use user-supplied hosts; TLS remains mandatory in this client. */
    fun custom(
        protocol: IncomingProtocol,
        incomingHost: String,
        incomingPort: Int,
        outgoingHost: String,
        outgoingPort: Int
    ) = MailServerPreset(
        AccountProvider.IMAP.takeIf { protocol == IncomingProtocol.IMAP } ?: AccountProvider.POP3,
        protocol, incomingHost.trim(), incomingPort, outgoingHost.trim(), outgoingPort
    )
}
