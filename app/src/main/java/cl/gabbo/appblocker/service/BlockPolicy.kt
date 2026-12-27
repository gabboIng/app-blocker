package cl.gabbo.appblocker.service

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

    fun shouldBlock(
        foregroundPackage: String,
        ownPackage: String,
        launcherPackage: String?,
        blockedPackages: Set<String>,
    ): Boolean =
        !shouldIgnore(foregroundPackage, ownPackage, launcherPackage) &&
            foregroundPackage in blockedPackages
}
