package cl.gabbo.appblocker.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import cl.gabbo.appblocker.data.PermissionChecker
import cl.gabbo.appblocker.data.Schedule
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Programa una única alarma para la próxima transición de horarios.
 * Si Android 12+ no concede alarmas exactas, cae a WorkManager con retraso
 * flexible (aproximado) mientras el AccessibilityService sigue comprobando
 * los horarios en cada cambio de app.
 */
class ScheduleAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun sync(schedules: List<Schedule>) {
        cancelExactAlarm()
        val nextTransition = SchedulePolicy.nextTransition(schedules, ZonedDateTime.now())
        if (nextTransition == null) {
            cancelFallbackWork()
            return
        }

        val triggerAtMillis = nextTransition.toInstant().toEpochMilli()
        if (PermissionChecker.canScheduleExactAlarms(appContext)) {
            cancelFallbackWork()
            if (!scheduleExactAlarm(triggerAtMillis)) {
                scheduleFallbackWork(triggerAtMillis)
            }
        } else {
            scheduleFallbackWork(triggerAtMillis)
        }
    }

    private fun scheduleExactAlarm(triggerAtMillis: Long): Boolean {
        val manager = alarmManager ?: return false
        return runCatching {
            manager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                alarmPendingIntent(),
            )
        }.isSuccess
    }

    private fun cancelExactAlarm() {
        alarmManager?.cancel(alarmPendingIntent())
    }

    private fun scheduleFallbackWork(triggerAtMillis: Long) {
        val delayMillis = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<ScheduleFallbackWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private fun cancelFallbackWork() {
        WorkManager.getInstance(appContext).cancelUniqueWork(WORK_NAME)
    }

    private fun alarmPendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        ALARM_REQUEST_CODE,
        Intent(appContext, ScheduleAlarmReceiver::class.java).apply {
            action = ScheduleAlarmReceiver.ACTION_SCHEDULE_TRANSITION
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val ALARM_REQUEST_CODE = 4021
        const val WORK_NAME = "schedule_transition_fallback"
    }
}
