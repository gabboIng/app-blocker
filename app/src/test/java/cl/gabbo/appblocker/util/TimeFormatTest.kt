package cl.gabbo.appblocker.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {
    @Test
    fun `formatea tiempo de uso`() {
        assertEquals("0 min", formatUsageDuration(0))
        assertEquals("<1 min", formatUsageDuration(30))
        assertEquals("1 min", formatUsageDuration(60))
        assertEquals("1h", formatUsageDuration(3_600))
        assertEquals("1h 30m", formatUsageDuration(5_400))
        assertEquals("25h", formatUsageDuration(90_000))
    }

    @Test
    fun `formatea limites en minutos`() {
        assertEquals("0 min", formatLimitMinutes(0))
        assertEquals("30 min", formatLimitMinutes(30))
        assertEquals("1 h", formatLimitMinutes(60))
        assertEquals("1 h 30 min", formatLimitMinutes(90))
        assertEquals("2 h 5 min", formatLimitMinutes(125))
    }
}
