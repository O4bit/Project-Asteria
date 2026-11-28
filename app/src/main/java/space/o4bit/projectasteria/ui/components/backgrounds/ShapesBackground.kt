package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun ShapesBackground(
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
    val configs = remember {
        listOf(
            SolidConfig(0.15f, 0.13f, 1.00f, 1.35f, 0.85f, 1.20f, 0.090f, 0.060f, Vec3(0.30f, 0.80f, 0.50f), SolidType.CUBE, 0.80f, 138f, 0),
            SolidConfig(0.50f, 0.18f, 1.45f, 0.75f, 1.10f, 0.65f, 0.075f, 0.055f, Vec3(0.70f, 0.25f, 1.00f), SolidType.TETRAHEDRON, 0.60f, 162f, 1),
            SolidConfig(0.84f, 0.10f, 0.85f, 1.60f, 0.70f, 1.40f, 0.085f, 0.065f, Vec3(0.45f, 1.05f, 0.30f), SolidType.OCTAHEDRON, 0.55f, 144f, 2),
            SolidConfig(0.10f, 0.42f, 1.20f, 0.90f, 1.30f, 0.80f, 0.080f, 0.070f, Vec3(0.90f, 0.40f, 0.70f), SolidType.PRISM, 0.45f, 150f, 2),
            SolidConfig(0.46f, 0.38f, 0.75f, 1.50f, 0.90f, 1.55f, 0.095f, 0.060f, Vec3(0.50f, 0.70f, 1.20f), SolidType.ICOSAHEDRON, 0.70f, 132f, 0),
            SolidConfig(0.82f, 0.50f, 1.55f, 0.80f, 1.20f, 0.75f, 0.085f, 0.075f, Vec3(1.00f, 0.30f, 0.60f), SolidType.CUBE, 0.55f, 125f, 1),
            SolidConfig(0.22f, 0.72f, 0.90f, 1.30f, 0.75f, 1.10f, 0.080f, 0.065f, Vec3(0.70f, 0.90f, 0.40f), SolidType.TETRAHEDRON, 0.50f, 156f, 2),
            SolidConfig(0.58f, 0.68f, 1.30f, 0.70f, 1.50f, 0.90f, 0.075f, 0.070f, Vec3(0.25f, 0.60f, 0.90f), SolidType.OCTAHEDRON, 0.45f, 140f, 0),
            SolidConfig(0.88f, 0.80f, 0.70f, 1.45f, 1.00f, 1.35f, 0.090f, 0.060f, Vec3(0.80f, 0.45f, 0.75f), SolidType.PRISM, 0.65f, 148f, 1)
        )
    }
    val scratch = remember { SolidScratchBuffers() }
    val time = rememberAnimatedTime(speedMultiplier)

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = time.value
        val tiltX = parallaxState.tiltX.value
        val tiltY = parallaxState.tiltY.value
        val twoPiOverBase = 2f * PI.toFloat() / 18000f
        val maxShiftPx = 32.dp.toPx()

        for (index in configs.indices) {
            val c = configs[index]
            val px = c.cx + c.ampX * sin(t * twoPiOverBase * c.fx1) + c.ampX * 0.25f * sin(t * twoPiOverBase * c.fx2 + 1.4f)
            val py = c.cy + c.ampY * sin(t * twoPiOverBase * c.fy1 + 0.8f) + c.ampY * 0.20f * cos(t * twoPiOverBase * c.fy2 + 0.3f)
            val parallaxStrength = c.depth * maxShiftPx
            val centerX = px * size.width + tiltX * parallaxStrength
            val centerY = py * size.height + tiltY * parallaxStrength
            val angleX = t * c.rotSpeeds.x * 0.0004f
            val angleY = t * c.rotSpeeds.y * 0.0003f
            val angleZ = t * c.rotSpeeds.z * 0.0002f
            val color = when (c.colorIdx) {
                0 -> primaryColor
                1 -> secondaryColor
                else -> tertiaryColor
            }
            drawSolid(
                solid = c.solidType.def,
                scratch = scratch,
                angleX = angleX,
                angleY = angleY,
                angleZ = angleZ,
                cx = centerX,
                cy = centerY,
                scale = c.scale,
                color = color,
                alpha = 0.20f
            )
        }
    }
}

private class SolidScratchBuffers {
    val rotX = FloatArray(16)
    val rotY = FloatArray(16)
    val rotZ = FloatArray(16)
    val projX = FloatArray(16)
    val projY = FloatArray(16)
    val faceDepth = FloatArray(24)
    val faceNormalZ = FloatArray(24)
    val faceOrder = IntArray(24)
    val path = Path()
}

