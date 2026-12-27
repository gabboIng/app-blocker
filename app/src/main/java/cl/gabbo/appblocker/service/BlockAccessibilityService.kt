package cl.gabbo.appblocker.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import cl.gabbo.appblocker.AppBlockerApplication
import cl.gabbo.appblocker.ui.block.BlockActivity
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Fase 3: al cambiar la ventana en primer plano, si la app está en la lista
 * de bloqueadas se lanza [BlockActivity] encima.
 *
 * Ojo Android 10+: un servicio en segundo plano no puede iniciar activities
 * libremente; por eso el intent lleva `FLAG_ACTIVITY_NEW_TASK`. Si en el
 * teléfono real el sistema lo bloquea igual (BAL), el fallback es dibujar un
 * overlay con `WindowManager` (permiso ya pedido en el onboarding).
 */
class BlockAccessibilityService : AccessibilityService() {
    private val blockingShown = AtomicBoolean(false)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val foregroundPackage = event.packageName?.toString() ?: return
        Log.d(TAG, "Foreground: $foregroundPackage")

        val container = (application as? AppBlockerApplication)?.container ?: return
        val launcherPackage = resolveLauncherPackage()

        if (!BlockPolicy.shouldBlock(
                foregroundPackage = foregroundPackage,
                ownPackage = packageName,
                launcherPackage = launcherPackage,
                blockedPackages = container.blockedPackagesState.value,
            )
        ) {
            // Al salir de una app bloqueada a otra permitida, se puede volver a bloquear.
            if (foregroundPackage != packageName) blockingShown.set(false)
            return
        }

        showBlockScreen(blockedPackage = foregroundPackage)
    }

    private fun showBlockScreen(blockedPackage: String) {
        if (!blockingShown.compareAndSet(false, true)) return

        val intent = Intent(applicationContext, BlockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(BlockActivity.EXTRA_BLOCKED_PACKAGE, blockedPackage)
        }
        try {
            startActivity(intent)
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

    override fun onInterrupt() {
        // Sin trabajo posterior: el sistema puede pedirnos cortar eventos.
    }

    override fun onDestroy() {
        blockingShown.set(false)
        super.onDestroy()
    }

    private companion object {
        const val TAG = "BlockAccessibility"
    }
}
