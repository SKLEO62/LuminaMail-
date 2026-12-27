package com.skleo.luminamail.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [MailAccountEntity::class, MailMessageEntity::class, MailAttachmentEntity::class, MailPendingOperationEntity::class],
    version = 8,
    exportSchema = true
)
abstract class LuminaMailDatabase : RoomDatabase() {
    abstract fun mailDao(): MailDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mail_messages ADD COLUMN body TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mail_messages ADD COLUMN htmlBody TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS mail_attachments (id TEXT NOT NULL, messageId TEXT NOT NULL, accountId TEXT NOT NULL, partId TEXT NOT NULL, fileName TEXT NOT NULL, mimeType TEXT NOT NULL, sizeBytes INTEGER NOT NULL, downloadedPath TEXT, PRIMARY KEY(id))")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mail_attachments_messageId ON mail_attachments(messageId)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS mail_pending_operations (id TEXT NOT NULL, accountId TEXT NOT NULL, messageId TEXT NOT NULL, folder TEXT NOT NULL, operation TEXT NOT NULL, unread INTEGER, starred INTEGER, destinationFolder TEXT, attempts INTEGER NOT NULL DEFAULT 0, createdAt INTEGER NOT NULL, PRIMARY KEY(id))")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mail_pending_operations_accountId_createdAt ON mail_pending_operations(accountId, createdAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mail_pending_operations_messageId ON mail_pending_operations(messageId)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mail_messages ADD COLUMN rfcMessageId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE mail_messages ADD COLUMN remoteUidValidity INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE mail_messages ADD COLUMN remoteUid INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mail_messages_accountId_rfcMessageId ON mail_messages(accountId, rfcMessageId)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mail_pending_operations ADD COLUMN nextAttemptAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE mail_pending_operations ADD COLUMN lastError TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mail_pending_operations ADD COLUMN status TEXT NOT NULL DEFAULT 'PENDING'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mail_pending_operations_accountId_status_nextAttemptAt ON mail_pending_operations(accountId, status, nextAttemptAt)")
            }
        }

        @Volatile private var INSTANCE: LuminaMailDatabase? = null

        fun get(context: Context): LuminaMailDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LuminaMailDatabase::class.java,
                    "lumina_mail.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8).build().also { INSTANCE = it }
            }
    }
}