private data class Vec3(val x: Float, val y: Float, val z: Float)

private fun DrawScope.drawSolid(
    solid: SolidDef,
    scratch: SolidScratchBuffers,
    angleX: Float,
    angleY: Float,
    angleZ: Float,
    cx: Float,
    cy: Float,
    scale: Float,
    color: Color,
    alpha: Float
) {
    val cosX = cos(angleX)
    val sinX = sin(angleX)
    val cosY = cos(angleY)
    val sinY = sin(angleY)
    val cosZ = cos(angleZ)
    val sinZ = sin(angleZ)

    val rotX = scratch.rotX
    val rotY = scratch.rotY
    val rotZ = scratch.rotZ
    val projX = scratch.projX
    val projY = scratch.projY

    val vCount = solid.vertexCount
    val vx = solid.vx
    val vy = solid.vy
    val vz = solid.vz
    for (i in 0 until vCount) {
        val x0 = vx[i]
        val y0 = vy[i]
        val z0 = vz[i]
        val y1 = y0 * cosX - z0 * sinX
        val z1 = y0 * sinX + z0 * cosX
        val x2 = x0 * cosY + z1 * sinY
        val z2 = -x0 * sinY + z1 * cosY
        val rx = x2 * cosZ - y1 * sinZ
        val ry = x2 * sinZ + y1 * cosZ
        rotX[i] = rx
        rotY[i] = ry
        rotZ[i] = z2
        val perspective = 2000f / (2000f + (4f + z2) * 70f)
        projX[i] = cx + rx * scale * perspective
        projY[i] = cy + ry * scale * perspective
    }

    val faces = solid.faces
    val faceCount = faces.size
    val faceDepth = scratch.faceDepth
    val faceNormalZ = scratch.faceNormalZ
    val faceOrder = scratch.faceOrder
    var visibleCount = 0

    for (f in 0 until faceCount) {
        val idx = faces[f]
        val i0 = idx[0]
        val i1 = idx[1]
        val i2 = idx[2]
        val ax = rotX[i1] - rotX[i0]
        val ay = rotY[i1] - rotY[i0]
        val bx = rotX[i2] - rotX[i0]
        val by = rotY[i2] - rotY[i0]
        val nz = ax * by - ay * bx
        if (nz >= 0f) continue
        var depthSum = 0f
        for (k in idx.indices) {
            depthSum += rotZ[idx[k]]
        }
        faceDepth[f] = depthSum / idx.size
        faceNormalZ[f] = nz
        faceOrder[visibleCount] = f
        visibleCount++
    }

    for (i in 1 until visibleCount) {
        val keyIdx = faceOrder[i]
        val keyDepth = faceDepth[keyIdx]
        var j = i - 1
        while (j >= 0 && faceDepth[faceOrder[j]] < keyDepth) {
            faceOrder[j + 1] = faceOrder[j]
            j--
        }
        faceOrder[j + 1] = keyIdx
    }

    val path = scratch.path
    val faceAlpha = alpha * 0.28f
    for (k in 0 until visibleCount) {
        val idx = faces[faceOrder[k]]
        path.rewind()
        val first = idx[0]
        path.moveTo(projX[first], projY[first])
        for (p in 1 until idx.size) {
            val vi = idx[p]
            path.lineTo(projX[vi], projY[vi])
        }
        path.close()
        drawPath(path, color = color, alpha = faceAlpha)
    }

    val edgeA = solid.edgeA
    val edgeB = solid.edgeB
    for (e in edgeA.indices) {
        val a = edgeA[e]
        val b = edgeB[e]
        val avgZ = (rotZ[a] + rotZ[b]) * 0.5f
        val t = ((avgZ + 1f) * 0.5f).coerceIn(0f, 1f)
        val edgeAlpha = (alpha * 0.15f + t * alpha * 0.85f).coerceIn(0f, 1f)
        drawLine(
            color = color,
            start = Offset(projX[a], projY[a]),
            end = Offset(projX[b], projY[b]),
            strokeWidth = 2.0f,
            alpha = edgeAlpha
        )
    }
}

