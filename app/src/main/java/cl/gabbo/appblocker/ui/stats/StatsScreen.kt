package cl.gabbo.appblocker.ui.stats

import android.graphics.Bitmap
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cl.gabbo.appblocker.R
import cl.gabbo.appblocker.data.AppUsage
import cl.gabbo.appblocker.data.BlockDayCount
import cl.gabbo.appblocker.data.BlockReasonCount
import cl.gabbo.appblocker.data.DayUsage
import cl.gabbo.appblocker.data.InstalledAppInfo
import cl.gabbo.appblocker.data.InstalledAppsSource
import cl.gabbo.appblocker.data.PermissionChecker
import cl.gabbo.appblocker.service.BlockReason
import cl.gabbo.appblocker.ui.components.PausaAppIcon
import cl.gabbo.appblocker.ui.components.PausaBottomBar
import cl.gabbo.appblocker.ui.components.PausaCard
import cl.gabbo.appblocker.ui.components.PausaChip
import cl.gabbo.appblocker.ui.components.PausaTab
import cl.gabbo.appblocker.ui.theme.PausaColors
import cl.gabbo.appblocker.util.formatBlockReason
import cl.gabbo.appblocker.util.formatUsageDuration
import cl.gabbo.appblocker.util.formatWeekdayShort

@Composable
fun StatsScreen(
    uiState: StatsUiState,
    onHome: () -> Unit,
    onApps: () -> Unit,
    onRefreshUsage: () -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasUsageAccess by remember { mutableStateOf(PermissionChecker.hasUsageAccess(context)) }
    var appsByPackage by remember { mutableStateOf<Map<String, InstalledAppInfo>>(emptyMap()) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = PermissionChecker.hasUsageAccess(context)
                onRefreshUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        onRefreshUsage()
        appsByPackage = InstalledAppsSource(context)
            .loadLaunchableApps()
            .associateBy { it.packageName }
    }

    Scaffold(
        modifier = modifier,
        containerColor = PausaColors.Background,
        bottomBar = {
            PausaBottomBar(
                selected = PausaTab.STATS,
                onHome = onHome,
                onApps = onApps,
                onStats = {},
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
                text = "Estadísticas",
                style = MaterialTheme.typography.headlineMedium,
                color = PausaColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Mira cómo pasas tu tiempo y cuántas pausas te ayudamos a tomar.",
                style = MaterialTheme.typography.bodyMedium,
                color = PausaColors.TextSecondary,
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (!hasUsageAccess) {
                UsageAccessWarningCard(onOpenPermissions = onOpenPermissions)
                Spacer(modifier = Modifier.height(16.dp))
            }

            when (uiState) {
                is StatsUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = PausaColors.Primary)
                    }
                }

                is StatsUiState.Error -> {
                    ErrorCard(message = uiState.message)
                }

                is StatsUiState.Success -> {
                    StatsContent(
                        data = uiState.data,
                        appsByPackage = appsByPackage,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatsContent(
    data: StatsData,
    appsByPackage: Map<String, InstalledAppInfo>,
) {
    val weekTotalSeconds = data.weekUsage.sumOf { it.seconds }

    TodayCard(
        todaySeconds = data.todaySeconds,
        weekTotalSeconds = weekTotalSeconds,
    )

    Spacer(modifier = Modifier.height(16.dp))

    WeekUsageChartCard(weekUsage = data.weekUsage)

    Spacer(modifier = Modifier.height(16.dp))

    TopAppsCard(
        topApps = data.topApps,
        appsByPackage = appsByPackage,
    )

    Spacer(modifier = Modifier.height(16.dp))

    BlocksCard(
        weekBlockCount = data.weekBlockCount,
        blockDays = data.blockDays,
        blockReasons = data.blockReasons,
    )
}

@Composable
private fun TodayCard(
    todaySeconds: Long,
    weekTotalSeconds: Long,
) {
    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 3.dp,
    ) {
        Text(
            text = "Tiempo en pantalla hoy",
            style = MaterialTheme.typography.labelMedium,
            color = PausaColors.TextSecondary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = formatUsageDuration(todaySeconds),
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
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Esta semana: ${formatUsageDuration(weekTotalSeconds)}",
            style = MaterialTheme.typography.bodySmall,
            color = PausaColors.TextSecondary,
        )
    }
}

@Composable
private fun WeekUsageChartCard(weekUsage: List<DayUsage>) {
    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 1.dp,
    ) {
        Text(
            text = "Últimos 7 días",
            style = MaterialTheme.typography.titleMedium,
            color = PausaColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Tiempo de pantalla por día",
            style = MaterialTheme.typography.bodySmall,
            color = PausaColors.TextSecondary,
        )
        Spacer(modifier = Modifier.height(16.dp))
        WeekBarChart(
            labels = weekUsage.map { formatWeekdayShort(it.date.dayOfWeek) },
            values = weekUsage.map { it.seconds },
            highlightLast = true,
            barColor = PausaColors.Primary.copy(alpha = 0.32f),
            highlightColor = PausaColors.Primary,
        )
    }
}

@Composable
private fun TopAppsCard(
    topApps: List<AppUsage>,
    appsByPackage: Map<String, InstalledAppInfo>,
) {
    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 1.dp,
    ) {
        Text(
            text = "Apps más usadas",
            style = MaterialTheme.typography.titleMedium,
            color = PausaColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Esta semana",
            style = MaterialTheme.typography.bodySmall,
            color = PausaColors.TextSecondary,
        )

        if (topApps.isEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Aún no hay uso registrado esta semana.",
                style = MaterialTheme.typography.bodySmall,
                color = PausaColors.TextSecondary,
            )
        } else {
            val maxSeconds = topApps.maxOf { it.seconds }.coerceAtLeast(1L)
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                topApps.forEach { app ->
                    val info = appsByPackage[app.packageName]
                    val label = info?.label ?: app.packageName.substringAfterLast('.')
                    val fraction = (app.seconds.toFloat() / maxSeconds.toFloat()).coerceIn(0f, 1f)
                    AppUsageRow(
                        label = label,
                        icon = info?.icon,
                        seconds = app.seconds,
                        fraction = fraction,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppUsageRow(
    label: String,
    icon: Bitmap?,
    seconds: Long,
    fraction: Float,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PausaAppIcon(
            bitmap = icon,
            label = label,
            size = 38.dp,
            cornerRadius = 10.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = PausaColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatUsageDuration(seconds),
                    style = MaterialTheme.typography.labelMedium,
                    color = PausaColors.TextSecondary,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(PausaColors.SurfaceMuted),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(PausaColors.Primary),
                )
            }
        }
    }
}

@Composable
private fun BlocksCard(
    weekBlockCount: Int,
    blockDays: List<BlockDayCount>,
    blockReasons: List<BlockReasonCount>,
) {
    val todayBlocks = blockDays.lastOrNull()?.count ?: 0

    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 1.dp,
    ) {
        Text(
            text = "Bloqueos",
            style = MaterialTheme.typography.titleMedium,
            color = PausaColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Esta semana",
            style = MaterialTheme.typography.bodySmall,
            color = PausaColors.TextSecondary,
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = weekBlockCount.toString(),
                style = MaterialTheme.typography.displayMedium,
                color = PausaColors.TextPrimary,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (weekBlockCount == 1) "bloqueo en 7 días" else "bloqueos en 7 días",
                style = MaterialTheme.typography.bodySmall,
                color = PausaColors.TextSecondary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Hoy: $todayBlocks ${if (todayBlocks == 1) "bloqueo" else "bloqueos"}",
            style = MaterialTheme.typography.bodySmall,
            color = PausaColors.TextSecondary,
        )

        if (weekBlockCount > 0) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Por día",
                style = MaterialTheme.typography.labelMedium,
                color = PausaColors.TextSecondary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            WeekBarChart(
                labels = blockDays.map { formatWeekdayShort(it.date.dayOfWeek) },
                values = blockDays.map { it.count.toLong() },
                highlightLast = true,
                barColor = PausaColors.Block.copy(alpha = 0.35f),
                highlightColor = PausaColors.Block,
            )

            if (blockReasons.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Por motivo",
                    style = MaterialTheme.typography.labelMedium,
                    color = PausaColors.TextSecondary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    blockReasons.forEach { reasonCount ->
                        ReasonRow(reasonCount = reasonCount)
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Sin bloqueos esta semana. ¡Buen trabajo!",
                style = MaterialTheme.typography.bodySmall,
                color = PausaColors.Success,
            )
        }
    }
}

@Composable
private fun ReasonRow(reasonCount: BlockReasonCount) {
    val (background, contentColor) = reasonColors(reasonCount.reason)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PausaChip(
            text = formatBlockReason(reasonCount.reason),
            background = background,
            contentColor = contentColor,
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "${reasonCount.count} ${if (reasonCount.count == 1) "vez" else "veces"}",
            style = MaterialTheme.typography.labelMedium,
            color = PausaColors.TextPrimary,
        )
    }
}

