package cl.gabbo.appblocker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

@Composable
fun MountainIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFE8D4CB),
                    Color(0xFFF2E4DB),
                    Color(0xFFF7F5F0),
                ),
            ),
        )

        drawCircle(
            color = Color(0xFFF6D1BE).copy(alpha = 0.85f),
            radius = w * 0.11f,
            center = Offset(w * 0.74f, h * 0.24f),
        )

        val farMountain = Path().apply {
            moveTo(0f, h * 0.60f)
            lineTo(w * 0.18f, h * 0.40f)
            lineTo(w * 0.28f, h * 0.48f)
            lineTo(w * 0.42f, h * 0.30f)
            lineTo(w * 0.58f, h * 0.52f)
            lineTo(w * 0.72f, h * 0.40f)
            lineTo(w, h * 0.58f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(farMountain, color = Color(0xFFB5A6C9))

        val midMountain = Path().apply {
            moveTo(0f, h * 0.68f)
            lineTo(w * 0.14f, h * 0.52f)
            lineTo(w * 0.30f, h * 0.66f)
            lineTo(w * 0.48f, h * 0.46f)
            lineTo(w * 0.68f, h * 0.70f)
            lineTo(w * 0.84f, h * 0.56f)
            lineTo(w, h * 0.66f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(midMountain, color = Color(0xFF8173AE))

        val snowCap = Path().apply {
            moveTo(w * 0.42f, h * 0.50f)
            lineTo(w * 0.48f, h * 0.46f)
            lineTo(w * 0.55f, h * 0.52f)
            lineTo(w * 0.48f, h * 0.50f)
            close()
        }
        drawPath(snowCap, color = Color(0xFFF2E9F2).copy(alpha = 0.85f))

        val frontMountain = Path().apply {
            moveTo(0f, h * 0.80f)
            lineTo(w * 0.22f, h * 0.68f)
            lineTo(w * 0.46f, h * 0.82f)
            lineTo(w * 0.70f, h * 0.66f)
            lineTo(w, h * 0.82f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontMountain, color = Color(0xFF51476F))

        val foreground = Path().apply {
            moveTo(0f, h * 0.90f)
            lineTo(w * 0.32f, h * 0.82f)
            lineTo(w * 0.64f, h * 0.92f)
            lineTo(w, h * 0.84f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(foreground, color = Color(0xFF352F4A))
    }
}

@Composable
fun LeafSprig(
    modifier: Modifier = Modifier,
    leafColor: Color = Color(0xFF7F9E86),
    stemColor: Color = Color(0xFF6C8B73),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val stem = Path().apply {
            moveTo(w * 0.50f, h * 0.98f)
            cubicTo(w * 0.46f, h * 0.70f, w * 0.50f, h * 0.34f, w * 0.54f, h * 0.06f)
        }
        drawPath(
            path = stem,
            color = stemColor,
            style = Stroke(width = w * 0.028f, cap = StrokeCap.Round),
        )

        data class Leaf(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val angle: Float)

        val leaves = listOf(
            Leaf(0.40f, 0.22f, 0.15f, 0.055f, -38f),
            Leaf(0.66f, 0.30f, 0.14f, 0.052f, 32f),
            Leaf(0.36f, 0.42f, 0.19f, 0.06f, -30f),
            Leaf(0.68f, 0.50f, 0.18f, 0.058f, 36f),
            Leaf(0.35f, 0.64f, 0.19f, 0.062f, -26f),
            Leaf(0.68f, 0.72f, 0.17f, 0.056f, 30f),
            Leaf(0.54f, 0.12f, 0.10f, 0.045f, -12f),
        )

        leaves.forEach { leaf ->
            val center = Offset(w * leaf.cx, h * leaf.cy)
            rotate(degrees = leaf.angle, pivot = center) {
                drawOval(
                    color = leafColor.copy(alpha = 0.92f),
                    topLeft = Offset(center.x - w * leaf.rx, center.y - h * leaf.ry),
                    size = Size(w * leaf.rx * 2f, h * leaf.ry * 2f),
                )
            }
        }
    }
}

@Composable
fun MoonNightScene(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF171A26),
                    Color(0xFF1E2232),
                    Color(0xFF2A2C42),
                ),
            ),
        )

        val stars = listOf(
            Offset(0.12f, 0.12f), Offset(0.24f, 0.20f), Offset(0.36f, 0.08f),
            Offset(0.78f, 0.14f), Offset(0.88f, 0.24f), Offset(0.64f, 0.18f),
            Offset(0.18f, 0.32f), Offset(0.92f, 0.38f), Offset(0.44f, 0.26f),
        )
        stars.forEach { star ->
            drawCircle(
                color = Color(0xFFE9E2D7).copy(alpha = 0.55f),
                radius = w * 0.0045f,
                center = Offset(w * star.x, h * star.y),
            )
        }

        drawCircle(
            color = Color(0xFFE8DCC8).copy(alpha = 0.10f),
            radius = w * 0.19f,
            center = Offset(w * 0.50f, h * 0.27f),
        )
        drawCircle(
            color = Color(0xFFE8DCC8).copy(alpha = 0.22f),
            radius = w * 0.13f,
            center = Offset(w * 0.50f, h * 0.27f),
        )
        drawCircle(
            color = Color(0xFFE5D8C3),
            radius = w * 0.085f,
            center = Offset(w * 0.50f, h * 0.27f),
        )

        val backHills = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.20f, h * 0.64f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.64f, h * 0.62f)
            lineTo(w * 0.84f, h * 0.72f)
            lineTo(w, h * 0.66f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backHills, color = Color(0xFF24283A))

        val frontHills = Path().apply {
            moveTo(0f, h * 0.84f)
            lineTo(w * 0.22f, h * 0.74f)
            lineTo(w * 0.48f, h * 0.88f)
            lineTo(w * 0.72f, h * 0.76f)
            lineTo(w, h * 0.86f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontHills, color = Color(0xFF1A1D2A))
    }
}
