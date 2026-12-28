package cl.gabbo.appblocker.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Bitmap?,
)

/** Lista las apps con ícono en el cajón (MAIN/LAUNCHER), fuera del hilo principal. */
class InstalledAppsSource(context: Context) {
    private val appContext: Context = context.applicationContext

    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val packageManager = appContext.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)

        packageManager.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { resolveInfo ->
                val applicationInfo = resolveInfo.activityInfo?.applicationInfo
                    ?: return@mapNotNull null
                val packageName = applicationInfo.packageName
                if (packageName == appContext.packageName) {
                    null // nunca listar ni bloquearnos a nosotros mismos
                } else {
                    InstalledAppInfo(
                        packageName = packageName,
                        label = applicationInfo.loadLabel(packageManager).toString(),
                        icon = applicationInfo.loadIcon(packageManager)
                            ?.let(::drawableToBitmap),
                    )
                }
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun loadAppInfo(packageName: String): InstalledAppInfo? = withContext(Dispatchers.IO) {
        val packageManager = appContext.packageManager
        try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            InstalledAppInfo(
                packageName = packageName,
                label = applicationInfo.loadLabel(packageManager).toString(),
                icon = applicationInfo.loadIcon(packageManager)?.let(::drawableToBitmap),
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
