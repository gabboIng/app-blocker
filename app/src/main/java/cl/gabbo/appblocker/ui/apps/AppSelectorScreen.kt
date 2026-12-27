package cl.gabbo.appblocker.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.gabbo.appblocker.data.BlockedAppsRepository
import cl.gabbo.appblocker.data.InstalledAppInfo
import cl.gabbo.appblocker.data.InstalledAppsSource
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Fase 2: lista las apps del cajón y guarda la selección en DataStore.
 * La búsqueda/carga pesada ocurre fuera del hilo principal (ver InstalledAppsSource).
 */
@Composable
fun AppSelectorScreen(
    blockedAppsRepository: BlockedAppsRepository,
    blockedPackages: StateFlow<Set<String>>,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val blocked by blockedPackages.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        apps = InstalledAppsSource(context).loadLaunchableApps()
        isLoading = false
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text(text = "Volver")
            }
            Text(text = "Apps para bloquear")
        }

        if (isLoading) {
            Text(text = "Cargando apps...")
        } else {
            LazyColumn {
                items(apps, key = { it.packageName }) { app ->
                    val isChecked = app.packageName in blocked
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        app.icon?.let { bitmap ->
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .padding(end = 8.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = app.label)
                            Text(text = app.packageName)
                        }
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    blockedAppsRepository.setBlocked(
                                        packageName = app.packageName,
                                        blocked = checked,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
