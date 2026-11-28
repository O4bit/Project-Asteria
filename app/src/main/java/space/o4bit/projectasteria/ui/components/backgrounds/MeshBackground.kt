package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun MeshBackground(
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
    val meshData = remember { MeshGridData(12, 12) }
    val projX = remember { FloatArray(meshData.count) }
    val projY = remember { FloatArray(meshData.count) }
    val paths = remember { Array(3) { Path() } }
    val stroke = remember { Stroke(width = 3.5f) }
    val time = rememberAnimatedTime(speedMultiplier)

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val halfW = width * 0.5f
        val halfH = height * 0.5f
        val scaleW = width * 0.48f
        val scaleH = height * 0.48f
        val tiltX = parallaxState.tiltX.value
        val tiltY = parallaxState.tiltY.value
        val maxShiftPx = 36.dp.toPx()
        val rows = meshData.rows
        val cols = meshData.cols
        val cameraZ = 1.6f
        val cosTilt = 0.9848077f
        val sinTilt = 0.17364818f
        val raw = time.value % 40000f
        val t = if (raw < 20000f) raw * (PI.toFloat() / 20000f) else (40000f - raw) * (PI.toFloat() / 20000f)

        val baseXArr = meshData.baseX
        val baseYArr = meshData.baseY
        val offXArr = meshData.offsetX
        val offYArr = meshData.offsetY
        val zAmpArr = meshData.zAmplitude
        val depthArr = meshData.baseDepth
        val xFreqArr = meshData.xFreq
        val yFreqArr = meshData.yFreq
        val zFreqArr = meshData.zFreq
        val xPhaseArr = meshData.xPhase
        val yPhaseArr = meshData.yPhase
        val zPhaseArr = meshData.zPhase

        for (i in 0 until meshData.count) {
            val x = baseXArr[i] + offXArr[i] * sin(t * xFreqArr[i] + xPhaseArr[i])
            val y = baseYArr[i] + offYArr[i] * cos(t * yFreqArr[i] + yPhaseArr[i])
            val z = zAmpArr[i] * sin(t * zFreqArr[i] + zPhaseArr[i])
            val normalizedX = (x - 0.5f) * 3.8f
            val normalizedY = (y - 0.5f) * 2.8f
            val rotatedY = normalizedY * cosTilt - z * sinTilt
            val rotatedZ = normalizedY * sinTilt + z * cosTilt
            val perspective = cameraZ / (cameraZ - rotatedZ)
            val parallaxStrength = depthArr[i] * maxShiftPx
            projX[i] = normalizedX * perspective * scaleW + halfW + tiltX * parallaxStrength
            projY[i] = rotatedY * perspective * scaleH + halfH + tiltY * parallaxStrength
        }

        paths[0].rewind()
        paths[1].rewind()
        paths[2].rewind()

        for (row in 0 until rows - 1) {
            val rowOffset = row * cols
            val nextRowOffset = rowOffset + cols
            for (col in 0 until cols - 1) {
                val i1 = rowOffset + col
                val i2 = i1 + 1
                val i3 = nextRowOffset + col
                val i4 = i3 + 1
                val p = paths[(row + col) % 3]
                val x1 = projX[i1]
                val y1 = projY[i1]
                val x2 = projX[i2]
                val y2 = projY[i2]
                val x3 = projX[i3]
                val y3 = projY[i3]
                val x4 = projX[i4]
                val y4 = projY[i4]
                p.moveTo(x1, y1)
                p.lineTo(x2, y2)
                p.lineTo(x3, y3)
                p.close()
                p.moveTo(x2, y2)
                p.lineTo(x4, y4)
                p.lineTo(x3, y3)
            }
        }

        drawPath(paths[0], primaryColor, alpha = 0.165f, style = stroke)
        drawPath(paths[1], secondaryColor, alpha = 0.165f, style = stroke)
        drawPath(paths[2], tertiaryColor, alpha = 0.165f, style = stroke)
    }
}

private class MeshGridData(val rows: Int, val cols: Int) {
    val count = rows * cols
    val baseX = FloatArray(count)
    val baseY = FloatArray(count)
    val offsetX = FloatArray(count)
    val offsetY = FloatArray(count)
    val baseDepth = FloatArray(count)
    val zAmplitude = FloatArray(count)
    val xFreq = FloatArray(count)
    val yFreq = FloatArray(count)
    val zFreq = FloatArray(count)
    val xPhase = FloatArray(count)
    val yPhase = FloatArray(count)
    val zPhase = FloatArray(count)

    init {
        val invSqrt2 = 1f / sqrt(2f)
        val pi = PI.toFloat()
        var idx = 0
        for (row in 0 until rows) {
            val by = row / (rows - 1f)
            for (col in 0 until cols) {
                val bx = col / (cols - 1f)
                baseX[idx] = bx
                baseY[idx] = by
                offsetX[idx] = (Random.nextFloat() - 0.5f) * 0.04f
                offsetY[idx] = (Random.nextFloat() - 0.5f) * 0.04f
                zAmplitude[idx] = Random.nextFloat() * 0.15f
                val cdx = (bx - 0.5f) * 2f
                val cdy = (by - 0.5f) * 2f
                baseDepth[idx] = sqrt(cdx * cdx + cdy * cdy) * invSqrt2
                xFreq[idx] = 1.0f + bx * 0.5f
                yFreq[idx] = 1.2f + by * 0.6f
                zFreq[idx] = 0.8f + (bx + by) * 0.4f
                xPhase[idx] = bx * 2f * pi
                yPhase[idx] = by * 3f * pi
                zPhase[idx] = (bx + by) * 1.5f * pi
                idx++
            }
        }
    }
}
