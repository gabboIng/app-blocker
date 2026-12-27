package cl.gabbo.appblocker.ui.block

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.gabbo.appblocker.ui.theme.AppBlockerTheme

/**
 * Pantalla completa sobre la app bloqueada. El botón atrás sale al inicio a
 * propósito: volver con atrás reabriría la app bloqueada en un bucle.
 */
class BlockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val blockedPackage = intent.getStringExtra(EXTRA_BLOCKED_PACKAGE)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = goHome()
            },
        )

        setContent {
            AppBlockerTheme {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "App bloqueada")
                    if (blockedPackage != null) {
                        Text(text = "Esta app está en tu lista de bloqueadas: $blockedPackage")
                    }
                    Button(onClick = { goHome() }) {
                        Text(text = "Salir al inicio")
                    }
                }
            }
        }
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "blocked_package"
    }
}
