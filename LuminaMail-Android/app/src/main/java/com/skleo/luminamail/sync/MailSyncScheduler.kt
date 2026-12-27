package com.skleo.luminamail.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

object MailSyncScheduler {
    fun syncNow(context: Context, accountId: String) {
        val request = OneTimeWorkRequestBuilder<MailSyncWorker>()
            .setInputData(workDataOf(MailSyncWorker.KEY_ACCOUNT_ID to accountId))
            .setConstraints(networkConstraints())
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    fun schedulePeriodic(context: Context, accountId: String) {
        val request = PeriodicWorkRequestBuilder<MailSyncWorker>(15, TimeUnit.MINUTES)
            .setInputData(workDataOf(MailSyncWorker.KEY_ACCOUNT_ID to accountId))
            .setConstraints(networkConstraints())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "lumina-mail-sync-$accountId", ExistingPeriodicWorkPolicy.UPDATE, request
        )
    }

    fun cancel(context: Context, accountId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("lumina-mail-sync-$accountId")
    }

    private fun networkConstraints() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
}
