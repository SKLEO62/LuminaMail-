package com.skleo.luminamail.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import com.skleo.luminamail.MainActivity
import com.skleo.luminamail.R

object NotificationChannels {
    const val NEW_MAIL = "lumina_new_mail"
    const val SYNC_ERRORS = "lumina_sync_errors"
    const val SEND_STATUS = "lumina_send_status"
    const val REMINDERS = "lumina_reminders"

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val channels = listOf(
            NotificationChannel(NEW_MAIL, "Новые письма", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(SYNC_ERRORS, "Ошибки синхронизации", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(SEND_STATUS, "Отправка писем", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(REMINDERS, "Напоминания", NotificationManager.IMPORTANCE_DEFAULT)
        )
        manager.createNotificationChannels(channels)
    }

    /** Remove already-visible mail previews immediately after the user enables redaction. */
    fun redactExistingNewMailNotifications(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.activeNotifications
            .filter { it.notification.channelId == NEW_MAIL }
            .forEach { manager.cancel(it.id) }
    }

    /** Local notification template. Call after the sync worker has actually stored a new message. */
    fun showNewMail(context: Context, sender: String, subject: String, message: String, notificationId: Int) {
        create(context)
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val mascot = BitmapFactory.decodeResource(context.resources, R.drawable.lumina_mascot)
        val hidePreview = com.skleo.luminamail.security.AppLockManager(context).hideNotificationPreviews
        val safeTitle = if (hidePreview) "Новое письмо" else sender.ifBlank { "Новое письмо" }
        val safeText = if (hidePreview) "Откройте LuminaMail, чтобы прочитать сообщение" else subject.ifBlank { message }
        val notification = NotificationCompat.Builder(context, NEW_MAIL)
            .setSmallIcon(R.drawable.ic_stat_lumina)
            .setLargeIcon(mascot)
            .setContentTitle(safeTitle)
            .setContentText(safeText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (hidePreview) safeText else message.ifBlank { subject }))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_EMAIL)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompatBridge.notify(context, notificationId, notification)
    }
}

private object NotificationManagerCompatBridge {
    fun notify(context: Context, id: Int, notification: Notification) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }
}
