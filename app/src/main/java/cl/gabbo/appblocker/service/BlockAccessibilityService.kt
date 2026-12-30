package cl.gabbo.appblocker.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import cl.gabbo.appblocker.AppBlockerApplication
import cl.gabbo.appblocker.di.AppContainer
import cl.gabbo.appblocker.ui.block.BlockActivity
import cl.gabbo.appblocker.util.ScheduleFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Fase 3: al cambiar la ventana en primer plano, si la app está en la lista
 * de bloqueadas se lanza [BlockActivity] encima.
 * Fase 4: también bloquea si la app agotó su límite diario, incluso mientras
 * sigue en primer plano (al cambiar el estado de uso acumulado).
 *
 * Ojo Android 10+: un servicio en segundo plano no puede iniciar activities
 * libremente; por eso el intent lleva `FLAG_ACTIVITY_NEW_TASK`. Si en el
 * teléfono real el sistema lo bloquea igual (BAL), el fallback es dibujar un
 * overlay con `WindowManager` (permiso ya pedido en el onboarding).
 */
class BlockAccessibilityService : AccessibilityService() {
    private val blockingShown = AtomicBoolean(false)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var foregroundPackage: String? = null

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            val container = containerOrNull() ?: return@launch
            container.limitExhaustedPackages.collect {
                evaluateForeground()
            }
        }
        serviceScope.launch {
            val container = containerOrNull() ?: return@launch
            container.scheduleBlockedPackages.collect {
                evaluateForeground()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val currentPackage = event.packageName?.toString() ?: return
        Log.d(TAG, "Foreground: $currentPackage")

        val container = containerOrNull() ?: return
        foregroundPackage = currentPackage
        val launcherPackage = resolveLauncherPackage()

        if (BlockPolicy.shouldIgnore(currentPackage, packageName, launcherPackage)) {
            // Al salir de una app bloqueada a otra permitida, se puede volver a bloquear.
            if (currentPackage != packageName) blockingShown.set(false)
            return
        }

        val now = ZonedDateTime.now()
        val reason = BlockPolicy.determineBlockReason(
            foregroundPackage = currentPackage,
            ownPackage = packageName,
            launcherPackage = launcherPackage,
            blockedPackages = container.blockedPackagesState.value,
            limitExhaustedPackages = container.limitExhaustedPackages.value,
            scheduleBlockedPackages = container.currentScheduleBlockedPackages(now),
        )

        if (reason != null) {
            showBlockScreen(
                blockedPackage = currentPackage,
                reason = reason,
                limitMinutes = container.dailyLimitsState.value[currentPackage],
                scheduleSummary = scheduleSummary(container, currentPackage, reason, now),
            )
        } else {
            blockingShown.set(false)
            if (currentPackage in container.dailyLimitsState.value) {
                container.requestUsageRefresh()
            }
        }
    }

    private fun evaluateForeground() {
        val container = containerOrNull() ?: return
        val currentPackage = foregroundPackage ?: return
        val launcherPackage = resolveLauncherPackage()
        val now = ZonedDateTime.now()
        val reason = BlockPolicy.determineBlockReason(
            foregroundPackage = currentPackage,
            ownPackage = packageName,
            launcherPackage = launcherPackage,
            blockedPackages = container.blockedPackagesState.value,
            limitExhaustedPackages = container.limitExhaustedPackages.value,
            scheduleBlockedPackages = container.currentScheduleBlockedPackages(now),
        ) ?: return

        showBlockScreen(
            blockedPackage = currentPackage,
            reason = reason,
            limitMinutes = container.dailyLimitsState.value[currentPackage],
            scheduleSummary = scheduleSummary(container, currentPackage, reason, now),
        )
    }

    private fun scheduleSummary(
        container: AppContainer,
        packageName: String,
        reason: BlockReason,
        now: ZonedDateTime,
    ): String? = if (reason == BlockReason.SCHEDULE) {
        container.currentActiveSchedule(packageName, now)?.let(ScheduleFormat::formatSummary)
    } else {
        null
    }

    private fun showBlockScreen(
        blockedPackage: String,
        reason: BlockReason,
        limitMinutes: Int?,
        scheduleSummary: String?,
    ) {
        if (!blockingShown.compareAndSet(false, true)) return

        val intent = Intent(applicationContext, BlockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(BlockActivity.EXTRA_BLOCKED_PACKAGE, blockedPackage)
            putExtra(BlockActivity.EXTRA_BLOCK_REASON, reason.name)
            if (limitMinutes != null) {
                putExtra(BlockActivity.EXTRA_LIMIT_MINUTES, limitMinutes)
            }
            if (scheduleSummary != null) {
                putExtra(BlockActivity.EXTRA_SCHEDULE_SUMMARY, scheduleSummary)
            }
        }
        try {
            startActivity(intent)
            containerOrNull()?.recordBlockEvent(blockedPackage, reason)
        } catch (error: RuntimeException) {
            blockingShown.set(false)
            Log.w(TAG, "No se pudo lanzar la pantalla de bloqueo", error)
        }
    }

    private fun resolveLauncherPackage(): String? {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packageManager
            .resolveActivity(homeIntent, 0)
            ?.activityInfo
            ?.packageName
    }

    private fun containerOrNull(): AppContainer? =
        (application as? AppBlockerApplication)?.container

    override fun onInterrupt() {
        // Sin trabajo posterior: el sistema puede pedirnos cortar eventos.
    }

    override fun onDestroy() {
        serviceScope.cancel()
        blockingShown.set(false)
        super.onDestroy()
    }

    private companion object {
        const val TAG = "BlockAccessibility"
    }
}
