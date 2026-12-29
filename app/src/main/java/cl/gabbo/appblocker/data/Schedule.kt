package cl.gabbo.appblocker.data

import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Franja horaria recurrente para una app concreta.
 *
 * Si [start] es posterior a [end], la franja cruza medianoche: empieza el día
 * indicado en [days] y termina al día siguiente. Los días se refieren al día
 * en que empieza la franja.
 */
data class Schedule(
    val id: String,
    val packageName: String,
    val start: LocalTime,
    val end: LocalTime,
    val days: Set<DayOfWeek>,
) {
    val crossesMidnight: Boolean get() = start > end

    fun isValid(): Boolean =
        id.isNotBlank() &&
            packageName.isNotBlank() &&
            start != end &&
            days.isNotEmpty()
}
