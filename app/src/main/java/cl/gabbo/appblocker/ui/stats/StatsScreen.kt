package cl.gabbo.appblocker.ui.stats

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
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
import cl.gabbo.appblocker.ui.components.LeafSprig
import cl.gabbo.appblocker.ui.components.PausaAppIcon
import cl.gabbo.appblocker.ui.components.PausaBottomBar
import cl.gabbo.appblocker.ui.components.PausaCard
import cl.gabbo.appblocker.ui.components.PausaChip
import cl.gabbo.appblocker.ui.components.PausaTab
import cl.gabbo.appblocker.ui.theme.AppBlockerTheme
import cl.gabbo.appblocker.ui.theme.PausaColors
import cl.gabbo.appblocker.util.formatBlockReason
import cl.gabbo.appblocker.util.formatUsageDuration
import cl.gabbo.appblocker.util.formatWeekdayShort
import java.time.LocalDate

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
                text = "Tiempo de pantalla, apps y pausas de los últimos 7 días.",
                style = MaterialTheme.typography.bodyMedium,
                color = PausaColors.TextSecondary,
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (!hasUsageAccess) {
                UsageAccessWarningCard(onOpenPermissions = onOpenPermissions)
                Spacer(modifier = Modifier.height(16.dp))
            }

            when (uiState) {
                is StatsUiState.Loading -> StatsLoadingSkeleton()

                is StatsUiState.Error -> StatsErrorCard(message = uiState.message)

                is StatsUiState.Success -> StatsContent(
                    data = uiState.data,
                    appsByPackage = appsByPackage,
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun StatsContent(
    data: StatsData,
    appsByPackage: Map<String, InstalledAppInfo>,
) {
    val weekTotalSeconds = data.weekUsage.sumOf { it.seconds }

    TodayHeroSheet(
        todaySeconds = data.todaySeconds,
        weekTotalSeconds = weekTotalSeconds,
        weekUsage = data.weekUsage,
    )

    Spacer(modifier = Modifier.height(26.dp))

    TopAppsSection(
        topApps = data.topApps,
        appsByPackage = appsByPackage,
    )

    Spacer(modifier = Modifier.height(24.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(PausaColors.Outline),
    )
    Spacer(modifier = Modifier.height(24.dp))

    PausesSection(
        weekPauseCount = data.weekBlockCount,
        blockDays = data.blockDays,
        blockReasons = data.blockReasons,
    )
}

@Composable
private fun TodayHeroSheet(
    todaySeconds: Long,
    weekTotalSeconds: Long,
    weekUsage: List<DayUsage>,
) {
    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp),
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 3.dp,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatUsageDuration(todaySeconds),
                        style = MaterialTheme.typography.displayLarge,
                        color = PausaColors.TextPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "en pantalla hoy",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PausaColors.TextSecondary,
                        modifier = Modifier.padding(bottom = 7.dp),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Esta semana: ${formatUsageDuration(weekTotalSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PausaColors.TextSecondary,
                )
            }
            LeafSprig(
                modifier = Modifier
                    .width(54.dp)
                    .height(88.dp),
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Últimos 7 días",
                style = MaterialTheme.typography.titleMedium,
                color = PausaColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Hoy ${formatUsageDuration(todaySeconds)}",
                style = MaterialTheme.typography.labelMedium,
                color = PausaColors.Primary,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        WeeklyUsageChart(weekUsage = weekUsage)
    }
}

@Composable
private fun WeeklyUsageChart(weekUsage: List<DayUsage>) {
    val maxSeconds = weekUsage.maxOfOrNull { it.seconds } ?: 0L
    val progress = remember(weekUsage) { Animatable(0f) }

    LaunchedEffect(weekUsage) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        )
    }

    val chartDescription = weekUsage.joinToString(separator = ", ") { day ->
        "${formatWeekdayShort(day.date.dayOfWeek)} ${formatUsageDuration(day.seconds)}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = "Uso por día: $chartDescription" },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        weekUsage.forEachIndexed { index, day ->
            val highlighted = index == weekUsage.lastIndex
            val fraction = if (maxSeconds <= 0L || day.seconds <= 0L) {
                0f
            } else {
                (day.seconds.toFloat() / maxSeconds.toFloat()).coerceIn(0f, 1f)
            }
            val animatedHeight = if (day.seconds <= 0L) {
                4.dp
            } else {
                (BAR_MAX_HEIGHT * fraction * progress.value).coerceAtLeast(6.dp)
            }
            val barColor = when {
                highlighted -> PausaColors.Primary
                day.seconds > 0L -> PausaColors.Primary.copy(alpha = 0.28f)
                else -> PausaColors.Outline
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BAR_MAX_HEIGHT),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(animatedHeight)
                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(barColor),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = formatWeekdayShort(day.date.dayOfWeek),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (highlighted) PausaColors.TextPrimary else PausaColors.TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TopAppsSection(
    topApps: List<AppUsage>,
    appsByPackage: Map<String, InstalledAppInfo>,
) {
    Text(
        text = "Tus apps esta semana",
        style = MaterialTheme.typography.headlineSmall,
        color = PausaColors.TextPrimary,
    )

    if (topApps.isEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Aún no hay uso registrado esta semana. Cuando empieces a usarlas, aparecerán aquí.",
            style = MaterialTheme.typography.bodyMedium,
            color = PausaColors.TextSecondary,
        )
        return
    }

    val maxSeconds = topApps.maxOf { it.seconds }.coerceAtLeast(1L)
    Spacer(modifier = Modifier.height(10.dp))
    Column {
        topApps.forEachIndexed { index, app ->
            val info = appsByPackage[app.packageName]
            val label = info?.label ?: app.packageName.substringAfterLast('.')
            val fraction = (app.seconds.toFloat() / maxSeconds.toFloat()).coerceIn(0f, 1f)
            RankedAppRow(
                rank = index + 1,
                label = label,
                icon = info?.icon,
                seconds = app.seconds,
                fraction = fraction,
            )
        }
    }
}

@Composable
private fun RankedAppRow(
    rank: Int,
    label: String,
    icon: Bitmap?,
    seconds: Long,
    fraction: Float,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rank.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = PausaColors.Primary,
            modifier = Modifier.width(24.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        PausaAppIcon(
            bitmap = icon,
            label = label,
            size = 40.dp,
            cornerRadius = 11.dp,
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
            Spacer(modifier = Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(PausaColors.SurfaceMuted),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(PausaColors.Primary),
                )
            }
        }
    }
}

