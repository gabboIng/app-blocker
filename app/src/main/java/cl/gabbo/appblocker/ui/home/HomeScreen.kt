package cl.gabbo.appblocker.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(
    blockedCount: Int,
    onOpenSelector: () -> Unit,
    onOpenOnboarding: () -> Unit,
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "AppBlocker")
        Text(text = "Apps bloqueadas: $blockedCount")
        Button(onClick = onOpenSelector) {
            Text(text = "Seleccionar apps para bloquear")
        }
        Button(onClick = onOpenOnboarding) {
            Text(text = "Revisar permisos")
        }
    }
}
