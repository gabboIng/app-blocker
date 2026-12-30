package cl.gabbo.appblocker.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate

class StatsRepository(
    private val dailyUsageDao: DailyUsageDao,
    private val blockEventDao: BlockEventDao,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private fun today(): LocalDate = LocalDate.now(clock)

    fun observeTodayTotalSeconds(): Flow<Long> =
        dailyUsageDao.observeTotalSeconds(today().toEpochDay())

    fun observeWeekUsage(days: Int = STATS_WEEK_DAYS): Flow<List<DayUsage>> {
        val today = today()
        val range = StatsAggregator.weekEpochDays(today, days)
        return dailyUsageDao
            .observeDailyTotals(range.first, range.last)
            .map { rows ->
                StatsAggregator.dailySeries(
                    today = today,
                    totalsByEpochDay = rows.associate { it.epochDay to it.totalSeconds },
                    days = days,
                )
            }
    }

    fun observeTopApps(
        limit: Int = DEFAULT_TOP_APPS_LIMIT,
        days: Int = STATS_WEEK_DAYS,
    ): Flow<List<AppUsage>> {
        val today = today()
        val range = StatsAggregator.weekEpochDays(today, days)
        return dailyUsageDao
            .observeTopPackages(range.first, range.last, limit)
            .map { rows -> StatsAggregator.topApps(rows, limit) }
    }

    fun observeBlockEvents(days: Int = STATS_WEEK_DAYS): Flow<List<BlockEventEntity>> {
        val today = today()
        val (startMs, endMs) = StatsAggregator.weekMillisRange(today, clock, days)
        return blockEventDao.observeInRange(startMs, endMs)
    }
}
