package cl.gabbo.appblocker.data

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lee los eventos de uso del día con UsageStatsManager y los convierte en
 * segundos por paquete mediante [UsageEventAggregator].
 */
class UsageStatsSource(context: Context) {
    private val appContext: Context = context.applicationContext
    private val usageStatsManager: UsageStatsManager? =
        appContext.getSystemService(UsageStatsManager::class.java)

    suspend fun loadUsageSeconds(
        startMillis: Long,
        endMillis: Long,
    ): Map<String, Long> = withContext(Dispatchers.IO) {
        val manager = usageStatsManager ?: return@withContext emptyMap()
        if (!PermissionChecker.hasUsageAccess(appContext)) return@withContext emptyMap()

        try {
            val queryFrom = maxOf(0L, startMillis - LOOKBACK_MILLIS)
            val usageEvents = manager.queryEvents(queryFrom, endMillis)
                ?: return@withContext emptyMap()

            val event = UsageEvents.Event()
            val parsed = ArrayList<UsageEvent>()
            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                val type = when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    UsageEvents.Event.MOVE_TO_FOREGROUND,
                    -> UsageEventType.RESUMED

                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.MOVE_TO_BACKGROUND,
                    -> UsageEventType.PAUSED

                    else -> null
                } ?: continue

                parsed += UsageEvent(
                    packageName = event.packageName.orEmpty(),
                    type = type,
                    timestampMillis = event.timeStamp,
                )
            }

            UsageEventAggregator.secondsByPackage(
                events = parsed,
                startMillis = startMillis,
                endMillis = endMillis,
            )
        } catch (error: Exception) {
            Log.w(TAG, "No se pudo leer UsageStats", error)
            emptyMap()
        }
    }

    private companion object {
        const val TAG = "UsageStatsSource"
        const val LOOKBACK_MILLIS = 60 * 60 * 1000L
    }
}
