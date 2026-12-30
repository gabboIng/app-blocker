package cl.gabbo.appblocker.ui.apps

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.gabbo.appblocker.R
import cl.gabbo.appblocker.data.BlockedAppsRepository
import cl.gabbo.appblocker.data.DailyLimitsRepository
import cl.gabbo.appblocker.data.InstalledAppInfo
import cl.gabbo.appblocker.data.InstalledAppsSource
import cl.gabbo.appblocker.data.Schedule
import cl.gabbo.appblocker.data.ScheduleRepository
import cl.gabbo.appblocker.service.DailyLimitPolicy
import cl.gabbo.appblocker.ui.components.PausaAppIcon
import cl.gabbo.appblocker.ui.components.PausaBottomBar
import cl.gabbo.appblocker.ui.components.PausaFilterChip
import cl.gabbo.appblocker.ui.components.PausaSwitch
import cl.gabbo.appblocker.ui.components.PausaTab
import cl.gabbo.appblocker.util.ScheduleFormat
import cl.gabbo.appblocker.util.formatLimitMinutes
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private enum class AppFilter { ALL, BLOCKED, UNBLOCKED }

/**
 * Fase 2: lista las apps del cajón y guarda la selección en DataStore.
 * La búsqueda/carga pesada ocurre fuera del hilo principal (ver InstalledAppsSource).
 */
@Composable
fun AppSelectorScreen(
    blockedAppsRepository: BlockedAppsRepository,
    blockedPackages: StateFlow<Set<String>>,
    dailyLimitsRepository: DailyLimitsRepository,
    dailyLimits: StateFlow<Map<String, Int>>,
    scheduleRepository: ScheduleRepository,
    schedules: StateFlow<List<Schedule>>,
    usageToday: StateFlow<Map<String, Long>>,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onStats: () -> Unit,
) {
    val context = LocalContext.current
    val blocked by blockedPackages.collectAsStateWithLifecycle()
    val limits by dailyLimits.collectAsStateWithLifecycle()
    val allSchedules by schedules.collectAsStateWithLifecycle()
    val usage by usageToday.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    var editingLimitApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var editingScheduleApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    val schedulesByPackage = remember(allSchedules) {
        allSchedules.groupBy { it.packageName }
    }

    LaunchedEffect(Unit) {
        apps = InstalledAppsSource(context).loadLaunchableApps()
        isLoading = false
    }

    val filteredApps = apps.filter { app ->
        val matchesQuery = query.isBlank() ||
            app.label.contains(query, ignoreCase = true) ||
            app.packageName.contains(query, ignoreCase = true)
        val matchesFilter = when (filter) {
            AppFilter.ALL -> true
            AppFilter.BLOCKED -> app.packageName in blocked
            AppFilter.UNBLOCKED -> app.packageName !in blocked
        }
        matchesQuery && matchesFilter
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            PausaBottomBar(
                selected = PausaTab.APPS,
                onHome = onHome,
                onApps = {},
                onStats = onStats,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Aplicaciones",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Elige qué apps quieres bloquear. Puedes cambiarlo cuando quieras.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Buscar aplicaciones…",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_pausa_search),
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_pausa_close),
                                    contentDescription = "Limpiar búsqueda",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PausaFilterChip(
                        text = "Todas",
                        selected = filter == AppFilter.ALL,
                        onClick = { filter = AppFilter.ALL },
                    )
                    PausaFilterChip(
                        text = "Bloqueadas",
                        selected = filter == AppFilter.BLOCKED,
                        onClick = { filter = AppFilter.BLOCKED },
                    )
                    PausaFilterChip(
                        text = "Sin bloqueo",
                        selected = filter == AppFilter.UNBLOCKED,
                        onClick = { filter = AppFilter.UNBLOCKED },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.width(32.dp).height(32.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Cargando apps…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                apps.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No se encontraron apps instaladas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                filteredApps.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                query.isNotBlank() -> "No encontramos apps con ese nombre."
                                filter == AppFilter.BLOCKED -> "Todavía no bloqueas ninguna app."
                                else -> "No hay apps en este filtro."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 20.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val isBlocked = app.packageName in blocked
                            val limitMinutes = limits[app.packageName]
                            val appSchedules = schedulesByPackage[app.packageName].orEmpty()
                            val usedSeconds = usage[app.packageName] ?: 0L
                            AppRow(
                                app = app,
                                isBlocked = isBlocked,
                                limitMinutes = limitMinutes,
                                usedSeconds = usedSeconds,
                                schedules = appSchedules,
                                onToggle = { checked ->
                                    scope.launch {
                                        blockedAppsRepository.setBlocked(
                                            packageName = app.packageName,
                                            blocked = checked,
                                        )
                                    }
                                },
                                onEditLimit = { editingLimitApp = app },
                                onEditSchedule = { editingScheduleApp = app },
                            )
                        }
                    }
                }
            }
        }
    }

    editingLimitApp?.let { app ->
        DailyLimitSheet(
            app = app,
            currentLimitMinutes = limits[app.packageName],
            usedSeconds = usage[app.packageName] ?: 0L,
            onDismiss = { editingLimitApp = null },
            onSelectLimit = { minutes ->
                scope.launch {
                    dailyLimitsRepository.setLimit(app.packageName, minutes)
                    editingLimitApp = null
                }
            },
        )
    }

    editingScheduleApp?.let { app ->
        ScheduleSheet(
            app = app,
            schedules = schedulesByPackage[app.packageName].orEmpty(),
            onDismiss = { editingScheduleApp = null },
            onAddSchedule = { start, end, days ->
                scope.launch {
                    scheduleRepository.addSchedule(
                        packageName = app.packageName,
                        start = start,
                        end = end,
                        days = days,
                    )
                }
            },
            onUpdateSchedule = { schedule ->
                scope.launch { scheduleRepository.updateSchedule(schedule) }
            },
            onDeleteSchedule = { id ->
                scope.launch { scheduleRepository.deleteSchedule(id) }
            },
        )
    }
}

