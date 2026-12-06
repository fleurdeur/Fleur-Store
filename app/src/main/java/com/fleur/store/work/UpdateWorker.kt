package com.fleur.store.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.fleur.store.FleurApp
import com.fleur.store.data.compareVersions
import com.fleur.store.install.FleurNotifications
import com.fleur.store.widget.UpdatesWidgetProvider
import java.util.concurrent.TimeUnit

class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as? FleurApp)?.container ?: return Result.failure()
        val installed = container.library.value.installed
        if (installed.isEmpty()) {
            container.library.setPendingUpdateCount(0)
            UpdatesWidgetProvider.refresh(applicationContext, 0)
            return Result.success()
        }
        var updates = 0
        var checked = 0
        val rate = runCatching { container.repository.rateStatus() }.getOrNull()
        val allowance = if (rate == null) 0 else if (rate.authenticated) installed.size else (rate.remaining - 10).coerceAtLeast(0)
        installed.forEach { (fullName, record) ->
            if (checked >= allowance) return@forEach
            checked++
            runCatching {
                val releases = container.repository.releases(fullName, force = true)
                val latest = releases
                    .filter { !it.draft && it.apks.isNotEmpty() }
                    .filter { container.settings.settings.value.showPrerelease || !it.prerelease }
                    .maxByOrNull { it.publishedAt.orEmpty() }
                    ?: return@runCatching
                val skipped = container.library.value.skippedVersions[fullName]
                if (latest.tagName != skipped && compareVersions(latest.tagName, record.versionName) > 0) updates++
            }
        }
        if (checked == 0) return Result.success()
        container.library.setPendingUpdateCount(updates)
        UpdatesWidgetProvider.refresh(applicationContext, updates)
        FleurNotifications.notifyUpdates(applicationContext, updates)
        return Result.success()
    }

    companion object {
        const val UNIQUE_NAME = "fleur-update-check"

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
        }

        fun schedule(context: Context, hours: Int = 6) {
            val request = PeriodicWorkRequestBuilder<UpdateWorker>(hours.toLong().coerceIn(1, 24), TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }
}