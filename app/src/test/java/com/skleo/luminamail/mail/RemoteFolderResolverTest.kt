package com.skleo.luminamail.mail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteFolderResolverTest {
    @Test fun resolvesOnlyFoldersReportedByServer() {
        val folders = listOf(
            MailFolder("INBOX", "INBOX", 2),
            MailFolder("Trash", "Корзина", 0),
            MailFolder("Sent", "Отправленные", 0)
        )
        assertEquals("Trash", RemoteFolderResolver.resolve(RemoteFolderResolver.Kind.TRASH, folders)?.fullName)
        assertEquals("Sent", RemoteFolderResolver.resolve(RemoteFolderResolver.Kind.SENT, folders)?.fullName)
        assertNull(RemoteFolderResolver.resolve(RemoteFolderResolver.Kind.ARCHIVE, folders))
    }

    @Test fun supportsLocalizedAndNestedFolderNames() {
        val folders = listOf(MailFolder("[Gmail]/Trash", "Trash", 0), MailFolder("Archive", "Архив", 0))
        assertEquals("[Gmail]/Trash", RemoteFolderResolver.resolve(RemoteFolderResolver.Kind.TRASH, folders)?.fullName)
        assertEquals("Archive", RemoteFolderResolver.resolve(RemoteFolderResolver.Kind.ARCHIVE, folders)?.fullName)
    }
}