@Composable
private fun AppRow(
    app: InstalledAppInfo,
    isBlocked: Boolean,
    limitMinutes: Int?,
    usedSeconds: Long,
    schedules: List<Schedule>,
    onToggle: (Boolean) -> Unit,
    onEditLimit: () -> Unit,
    onEditSchedule: () -> Unit,
) {
    val limitReached = DailyLimitPolicy.isExceeded(usedSeconds, limitMinutes)
    val limitColor = when {
        limitReached -> MaterialTheme.colorScheme.error
        limitMinutes != null -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val limitLabel = when {
        limitMinutes == null -> "Definir límite diario"
        limitReached -> "Límite diario: ${formatLimitMinutes(limitMinutes)} · alcanzado"
        else -> "Límite diario: ${formatLimitMinutes(limitMinutes)}"
    }
    val scheduleLabel = when (schedules.size) {
        0 -> "Programar horario"
        1 -> "Horario: ${ScheduleFormat.formatSummary(schedules.first())}"
        else -> "${schedules.size} horarios programados"
    }
    val scheduleColor = if (schedules.isEmpty()) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggle(!isBlocked) }
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PausaAppIcon(
            bitmap = app.icon,
            label = app.label,
            size = 44.dp,
            cornerRadius = 12.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isBlocked) "Bloqueo total" else "Sin bloqueo",
                style = MaterialTheme.typography.bodySmall,
                color = if (isBlocked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditLimit)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_pausa_timer),
                    contentDescription = null,
                    tint = limitColor,
                    modifier = Modifier.width(14.dp).height(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = limitLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = limitColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditSchedule)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_pausa_schedule),
                    contentDescription = null,
                    tint = scheduleColor,
                    modifier = Modifier.width(14.dp).height(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = scheduleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheduleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        PausaSwitch(
            checked = isBlocked,
            onCheckedChange = onToggle,
        )
    }
}
