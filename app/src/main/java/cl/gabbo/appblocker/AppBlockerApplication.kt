package cl.gabbo.appblocker

import android.app.Application
import cl.gabbo.appblocker.di.AppContainer

/**
 * Equivalente manual y simple a `@HiltAndroidApp` (Hilt quedó diferido al
 * refactor de Fase 6): crea el contenedor una sola vez al arrancar la app.
 */
class AppBlockerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
        container.start()
    }
}
