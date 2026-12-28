package cl.gabbo.appblocker.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.gabbo.appblocker.data.InstalledAppInfo
import cl.gabbo.appblocker.ui.components.PausaAppIcon
import cl.gabbo.appblocker.ui.components.PausaFilterChip
import cl.gabbo.appblocker.ui.components.PausaPrimaryButton
import cl.gabbo.appblocker.util.formatUsageDuration

private val LIMIT_PRESETS = listOf(15, 30, 45, 60, 90, 120)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyLimitSheet(
    app: InstalledAppInfo,
    currentLimitMinutes: Int?,
    usedSeconds: Long,
    onDismiss: () -> Unit,
    onSelectLimit: (Int?) -> Unit,
) {
    var customMinutes by remember(app.packageName, currentLimitMinutes) {
        mutableStateOf(currentLimitMinutes?.toString().orEmpty())
    }
    val parsedCustomMinutes = customMinutes.toIntOrNull()
    val customValid = parsedCustomMinutes != null && parsedCustomMinutes in 1..1440

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Usado hoy: ${formatUsageDuration(usedSeconds)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Límite diario",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "La app se bloqueará al agotar este tiempo y el límite se renueva a medianoche.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LIMIT_PRESETS.take(3).forEach { minutes ->
                    PausaFilterChip(
                        text = "${minutes} min",
                        selected = currentLimitMinutes == minutes,
                        onClick = { onSelectLimit(minutes) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LIMIT_PRESETS.drop(3).forEach { minutes ->
                    PausaFilterChip(
                        text = if (minutes % 60 == 0) "${minutes / 60} h" else "${minutes} min",
                        selected = currentLimitMinutes == minutes,
                        onClick = { onSelectLimit(minutes) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = customMinutes,
                    onValueChange = { value ->
                        customMinutes = value.filter(Char::isDigit).take(4)
                    },
                    modifier = Modifier.width(128.dp),
                    label = { Text("Minutos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(modifier = Modifier.width(12.dp))
                PausaPrimaryButton(
                    text = "Aplicar",
                    onClick = { onSelectLimit(parsedCustomMinutes) },
                    enabled = customValid,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            PausaFilterChip(
                text = "Sin límite diario",
                selected = currentLimitMinutes == null,
                onClick = { onSelectLimit(null) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
