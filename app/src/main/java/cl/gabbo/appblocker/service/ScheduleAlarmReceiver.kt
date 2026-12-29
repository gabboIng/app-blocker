package cl.gabbo.appblocker.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import cl.gabbo.appblocker.AppBlockerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Se dispara en la próxima transición de un horario programado. */
class ScheduleAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_SCHEDULE_TRANSITION) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? AppBlockerApplication
                app?.container?.handleScheduleTransition()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SCHEDULE_TRANSITION =
            "cl.gabbo.appblocker.action.SCHEDULE_TRANSITION"
    }
}
