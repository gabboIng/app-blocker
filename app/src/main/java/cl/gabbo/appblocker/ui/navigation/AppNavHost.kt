package cl.gabbo.appblocker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.gabbo.appblocker.di.AppContainer
import cl.gabbo.appblocker.ui.apps.AppSelectorScreen
import cl.gabbo.appblocker.ui.home.HomeScreen
import cl.gabbo.appblocker.ui.onboarding.OnboardingScreen

private const val ROUTE_ONBOARDING = "onboarding"
private const val ROUTE_HOME = "home"
private const val ROUTE_APP_SELECTOR = "app_selector"

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = ROUTE_ONBOARDING) {
        composable(ROUTE_ONBOARDING) {
            OnboardingScreen(
                onContinue = {
                    navController.navigate(ROUTE_HOME) {
                        popUpTo(ROUTE_ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(ROUTE_HOME) {
            val blockedCount by container.blockedPackagesState
                .collectAsStateWithLifecycle()
            HomeScreen(
                blockedCount = blockedCount.size,
                onOpenSelector = { navController.navigate(ROUTE_APP_SELECTOR) },
                onOpenOnboarding = { navController.navigate(ROUTE_ONBOARDING) },
            )
        }

        composable(ROUTE_APP_SELECTOR) {
            AppSelectorScreen(
                blockedAppsRepository = container.blockedAppsRepository,
                blockedPackages = container.blockedPackagesState,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
