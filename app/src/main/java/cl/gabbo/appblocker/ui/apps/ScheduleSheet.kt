package cl.gabbo.appblocker.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cl.gabbo.appblocker.R
import cl.gabbo.appblocker.data.InstalledAppInfo
import cl.gabbo.appblocker.data.PermissionChecker
import cl.gabbo.appblocker.data.Schedule
import cl.gabbo.appblocker.ui.components.PausaAppIcon
import cl.gabbo.appblocker.ui.components.PausaCard
import cl.gabbo.appblocker.ui.components.PausaChip
import cl.gabbo.appblocker.ui.components.PausaPrimaryButton
import cl.gabbo.appblocker.util.ScheduleFormat
import java.time.DayOfWeek
import java.time.LocalTime

private enum class TimeField { START, END }

private val ALL_DAYS: Set<DayOfWeek> = DayOfWeek.entries.toSet()
private val WEEKDAYS = setOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
)
private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
private val DAY_SHORT_LABEL = mapOf(
    DayOfWeek.MONDAY to "L",
    DayOfWeek.TUESDAY to "M",
    DayOfWeek.WEDNESDAY to "X",
    DayOfWeek.THURSDAY to "J",
    DayOfWeek.FRIDAY to "V",
    DayOfWeek.SATURDAY to "S",
    DayOfWeek.SUNDAY to "D",
)

