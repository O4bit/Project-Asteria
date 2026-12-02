package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun ParticlesBackground(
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
        sensitivity = 0.55f,
        context = context,
        coroutineScope = coroutineScope
    )
    val pool = remember { ParticlePool(40) }
    val screenX = remember { FloatArray(pool.count) }
    val screenY = remember { FloatArray(pool.count) }
    val frameTick = remember { mutableLongStateOf(0L) }
    val targetSpeedState = remember { mutableFloatStateOf(speedMultiplier) }
    val isResumed by rememberIsResumed()
    val pauseMotion = LocalPauseBackgroundMotion.current
    SideEffect { targetSpeedState.floatValue = speedMultiplier }

    LaunchedEffect(isResumed, pauseMotion) {
        if (!isResumed) return@LaunchedEffect
        var lastFrameMs = withInfiniteAnimationFrameMillis { it }
        var currentSpeed = targetSpeedState.floatValue
        while (true) {
            withInfiniteAnimationFrameMillis { frameMs ->
                if (pauseMotion()) {
                    lastFrameMs = frameMs
                    return@withInfiniteAnimationFrameMillis
                }
                if (frameMs - lastFrameMs < BACKGROUND_FRAME_INTERVAL_MS) return@withInfiniteAnimationFrameMillis
                val delta = (frameMs - lastFrameMs).coerceIn(0L, 64L).toFloat()
                lastFrameMs = frameMs
                currentSpeed += (targetSpeedState.floatValue - currentSpeed) * (delta / 1000f) * 2.5f
                val speedScale = currentSpeed * (delta / 16.67f)
                val xs = pool.x
                val ys = pool.y
                val vxs = pool.vx
                val vys = pool.vy
                val maxSpeed = 0.00025f
                for (i in 0 until pool.count) {
                    var nx = xs[i] + vxs[i] * speedScale
                    var ny = ys[i] + vys[i] * speedScale
                    var nvx = vxs[i]
                    var nvy = vys[i]
                    if (nx < 0.02f) { nvx = abs(nvx); nx = 0.02f }
                    if (nx > 0.98f) { nvx = -abs(nvx); nx = 0.98f }
                    if (ny < 0.02f) { nvy = abs(nvy); ny = 0.02f }
                    if (ny > 0.98f) { nvy = -abs(nvy); ny = 0.98f }
                    nvx += (Random.nextFloat() - 0.5f) * 0.000004f
                    nvy += (Random.nextFloat() - 0.5f) * 0.000004f
                    val speed = sqrt(nvx * nvx + nvy * nvy)
                    if (speed > maxSpeed) {
                        val inv = maxSpeed / speed
                        nvx *= inv
                        nvy *= inv
                    }
                    xs[i] = nx
                    ys[i] = ny
                    vxs[i] = nvx
                    vys[i] = nvy
                }
                frameTick.longValue = frameMs
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        frameTick.longValue
        val tiltX = parallaxState.tiltX.value
        val tiltY = parallaxState.tiltY.value
        val maxShiftPx = 28.dp.toPx()
        val shiftX = tiltX * maxShiftPx
        val shiftY = tiltY * maxShiftPx
        val count = pool.count
        val xs = pool.x
        val ys = pool.y
        val radii = pool.radius
        val colorIndices = pool.colorIndex

        for (i in 0 until count) {
            screenX[i] = xs[i] * size.width + shiftX
            screenY[i] = ys[i] * size.height + shiftY
        }

        val connectDist = size.width * 0.18f
        val connectDistSq = connectDist * connectDist
        val invConnectDist = 1f / connectDist.coerceAtLeast(1f)

        for (i in 0 until count) {
            val xi = screenX[i]
            val yi = screenY[i]
            val ci = colorIndices[i]
            for (j in i + 1 until count) {
                val dx = xi - screenX[j]
                if (dx * dx > connectDistSq) continue
                val dy = yi - screenY[j]
                val distSq = dx * dx + dy * dy
                if (distSq < connectDistSq) {
                    val proximity = 1f - sqrt(distSq) * invConnectDist
                    val alpha = (proximity * proximity * 0.10f).coerceIn(0f, 0.18f)
                    val color = when ((ci + colorIndices[j]) % 3) {
                        0 -> primaryColor
                        1 -> secondaryColor
                        else -> tertiaryColor
                    }
                    drawLine(
                        color = color,
                        start = Offset(xi, yi),
                        end = Offset(screenX[j], screenY[j]),
                        strokeWidth = 1.2f,
                        alpha = alpha
                    )
                }
            }
        }

        for (i in 0 until count) {
            val pos = Offset(screenX[i], screenY[i])
            val r = radii[i]
            val color = when (colorIndices[i]) {
                0 -> primaryColor
                1 -> secondaryColor
                else -> tertiaryColor
            }
            drawCircle(color = color, radius = r * 2f, center = pos, alpha = 0.11f)
            drawCircle(color = color, radius = r, center = pos, alpha = 0.55f)
        }
    }
}

private class ParticlePool(val count: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val vx = FloatArray(count)
    val vy = FloatArray(count)
    val radius = FloatArray(count)
    val colorIndex = IntArray(count)

    init {
        for (i in 0 until count) {
            val roll = Random.nextFloat()
            radius[i] = when {
                roll <= 0.6f -> 2.5f + Random.nextFloat() * 3f
                roll <= 0.9f -> 4f + Random.nextFloat() * 4f
                else -> 7f + Random.nextFloat() * 5f
            }
            x[i] = Random.nextFloat()
            y[i] = Random.nextFloat()
            vx[i] = (Random.nextFloat() - 0.5f) * 0.00018f
            vy[i] = (Random.nextFloat() - 0.5f) * 0.00018f
            colorIndex[i] = i % 3
        }
    }
}
