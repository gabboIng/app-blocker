package cl.gabbo.appblocker.data

import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Serializa horarios como `StringSet` dentro de DataStore:
 * `id|packageName|startMinute|endMinute|daysMask`.
 *
 * Los paquetes Android y los UUID no contienen `|`, así que el formato es
 * seguro sin escaping. Las entradas corruptas se ignoran en vez de romper la
 * carga de horarios.
 */
object ScheduleCodec {
    private const val FIELD_SEPARATOR = '|'
    private const val FIELD_COUNT = 5
    private const val MINUTES_PER_DAY = 24 * 60

    fun encode(schedules: Collection<Schedule>): Set<String> =
        schedules
            .filter { it.isValid() }
            .map { schedule ->
                listOf(
                    schedule.id,
                    schedule.packageName,
                    schedule.start.hour * 60 + schedule.start.minute,
                    schedule.end.hour * 60 + schedule.end.minute,
                    encodeDays(schedule.days),
                ).joinToString(FIELD_SEPARATOR.toString())
            }
            .toSet()

    fun decode(encoded: Set<String>): List<Schedule> =
        encoded
            .mapNotNull(::decodeEntry)
            .sortedWith(compareBy({ it.packageName }, { it.start }, { it.end }, { it.id }))

    private fun decodeEntry(entry: String): Schedule? {
        val fields = entry.split(FIELD_SEPARATOR)
        if (fields.size != FIELD_COUNT) return null
        val id = fields[0]
        val packageName = fields[1]
        val startMinute = fields[2].toIntOrNull() ?: return null
        val endMinute = fields[3].toIntOrNull() ?: return null
        val daysMask = fields[4].toIntOrNull() ?: return null
        if (startMinute !in 0 until MINUTES_PER_DAY) return null
        if (endMinute !in 0 until MINUTES_PER_DAY) return null
        val days = decodeDays(daysMask)
        return Schedule(
            id = id,
            packageName = packageName,
            start = LocalTime.of(startMinute / 60, startMinute % 60),
            end = LocalTime.of(endMinute / 60, endMinute % 60),
            days = days,
        ).takeIf { it.isValid() }
    }

    private fun encodeDays(days: Set<DayOfWeek>): Int =
        days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

    private fun decodeDays(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries
            .filter { day -> mask and (1 shl (day.value - 1)) != 0 }
            .toSet()
}