/**
 * Hoja para gestionar las franjas horarias de una app.
 * El diseño sigue el sistema Pausa: tiempos grandes en Playfair, chips de
 * días en forma de semana y tarjetas suaves sobre la superficie oscura del selector.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleSheet(
    app: InstalledAppInfo,
    schedules: List<Schedule>,
    onDismiss: () -> Unit,
    onAddSchedule: (LocalTime, LocalTime, Set<DayOfWeek>) -> Unit,
    onUpdateSchedule: (Schedule) -> Unit,
    onDeleteSchedule: (String) -> Unit,
) {
    val context = LocalContext.current
    var canScheduleExact by remember {
        mutableStateOf(PermissionChecker.canScheduleExactAlarms(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canScheduleExact = PermissionChecker.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var editorVisible by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<Schedule?>(null) }
    var draftStart by remember { mutableStateOf(LocalTime.of(22, 0)) }
    var draftEnd by remember { mutableStateOf(LocalTime.of(7, 0)) }
    var selectedDays by remember { mutableStateOf(ALL_DAYS) }
    var timePickerField by remember { mutableStateOf<TimeField?>(null) }

    fun openEditor(schedule: Schedule?) {
        editingSchedule = schedule
        if (schedule != null) {
            draftStart = schedule.start
            draftEnd = schedule.end
            selectedDays = schedule.days
        } else {
            draftStart = LocalTime.of(22, 0)
            draftEnd = LocalTime.of(7, 0)
            selectedDays = ALL_DAYS
        }
        timePickerField = null
        editorVisible = true
    }

    fun closeEditor() {
        editorVisible = false
        editingSchedule = null
        timePickerField = null
    }

    val validationMessage = when {
        draftStart == draftEnd -> "Inicio y fin no pueden ser la misma hora."
        selectedDays.isEmpty() -> "Elige al menos un día."
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PausaAppIcon(
                    bitmap = app.icon,
                    label = app.label,
                    size = 48.dp,
                    cornerRadius = 14.dp,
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
                        text = "Horarios de uso",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (schedules.isNotEmpty()) {
                    PausaChip(
                        text = if (schedules.size == 1) "1 franja" else "${schedules.size} franjas",
                        background = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (schedules.isEmpty()) {
                    "Esta app está disponible siempre. Añade una franja para bloquearla a ciertas horas."
                } else {
                    "Se bloqueará automáticamente en estas franjas y volverá a estar disponible al terminarlas."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!canScheduleExact) {
                Spacer(modifier = Modifier.height(12.dp))
                PausaCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 0.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pausa_schedule),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alarmas exactas desactivadas",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "El bloqueo puede empezar con algunos minutos de retraso.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        PermissionChecker.exactAlarmSettingsIntent(context)
                                    )
                                }
                            },
                        ) {
                            Text(
                                text = "Activar",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            if (schedules.isNotEmpty() && !editorVisible) {
                Spacer(modifier = Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    schedules.forEach { schedule ->
                        ScheduleRow(
                            schedule = schedule,
                            onEdit = { openEditor(schedule) },
                            onDelete = {
                                onDeleteSchedule(schedule.id)
                                if (editingSchedule?.id == schedule.id) closeEditor()
                            },
                        )
                    }
                }
            }

            if (editorVisible) {
                Spacer(modifier = Modifier.height(16.dp))
                ScheduleEditor(
                    isEditing = editingSchedule != null,
                    draftStart = draftStart,
                    draftEnd = draftEnd,
                    selectedDays = selectedDays,
                    validationMessage = validationMessage,
                    onStartClick = { timePickerField = TimeField.START },
                    onEndClick = { timePickerField = TimeField.END },
                    onToggleDay = { day ->
                        selectedDays = if (day in selectedDays) {
                            selectedDays - day
                        } else {
                            selectedDays + day
                        }
                    },
                    onSelectDays = { selectedDays = it },
                    onCancel = ::closeEditor,
                    onSave = {
                        if (validationMessage != null) return@ScheduleEditor
                        val current = editingSchedule
                        if (current == null) {
                            onAddSchedule(draftStart, draftEnd, selectedDays)
                        } else {
                            onUpdateSchedule(
                                current.copy(
                                    start = draftStart,
                                    end = draftEnd,
                                    days = selectedDays,
                                )
                            )
                        }
                        closeEditor()
                    },
                )
            } else {
                Spacer(modifier = Modifier.height(18.dp))
                PausaPrimaryButton(
                    text = if (schedules.isEmpty()) "Añadir horario" else "Añadir otra franja",
                    onClick = { openEditor(null) },
                )
            }
        }
    }

    val pickerField = timePickerField
    if (pickerField != null) {
        val initial = if (pickerField == TimeField.START) draftStart else draftEnd
        ScheduleTimeDialog(
            title = if (pickerField == TimeField.START) "Hora de inicio" else "Hora de fin",
            initialTime = initial,
            onDismiss = { timePickerField = null },
            onConfirm = { time ->
                if (pickerField == TimeField.START) draftStart = time else draftEnd = time
                timePickerField = null
            },
        )
    }
}

@Composable
private fun ScheduleRow(
    schedule: Schedule,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    PausaCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEdit),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 0.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = ScheduleFormat.formatTime(schedule.start),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "  →  ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = ScheduleFormat.formatTime(schedule.end),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = ScheduleFormat.formatDays(schedule.days),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (schedule.crossesMidnight) {
                        PausaChip(
                            text = "cruza medianoche",
                            background = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    painter = painterResource(R.drawable.ic_pausa_delete),
                    contentDescription = "Eliminar horario",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScheduleEditor(
    isEditing: Boolean,
    draftStart: LocalTime,
    draftEnd: LocalTime,
    selectedDays: Set<DayOfWeek>,
    validationMessage: String?,
    onStartClick: () -> Unit,
    onEndClick: () -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    onSelectDays: (Set<DayOfWeek>) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentPadding = PaddingValues(16.dp),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 0.dp,
    ) {
        Text(
            text = if (isEditing) "Editar franja" else "Nueva franja",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "La app se bloqueará entre estas horas. Toca una hora para cambiarla.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TimeCard(
                label = "Empieza",
                time = draftStart,
                onClick = onStartClick,
                modifier = Modifier.weight(1f),
            )
            TimeCard(
                label = "Termina",
                time = draftEnd,
                onClick = onEndClick,
                modifier = Modifier.weight(1f),
            )
        }
        if (draftStart > draftEnd) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Cruza medianoche: termina al día siguiente.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Días",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { onSelectDays(ALL_DAYS) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
            ) {
                Text(text = "Todos", style = MaterialTheme.typography.labelSmall)
            }
            TextButton(
                onClick = { onSelectDays(WEEKDAYS) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
            ) {
                Text(text = "Lun–Vie", style = MaterialTheme.typography.labelSmall)
            }
            TextButton(
                onClick = { onSelectDays(WEEKEND) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
            ) {
                Text(text = "Fin de semana", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DayOfWeek.entries.forEach { day ->
                DayToggle(
                    day = day,
                    selected = day in selectedDays,
                    onClick = { onToggleDay(day) },
                )
            }
        }

        if (validationMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = validationMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(onClick = onCancel) {
                Text(
                    text = "Cancelar",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PausaPrimaryButton(
                text = if (isEditing) "Guardar cambios" else "Guardar horario",
                onClick = onSave,
                enabled = validationMessage == null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TimeCard(
    label: String,
    time: LocalTime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = ScheduleFormat.formatTime(time),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DayToggle(
    day: DayOfWeek,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(background)
            .border(
                width = 1.dp,
                color = if (selected) background else MaterialTheme.colorScheme.outline,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = DAY_SHORT_LABEL[day] ?: day.name.take(1),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleTimeDialog(
    title: String,
    initialTime: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true,
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.padding(horizontal = 12.dp),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))
                TimePicker(state = state)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Cancelar",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    TextButton(
                        onClick = {
                            onConfirm(LocalTime.of(state.hour, state.minute))
                        },
                    ) {
                        Text(
                            text = "Listo",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}
