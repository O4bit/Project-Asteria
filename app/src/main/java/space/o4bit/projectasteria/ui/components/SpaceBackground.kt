package space.o4bit.projectasteria.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import space.o4bit.projectasteria.ui.components.backgrounds.BACKGROUND_FRAME_INTERVAL_MS
import space.o4bit.projectasteria.ui.components.backgrounds.LocalPauseBackgroundMotion
import space.o4bit.projectasteria.ui.components.backgrounds.rememberIsResumed
import space.o4bit.projectasteria.ui.components.backgrounds.rememberParallaxState
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun SpaceBackground(
    modifier: Modifier = Modifier,
    enableParallax: Boolean = true,
    speedMultiplier: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val parallaxState = rememberParallaxState(
        enableParallax = enableParallax,
        sensitivity = 0.7f,
        context = context,
        coroutineScope = coroutineScope
    )
    val isResumed by rememberIsResumed()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val isDarkTheme = surfaceColor.luminance() < 0.5f
    val starColor = if (isDarkTheme) Color.White else Color(0xFF1A2530)
    val backgroundGradient = remember(surfaceColor, surfaceVariant) {
        if (surfaceColor == Color.Black) {
            SolidColor(surfaceColor)
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    surfaceColor.copy(alpha = 0.98f),
                    surfaceVariant.copy(alpha = 0.95f),
                    surfaceColor.copy(alpha = 0.92f),
                    surfaceColor
                )
            )
        }
    }
    val starPool = remember { SpaceStarPool(180) }
    val baseProgressState = remember { mutableFloatStateOf(0f) }
    val pauseMotion = LocalPauseBackgroundMotion.current
    val currentSpeedMultiplier = remember { Animatable(1f) }
    LaunchedEffect(speedMultiplier) {
        currentSpeedMultiplier.animateTo(
            targetValue = speedMultiplier,
            animationSpec = tween(durationMillis = 3000, easing = LinearOutSlowInEasing)
        )
    }
    LaunchedEffect(isResumed, pauseMotion) {
        if (!isResumed) return@LaunchedEffect
        var lastFrameMs = 0L
        while (true) {
            withInfiniteAnimationFrameMillis { frameMs ->
                if (pauseMotion()) {
                    lastFrameMs = frameMs
                    return@withInfiniteAnimationFrameMillis
                }
                if (lastFrameMs != 0L && frameMs - lastFrameMs < BACKGROUND_FRAME_INTERVAL_MS) {
                    return@withInfiniteAnimationFrameMillis
                }
                val delta = if (lastFrameMs == 0L) 16L else (frameMs - lastFrameMs).coerceIn(0L, 64L)
                lastFrameMs = frameMs
                val nextProgress = baseProgressState.floatValue + (delta / 16f) * 0.0008f * currentSpeedMultiplier.value
                baseProgressState.floatValue = nextProgress
                val progressInt = nextProgress.toInt()
                val count = starPool.count
                val speeds = starPool.speed
                val offsets = starPool.initialOffset
                val lastRegens = starPool.lastRegen
                val xs = starPool.x
                val ys = starPool.y
                for (i in 0 until count) {
                    val adjustedProgress = ((nextProgress * speeds[i]) + offsets[i]) % 1f
                    if ((adjustedProgress > 0.98f || adjustedProgress < 0.01f) && lastRegens[i] != progressInt) {
                        var newX: Float
                        var newY: Float
                        var newDistance: Float
                        do {
                            val newAngleRad = Random.nextFloat() * 6.2831855f
                            newDistance = sqrt(Random.nextFloat()) * 1.5f
                            newX = cos(newAngleRad) * newDistance
                            newY = sin(newAngleRad) * newDistance
                        } while (newDistance < 0.15f)
                        xs[i] = newX
                        ys[i] = newY
                        lastRegens[i] = progressInt
                    }
                }
            }
        }
    }
    val meteorState = remember { mutableStateOf<SpaceMeteorState?>(null) }
    val meteorProgress = remember { Animatable(0f) }
    LaunchedEffect(isResumed) {
        if (!isResumed) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(40_000, 60_000))
            val direction = Random.nextInt(2)
            val angle = when (direction) {
                0 -> 130f + Random.nextFloat() * 20f
                else -> 30f + Random.nextFloat() * 20f
            }
            val newMeteor = SpaceMeteorState(
                startX = Random.nextFloat(),
                startY = Random.nextFloat() * 0.3f,
                angle = angle,
                length = 200f + Random.nextFloat() * 150f,
                depth = 0.4f + Random.nextFloat() * 0.6f,
                thickness = 4f
            )
            meteorState.value = newMeteor
            meteorProgress.snapTo(0f)
            meteorProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(1200, easing = LinearOutSlowInEasing)
            )
            meteorState.value = null
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = backgroundGradient)
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val width = size.width
            val height = size.height
            val centerX = width * 0.5f
            val centerY = height * 0.5f
            val baseProgress = baseProgressState.floatValue
            val tiltX = parallaxState.tiltX.value
            val tiltY = parallaxState.tiltY.value
            val maxParallaxPx = 42.dp.toPx()

            val count = starPool.count
            val xs = starPool.x
            val ys = starPool.y
            val sizes = starPool.size
            val baseAlphas = starPool.baseAlpha
            val speeds = starPool.speed
            val offsets = starPool.initialOffset

            for (i in 0 until count) {
                val adjustedProgress = ((baseProgress * speeds[i]) + offsets[i]) % 1f
                val z = 1f - adjustedProgress
                if (z < 0.05f || z > 1.2f) continue
                val perspectiveFactor = 1f / z.coerceAtLeast(0.1f)
                val projectedX = xs[i] * centerX * perspectiveFactor
                val projectedY = ys[i] * centerY * perspectiveFactor
                val depthWeight = (1f - z).coerceIn(0f, 1f)
                val parallaxScale = maxParallaxPx * (0.25f + 0.95f * depthWeight)
                val finalX = centerX + projectedX + tiltX * parallaxScale
                val finalY = centerY + projectedY + tiltY * parallaxScale
                if (finalX < -80f || finalX > width + 80f || finalY < -80f || finalY > height + 80f) {
                    continue
                }
                val finalSize = sizes[i] * perspectiveFactor * 0.65f
                val fadeIn = if (z > 1.0f) ((1.2f - z) * 5f).coerceIn(0f, 1f) else 1f
                val fadeOut = if (z < 0.15f) (z / 0.15f).coerceIn(0f, 1f) else 1f
                val distanceAlpha = when {
                    z > 0.6f -> ((1f - z) * 2.5f).coerceIn(0f, 1f)
                    z < 0.3f -> (z / 0.3f).coerceIn(0f, 1f)
                    else -> 1f
                }
                val combinedAlpha = (baseAlphas[i] * distanceAlpha * fadeIn * fadeOut).coerceIn(0f, 1f)
                if (combinedAlpha < 0.02f) continue
                val center = Offset(finalX, finalY)
                if (finalSize > 2.2f) {
                    drawCircle(
                        color = starColor,
                        radius = finalSize * 1.8f,
                        center = center,
                        alpha = combinedAlpha * 0.18f
                    )
                }
                drawCircle(
                    color = starColor,
                    radius = finalSize * 1.1f,
                    center = center,
                    alpha = combinedAlpha
                )
            }
            meteorState.value?.let { m ->
                val p = meteorProgress.value
                val angleRad = m.angle * 0.017453292f
                val travelDistance = width * 2f * p
                val cosAngle = cos(angleRad)
                val sinAngle = sin(angleRad)
                val curX = (m.startX * width) + (travelDistance * cosAngle)
                val curY = (m.startY * height) + (travelDistance * sinAngle)
                val tailX = curX - (m.length * cosAngle)
                val tailY = curY - (m.length * sinAngle)
                val headOffset = Offset(curX, curY)
                val tailOffset = Offset(tailX, tailY)
                drawLine(
                    brush = Brush.linearGradient(
                        0.0f to starColor.copy(alpha = 0.3f),
                        0.6f to starColor.copy(alpha = 0.15f),
                        1.0f to Color.Transparent,
                        start = headOffset,
                        end = tailOffset
                    ),
                    start = headOffset,
                    end = tailOffset,
                    strokeWidth = m.thickness * 4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.linearGradient(
                        0.0f to starColor.copy(alpha = 0.95f),
                        0.5f to starColor.copy(alpha = 0.6f),
                        1.0f to Color.Transparent,
                        start = headOffset,
                        end = tailOffset
                    ),
                    start = headOffset,
                    end = tailOffset,
                    strokeWidth = m.thickness,
                    cap = StrokeCap.Round
                )
            }
        }
        content()
    }
}

private fun Color.luminance(): Float {
    return 0.299f * red + 0.587f * green + 0.114f * blue
}

private class SpaceStarPool(val count: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val size = FloatArray(count)
    val baseAlpha = FloatArray(count)
    val speed = FloatArray(count)
    val initialOffset = FloatArray(count)
    val lastRegen = IntArray(count) { -1 }

    init {
        for (index in 0 until count) {
            val depthLayer = index / count.toFloat()
            var sx: Float
            var sy: Float
            var distance: Float
            do {
                val angleRad = ((index * 137.5f) % 360f) * 0.017453292f
                distance = sqrt(Random.nextFloat()) * 1.5f
                sx = cos(angleRad) * distance
                sy = sin(angleRad) * distance
            } while (distance < 0.15f)
            x[index] = sx
            y[index] = sy
            size[index] = 2f + Random.nextFloat() * 3.5f
            baseAlpha[index] = 0.6f + Random.nextFloat() * 0.4f
            speed[index] = 0.5f + depthLayer * 1f
            initialOffset[index] = Random.nextFloat()
        }
    }
}

private data class SpaceMeteorState(
    val startX: Float,
    val startY: Float,
    val angle: Float,
    val length: Float,
    val depth: Float,
    val thickness: Float
)
