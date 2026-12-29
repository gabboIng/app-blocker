package cl.gabbo.appblocker.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cl.gabbo.appblocker.AppBlockerApplication

/** Alternativa aproximada cuando no hay permiso de alarmas exactas. */
class ScheduleFallbackWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? AppBlockerApplication ?: return Result.success()
        app.container.handleScheduleTransition()
        return Result.success()
    }
}
