package cl.gabbo.appblocker.util

import cl.gabbo.appblocker.service.BlockReason
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsFormatTest {
    @Test
    fun `dias de la semana en espanol corto`() {
        assertEquals("Lun", formatWeekdayShort(DayOfWeek.MONDAY))
        assertEquals("Mié", formatWeekdayShort(DayOfWeek.WEDNESDAY))
        assertEquals("Sáb", formatWeekdayShort(DayOfWeek.SATURDAY))
        assertEquals("Dom", formatWeekdayShort(DayOfWeek.SUNDAY))
    }

    @Test
    fun `motivos de bloqueo legibles`() {
        assertEquals("Bloqueo total", formatBlockReason(BlockReason.MANUAL))
        assertEquals("Límite diario", formatBlockReason(BlockReason.DAILY_LIMIT))
        assertEquals("Horario", formatBlockReason(BlockReason.SCHEDULE))
    }
}
