package cl.gabbo.appblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.gabbo.appblocker.ui.theme.AppBlockerTheme

// Fase 0, paso 6: data class de ejemplo (campos, copy() y equals() vienen gratis).
private data class EjemploApp(
    val nombre: String,
    val paquete: String,
    val minutosLimite: Int,
)

private val ejemplosFase0 = listOf(
    EjemploApp("Instagram", "com.instagram.android", 30),
    EjemploApp("YouTube", "com.google.android.youtube", 45),
    EjemploApp("X", "com.twitter.android", 15),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppBlockerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Fase0PracticeScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

// Fase 0, pasos 6-7: Column con data classes + Button que cambia un texto (estado Compose).
@Composable
fun Fase0PracticeScreen(modifier: Modifier = Modifier) {
    var clicks by remember { mutableStateOf(0) }

    Column(modifier = modifier.padding(16.dp)) {
        Text(text = "Fase 0: Kotlin + estado en Compose")
        ejemplosFase0.forEach { app ->
            Text(
                text = "${app.nombre} (${app.paquete}) - límite: ${app.minutosLimite} min"
            )
        }
        Button(onClick = { clicks++ }) {
            Text(text = "Púlsame")
        }
        Text(text = "Pulsaciones: $clicks")
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    AppBlockerTheme {
        Fase0PracticeScreen()
    }
}