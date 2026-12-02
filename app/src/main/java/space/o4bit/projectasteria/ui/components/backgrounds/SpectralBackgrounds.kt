package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun NebulaFlowBackground(
    enableParallax: Boolean,
    modifier: Modifier = Modifier
) {
    val time = rememberAnimatedTime(1f)
    val tilt = rememberParallaxState(enableParallax)
    val colors = MaterialTheme.colorScheme
    val hues = listOf(colors.primary, colors.tertiary, colors.secondary, colors.primary)

    Box(modifier.drawWithCache {
        val radius = size.minDimension * 0.53f
        val span = Size(radius * 2f, radius * 2f)
        val brushes = hues.map { color ->
            Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(radius, radius),
                radius = radius.coerceAtLeast(1f)
            )
        }
        val parallax = 28.dp.toPx()
        onDrawBehind {
            val seconds = time.value / 1000f
            brushes.forEachIndexed { index, brush ->
                val phase = seconds * (0.28f + index * 0.025f) + index * 1.8f
                val x = center.x + sin(phase) * size.width * 0.35f
                val y = center.y + cos(phase * 0.81f) * size.height * 0.42f
                translate(x - radius + tilt.tiltX.value * parallax, y - radius + tilt.tiltY.value * parallax) {
                    drawRect(brush, size = span)
                }
            }
        }
    })
}

@Composable
internal fun SignalRainBackground(
    enableParallax: Boolean,
    modifier: Modifier = Modifier
) {
    val time = rememberAnimatedTime(1f)
    val tilt = rememberParallaxState(enableParallax)
    val tint = MaterialTheme.colorScheme.primary

    Box(modifier.drawWithCache {
        val columns = (size.width / 26.dp.toPx()).toInt().coerceIn(8, 36)
        val spacing = size.width / columns
        val tailStep = 12.dp.toPx()
        val length = size.height + tailStep * 8
        val parallax = 17.dp.toPx()
        val signalSize = Size(2.dp.toPx(), 5.dp.toPx())
        onDrawBehind {
            val seconds = time.value / 1000f
            for (column in 0 until columns) {
                val x = spacing * (column + 0.5f) + tilt.tiltX.value * parallax
                val phase = ((column * 13 + 7) % 29) / 29f
                val speed = 16.dp.toPx() + (column % 7) * 4.dp.toPx()
                val leadingY = (phase * length + seconds * speed) % length + tilt.tiltY.value * parallax
                for (tail in 0..6) {
                    val y = leadingY - tail * tailStep
                    if (y in 0f..size.height) {
                        drawRect(
                            color = tint,
                            alpha = (7 - tail) * 0.032f,
                            topLeft = Offset(x, y),
                            size = signalSize
                        )
                    }
                }
            }
        }
    })
}
