package cl.gabbo.appblocker.util

import cl.gabbo.appblocker.service.BlockReason
import java.time.DayOfWeek

fun formatWeekdayShort(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "Lun"
    DayOfWeek.TUESDAY -> "Mar"
    DayOfWeek.WEDNESDAY -> "Mié"
    DayOfWeek.THURSDAY -> "Jue"
    DayOfWeek.FRIDAY -> "Vie"
    DayOfWeek.SATURDAY -> "Sáb"
    DayOfWeek.SUNDAY -> "Dom"
}

fun formatBlockReason(reason: BlockReason): String = when (reason) {
    BlockReason.MANUAL -> "Bloqueo total"
    BlockReason.DAILY_LIMIT -> "Límite diario"
    BlockReason.SCHEDULE -> "Horario"
}
