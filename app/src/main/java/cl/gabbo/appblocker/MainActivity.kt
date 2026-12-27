package cl.gabbo.appblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.gabbo.appblocker.ui.navigation.AppNavHost
import cl.gabbo.appblocker.ui.theme.AppBlockerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AppBlockerApplication).container
        setContent {
            AppBlockerTheme {
                AppNavHost(container = container)
            }
        }
    }
}
