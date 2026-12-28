package cl.gabbo.appblocker.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import cl.gabbo.appblocker.AppBlockerApplication
import cl.gabbo.appblocker.MainActivity
import cl.gabbo.appblocker.R
import cl.gabbo.appblocker.data.PermissionChecker
import cl.gabbo.appblocker.di.AppContainer
import cl.gabbo.appblocker.util.formatUsageDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Fase 4: monitorea el uso diario de las apps con límite y actualiza el estado
 * compartido para que el AccessibilityService bloquee al agotarse el tiempo.
 */
class UsageMonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private lateinit var container: AppContainer
    private var lastNotificationText: String? = null

    override fun onCreate() {
        super.onCreate()
        container = (application as AppBlockerApplication).container
        createNotificationChannel()
        startForegroundCompat(buildNotification(0L))

        monitorJob = scope.launch {
            while (isActive) {
                if (!PermissionChecker.hasUsageAccess(this@UsageMonitorService)) {
                    stopSelf()
                    break
                }
                val usage = runCatching { container.refreshUsage() }
                    .getOrDefault(emptyMap())
                updateNotification(usage.values.sum())
                delay(POLL_INTERVAL_MILLIS)
            }
        }

        scope.launch {
            container.dailyLimitsRepository.dailyLimits.collect { limits ->
                if (limits.isEmpty()) stopSelf()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Límites diarios",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Muestra que Pausa está vigilando tus límites diarios."
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private fun buildNotification(totalSeconds: Long): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pausa_spa)
            .setContentTitle("Pausa está cuidando tu tiempo")
            .setContentText("Uso de hoy: ${formatUsageDuration(totalSeconds)}")
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(totalSeconds: Long) {
        val text = "Uso de hoy: ${formatUsageDuration(totalSeconds)}"
        if (text == lastNotificationText) return
        lastNotificationText = text
        runCatching {
            getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID, buildNotification(totalSeconds))
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val TAG = "UsageMonitorService"
        private const val CHANNEL_ID = "usage_monitor"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MILLIS = 15_000L

        fun sync(context: Context, shouldRun: Boolean) {
            val appContext = context.applicationContext
            val intent = Intent(appContext, UsageMonitorService::class.java)
            if (shouldRun) {
                try {
                    ContextCompat.startForegroundService(appContext, intent)
                } catch (error: RuntimeException) {
                    Log.w(TAG, "No se pudo iniciar el monitor de uso", error)
                }
            } else {
                appContext.stopService(intent)
            }
        }
    }
}
