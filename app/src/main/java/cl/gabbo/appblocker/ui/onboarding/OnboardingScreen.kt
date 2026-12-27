package cl.gabbo.appblocker.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cl.gabbo.appblocker.data.PermissionChecker
import cl.gabbo.appblocker.data.PermissionUiItem

/**
 * Fase 1: lista los 4 permisos con su estado real y guía a Ajustes.
 * Al volver de Ajustes (`ON_RESUME`) re-chequea todo: el estado no se lee una sola vez.
 */
@Composable
fun OnboardingScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    var statuses by remember { mutableStateOf(PermissionChecker.statuses(context)) }

    val refresh = remember(context) {
        { statuses = PermissionChecker.statuses(context) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refresh()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Text(text = "Bienvenido a AppBlocker")
        Text(
            text = "Para bloquear apps, Android exige conceder estos permisos " +
                "a mano en los Ajustes del sistema:",
        )

        statuses.forEach { item ->
            PermissionRow(
                item = item,
                onAction = {
                    if (item.id == PermissionChecker.ID_NOTIFICATIONS &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.startActivity(settingsIntentFor(context, item.id))
                    }
                },
            )
        }

        Button(
            onClick = onContinue,
            enabled = statuses.all { it.granted },
        ) {
            Text(text = "Continuar")
        }

        if (statuses.any { !it.granted }) {
            Text(
                text = "Concede los permisos pendientes: " +
                    statuses.filter { !it.granted }.joinToString { it.title },
            )
        }
    }
}

@Composable
private fun PermissionRow(item: PermissionUiItem, onAction: () -> Unit) {
    Row(modifier = Modifier.padding(vertical = 8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "${item.title}: ${if (item.granted) "Concedido" else "Pendiente"}")
            Text(text = item.explanation)
        }
        if (!item.granted) {
            Button(onClick = onAction) {
                Text(
                    text = if (item.id == PermissionChecker.ID_NOTIFICATIONS) {
                        "Permitir"
                    } else {
                        "Abrir ajustes"
                    },
                )
            }
        }
    }
}

private fun settingsIntentFor(context: Context, permissionId: String): Intent = when (permissionId) {
    PermissionChecker.ID_USAGE_ACCESS ->
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    PermissionChecker.ID_ACCESSIBILITY ->
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    PermissionChecker.ID_OVERLAY ->
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }

    else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
}
