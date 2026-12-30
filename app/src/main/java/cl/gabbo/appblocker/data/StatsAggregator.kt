package cl.gabbo.appblocker.data

import cl.gabbo.appblocker.service.BlockReason
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

const val STATS_WEEK_DAYS = 7
const val DEFAULT_TOP_APPS_LIMIT = 5

data class DayUsage(
    val date: LocalDate,
    val seconds: Long,
)

data class AppUsage(
    val packageName: String,
    val seconds: Long,
)

data class BlockDayCount(
    val date: LocalDate,
    val count: Int,
)

data class BlockReasonCount(
    val reason: BlockReason,
    val count: Int,
)

/**
 * Cálculos puros de la Fase 6 para poder probarlos sin Android/Room.
 * Todo se agrupa por día local (zona horaria del dispositivo).
 */
object StatsAggregator {
    fun weekDays(today: LocalDate, days: Int = STATS_WEEK_DAYS): List<LocalDate> =
        (days - 1 downTo 0).map { today.minusDays(it.toLong()) }

    fun weekEpochDays(today: LocalDate, days: Int = STATS_WEEK_DAYS): LongRange {
        val start = today.minusDays((days - 1).toLong()).toEpochDay()
        return start..today.toEpochDay()
    }

    fun weekMillisRange(
        today: LocalDate,
        clock: Clock,
        days: Int = STATS_WEEK_DAYS,
    ): Pair<Long, Long> {
        val startDate = today.minusDays((days - 1).toLong())
        val start = startDate.atStartOfDay(clock.zone).toInstant().toEpochMilli()
        val end = today.plusDays(1).atStartOfDay(clock.zone).toInstant().toEpochMilli()
        return start to end
    }

    fun dailySeries(
        today: LocalDate,
        totalsByEpochDay: Map<Long, Long>,
        days: Int = STATS_WEEK_DAYS,
    ): List<DayUsage> =
        weekDays(today, days).map { date ->
            DayUsage(
                date = date,
                seconds = (totalsByEpochDay[date.toEpochDay()] ?: 0L).coerceAtLeast(0L),
            )
        }

    fun topApps(
        rows: List<PackageUsageTotal>,
        limit: Int = DEFAULT_TOP_APPS_LIMIT,
    ): List<AppUsage> =
        rows
            .asSequence()
            .filter { it.totalSeconds > 0L }
            .sortedWith(
                compareByDescending<PackageUsageTotal> { it.totalSeconds }
                    .thenBy { it.packageName },
            )
            .take(limit)
            .map { AppUsage(packageName = it.packageName, seconds = it.totalSeconds) }
            .toList()

    fun blockDayCounts(
        today: LocalDate,
        events: List<BlockEventEntity>,
        zone: ZoneId,
        days: Int = STATS_WEEK_DAYS,
    ): List<BlockDayCount> {
        val countsByDay = events
            .groupingBy { event ->
                Instant.ofEpochMilli(event.timestampMs).atZone(zone).toLocalDate()
            }
            .eachCount()
        return weekDays(today, days).map { date ->
            BlockDayCount(date = date, count = countsByDay[date] ?: 0)
        }
    }

    fun blockReasonCounts(events: List<BlockEventEntity>): List<BlockReasonCount> {
        val counts = events
            .groupingBy { event ->
                BlockReason.entries.firstOrNull { it.name == event.reason } ?: BlockReason.MANUAL
            }
            .eachCount()
        return BlockReason.entries.mapNotNull { reason ->
            val count = counts[reason] ?: return@mapNotNull null
            BlockReasonCount(reason = reason, count = count)
        }
    }

    fun blockCountForDay(
        date: LocalDate,
        events: List<BlockEventEntity>,
        zone: ZoneId,
    ): Int = events.count { event ->
        Instant.ofEpochMilli(event.timestampMs).atZone(zone).toLocalDate() == date
    }
}
