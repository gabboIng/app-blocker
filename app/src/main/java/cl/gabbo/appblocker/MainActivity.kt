package cl.gabbo.appblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import cl.gabbo.appblocker.data.PermissionChecker
import cl.gabbo.appblocker.service.UsageMonitorService
import cl.gabbo.appblocker.ui.navigation.AppNavHost
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AppBlockerApplication).container
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.dailyLimitsRepository.dailyLimits.collect { limits ->
                    UsageMonitorService.sync(
                        context = this@MainActivity,
                        shouldRun = limits.isNotEmpty() &&
                            PermissionChecker.hasUsageAccess(this@MainActivity),
                    )
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                container.syncScheduleAlarms()
            }
        }
        setContent {
            AppNavHost(container = container)
        }
    }
}
