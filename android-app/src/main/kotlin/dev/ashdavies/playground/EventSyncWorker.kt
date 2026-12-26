package dev.ashdavies.playground

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

internal class EventSyncWorker(
    private val context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork() = createEventsSync(context)
        .invoke()
        .fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() },
        )
}