private fun reasonColors(reason: BlockReason): Pair<Color, Color> = when (reason) {
    BlockReason.MANUAL -> PausaColors.BlockSoft to PausaColors.Block
    BlockReason.DAILY_LIMIT -> PausaColors.PrimarySoft to PausaColors.Primary
    BlockReason.SCHEDULE -> PausaColors.SuccessSoft to PausaColors.Success
}

@Composable
private fun WeekBarChart(
    labels: List<String>,
    values: List<Long>,
    highlightLast: Boolean,
    barColor: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier,
    barMaxHeight: Dp = 92.dp,
) {
    val maxValue = values.maxOrNull() ?: 0L
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        labels.forEachIndexed { index, label ->
            val value = values.getOrElse(index) { 0L }
            val fraction = if (maxValue <= 0L || value <= 0L) {
                0f
            } else {
                (value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
            }
            val barHeight = if (value <= 0L) {
                4.dp
            } else {
                (barMaxHeight * fraction).coerceAtLeast(6.dp)
            }
            val highlighted = highlightLast && index == labels.lastIndex
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barMaxHeight),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (highlighted) highlightColor else barColor),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (highlighted) PausaColors.TextPrimary else PausaColors.TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun UsageAccessWarningCard(onOpenPermissions: () -> Unit) {
    PausaCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenPermissions),
        color = PausaColors.BlockSoft,
        contentPadding = PaddingValues(16.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 0.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_pausa_lock),
                contentDescription = null,
                tint = PausaColors.Block,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Falta Acceso de uso",
                    style = MaterialTheme.typography.titleSmall,
                    color = PausaColors.Block,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Concede el permiso para ver tu tiempo de pantalla real. Toca para revisarlo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PausaColors.TextPrimary.copy(alpha = 0.78f),
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_pausa_chevron_right),
                contentDescription = null,
                tint = PausaColors.Block,
            )
        }
    }
}

@Composable
private fun ErrorCard(message: String?) {
    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 1.dp,
    ) {
        Text(
            text = "No se pudieron cargar las estadísticas",
            style = MaterialTheme.typography.titleMedium,
            color = PausaColors.Block,
        )
        if (!message.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = PausaColors.TextSecondary,
            )
        }
    }
}
