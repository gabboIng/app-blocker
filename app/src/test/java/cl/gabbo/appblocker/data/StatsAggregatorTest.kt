package cl.gabbo.appblocker.data

import cl.gabbo.appblocker.service.BlockReason
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsAggregatorTest {
    private val zone = ZoneId.of("America/Santiago")
    private val today = LocalDate.of(2026, 3, 2) // lunes

    @Test
    fun `weekDays devuelve siete dias terminando hoy`() {
        val days = StatsAggregator.weekDays(today)

        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 2, 24), days.first())
        assertEquals(today, days.last())
    }

    @Test
    fun `weekEpochDays cubre el rango correcto`() {
        val range = StatsAggregator.weekEpochDays(today)

        assertEquals(today.minusDays(6).toEpochDay(), range.first)
        assertEquals(today.toEpochDay(), range.last)
    }

    @Test
    fun `weekMillisRange usa medianoche local`() {
        val fixedClock = Clock.fixed(
            ZonedDateTime.of(today, LocalTime.of(15, 30), zone).toInstant(),
            zone,
        )

        val (start, end) = StatsAggregator.weekMillisRange(today, fixedClock)

        val startExpected = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
        val endExpected = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(startExpected, start)
        assertEquals(endExpected, end)
    }

    @Test
    fun `dailySeries rellena dias sin uso con cero`() {
        val yesterday = today.minusDays(1).toEpochDay()
        val series = StatsAggregator.dailySeries(
            today = today,
            totalsByEpochDay = mapOf(yesterday to 1830L, today.toEpochDay() to 600L),
        )

        assertEquals(7, series.size)
        assertEquals(1830L, series[5].seconds)
        assertEquals(600L, series[6].seconds)
        assertTrue(series.take(5).all { it.seconds == 0L })
    }

    @Test
    fun `dailySeries ignora valores negativos`() {
        val series = StatsAggregator.dailySeries(
            today = today,
            totalsByEpochDay = mapOf(today.toEpochDay() to -5L),
        )

        assertEquals(0L, series.last().seconds)
    }

    @Test
    fun `topApps ordena, filtra ceros y respeta el limite`() {
        val rows = listOf(
            PackageUsageTotal("com.a", 100L),
            PackageUsageTotal("com.zero", 0L),
            PackageUsageTotal("com.b", 300L),
            PackageUsageTotal("com.c", 100L),
            PackageUsageTotal("com.d", 50L),
        )

        val top = StatsAggregator.topApps(rows, limit = 3)

        assertEquals(
            listOf(
                AppUsage("com.b", 300L),
                AppUsage("com.a", 100L),
                AppUsage("com.c", 100L),
            ),
            top,
        )
    }

    @Test
    fun `blockDayCounts agrupa por fecha local`() {
        val mondayLate = ZonedDateTime.of(today, LocalTime.of(23, 50), zone)
        val tuesdayEarly = ZonedDateTime.of(today.plusDays(1), LocalTime.of(0, 10), zone)
        val events = listOf(
            BlockEventEntity(1, "com.instagram.android", mondayLate.toInstant().toEpochMilli(), "MANUAL"),
            BlockEventEntity(2, "com.instagram.android", mondayLate.plusMinutes(5).toInstant().toEpochMilli(), "DAILY_LIMIT"),
            BlockEventEntity(3, "com.tiktok.android", tuesdayEarly.toInstant().toEpochMilli(), "SCHEDULE"),
        )

        val days = StatsAggregator.blockDayCounts(
            today = today.plusDays(1),
            events = events,
            zone = zone,
        )

        assertEquals(today.plusDays(1), days.last().date)
        assertEquals(1, days.last().count)
        assertEquals(2, days[5].count)
        assertEquals(today, days[5].date)
    }

    @Test
    fun `blockDayCounts ignora eventos fuera de la semana`() {
        val oldEvent = ZonedDateTime.of(today.minusDays(10), LocalTime.NOON, zone)
        val events = listOf(
            BlockEventEntity(1, "com.instagram.android", oldEvent.toInstant().toEpochMilli(), "MANUAL"),
        )

        val days = StatsAggregator.blockDayCounts(today, events, zone)

        assertEquals(0, days.sumOf { it.count })
    }

    @Test
    fun `blockReasonCounts cuenta cada motivo y omite los ausentes`() {
        val events = listOf(
            BlockEventEntity(1, "com.a", 1L, "MANUAL"),
            BlockEventEntity(2, "com.a", 2L, "MANUAL"),
            BlockEventEntity(3, "com.a", 3L, "SCHEDULE"),
        )

        val counts = StatsAggregator.blockReasonCounts(events)

        assertEquals(
            listOf(
                BlockReasonCount(BlockReason.MANUAL, 2),
                BlockReasonCount(BlockReason.SCHEDULE, 1),
            ),
            counts,
        )
    }

    @Test
    fun `blockReason desconocido cae en bloqueo manual`() {
        val events = listOf(BlockEventEntity(1, "com.a", 1L, "OTRO"))

        assertEquals(
            listOf(BlockReasonCount(BlockReason.MANUAL, 1)),
            StatsAggregator.blockReasonCounts(events),
        )
    }
}
