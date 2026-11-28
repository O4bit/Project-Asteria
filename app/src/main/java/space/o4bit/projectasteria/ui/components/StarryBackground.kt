package space.o4bit.projectasteria.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import space.o4bit.projectasteria.ui.components.backgrounds.rememberAnimatedTime
import space.o4bit.projectasteria.ui.components.backgrounds.rememberParallaxState
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun StarryBackground(
    modifier: Modifier = Modifier,
    starsCount: Int = 80,
    enableParallax: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val parallaxState = rememberParallaxState(
        enableParallax = enableParallax,
        sensitivity = 0.65f,
        context = context,
        coroutineScope = coroutineScope
    )
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val backgroundGradient = remember(surfaceColor, surfaceVariant) {
        Brush.verticalGradient(
            colors = listOf(
                surfaceColor.copy(alpha = 0.98f),
                surfaceVariant.copy(alpha = 0.95f),
                surfaceColor.copy(alpha = 0.92f),
                surfaceColor
            )
        )
    }
    val stars = remember(starsCount) {
        List(starsCount) {
            Star(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                size = Random.nextFloat() * 2.5f + 0.8f,
                alpha = Random.nextFloat() * 0.6f + 0.4f,
                twinklePeriod = Random.nextFloat() * 2000f + 3000f,
                phase = Random.nextFloat() * (2f * PI.toFloat())
            )
        }
    }
    val nebulae = remember(primaryColor, secondaryColor, tertiaryColor, onSurface) {
        List(5) {
            Nebula(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = Random.nextFloat() * 0.15f + 0.05f,
                color = when (it % 4) {
                    0 -> primaryColor.copy(alpha = 0.072f)
                    1 -> secondaryColor.copy(alpha = 0.072f)
                    2 -> tertiaryColor.copy(alpha = 0.072f)
                    else -> onSurface.copy(alpha = 0.045f)
                }
            )
        }
    }
    val time = rememberAnimatedTime(1f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = backgroundGradient)
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val t = time.value
            val twoPi = 2f * PI.toFloat()
            val tiltX = parallaxState.tiltX.value
            val tiltY = parallaxState.tiltY.value
            val nebulaMaxPx = 28.dp.toPx()
            val starMaxPx = 40.dp.toPx()
            val twinkleBase = 0.65f + 0.35f * sin(t * twoPi / 8000f)
            val nebulaPulse = 0.85f + 0.35f * sin(t * twoPi / 16000f)
            val minDim = min(size.width, size.height)

            for (index in nebulae.indices) {
                val nebula = nebulae[index]
                val depth = 0.35f + (index * 0.15f)
                val x = nebula.x * size.width + tiltX * nebulaMaxPx * depth
                val y = nebula.y * size.height + tiltY * nebulaMaxPx * depth
                val radius = minDim * nebula.radius * nebulaPulse
                val center = Offset(x, y)
                drawCircle(
                    color = nebula.color,
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = nebula.color,
                    radius = radius * 1.5f,
                    center = center,
                    alpha = 0.5f
                )
            }
            for (index in stars.indices) {
                val star = stars[index]
                val depth = 0.5f + (index % 5) * 0.12f
                val x = star.x * size.width + tiltX * starMaxPx * depth
                val y = star.y * size.height + tiltY * starMaxPx * depth
                val individualTwinkle = (twinkleBase + sin(t * twoPi / star.twinklePeriod + star.phase) * 0.3f)
                    .coerceIn(0.4f, 1f)
                val finalAlpha = (star.alpha * individualTwinkle * 0.9f).coerceIn(0.09f, 0.9f)
                val center = Offset(x, y)
                drawCircle(
                    color = onSurface,
                    radius = star.size,
                    center = center,
                    alpha = finalAlpha
                )
                if (star.size > 2f) {
                    drawCircle(
                        color = onSurface,
                        radius = star.size * 1.8f,
                        center = center,
                        alpha = finalAlpha * 0.3f
                    )
                }
            }
        }
        content()
    }
}

private data class Star(
    val x: Float,
    val y: Float,
    val size: Float,
    val alpha: Float,
    val twinklePeriod: Float,
    val phase: Float
)

private data class Nebula(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color
)