@Composable
private fun PausesSection(
    weekPauseCount: Int,
    blockDays: List<BlockDayCount>,
    blockReasons: List<BlockReasonCount>,
) {
    val todayPauses = blockDays.lastOrNull()?.count ?: 0

    Text(
        text = "Pausas esta semana",
        style = MaterialTheme.typography.headlineSmall,
        color = PausaColors.TextPrimary,
    )
    Spacer(modifier = Modifier.height(8.dp))

    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = weekPauseCount.toString(),
            style = MaterialTheme.typography.displayLarge,
            color = PausaColors.TextPrimary,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "pausas que te ayudamos a tomar",
            style = MaterialTheme.typography.bodyMedium,
            color = PausaColors.TextSecondary,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = when (todayPauses) {
            0 -> "Hoy no hubo pausas"
            1 -> "Hoy, 1 pausa"
            else -> "Hoy, $todayPauses pausas"
        },
        style = MaterialTheme.typography.bodySmall,
        color = PausaColors.TextSecondary,
    )

    if (weekPauseCount <= 0) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Sin pausas esta semana. Tus reglas no tuvieron que intervenir.",
            style = MaterialTheme.typography.bodyMedium,
            color = PausaColors.Success,
        )
        return
    }

    Spacer(modifier = Modifier.height(18.dp))
    PauseDayDots(blockDays = blockDays)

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
}

