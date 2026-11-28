package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GridBackground(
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
        sensitivity = 0.5f,
        context = context,
        coroutineScope = coroutineScope
    )
    val time = rememberAnimatedTime(speedMultiplier)
    Canvas(modifier = modifier.fillMaxSize()) {
        val t = time.value
        val tiltX = parallaxState.tiltX.value
        val tiltY = parallaxState.tiltY.value
        val maxShiftPx = 22.dp.toPx()
        val shiftX = tiltX * maxShiftPx
        val shiftY = tiltY * maxShiftPx
        val waveTime = t * (2f * PI.toFloat() / 3800f)
        val cols = 11
        val rows = 20
        val cellW = size.width / (cols - 1).toFloat()
        val cellH = size.height / (rows - 1).toFloat()
        val halfW = size.width * 0.5f
        val halfH = size.height * 0.5f
        val invMaxDist = 1f / (sqrt(size.width * size.width + size.height * size.height) * 0.5f).coerceAtLeast(1f)
        for (row in 0 until rows) {
            val baseY = row * cellH + shiftY
            val dy = baseY - halfH
            val dySq = dy * dy
            for (col in 0 until cols) {
                val baseX = col * cellW + shiftX
                val dx = baseX - halfW
                val dist = sqrt(dx * dx + dySq)
                val wave = sin(waveTime - dist * 0.012f)
                val finalRadius = (5.0f + wave * 2.5f).coerceAtLeast(0.8f)
                val color = when ((col + row) % 3) {
                    0 -> primaryColor
                    1 -> secondaryColor
                    else -> tertiaryColor
                }
                val edgeDim = (1f - dist * invMaxDist).coerceIn(0.55f, 1f)
                val finalAlpha = ((0.30f + wave * 0.10f) * edgeDim).coerceIn(0f, 0.50f)
                drawCircle(
                    color = color,
                    radius = finalRadius,
                    center = Offset(baseX, baseY),
                    alpha = finalAlpha
                )
            }
        }
    }
}
