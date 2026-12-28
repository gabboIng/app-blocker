package cl.gabbo.appblocker.data

import java.time.Clock
import java.time.LocalDate

class UsageRepository(
    private val usageStatsSource: UsageStatsSource,
    private val dailyUsageDao: DailyUsageDao,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    suspend fun refreshTodayUsage(): Map<String, Long> {
        val today = LocalDate.now(clock)
        val startMillis = today
            .atStartOfDay(clock.zone)
            .toInstant()
            .toEpochMilli()
        val endMillis = clock.millis()

        val usage = usageStatsSource.loadUsageSeconds(startMillis, endMillis)
        if (usage.isNotEmpty()) {
            val epochDay = today.toEpochDay()
            dailyUsageDao.upsertAll(
                usage.map { (packageName, seconds) ->
                    DailyUsageEntity(
                        packageName = packageName,
                        epochDay = epochDay,
                        seconds = seconds,
                    )
                },
            )
        }
        return usage
    }
}
