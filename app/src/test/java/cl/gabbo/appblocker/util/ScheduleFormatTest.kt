package cl.gabbo.appblocker.util

import cl.gabbo.appblocker.data.Schedule
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleFormatTest {
    private fun schedule(
        start: String,
        end: String,
        days: Set<DayOfWeek> = setOf(DayOfWeek.MONDAY),
    ) = Schedule(
        id = "id",
        packageName = "com.example",
        start = LocalTime.parse(start),
        end = LocalTime.parse(end),
        days = days,
    )

    @Test
    fun `formatea hora y rango`() {
        assertEquals("09:05", ScheduleFormat.formatTime(LocalTime.of(9, 5)))
        assertEquals("22:30–02:15", ScheduleFormat.formatRange(LocalTime.of(22, 30), LocalTime.of(2, 15)))
        assertEquals("22:30–02:15", ScheduleFormat.formatRange(schedule("22:30", "02:15")))
    }

    @Test
    fun `formatea dias especiales`() {
        assertEquals(
            "todos los días",
            ScheduleFormat.formatDays(DayOfWeek.entries.toSet()),
        )
        assertEquals(
            "lun–vie",
            ScheduleFormat.formatDays(
                setOf(
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY,
                ),
            ),
        )
        assertEquals("sáb y dom", ScheduleFormat.formatDays(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)))
        assertEquals("sin días", ScheduleFormat.formatDays(emptySet()))
    }

    @Test
    fun `formatea dias personalizados en orden semanal`() {
        assertEquals(
            "lun, mié, vie",
            ScheduleFormat.formatDays(setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)),
        )
    }

    @Test
    fun `formatea resumen individual y de coleccion`() {
        val first = schedule("09:00", "17:00", days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY))
        val second = schedule("20:00", "22:00", days = setOf(DayOfWeek.FRIDAY))

        assertEquals("09:00–17:00 · lun, mar", ScheduleFormat.formatSummary(first))
        assertEquals("sin horario", ScheduleFormat.formatSummary(emptyList()))
        assertEquals(
            "2 franjas · lun, mar, vie",
            ScheduleFormat.formatSummary(listOf(first, second)),
        )
    }
}
