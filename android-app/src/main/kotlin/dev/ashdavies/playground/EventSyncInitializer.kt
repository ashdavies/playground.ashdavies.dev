package dev.ashdavies.playground

import android.content.Context
import androidx.startup.Initializer
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

private const val EVENTS_SYNC_WORK_NAME = "events-sync"
private const val EVENTS_SYNC_INTERVAL_DAYS = 1L

class EventSyncInitializer : Initializer<Unit> {

    override fun create(context: Context) {
        val request = PeriodicWorkRequestBuilder<EventSyncWorker>(EVENTS_SYNC_INTERVAL_DAYS, TimeUnit.DAYS)
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            uniqueWorkName = EVENTS_SYNC_WORK_NAME,
            existingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.KEEP,
            request = request,
        )
    }

    override fun dependencies() = emptyList<Class<out Initializer<*>>>()
}
