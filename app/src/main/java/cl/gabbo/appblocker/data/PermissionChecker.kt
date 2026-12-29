package cl.gabbo.appblocker.data

import android.Manifest
import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

data class PermissionUiItem(
    val id: String,
    val title: String,
    val explanation: String,
    val granted: Boolean,
)

/**
 * Los permisos especiales (acceso de uso, accesibilidad, overlay) NO se piden
 * con `requestPermissions`: hay que guiar al usuario a los Ajustes del sistema.
 * Solo notificaciones (Android 13+) es un permiso runtime normal.
 */
object PermissionChecker {
    const val ID_USAGE_ACCESS = "usage_access"
    const val ID_ACCESSIBILITY = "accessibility"
    const val ID_OVERLAY = "overlay"
    const val ID_NOTIFICATIONS = "notifications"

    // Debe coincidir con el servicio declarado en el Manifest (Fase 3).
    private const val ACCESSIBILITY_SERVICE_CLASS =
        "cl.gabbo.appblocker.service.BlockAccessibilityService"

    fun statuses(context: Context): List<PermissionUiItem> = listOf(
        PermissionUiItem(
            id = ID_USAGE_ACCESS,
            title = "Acceso de uso",
            explanation = "Permite medir cuánto tiempo usas cada app (límites diarios).",
            granted = hasUsageAccess(context),
        ),
        PermissionUiItem(
            id = ID_ACCESSIBILITY,
            title = "Accesibilidad",
            explanation = "Permite detectar qué app está abierta para bloquearla (Fase 3).",
            granted = hasAccessibility(context),
        ),
        PermissionUiItem(
            id = ID_OVERLAY,
            title = "Superponer sobre otras apps",
            explanation = "Permite mostrar la pantalla de bloqueo encima de la app abierta.",
            granted = hasOverlay(context),
        ),
        PermissionUiItem(
            id = ID_NOTIFICATIONS,
            title = "Notificaciones",
            explanation = "Necesaria para el servicio en segundo plano de la Fase 4.",
            granted = hasNotifications(context),
        ),
    )

    fun allGranted(context: Context): Boolean = statuses(context).all { it.granted }

    @Suppress("DEPRECATION")
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasAccessibility(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false

        val expected = ComponentName(context.packageName, ACCESSIBILITY_SERVICE_CLASS)
        return enabledServices.split(':').any { entry ->
            ComponentName.unflattenFromString(entry) == expected
        }
    }

    fun hasOverlay(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun hasNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun exactAlarmSettingsIntent(context: Context): Intent {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
        } else {
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        }
        return Intent(action).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }
}
