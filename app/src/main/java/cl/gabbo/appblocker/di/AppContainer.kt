package cl.gabbo.appblocker.di

import android.content.Context
import cl.gabbo.appblocker.data.AppDatabase
import cl.gabbo.appblocker.data.BlockedAppsRepository
import cl.gabbo.appblocker.data.DailyLimitsRepository
import cl.gabbo.appblocker.data.PermissionChecker
import cl.gabbo.appblocker.data.UsageRepository
import cl.gabbo.appblocker.data.UsageStatsSource
import cl.gabbo.appblocker.service.DailyLimitPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Inyección manual de dependencias (versión simplificada del MVP, sin Hilt).
 * Mantiene en memoria la lista de apps bloqueadas, los límites y el uso de hoy
 * para que los servicios trabajen sin leer almacenamiento en cada evento.
 */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val blockedAppsRepository: BlockedAppsRepository = BlockedAppsRepository(appContext)
    val dailyLimitsRepository: DailyLimitsRepository = DailyLimitsRepository(appContext)

    private val database: AppDatabase = AppDatabase.getInstance(appContext)
    private val usageRepository: UsageRepository = UsageRepository(
        usageStatsSource = UsageStatsSource(appContext),
        dailyUsageDao = database.dailyUsageDao(),
    )

    private val _blockedPackages = MutableStateFlow<Set<String>>(emptySet())
    val blockedPackagesState: StateFlow<Set<String>> = _blockedPackages.asStateFlow()

    private val _dailyLimits = MutableStateFlow<Map<String, Int>>(emptyMap())
    val dailyLimitsState: StateFlow<Map<String, Int>> = _dailyLimits.asStateFlow()

    private val _usageToday = MutableStateFlow<Map<String, Long>>(emptyMap())
    val usageTodayState: StateFlow<Map<String, Long>> = _usageToday.asStateFlow()

    private val refreshMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val totalUsageTodaySeconds: StateFlow<Long> = _usageToday
        .map { usage -> usage.values.sum() }
        .stateIn(scope, SharingStarted.Eagerly, 0L)

    val limitExhaustedPackages: StateFlow<Set<String>> = combine(
        _dailyLimits,
        _usageToday,
    ) { limits, usage ->
        limits
            .filter { (packageName, minutes) ->
                DailyLimitPolicy.isExceeded(usage[packageName] ?: 0L, minutes)
            }
            .keys
            .toSet()
    }.stateIn(scope, SharingStarted.Eagerly, emptySet())

    fun start() {
        scope.launch {
            blockedAppsRepository.blockedPackages.collect { packages ->
                _blockedPackages.value = packages
            }
        }
        scope.launch {
            dailyLimitsRepository.dailyLimits.collect { limits ->
                _dailyLimits.value = limits
            }
        }
        if (PermissionChecker.hasUsageAccess(appContext)) {
            scope.launch { refreshUsage() }
        }
    }

    suspend fun refreshUsage(): Map<String, Long> {
        if (!PermissionChecker.hasUsageAccess(appContext)) return emptyMap()
        return refreshMutex.withLock {
            val usage = usageRepository.refreshTodayUsage()
            _usageToday.value = usage
            usage
        }
    }

    fun requestUsageRefresh() {
        scope.launch { refreshUsage() }
    }
}
