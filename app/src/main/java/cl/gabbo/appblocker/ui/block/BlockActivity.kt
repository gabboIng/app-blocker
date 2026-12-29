package cl.gabbo.appblocker.ui.block

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.gabbo.appblocker.R
import cl.gabbo.appblocker.data.InstalledAppInfo
import cl.gabbo.appblocker.data.InstalledAppsSource
import cl.gabbo.appblocker.service.BlockReason
import cl.gabbo.appblocker.ui.components.MoonNightScene
import cl.gabbo.appblocker.ui.components.PausaAppIcon
import cl.gabbo.appblocker.ui.components.PausaCard
import cl.gabbo.appblocker.ui.components.PausaPrimaryButton
import cl.gabbo.appblocker.ui.theme.AppBlockerTheme
import cl.gabbo.appblocker.ui.theme.PausaColors
import cl.gabbo.appblocker.util.formatLimitMinutes

/**
 * Pantalla completa sobre la app bloqueada. El botón atrás sale al inicio a
 * propósito: volver con atrás reabriría la app bloqueada en un bucle.
 */
class BlockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val blockedPackage = intent.getStringExtra(EXTRA_BLOCKED_PACKAGE)
        val blockReason = intent.getStringExtra(EXTRA_BLOCK_REASON)
            ?.let { name -> BlockReason.entries.firstOrNull { it.name == name } }
            ?: BlockReason.MANUAL
        val limitMinutes = intent.getIntExtra(EXTRA_LIMIT_MINUTES, 0).takeIf { it > 0 }
        val scheduleSummary = intent.getStringExtra(EXTRA_SCHEDULE_SUMMARY)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = goHome()
            },
        )

        setContent {
            AppBlockerTheme(darkTheme = true) {
                val context = LocalContext.current
                val appInfo by produceState<InstalledAppInfo?>(
                    initialValue = null,
                    key1 = blockedPackage,
                ) {
                    if (!blockedPackage.isNullOrBlank()) {
                        value = InstalledAppsSource(context.applicationContext)
                            .loadAppInfo(blockedPackage)
                    }
                }

                BlockScreen(
                    appInfo = appInfo,
                    blockedPackage = blockedPackage,
                    blockReason = blockReason,
                    limitMinutes = limitMinutes,
                    scheduleSummary = scheduleSummary,
                    onExit = { goHome() },
                )
            }
        }
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "blocked_package"
        const val EXTRA_BLOCK_REASON = "block_reason"
        const val EXTRA_LIMIT_MINUTES = "limit_minutes"
        const val EXTRA_SCHEDULE_SUMMARY = "schedule_summary"
    }
}

@Composable
private fun BlockScreen(
    appInfo: InstalledAppInfo?,
    blockedPackage: String?,
    blockReason: BlockReason,
    limitMinutes: Int?,
    scheduleSummary: String?,
    onExit: () -> Unit,
) {
    val isDailyLimit = blockReason == BlockReason.DAILY_LIMIT
    val isSchedule = blockReason == BlockReason.SCHEDULE
    val title = when {
        isSchedule -> "Hora de\nuna pausa."
        isDailyLimit -> "Has llegado\na tu límite."
        else -> "Este momento\nes para ti."
    }
    val body = when {
        isSchedule -> {
            val summary = scheduleSummary?.let { " ($it)" } ?: ""
            "Esta app está bloqueada por un horario programado$summary. La pausa también forma parte del día."
        }
        isDailyLimit -> {
            val limitText = limitMinutes?.let { " de ${formatLimitMinutes(it)}" } ?: ""
            "Usaste tu límite diario$limitText en esta app. Vuelve mañana para continuar."
        }
        else -> "Esta app está bloqueada. Respira y aprovecha la pausa para desconectar."
    }
    val footnote = when {
        isSchedule -> "Volverá a estar disponible cuando termine el horario."
        isDailyLimit -> "El límite se renueva mañana a medianoche."
        else -> "La app seguirá bloqueada hasta que la desactives en Pausa."
    }
    val cardSubtitle = when {
        isSchedule -> scheduleSummary?.let { "Horario programado · $it" } ?: "Horario programado"
        isDailyLimit -> limitMinutes?.let { "Límite diario · ${formatLimitMinutes(it)}" } ?: "Límite diario"
        else -> "Bloqueo total"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MoonNightScene(modifier = Modifier.matchParentSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(0.38f))

            Text(
                text = title,
                style = MaterialTheme.typography.displayMedium,
                color = PausaColors.DarkTextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = PausaColors.DarkTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )

            Spacer(modifier = Modifier.height(28.dp))

            BlockedAppCard(
                appInfo = appInfo,
                blockedPackage = blockedPackage,
                subtitle = cardSubtitle,
            )

            Spacer(modifier = Modifier.height(24.dp))

            PausaPrimaryButton(
                text = "Salir de la aplicación",
                onClick = onExit,
                containerColor = PausaColors.Block,
                contentColor = PausaColors.OnPrimary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = footnote,
                style = MaterialTheme.typography.bodySmall,
                color = PausaColors.DarkTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.weight(0.22f))
        }
    }
}

@Composable
private fun BlockedAppCard(
    appInfo: InstalledAppInfo?,
    blockedPackage: String?,
    subtitle: String,
) {
    val label = appInfo?.label ?: blockedPackage ?: "Aplicación bloqueada"

    PausaCard(
        modifier = Modifier.fillMaxWidth(),
        color = PausaColors.DarkSurface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(16.dp),
        border = BorderStroke(1.dp, PausaColors.DarkOutline),
        shadowElevation = 0.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PausaAppIcon(
                bitmap = appInfo?.icon,
                label = label,
                size = 48.dp,
                cornerRadius = 13.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = PausaColors.DarkTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = PausaColors.DarkTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_pausa_lock),
                contentDescription = null,
                tint = PausaColors.DarkPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
