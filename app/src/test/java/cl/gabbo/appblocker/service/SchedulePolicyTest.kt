package cl.gabbo.appblocker.service

import cl.gabbo.appblocker.data.Schedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchedulePolicyTest {
    private val zone = ZoneId.of("America/Santiago")
    private val weekday = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    private fun schedule(
        start: String,
        end: String,
        days: Set<DayOfWeek> = weekday,
        packageName: String = "com.instagram.android",
    ) = Schedule(
        id = "id-$packageName-$start-$end",
        packageName = packageName,
        start = LocalTime.parse(start),
        end = LocalTime.parse(end),
        days = days,
    )

    @Test
    fun `franja diurna incluye inicio y excluye fin`() {
        val schedule = schedule("09:00", "17:00")

        assertFalse(SchedulePolicy.isActive(schedule, DayOfWeek.MONDAY, LocalTime.parse("08:59")))
        assertTrue(SchedulePolicy.isActive(schedule, DayOfWeek.MONDAY, LocalTime.parse("09:00")))
        assertTrue(SchedulePolicy.isActive(schedule, DayOfWeek.MONDAY, LocalTime.parse("16:59")))
        assertFalse(SchedulePolicy.isActive(schedule, DayOfWeek.MONDAY, LocalTime.parse("17:00")))
    }

    @Test
    fun `franja diurna respeta los dias configurados`() {
        val schedule = schedule("09:00", "17:00", days = setOf(DayOfWeek.MONDAY))

        assertTrue(SchedulePolicy.isActive(schedule, DayOfWeek.MONDAY, LocalTime.parse("10:00")))
        assertFalse(SchedulePolicy.isActive(schedule, DayOfWeek.TUESDAY, LocalTime.parse("10:00")))
    }

    @Test
    fun `franja que cruza medianoche usa el dia de inicio`() {
        val schedule = schedule("22:00", "02:00", days = setOf(DayOfWeek.MONDAY))

        assertTrue(SchedulePolicy.isActive(schedule, DayOfWeek.MONDAY, LocalTime.parse("22:00")))
        assertTrue(SchedulePolicy.isActive(schedule, DayOfWeek.MONDAY, LocalTime.parse("23:59")))
        assertTrue(SchedulePolicy.isActive(schedule, DayOfWeek.TUESDAY, LocalTime.parse("00:00")))
        assertTrue(SchedulePolicy.isActive(schedule, DayOfWeek.TUESDAY, LocalTime.parse("01:59")))
        assertFalse(SchedulePolicy.isActive(schedule, DayOfWeek.TUESDAY, LocalTime.parse("02:00")))
        assertFalse(SchedulePolicy.isActive(schedule, DayOfWeek.TUESDAY, LocalTime.parse("22:00")))
        assertFalse(SchedulePolicy.isActive(schedule, DayOfWeek.MONDAY, LocalTime.parse("01:00")))
    }

    @Test
    fun `domingo por la noche continua el lunes de madrugada`() {
        val schedule = schedule("23:00", "01:00", days = setOf(DayOfWeek.SUNDAY))
        val mondayEarly = ZonedDateTime.of(
            LocalDate.of(2026, 3, 2),
            LocalTime.parse("00:30"),
            zone,
        )

        assertTrue(SchedulePolicy.activePackages(listOf(schedule), mondayEarly).contains(schedule.packageName))
    }

    @Test
    fun `horario invalido nunca esta activo`() {
        val sameHour = schedule("09:00", "09:00")
        val noDays = schedule("09:00", "10:00", days = emptySet())

        assertFalse(SchedulePolicy.isActive(sameHour, DayOfWeek.MONDAY, LocalTime.parse("09:00")))
        assertFalse(SchedulePolicy.isActive(noDays, DayOfWeek.MONDAY, LocalTime.parse("09:30")))
    }

    @Test
    fun `activePackages elimina paquetes duplicados`() {
        val first = schedule("09:00", "12:00")
        val second = schedule("10:00", "13:00")
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 3, 2),
            LocalTime.parse("10:30"),
            zone,
        )

        assertEquals(
            setOf("com.instagram.android"),
            SchedulePolicy.activePackages(listOf(first, second), now),
        )
    }

    @Test
    fun `proxima transicion elige el siguiente inicio`() {
        val schedule = schedule("09:00", "17:00")
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 3, 2),
            LocalTime.parse("08:00"),
            zone,
        )

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 3, 2), LocalTime.parse("09:00"), zone),
            SchedulePolicy.nextTransition(listOf(schedule), now),
        )
    }

    @Test
    fun `proxima transicion elige el fin de una franja activa`() {
        val schedule = schedule("09:00", "17:00")
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 3, 2),
            LocalTime.parse("10:00"),
            zone,
        )

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 3, 2), LocalTime.parse("17:00"), zone),
            SchedulePolicy.nextTransition(listOf(schedule), now),
        )
    }

    @Test
    fun `proxima transicion cruza medianoche al terminar`() {
        val schedule = schedule("22:00", "02:00", days = setOf(DayOfWeek.MONDAY))
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 3, 2),
            LocalTime.parse("23:00"),
            zone,
        )

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 3, 3), LocalTime.parse("02:00"), zone),
            SchedulePolicy.nextTransition(listOf(schedule), now),
        )
    }

    @Test
    fun `proxima transicion salta al siguiente dia permitido`() {
        val schedule = schedule("09:00", "17:00", days = setOf(DayOfWeek.MONDAY))
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 3, 2),
            LocalTime.parse("18:00"),
            zone,
        )

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 3, 9), LocalTime.parse("09:00"), zone),
            SchedulePolicy.nextTransition(listOf(schedule), now),
        )
    }

    @Test
    fun `proxima transicion devuelve null sin horarios validos`() {
        assertNull(
            SchedulePolicy.nextTransition(
                listOf(schedule("09:00", "09:00")),
                ZonedDateTime.of(LocalDate.of(2026, 3, 2), LocalTime.parse("10:00"), zone),
            ),
        )
        assertNull(
            SchedulePolicy.nextTransition(
                emptyList(),
                ZonedDateTime.of(LocalDate.of(2026, 3, 2), LocalTime.parse("10:00"), zone),
            ),
        )
    }
}
