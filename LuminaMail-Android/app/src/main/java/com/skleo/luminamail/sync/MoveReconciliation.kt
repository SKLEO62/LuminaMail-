package com.skleo.luminamail.sync

import com.skleo.luminamail.data.MailMessageEntity
import com.skleo.luminamail.data.MessageSummary

/** Matches a moved server copy conservatively; blank Message-ID is never treated as identity. */
internal fun isSameMovedMessage(original: MailMessageEntity, candidate: MessageSummary): Boolean {
    val originalId = original.rfcMessageId.trim().removePrefix("<").removeSuffix(">").lowercase()
    val candidateId = candidate.rfcMessageId.trim().removePrefix("<").removeSuffix(">").lowercase()
    return original.accountId == candidate.accountId && originalId.isNotBlank() && originalId == candidateId
}
