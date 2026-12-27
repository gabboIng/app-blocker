package cl.gabbo.appblocker.di

import android.content.Context
import cl.gabbo.appblocker.data.BlockedAppsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Inyección manual de dependencias (versión simplificada del MVP, sin Hilt).
 * Mantiene en memoria la lista de apps bloqueadas para que el
 * AccessibilityService la consulte sin leer DataStore en cada evento.
 */
class AppContainer(context: Context) {
    val blockedAppsRepository: BlockedAppsRepository =
        BlockedAppsRepository(context.applicationContext)

    private val _blockedPackages = MutableStateFlow<Set<String>>(emptySet())
    val blockedPackagesState: StateFlow<Set<String>> = _blockedPackages.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun start() {
        scope.launch {
            blockedAppsRepository.blockedPackages.collect { packages ->
                _blockedPackages.value = packages
            }
        }
    }
}
