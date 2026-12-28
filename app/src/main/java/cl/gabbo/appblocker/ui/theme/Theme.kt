package cl.gabbo.appblocker.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val PausaLightColorScheme = lightColorScheme(
    primary = PausaColors.Primary,
    onPrimary = PausaColors.OnPrimary,
    primaryContainer = PausaColors.PrimarySoft,
    onPrimaryContainer = PausaColors.Primary,
    secondary = PausaColors.Success,
    onSecondary = PausaColors.OnPrimary,
    background = PausaColors.Background,
    onBackground = PausaColors.TextPrimary,
    surface = PausaColors.Surface,
    onSurface = PausaColors.TextPrimary,
    surfaceVariant = PausaColors.SurfaceMuted,
    onSurfaceVariant = PausaColors.TextSecondary,
    outline = PausaColors.Outline,
    error = PausaColors.Block,
    onError = PausaColors.OnPrimary,
    errorContainer = PausaColors.BlockSoft,
    onErrorContainer = PausaColors.Block,
)

private val PausaDarkColorScheme = darkColorScheme(
    primary = PausaColors.DarkPrimary,
    onPrimary = PausaColors.OnPrimary,
    primaryContainer = PausaColors.DarkPrimarySoft,
    onPrimaryContainer = PausaColors.DarkTextPrimary,
    secondary = PausaColors.Success,
    onSecondary = PausaColors.OnPrimary,
    background = PausaColors.DarkBackground,
    onBackground = PausaColors.DarkTextPrimary,
    surface = PausaColors.DarkSurface,
    onSurface = PausaColors.DarkTextPrimary,
    surfaceVariant = PausaColors.DarkSurfaceElevated,
    onSurfaceVariant = PausaColors.DarkTextSecondary,
    outline = PausaColors.DarkOutline,
    error = PausaColors.Block,
    onError = PausaColors.OnPrimary,
    errorContainer = PausaColors.BlockSoft,
    onErrorContainer = PausaColors.Block,
)

private val PausaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AppBlockerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) PausaDarkColorScheme else PausaLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PausaShapes,
        content = content,
    )
}
