package cl.gabbo.appblocker.service

object DailyLimitPolicy {
    fun limitSeconds(limitMinutes: Int?): Long? =
        limitMinutes?.takeIf { it > 0 }?.times(60L)

    fun isExceeded(usedSeconds: Long, limitMinutes: Int?): Boolean {
        val limit = limitSeconds(limitMinutes) ?: return false
        return usedSeconds >= limit
    }

    fun remainingSeconds(usedSeconds: Long, limitMinutes: Int?): Long? {
        val limit = limitSeconds(limitMinutes) ?: return null
        return (limit - usedSeconds).coerceAtLeast(0L)
    }
}
