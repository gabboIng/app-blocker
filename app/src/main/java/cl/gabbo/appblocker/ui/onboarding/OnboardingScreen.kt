package cl.gabbo.appblocker.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cl.gabbo.appblocker.R
import cl.gabbo.appblocker.data.PermissionChecker
import cl.gabbo.appblocker.data.PermissionUiItem
import cl.gabbo.appblocker.ui.components.MountainIllustration
import cl.gabbo.appblocker.ui.components.PausaCard
import cl.gabbo.appblocker.ui.components.PausaChip
import cl.gabbo.appblocker.ui.components.PausaDotsIndicator
import cl.gabbo.appblocker.ui.components.PausaPrimaryButton
import cl.gabbo.appblocker.ui.theme.PausaColors

/**
 * Fase 1: portada de bienvenida y checklist de los 4 permisos con su estado real.
 * Al volver de Ajustes (`ON_RESUME`) se re-chequea todo: el estado no se lee una sola vez.
 */
@Composable
fun OnboardingScreen(
    onContinue: () -> Unit,
    startInPermissions: Boolean = false,
    onCloseFromPermissions: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var showPermissions by rememberSaveable { mutableStateOf(startInPermissions) }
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

    if (showPermissions) {
        PermissionsContent(
            statuses = statuses,
            onBack = {
                if (startInPermissions && onCloseFromPermissions != null) {
                    onCloseFromPermissions()
                } else {
                    showPermissions = false
                }
            },
            onGrantClick = { item ->
                if (item.id == PermissionChecker.ID_NOTIFICATIONS &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startActivity(settingsIntentFor(context, item.id))
                }
            },
            onContinue = onContinue,
        )
    } else {
        IntroContent(onStart = { showPermissions = true })
    }
}

@Composable
private fun IntroContent(onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PausaColors.Background),
    ) {
        MountainIllustration(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.08f),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.92f)
                .padding(horizontal = 28.dp)
                .navigationBarsPadding()
                .padding(top = 24.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Tu tiempo,\nde vuelta.",
                    style = MaterialTheme.typography.displayLarge,
                    color = PausaColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Menos distracciones,\nmás momentos que importan.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PausaColors.TextSecondary,
                )
            }

            Column {
                PausaDotsIndicator(
                    count = 2,
                    selectedIndex = 0,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(modifier = Modifier.height(20.dp))
                PausaPrimaryButton(
                    text = "Comenzar",
                    onClick = onStart,
                )
            }
        }
    }
}

@Composable
private fun PermissionsContent(
    statuses: List<PermissionUiItem>,
    onBack: () -> Unit,
    onGrantClick: (PermissionUiItem) -> Unit,
    onContinue: () -> Unit,
) {
    val grantedCount = statuses.count { it.granted }
    val allGranted = statuses.all { it.granted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PausaColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_pausa_arrow_back),
                    contentDescription = "Volver",
                    tint = PausaColors.TextPrimary,
                )
            }
            Text(
                text = "Permisos",
                style = MaterialTheme.typography.headlineMedium,
                color = PausaColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            PausaChip(
                text = "$grantedCount de ${statuses.size}",
                background = PausaColors.PrimarySoft,
                contentColor = PausaColors.Primary,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Para bloquear apps, Pausa necesita estos permisos del sistema. " +
                    "Concédelos desde sus ajustes correspondientes.",
                style = MaterialTheme.typography.bodyMedium,
                color = PausaColors.TextSecondary,
                modifier = Modifier.padding(bottom = 4.dp),
            )

            statuses.forEach { item ->
                PermissionCard(
                    item = item,
                    onAction = { onGrantClick(item) },
                )
            }

            Text(
                text = "En Android 13 o superior, si instalaste la app fuera de Google Play, " +
                    "activa «Permitir ajustes restringidos» en Información de la app antes de " +
                    "habilitar Accesibilidad.",
                style = MaterialTheme.typography.bodySmall,
                color = PausaColors.TextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            if (!allGranted) {
                Text(
                    text = "Pendientes: " +
                        statuses.filter { !it.granted }.joinToString { it.title },
                    style = MaterialTheme.typography.bodySmall,
                    color = PausaColors.Block,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            PausaPrimaryButton(
                text = "Continuar",
                onClick = onContinue,
                enabled = allGranted,
            )
        }
    }
}

@Composable
private fun PermissionCard(
    item: PermissionUiItem,
    onAction: () -> Unit,
) {
    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 1.dp,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PausaColors.PrimarySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(permissionIcon(item.id)),
                    contentDescription = null,
                    tint = PausaColors.Primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PausaColors.TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    PausaChip(
                        text = if (item.granted) "Concedido" else "Pendiente",
                        background = if (item.granted) PausaColors.SuccessSoft else PausaColors.BlockSoft,
                        contentColor = if (item.granted) PausaColors.Success else PausaColors.Block,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = PausaColors.TextSecondary,
                )
                if (!item.granted) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onAction,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PausaColors.Primary,
                            contentColor = PausaColors.OnPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            text = if (item.id == PermissionChecker.ID_NOTIFICATIONS) {
                                "Permitir"
                            } else {
                                "Abrir ajustes"
                            },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@DrawableRes
private fun permissionIcon(permissionId: String): Int = when (permissionId) {
    PermissionChecker.ID_USAGE_ACCESS -> R.drawable.ic_pausa_bar_chart
    PermissionChecker.ID_ACCESSIBILITY -> R.drawable.ic_pausa_accessibility
    PermissionChecker.ID_OVERLAY -> R.drawable.ic_pausa_layers
    else -> R.drawable.ic_pausa_notifications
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
