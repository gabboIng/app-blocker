package cl.gabbo.appblocker.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cl.gabbo.appblocker.R
import cl.gabbo.appblocker.data.InstalledAppInfo
import cl.gabbo.appblocker.data.InstalledAppsSource
import cl.gabbo.appblocker.data.PermissionChecker
import cl.gabbo.appblocker.data.Schedule
import cl.gabbo.appblocker.service.DailyLimitPolicy
import cl.gabbo.appblocker.ui.components.LeafSprig
import cl.gabbo.appblocker.ui.components.PausaAppIcon
import cl.gabbo.appblocker.ui.components.PausaBottomBar
import cl.gabbo.appblocker.ui.components.PausaCard
import cl.gabbo.appblocker.ui.components.PausaTab
import cl.gabbo.appblocker.ui.theme.PausaColors
import cl.gabbo.appblocker.util.ScheduleFormat
import cl.gabbo.appblocker.util.formatLimitMinutes
import cl.gabbo.appblocker.util.formatUsageDuration

@Composable
fun HomeScreen(
    blockedPackages: Set<String>,
    dailyLimits: Map<String, Int>,
    schedules: List<Schedule>,
    usageToday: Map<String, Long>,
    totalUsageTodaySeconds: Long,
    onOpenSelector: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenStats: () -> Unit,
    onRefreshUsage: () -> Unit,
) {
    val context = LocalContext.current
    var permissionStatuses by remember { mutableStateOf(PermissionChecker.statuses(context)) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }

    val refreshPermissions = remember(context) {
        { permissionStatuses = PermissionChecker.statuses(context) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
                onRefreshUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        onRefreshUsage()
        installedApps = InstalledAppsSource(context).loadLaunchableApps()
    }

    val permissionsOk = permissionStatuses.all { it.granted }
    val schedulesByPackage = remember(schedules) {
        schedules.groupBy { it.packageName }
    }
    val ruledPackages = blockedPackages + dailyLimits.keys + schedulesByPackage.keys
    val hasRules = ruledPackages.isNotEmpty()
    val blockedApps = installedApps.filter { it.packageName in ruledPackages }
    val displayApps = if (blockedApps.isNotEmpty() || ruledPackages.isEmpty()) {
        blockedApps
    } else {
        ruledPackages.map { packageName ->
            InstalledAppInfo(
                packageName = packageName,
                label = packageName.substringAfterLast('.'),
                icon = null,
            )
        }
    }
    val exhaustedCount = dailyLimits.count { (packageName, minutes) ->
        DailyLimitPolicy.isExceeded(usageToday[packageName] ?: 0L, minutes)
    }

    Scaffold(
        containerColor = PausaColors.Background,
        bottomBar = {
            PausaBottomBar(
                selected = PausaTab.HOME,
                onHome = {},
                onApps = onOpenSelector,
                onStats = onOpenStats,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_pausa_spa),
                    contentDescription = null,
                    tint = PausaColors.Primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pausa",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PausaColors.TextPrimary,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Hola",
                style = MaterialTheme.typography.headlineMedium,
                color = PausaColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Hoy es un buen día para una pequeña pausa.",
                style = MaterialTheme.typography.bodyMedium,
                color = PausaColors.TextSecondary,
            )

            Spacer(modifier = Modifier.height(18.dp))

            ScreenTimeCard(
                totalSeconds = totalUsageTodaySeconds,
                limitsCount = dailyLimits.size,
                schedulesCount = schedules.size,
                exhaustedCount = exhaustedCount,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Tus apps",
                    style = MaterialTheme.typography.titleMedium,
                    color = PausaColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onOpenSelector,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text(
                        text = "Ver todas",
                        style = MaterialTheme.typography.labelMedium,
                        color = PausaColors.Primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!hasRules) {
                BlockedEmptyCard(onOpenSelector = onOpenSelector)
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(displayApps, key = { it.packageName }) { app ->
                        val limitMinutes = dailyLimits[app.packageName]
                        val limitReached = limitMinutes != null &&
                            DailyLimitPolicy.isExceeded(usageToday[app.packageName] ?: 0L, limitMinutes)
                        val appSchedules = schedulesByPackage[app.packageName].orEmpty()
                        val statusText = when {
                            app.packageName in blockedPackages -> "Bloqueo total"
                            limitReached -> "Límite alcanzado"
                            limitMinutes != null -> "Límite ${formatLimitMinutes(limitMinutes)}"
                            appSchedules.size == 1 -> "Horario ${ScheduleFormat.formatRange(appSchedules.first())}"
                            appSchedules.size > 1 -> "${appSchedules.size} horarios"
                            else -> "Bloqueo total"
                        }
                        PausaCard(
                            modifier = Modifier.width(112.dp),
                            contentPadding = PaddingValues(12.dp),
                            shape = RoundedCornerShape(20.dp),
                            shadowElevation = 1.dp,
                        ) {
                            PausaAppIcon(
                                bitmap = app.icon,
                                label = app.label,
                                size = 40.dp,
                                cornerRadius = 11.dp,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = PausaColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (limitReached) PausaColors.Block else PausaColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            ProtectionCard(
                permissionsOk = permissionsOk,
                hasRules = hasRules,
                rulesCount = ruledPackages.size,
                onClick = if (permissionsOk) onOpenSelector else onOpenOnboarding,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickActionCard(
                    title = "Elegir apps",
                    iconRes = R.drawable.ic_pausa_apps,
                    onClick = onOpenSelector,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    title = "Revisar permisos",
                    iconRes = R.drawable.ic_pausa_check_circle,
                    onClick = onOpenOnboarding,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ScreenTimeCard(
    totalSeconds: Long,
    limitsCount: Int,
    schedulesCount: Int,
    exhaustedCount: Int,
) {
    val hasRules = limitsCount > 0 || schedulesCount > 0
    val bannerColor = if (hasRules) PausaColors.Success else PausaColors.Primary
    val bannerBackground = if (hasRules) PausaColors.SuccessSoft else PausaColors.PrimarySoft
    val activeParts = buildList {
        if (limitsCount > 0) {
            add("$limitsCount ${if (limitsCount == 1) "límite diario activo" else "límites diarios activos"}")
        }
        if (schedulesCount > 0) {
            add("$schedulesCount ${if (schedulesCount == 1) "horario activo" else "horarios activos"}")
        }
    }
    val bannerText = when {
        !hasRules -> "Define límites diarios u horarios en el selector de apps."
        exhaustedCount > 0 -> "${activeParts.joinToString(" · ")} · $exhaustedCount ${if (exhaustedCount == 1) "alcanzado" else "alcanzados"} hoy"
        else -> "${activeParts.joinToString(" · ")}."
    }

    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 3.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tiempo en pantalla hoy",
                    style = MaterialTheme.typography.labelMedium,
                    color = PausaColors.TextSecondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatUsageDuration(totalSeconds),
                        style = MaterialTheme.typography.displayMedium,
                        color = PausaColors.TextPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "de uso",
                        style = MaterialTheme.typography.bodySmall,
                        color = PausaColors.TextSecondary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            LeafSprig(
                modifier = Modifier
                    .width(64.dp)
                    .height(104.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(bannerBackground)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_pausa_spa),
                contentDescription = null,
                tint = bannerColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = bannerText,
                style = MaterialTheme.typography.bodySmall,
                color = bannerColor,
            )
        }
    }
}

@Composable
private fun BlockedEmptyCard(onOpenSelector: () -> Unit) {
    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        color = PausaColors.Surface,
        contentPadding = PaddingValues(20.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 1.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(PausaColors.PrimarySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_pausa_lock),
                    contentDescription = null,
                    tint = PausaColors.Primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Aún no tienes reglas activas",
                    style = MaterialTheme.typography.titleMedium,
                    color = PausaColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Elige apps para bloquearlas, ponerles un límite o programar un horario.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PausaColors.TextSecondary,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Elegir apps",
            style = MaterialTheme.typography.labelLarge,
            color = PausaColors.Primary,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenSelector)
                .padding(horizontal = 4.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ProtectionCard(
    permissionsOk: Boolean,
    hasRules: Boolean,
    rulesCount: Int,
    onClick: () -> Unit,
) {
    val active = permissionsOk && hasRules
    val containerColor = when {
        active -> PausaColors.SuccessSoft
        !permissionsOk -> PausaColors.BlockSoft
        else -> PausaColors.PrimarySoft
    }
    val accentColor = when {
        active -> PausaColors.Success
        !permissionsOk -> PausaColors.Block
        else -> PausaColors.Primary
    }
    val title = when {
        active -> "Protección activa"
        !permissionsOk -> "Faltan permisos"
        else -> "Sin reglas configuradas"
    }
    val body = when {
        active -> "$rulesCount ${if (rulesCount == 1) "app con bloqueo, límite u horario" else "apps con bloqueo, límite u horario"}."
        !permissionsOk -> "Concede los permisos para activar el bloqueo."
        else -> "Elige apps o programa un horario para empezar."
    }

    PausaCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        color = containerColor,
        contentPadding = PaddingValues(16.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 0.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(PausaColors.Surface.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (active) R.drawable.ic_pausa_check_circle else R.drawable.ic_pausa_lock
                    ),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = PausaColors.TextPrimary.copy(alpha = 0.78f),
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_pausa_chevron_right),
                contentDescription = null,
                tint = accentColor,
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PausaCard(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = PausaColors.Surface,
        contentPadding = PaddingValues(14.dp),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 1.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = PausaColors.Primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = PausaColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
