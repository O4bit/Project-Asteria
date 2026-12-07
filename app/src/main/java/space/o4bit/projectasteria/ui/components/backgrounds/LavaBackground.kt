package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun LavaBackground(
    modifier: Modifier = Modifier,
    enableParallax: Boolean,
    speedMultiplier: Float,
    completionPulse: Long = 0L
) {
    val palette = MaterialTheme.colorScheme
    val dark = palette.background.luminance() < 0.5f
    val waxColors = listOf(palette.primary, palette.tertiary, palette.secondary)
    val paths = remember { List(3) { Path() } }
    val time = rememberAnimatedTime(speedMultiplier)
    val pulse = rememberCompletionPulse(completionPulse)
    val tilt = rememberParallaxState(enableParallax, sensitivity = 0.3f)

    Canvas(modifier.fillMaxSize()) {
        val elapsed = time.value / 1000f
        val shift = 25.dp.toPx()
        val driftX = tilt.tiltX.value * shift
        val driftY = tilt.tiltY.value * shift
        val warmth = pulse.value
        val alpha = (if (dark) 0.17f else 0.12f) * (1f + warmth * 0.7f)
        paths.forEachIndexed { band, path ->
            path.reset()
            repeat(3) { index ->
                val phase = elapsed * (0.18f + 0.035f * band) + index * 2.0f + band * 1.7f
                val x = size.width * (0.24f + band * 0.25f + 0.11f * sin(phase * 0.74f + index)) + driftX
                val y = size.height * (0.5f + 0.38f * cos(phase) - 0.09f * warmth) + driftY
                val radius = size.minDimension * (0.083f + 0.027f * ((index + band) % 3)) * (1f + warmth * 0.3f)
                val stretch = radius * (1.1f + 0.52f * abs(sin(phase)))
                path.addOval(Rect(x - radius, y - stretch, x + radius, y + stretch))
            }
            drawPath(path, waxColors[band], alpha = alpha)
        }
    }
}
