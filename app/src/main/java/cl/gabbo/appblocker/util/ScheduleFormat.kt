package cl.gabbo.appblocker.util

import cl.gabbo.appblocker.data.Schedule
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.Locale

object ScheduleFormat {
    private val WEEKDAYS = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )
    private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    fun formatTime(time: LocalTime): String =
        String.format(Locale.ROOT, "%02d:%02d", time.hour, time.minute)

    fun formatRange(start: LocalTime, end: LocalTime): String =
        "${formatTime(start)}–${formatTime(end)}"

    fun formatRange(schedule: Schedule): String =
        formatRange(schedule.start, schedule.end)

    fun formatDays(days: Set<DayOfWeek>): String = when {
        days.isEmpty() -> "sin días"
        days.size == DayOfWeek.entries.size -> "todos los días"
        days == WEEKDAYS -> "lun–vie"
        days == WEEKEND -> "sáb y dom"
        else -> DayOfWeek.entries
            .filter { it in days }
            .joinToString(", ") { shortDay(it) }
    }

    fun formatSummary(schedule: Schedule): String =
        "${formatRange(schedule)} · ${formatDays(schedule.days)}"

    fun formatSummary(schedules: Collection<Schedule>): String = when (schedules.size) {
        0 -> "sin horario"
        1 -> formatSummary(schedules.first())
        else -> "${schedules.size} franjas · ${formatDays(schedules.flatMap { it.days }.toSet())}"
    }

    private fun shortDay(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "lun"
        DayOfWeek.TUESDAY -> "mar"
        DayOfWeek.WEDNESDAY -> "mié"
        DayOfWeek.THURSDAY -> "jue"
        DayOfWeek.FRIDAY -> "vie"
        DayOfWeek.SATURDAY -> "sáb"
        DayOfWeek.SUNDAY -> "dom"
    }
}
