package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun CirclesBackground(
    modifier: Modifier = Modifier,
    enableParallax: Boolean = true,
    speedMultiplier: Float = 1f
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val parallaxState = rememberParallaxState(
        enableParallax = enableParallax,
        sensitivity = 0.6f,
        context = context,
        coroutineScope = coroutineScope
    )
    val specs = remember {
        listOf(
            CircleSpec(0.20f, 0.05f, 8000f, 0.225f, 0.025f, 7000f, 400f, 0, 0.05f, 0.8f),
            CircleSpec(0.85f, 0.03f, 9000f, 0.185f, 0.035f, 6500f, 280f, 2, 0.035f, 0.6f),
            CircleSpec(0.715f, 0.035f, 7500f, 0.44f, 0.04f, 8500f, 200f, 2, 0.04f, 0.4f),
            CircleSpec(0.815f, 0.035f, 9500f, 0.785f, 0.035f, 7200f, 320f, 1, 0.035f, 0.7f),
            CircleSpec(0.24f, 0.04f, 8200f, 0.765f, 0.035f, 6800f, 180f, 0, 0.04f, 0.5f),
            CircleSpec(0.525f, 0.025f, 8800f, 0.895f, 0.025f, 7800f, 220f, 1, 0.04f, 0.6f)
        )
    }
    val time = rememberAnimatedTime(speedMultiplier)
    Canvas(modifier = modifier.fillMaxSize()) {
        val t = time.value
        val tiltX = parallaxState.tiltX.value
        val tiltY = parallaxState.tiltY.value
        val twoPi = 2f * PI.toFloat()
        val maxShiftPx = 32.dp.toPx()
        for (i in specs.indices) {
            val spec = specs[i]
            val cx = spec.baseX + spec.ampX * sin(t * twoPi / spec.periodX)
            val cy = spec.baseY + spec.ampY * sin(t * twoPi / spec.periodY)
            val shift = spec.depth * maxShiftPx
            val color = when (spec.colorIndex) {
                0 -> primaryColor
                1 -> secondaryColor
                else -> tertiaryColor
            }
            drawCircle(
                color = color,
                radius = spec.radius,
                center = Offset(
                    size.width * cx + tiltX * shift,
                    size.height * cy + tiltY * shift
                ),
                alpha = spec.alpha
            )
        }
    }
}

private data class CircleSpec(
    val baseX: Float,
    val ampX: Float,
    val periodX: Float,
    val baseY: Float,
    val ampY: Float,
    val periodY: Float,
    val radius: Float,
    val colorIndex: Int,
    val alpha: Float,
    val depth: Float
)
