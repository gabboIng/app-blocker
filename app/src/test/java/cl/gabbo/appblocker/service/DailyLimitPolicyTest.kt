package cl.gabbo.appblocker.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyLimitPolicyTest {
    @Test
    fun `sin limite o limite cero nunca se excede`() {
        assertFalse(DailyLimitPolicy.isExceeded(usedSeconds = 10_000, limitMinutes = null))
        assertFalse(DailyLimitPolicy.isExceeded(usedSeconds = 10_000, limitMinutes = 0))
        assertFalse(DailyLimitPolicy.isExceeded(usedSeconds = 10_000, limitMinutes = -5))
    }

    @Test
    fun `se excede al alcanzar o superar el limite`() {
        val limit = 30
        assertFalse(DailyLimitPolicy.isExceeded(usedSeconds = 29 * 60L + 59, limitMinutes = limit))
        assertTrue(DailyLimitPolicy.isExceeded(usedSeconds = 30 * 60L, limitMinutes = limit))
        assertTrue(DailyLimitPolicy.isExceeded(usedSeconds = 31 * 60L, limitMinutes = limit))
    }

    @Test
    fun `calcula segundos restantes`() {
        assertEquals(1_800L, DailyLimitPolicy.limitSeconds(30))
        assertEquals(1_200L, DailyLimitPolicy.remainingSeconds(600, 30))
        assertEquals(0L, DailyLimitPolicy.remainingSeconds(2_000, 30))
        assertNull(DailyLimitPolicy.limitSeconds(null))
        assertNull(DailyLimitPolicy.remainingSeconds(600, null))
    }
}
