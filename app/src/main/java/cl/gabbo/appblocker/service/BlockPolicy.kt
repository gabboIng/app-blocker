package cl.gabbo.appblocker.service

enum class BlockReason { MANUAL, DAILY_LIMIT, SCHEDULE }

/**
 * Reglas anti-lockout, separadas del servicio para poder probarlas sin Android.
 * Nunca se bloquea la propia app, Ajustes, SystemUI ni el launcher: hacerlo
 * dejaría al usuario sin una vía legítima de escape.
 */
object BlockPolicy {
    const val SETTINGS_PACKAGE = "com.android.settings"
    const val SYSTEM_UI_PACKAGE = "com.android.systemui"

    fun shouldIgnore(
        foregroundPackage: String,
        ownPackage: String,
        launcherPackage: String?,
    ): Boolean =
        foregroundPackage == ownPackage ||
            foregroundPackage == SETTINGS_PACKAGE ||
            foregroundPackage == SYSTEM_UI_PACKAGE ||
            foregroundPackage == launcherPackage

    fun determineBlockReason(
        foregroundPackage: String,
        ownPackage: String,
        launcherPackage: String?,
        blockedPackages: Set<String>,
        limitExhaustedPackages: Set<String> = emptySet(),
        scheduleBlockedPackages: Set<String> = emptySet(),
    ): BlockReason? {
        if (shouldIgnore(foregroundPackage, ownPackage, launcherPackage)) return null
        return when {
            foregroundPackage in blockedPackages -> BlockReason.MANUAL
            foregroundPackage in limitExhaustedPackages -> BlockReason.DAILY_LIMIT
            foregroundPackage in scheduleBlockedPackages -> BlockReason.SCHEDULE
            else -> null
        }
    }

    fun shouldBlock(
        foregroundPackage: String,
        ownPackage: String,
        launcherPackage: String?,
        blockedPackages: Set<String>,
        limitExhaustedPackages: Set<String> = emptySet(),
        scheduleBlockedPackages: Set<String> = emptySet(),
    ): Boolean =
        determineBlockReason(
            foregroundPackage = foregroundPackage,
            ownPackage = ownPackage,
            launcherPackage = launcherPackage,
            blockedPackages = blockedPackages,
            limitExhaustedPackages = limitExhaustedPackages,
            scheduleBlockedPackages = scheduleBlockedPackages,
        ) != null
}