@Composable
private fun PauseDayDots(blockDays: List<BlockDayCount>) {
    val maxCount = blockDays.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    val description = blockDays.joinToString(separator = ", ") { day ->
        val count = day.count
        val label = if (count == 1) "1 pausa" else "$count pausas"
        "${formatWeekdayShort(day.date.dayOfWeek)} $label"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = "Pausas por día: $description" },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        blockDays.forEachIndexed { index, day ->
            val highlighted = index == blockDays.lastIndex
            val fraction = (day.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
            val dotSize = if (day.count <= 0) {
                6.dp
            } else {
                (8f + 10f * fraction).dp
            }
            val dotColor = when {
                day.count <= 0 -> PausaColors.Outline
                highlighted -> PausaColors.Success
                else -> PausaColors.Success.copy(alpha = 0.38f)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.height(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatWeekdayShort(day.date.dayOfWeek),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (highlighted) PausaColors.TextPrimary else PausaColors.TextSecondary,
                    maxLines = 1,
                )
            }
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
            text = if (reasonCount.count == 1) "1 pausa" else "${reasonCount.count} pausas",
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
private fun StatsLoadingSkeleton() {
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = "Cargando estadísticas" },
    ) {
        PausaCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(24.dp),
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 3.dp,
        ) {
            PlaceholderBlock(modifier = Modifier.fillMaxWidth(0.6f).height(40.dp))
            Spacer(modifier = Modifier.height(18.dp))
            PlaceholderBlock(modifier = Modifier.fillMaxWidth().height(128.dp))
        }
        Spacer(modifier = Modifier.height(26.dp))
        PlaceholderBlock(modifier = Modifier.fillMaxWidth(0.55f).height(22.dp))
        Spacer(modifier = Modifier.height(16.dp))
        repeat(3) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlaceholderBlock(modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    PlaceholderBlock(modifier = Modifier.fillMaxWidth(0.55f).height(14.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    PlaceholderBlock(modifier = Modifier.fillMaxWidth().height(5.dp))
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun PlaceholderBlock(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(PausaColors.SurfaceMuted),
    )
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
                    text = "Sin este permiso no podemos medir tu tiempo de pantalla. Toca para revisarlo.",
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
private fun StatsErrorCard(message: String?) {
    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        color = PausaColors.BlockSoft,
        contentPadding = PaddingValues(20.dp),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 0.dp,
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
                color = PausaColors.TextPrimary.copy(alpha = 0.78f),
            )
        }
    }
}

private val BAR_MAX_HEIGHT: Dp = 128.dp

@Preview(showBackground = true, backgroundColor = 0xFFF7F5F0, widthDp = 390, heightDp = 1100)
@Composable
private fun StatsContentPreview() {
    AppBlockerTheme(darkTheme = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PausaColors.Background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            StatsContent(
                data = previewStatsData(),
                appsByPackage = emptyMap(),
            )
        }
    }
}

private fun previewStatsData(): StatsData {
    val today = LocalDate.of(2026, 3, 2)
    val secondsByDay = listOf(3600L, 5400L, 1500L, 7200L, 2700L, 6600L, 4500L)
    return StatsData(
        todaySeconds = 4500L,
        weekUsage = secondsByDay.mapIndexed { index, seconds ->
            DayUsage(date = today.minusDays((6 - index).toLong()), seconds = seconds)
        },
        topApps = listOf(
            AppUsage(packageName = "com.instagram.android", seconds = 5400L),
            AppUsage(packageName = "com.zhiliaoapp.musically", seconds = 3600L),
            AppUsage(packageName = "com.google.android.youtube", seconds = 2400L),
            AppUsage(packageName = "com.whatsapp", seconds = 1200L),
        ),
        weekBlockCount = 14,
        blockDays = listOf(1, 2, 0, 3, 1, 4, 3).mapIndexed { index, count ->
            BlockDayCount(date = today.minusDays((6 - index).toLong()), count = count)
        },
        blockReasons = listOf(
            BlockReasonCount(BlockReason.MANUAL, 6),
            BlockReasonCount(BlockReason.DAILY_LIMIT, 5),
            BlockReasonCount(BlockReason.SCHEDULE, 3),
        ),
    )
}