private class SolidDef(
    val vx: FloatArray,
    val vy: FloatArray,
    val vz: FloatArray,
    val faces: Array<IntArray>,
    val edgeA: IntArray,
    val edgeB: IntArray
) {
    val vertexCount: Int = vx.size

    companion object {
        fun build(vertices: List<Vec3>, facesList: List<List<Int>>): SolidDef {
            val vx = FloatArray(vertices.size) { vertices[it].x }
            val vy = FloatArray(vertices.size) { vertices[it].y }
            val vz = FloatArray(vertices.size) { vertices[it].z }
            val faces = Array(facesList.size) { facesList[it].toIntArray() }
            val edgeSet = LinkedHashSet<Pair<Int, Int>>()
            for (face in faces) {
                for (i in face.indices) {
                    val a = face[i]
                    val b = face[(i + 1) % face.size]
                    edgeSet += if (a < b) Pair(a, b) else Pair(b, a)
                }
            }
            val edgeList = edgeSet.toList()
            val edgeA = IntArray(edgeList.size) { edgeList[it].first }
            val edgeB = IntArray(edgeList.size) { edgeList[it].second }
            return SolidDef(vx, vy, vz, faces, edgeA, edgeB)
        }
    }
}

private enum class SolidType {
    CUBE, TETRAHEDRON, OCTAHEDRON, ICOSAHEDRON, PRISM;

    val def: SolidDef by lazy { buildDef() }

    private fun buildDef(): SolidDef = when (this) {
        CUBE -> SolidDef.build(
            listOf(Vec3(-1f, -1f, -1f), Vec3(1f, -1f, -1f), Vec3(1f, 1f, -1f), Vec3(-1f, 1f, -1f), Vec3(-1f, -1f, 1f), Vec3(1f, -1f, 1f), Vec3(1f, 1f, 1f), Vec3(-1f, 1f, 1f)),
            listOf(listOf(0, 3, 2, 1), listOf(4, 5, 6, 7), listOf(0, 1, 5, 4), listOf(3, 7, 6, 2), listOf(0, 4, 7, 3), listOf(1, 2, 6, 5))
        )
        TETRAHEDRON -> {
            val s = sqrt(2f / 3f)
            val t = sqrt(2f) / 3f
            val h = 1f / 3f
            SolidDef.build(
                listOf(Vec3(0f, 1f, 0f), Vec3(2f * s, -h, 0f), Vec3(-s, -h, sqrt(3f) * t), Vec3(-s, -h, -sqrt(3f) * t)),
                listOf(listOf(0, 1, 2), listOf(0, 2, 3), listOf(0, 3, 1), listOf(1, 3, 2))
            )
        }
        OCTAHEDRON -> SolidDef.build(
            listOf(Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(-1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, -1f, 0f)),
            listOf(listOf(0, 1, 2), listOf(0, 2, 3), listOf(0, 3, 4), listOf(0, 4, 1), listOf(5, 2, 1), listOf(5, 3, 2), listOf(5, 4, 3), listOf(5, 1, 4))
        )
        ICOSAHEDRON -> {
            val phi = (1f + sqrt(5f)) / 2f
            val n = 1f / sqrt(1f + phi * phi)
            val a = n
            val b = n * phi
            SolidDef.build(
                listOf(Vec3(0f, a, b), Vec3(0f, -a, b), Vec3(0f, a, -b), Vec3(0f, -a, -b), Vec3(a, b, 0f), Vec3(-a, b, 0f), Vec3(a, -b, 0f), Vec3(-a, -b, 0f), Vec3(b, 0f, a), Vec3(-b, 0f, a), Vec3(b, 0f, -a), Vec3(-b, 0f, -a)),
                listOf(listOf(4, 0, 5), listOf(4, 5, 2), listOf(4, 2, 10), listOf(4, 10, 8), listOf(4, 8, 0), listOf(0, 8, 1), listOf(0, 1, 9), listOf(0, 9, 5), listOf(5, 9, 11), listOf(5, 11, 2), listOf(2, 11, 3), listOf(2, 3, 10), listOf(10, 3, 6), listOf(10, 6, 8), listOf(8, 6, 1), listOf(7, 1, 6), listOf(7, 6, 3), listOf(7, 3, 11), listOf(7, 11, 9), listOf(7, 9, 1))
            )
        }
        PRISM -> {
            val r = 1f
            val h = 0.9f
            val verts = List(6) { i ->
                val ang = i % 3 * 2f * PI.toFloat() / 3f - PI.toFloat() / 6f
                val y = if (i < 3) -h else h
                Vec3(cos(ang) * r, y, sin(ang) * r)
            }
            SolidDef.build(verts, listOf(listOf(2, 1, 0), listOf(3, 4, 5), listOf(0, 1, 4, 3), listOf(1, 2, 5, 4), listOf(2, 0, 3, 5)))
        }
    }
}

private data class SolidConfig(
    val cx: Float,
    val cy: Float,
    val fx1: Float,
    val fx2: Float,
    val fy1: Float,
    val fy2: Float,
    val ampX: Float,
    val ampY: Float,
    val rotSpeeds: Vec3,
    val solidType: SolidType,
    val depth: Float,
    val scale: Float,
    val colorIdx: Int
)
