package cl.gabbo.appblocker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cl.gabbo.appblocker.di.AppContainer
import cl.gabbo.appblocker.ui.apps.AppSelectorScreen
import cl.gabbo.appblocker.ui.home.HomeScreen
import cl.gabbo.appblocker.ui.onboarding.OnboardingScreen
import cl.gabbo.appblocker.ui.stats.StatsScreen
import cl.gabbo.appblocker.ui.stats.StatsViewModel
import cl.gabbo.appblocker.ui.theme.AppBlockerTheme

private const val ROUTE_ONBOARDING = "onboarding"
private const val ROUTE_HOME = "home"
private const val ROUTE_PERMISSIONS = "permissions"
private const val ROUTE_APP_SELECTOR = "app_selector"
private const val ROUTE_STATS = "stats"

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val darkTheme = backStackEntry?.destination?.route == ROUTE_APP_SELECTOR

    val openHome: () -> Unit = {
        navController.navigate(ROUTE_HOME) {
            popUpTo(ROUTE_HOME) { inclusive = true }
            launchSingleTop = true
        }
    }
    val openSelector: () -> Unit = {
        navController.navigate(ROUTE_APP_SELECTOR) {
            launchSingleTop = true
        }
    }
    val openStats: () -> Unit = {
        navController.navigate(ROUTE_STATS) {
            launchSingleTop = true
        }
    }

    AppBlockerTheme(darkTheme = darkTheme) {
        NavHost(navController = navController, startDestination = ROUTE_ONBOARDING) {
            composable(ROUTE_ONBOARDING) {
                OnboardingScreen(
                    onContinue = {
                        navController.navigate(ROUTE_HOME) {
                            popUpTo(ROUTE_ONBOARDING) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(ROUTE_PERMISSIONS) {
                OnboardingScreen(
                    startInPermissions = true,
                    onContinue = { navController.popBackStack() },
                    onCloseFromPermissions = { navController.popBackStack() },
                )
            }

            composable(ROUTE_HOME) {
                val blockedPackages by container.blockedPackagesState
                    .collectAsStateWithLifecycle()
                val dailyLimits by container.dailyLimitsState
                    .collectAsStateWithLifecycle()
                val schedules by container.schedulesState
                    .collectAsStateWithLifecycle()
                val usageToday by container.usageTodayState
                    .collectAsStateWithLifecycle()
                val totalUsageTodaySeconds by container.totalUsageTodaySeconds
                    .collectAsStateWithLifecycle()
                HomeScreen(
                    blockedPackages = blockedPackages,
                    dailyLimits = dailyLimits,
                    schedules = schedules,
                    usageToday = usageToday,
                    totalUsageTodaySeconds = totalUsageTodaySeconds,
                    onOpenSelector = openSelector,
                    onOpenOnboarding = {
                        navController.navigate(ROUTE_PERMISSIONS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenStats = openStats,
                    onRefreshUsage = { container.requestUsageRefresh() },
                )
            }

            composable(ROUTE_APP_SELECTOR) {
                AppSelectorScreen(
                    blockedAppsRepository = container.blockedAppsRepository,
                    blockedPackages = container.blockedPackagesState,
                    dailyLimitsRepository = container.dailyLimitsRepository,
                    dailyLimits = container.dailyLimitsState,
                    scheduleRepository = container.scheduleRepository,
                    schedules = container.schedulesState,
                    usageToday = container.usageTodayState,
                    onBack = { navController.popBackStack() },
                    onHome = openHome,
                    onStats = openStats,
                )
            }

            composable(ROUTE_STATS) {
                val statsViewModel: StatsViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { StatsViewModel(container.statsRepository) }
                    },
                )
                val uiState by statsViewModel.uiState.collectAsStateWithLifecycle()
                StatsScreen(
                    uiState = uiState,
                    onHome = openHome,
                    onApps = openSelector,
                    onRefreshUsage = { container.requestUsageRefresh() },
                    onOpenPermissions = {
                        navController.navigate(ROUTE_PERMISSIONS) {
                            launchSingleTop = true
                        }
                    },
                )
            }
        }
    }
}
