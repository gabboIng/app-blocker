package cl.gabbo.appblocker.service

import cl.gabbo.appblocker.data.Schedule
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Evalúa franjas horarias sin depender de Android para poder testearlas.
 * Los intervalos son semiabiertos: incluyen el inicio y excluyen el fin.
 */
object SchedulePolicy {
    fun isActive(schedule: Schedule, dayOfWeek: DayOfWeek, time: LocalTime): Boolean {
        if (!schedule.isValid()) return false
        return if (schedule.start < schedule.end) {
            dayOfWeek in schedule.days &&
                !time.isBefore(schedule.start) &&
                time.isBefore(schedule.end)
        } else {
            (dayOfWeek in schedule.days && !time.isBefore(schedule.start)) ||
                (dayOfWeek.minus(1) in schedule.days && time.isBefore(schedule.end))
        }
    }

    fun activeSchedules(
        schedules: Collection<Schedule>,
        dateTime: ZonedDateTime,
    ): List<Schedule> =
        schedules.filter { schedule ->
            isActive(schedule, dateTime.dayOfWeek, dateTime.toLocalTime())
        }

    fun activePackages(
        schedules: Collection<Schedule>,
        dateTime: ZonedDateTime,
    ): Set<String> =
        activeSchedules(schedules, dateTime)
            .mapTo(LinkedHashSet()) { it.packageName }

    /**
     * Calcula el próximo inicio o fin de alguna franja estrictamente posterior
     * a [now]. Devuelve null si no hay horarios válidos.
     */
    fun nextTransition(
        schedules: Collection<Schedule>,
        now: ZonedDateTime,
    ): ZonedDateTime? {
        val validSchedules = schedules.filter { it.isValid() }
        if (validSchedules.isEmpty()) return null

        var earliest: ZonedDateTime? = null
        fun consider(candidate: ZonedDateTime) {
            if (!candidate.isAfter(now)) return
            val current = earliest
            if (current == null || candidate.isBefore(current)) {
                earliest = candidate
            }
        }

        validSchedules.forEach { schedule ->
            // Inicios de los próximos 8 días (cubre hoy y la próxima semana).
            for (dayOffset in 0L..7L) {
                val date = now.toLocalDate().plusDays(dayOffset)
                if (date.dayOfWeek in schedule.days) {
                    consider(ZonedDateTime.of(date, schedule.start, now.zone))
                }
            }

            // Fin de una franja que pudo empezar ayer (caso cruce de medianoche).
            for (dayOffset in -1L..7L) {
                val startDate = now.toLocalDate().plusDays(dayOffset)
                if (startDate.dayOfWeek !in schedule.days) continue
                val endDate = if (schedule.crossesMidnight) {
                    startDate.plusDays(1)
                } else {
                    startDate
                }
                consider(ZonedDateTime.of(endDate, schedule.end, now.zone))
            }
        }

        return earliest
    }
}
