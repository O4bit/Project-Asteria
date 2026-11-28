package space.o4bit.projectasteria.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.PathParser
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.model.satellite.SatelliteCategory
import space.o4bit.projectasteria.data.model.satellite.SatelliteLiveState
import space.o4bit.projectasteria.data.satellite.OrbitalPropagator
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private object EarthTextureCache {
    @Volatile
    private var cachedBitmap: Bitmap? = null

    fun getOrCreate(
        context: Context,
        oceanColorArgb: Int,
        landColorArgb: Int,
        coastColorArgb: Int,
        gridColorArgb: Int
    ): Bitmap {
        cachedBitmap?.takeIf { !it.isRecycled }?.let { return it }

        val width = 2048
        val height = 1024
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)

        val oceanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(0xFF0A1D36.toInt(), oceanColorArgb, 0xFF051326.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), oceanPaint)

        val polarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33B8E2FF
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height * (16f / 180f), polarPaint)
        canvas.drawRect(0f, height * (160f / 180f), width.toFloat(), height.toFloat(), polarPaint)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gridColorArgb
            strokeWidth = 1.4f
            style = Paint.Style.STROKE
        }
        for (lat in -60..60 step 30) {
            val y = ((90f - lat) / 180f) * height
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
        }
        for (lon in -150..150 step 30) {
            val x = ((lon + 180f) / 360f) * width
            canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint)
        }

        val pathStr = context.resources.openRawResource(R.raw.world_map_path)
            .bufferedReader().use { it.readText() }
        val worldPath = PathParser.createPathFromPathData(pathStr)
        val matrix = android.graphics.Matrix().apply {
            setScale(width / 360f, height / 180f)
        }
        val scaledPath = AndroidPath().apply {
            worldPath.transform(matrix, this)
        }

        val landPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = landColorArgb
            style = Paint.Style.FILL
        }
        canvas.drawPath(scaledPath, landPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = coastColorArgb
            alpha = 85
            strokeWidth = 3.2f
            style = Paint.Style.STROKE
        }
        canvas.drawPath(scaledPath, glowPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = coastColorArgb
            alpha = 215
            strokeWidth = 1.3f
            style = Paint.Style.STROKE
        }
        canvas.drawPath(scaledPath, borderPaint)

        cachedBitmap = bitmap
        return bitmap
    }
}

private class Earth3DRenderer(
    private val context: Context,
    private val clearColorArgb: Int,
    private val oceanColorArgb: Int,
    private val landColorArgb: Int,
    private val coastColorArgb: Int,
    private val gridColorArgb: Int,
    private val stationColor: FloatArray,
    private val scienceColor: FloatArray,
    private val selectedColor: FloatArray,
    private val density: Float
) : GLSurfaceView.Renderer {

    private var earthProgram = 0
    private var atmosphereProgram = 0
    private var lineProgram = 0
    private var pointProgram = 0
    private var earthTextureId = 0

    private lateinit var sphereVertexBuffer: FloatBuffer
    private lateinit var sphereTexBuffer: FloatBuffer
    private lateinit var sphereIndexBuffer: ShortBuffer
    private var sphereIndexCount = 0

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val lock = Any()

    private var viewportWidth = 1
    private var viewportHeight = 1

    private var yawDeg = 18f
    private var pitchDeg = 22f
    private var distance = 3.25f

    private var targetYawDeg: Float? = null
    private var targetPitchDeg: Float? = null

    private var satellitesSnapshot: List<SatelliteLiveState> = emptyList()
    private var selectedNoradIdSnapshot: Int? = null
    private var trackedNoradIdSnapshot: Int? = null
    private var pointBuffer: FloatBuffer = allocateFloatBuffer(3)
    private var orbitBuffer: FloatBuffer = allocateFloatBuffer(256 * 3)

    private var sunDir = floatArrayOf(1f, 0.25f, 0.2f)
    private var lastSunUpdateMs = 0L

    fun updateScene(
        satellites: List<SatelliteLiveState>,
        selectedNoradId: Int?,
        trackedNoradId: Int?
    ) {
        synchronized(lock) {
            satellitesSnapshot = satellites
            selectedNoradIdSnapshot = selectedNoradId
            trackedNoradIdSnapshot = trackedNoradId
            val tracked = satellites.firstOrNull { it.noradId == trackedNoradId }
            if (tracked != null) {
                targetYawDeg = tracked.longitude.toFloat()
                targetPitchDeg = tracked.latitude.toFloat().coerceIn(-75f, 75f)
            } else {
                targetYawDeg = null
                targetPitchDeg = null
            }
        }
    }

    fun dragByPixels(dxPx: Float, dyPx: Float) {
        synchronized(lock) {
            val sensitivity = 0.26f / (distance / 3.2f).coerceIn(0.6f, 1.8f)
            yawDeg = normalizeDeg(yawDeg - dxPx * sensitivity)
            pitchDeg = (pitchDeg + dyPx * sensitivity).coerceIn(-82f, 82f)
            targetYawDeg = null
            targetPitchDeg = null
            trackedNoradIdSnapshot = null
        }
    }

    fun zoomBy(scaleFactor: Float) {
        synchronized(lock) {
            distance = (distance / scaleFactor).coerceIn(1.85f, 5.8f)
        }
    }

    fun setZoomStep(delta: Float) {
        synchronized(lock) {
            distance = (distance + delta).coerceIn(1.85f, 5.8f)
        }
    }

    fun resetCamera(latDeg: Double = 20.0, lonDeg: Double = 0.0) {
        synchronized(lock) {
            distance = 3.25f
            yawDeg = lonDeg.toFloat()
            pitchDeg = latDeg.toFloat().coerceIn(-75f, 75f)
        }
    }

    fun pickSatelliteAt(tapX: Float, tapY: Float, maxRadiusPx: Float): Int? {
        val mvpCopy = FloatArray(16)
        val sats: List<SatelliteLiveState>
        val eye = FloatArray(3)
        val width: Int
        val height: Int
        synchronized(lock) {
            System.arraycopy(mvpMatrix, 0, mvpCopy, 0, 16)
            sats = satellitesSnapshot
            width = viewportWidth
            height = viewportHeight
            val yawRad = Math.toRadians(yawDeg.toDouble())
            val pitchRad = Math.toRadians(pitchDeg.toDouble())
            eye[0] = (distance * cos(pitchRad) * cos(yawRad)).toFloat()
            eye[1] = (distance * sin(pitchRad)).toFloat()
            eye[2] = (-distance * cos(pitchRad) * sin(yawRad)).toFloat()
        }
        if (width <= 1 || height <= 1 || sats.isEmpty()) return null

        val worldVec = FloatArray(4)
        val clipVec = FloatArray(4)
        var bestNoradId: Int? = null
        var bestDist = maxRadiusPx

        for (sat in sats) {
            if (isOccludedByEarth(eye[0], eye[1], eye[2], sat.glX, sat.glY, sat.glZ)) {
                continue
            }
            worldVec[0] = sat.glX
            worldVec[1] = sat.glY
            worldVec[2] = sat.glZ
            worldVec[3] = 1f
            Matrix.multiplyMV(clipVec, 0, mvpCopy, 0, worldVec, 0)
            if (clipVec[3] <= 0.001f) continue
            val ndcX = clipVec[0] / clipVec[3]
            val ndcY = clipVec[1] / clipVec[3]
            val screenX = (ndcX * 0.5f + 0.5f) * width
            val screenY = (1f - (ndcY * 0.5f + 0.5f)) * height
            val dist = hypot(screenX - tapX, screenY - tapY)
            if (dist < bestDist) {
                bestDist = dist
                bestNoradId = sat.noradId
            }
        }
        return bestNoradId
    }

    private fun isOccludedByEarth(
        ex: Float,
        ey: Float,
        ez: Float,
        sx: Float,
        sy: Float,
        sz: Float
    ): Boolean {
        val dx = sx - ex
        val dy = sy - ey
        val dz = sz - ez
        val denom = dx * dx + dy * dy + dz * dz
        if (denom < 1e-6f) return false
        val t = (-(ex * dx + ey * dy + ez * dz) / denom).coerceIn(0f, 1f)
        if (t >= 0.995f) return false
        val px = ex + t * dx
        val py = ey + t * dy
        val pz = ez + t * dz
        val distSq = px * px + py * py + pz * pz
        return distSq < 0.985f * 0.985f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val r = ((clearColorArgb shr 16) and 0xFF) / 255f
        val g = ((clearColorArgb shr 8) and 0xFF) / 255f
        val b = (clearColorArgb and 0xFF) / 255f
        GLES20.glClearColor(r, g, b, 0.95f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        buildSphereGeometry(stacks = 48, slices = 64)
        earthProgram = buildProgram(EARTH_VERTEX_SHADER, EARTH_FRAGMENT_SHADER)
        atmosphereProgram = buildProgram(ATMOSPHERE_VERTEX_SHADER, ATMOSPHERE_FRAGMENT_SHADER)
        lineProgram = buildProgram(SOLID_VERTEX_SHADER, SOLID_FRAGMENT_SHADER)
        pointProgram = buildProgram(POINT_VERTEX_SHADER, POINT_FRAGMENT_SHADER)

        val bitmap = EarthTextureCache.getOrCreate(
            context = context,
            oceanColorArgb = oceanColorArgb,
            landColorArgb = landColorArgb,
            coastColorArgb = coastColorArgb,
            gridColorArgb = gridColorArgb
        )
        earthTextureId = loadTexture(bitmap)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, safeW, safeH)
        val aspect = safeW.toFloat() / safeH.toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, 42f, aspect, 0.3f, 25f)
        synchronized(lock) {
            viewportWidth = safeW
            viewportHeight = safeH
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val now = System.currentTimeMillis()
        if (now - lastSunUpdateMs > 15_000L) {
            sunDir = OrbitalPropagator.subsolarUnitVector(now)
            lastSunUpdateMs = now
        }

        val sats: List<SatelliteLiveState>
        val selectedId: Int?
        val camYawRad: Double
        val camPitchRad: Double
        val camDist: Float
        synchronized(lock) {
            val tYaw = targetYawDeg
            val tPitch = targetPitchDeg
            if (tYaw != null && tPitch != null) {
                val deltaYaw = shortestAngleDiff(yawDeg, tYaw)
                yawDeg = normalizeDeg(yawDeg + deltaYaw * 0.14f)
                pitchDeg = (pitchDeg + (tPitch - pitchDeg) * 0.14f).coerceIn(-82f, 82f)
            }
            sats = satellitesSnapshot
            selectedId = selectedNoradIdSnapshot
            camYawRad = Math.toRadians(yawDeg.toDouble())
            camPitchRad = Math.toRadians(pitchDeg.toDouble())
            camDist = distance
        }

        val eyeX = (camDist * cos(camPitchRad) * cos(camYawRad)).toFloat()
        val eyeY = (camDist * sin(camPitchRad)).toFloat()
        val eyeZ = (-camDist * cos(camPitchRad) * sin(camYawRad)).toFloat()
        val camLen = hypot(hypot(eyeX, eyeY), eyeZ).coerceAtLeast(1e-4f)
        val camDirX = eyeX / camLen
        val camDirY = eyeY / camLen
        val camDirZ = eyeZ / camLen

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        drawEarthSphere(camDirX, camDirY, camDirZ)
        drawAtmosphereHalo(camDirX, camDirY, camDirZ)
        drawSatelliteOrbits(sats, selectedId)
        drawSatelliteMarkers(sats, selectedId)
    }

    private fun drawEarthSphere(camDirX: Float, camDirY: Float, camDirZ: Float) {
        GLES20.glUseProgram(earthProgram)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)

        val posHandle = GLES20.glGetAttribLocation(earthProgram, "aPosition")
        val texHandle = GLES20.glGetAttribLocation(earthProgram, "aTexCoord")
        val mvpHandle = GLES20.glGetUniformLocation(earthProgram, "uMvpMatrix")
        val sunHandle = GLES20.glGetUniformLocation(earthProgram, "uSunDir")
        val camHandle = GLES20.glGetUniformLocation(earthProgram, "uCameraDir")
        val samplerHandle = GLES20.glGetUniformLocation(earthProgram, "uTexture")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(sunHandle, sunDir[0], sunDir[1], sunDir[2])
        GLES20.glUniform3f(camHandle, camDirX, camDirY, camDirZ)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, earthTextureId)
        GLES20.glUniform1i(samplerHandle, 0)

        sphereVertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 12, sphereVertexBuffer)

        sphereTexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(texHandle)
        GLES20.glVertexAttribPointer(texHandle, 2, GLES20.GL_FLOAT, false, 8, sphereTexBuffer)

        sphereIndexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, sphereIndexCount, GLES20.GL_UNSIGNED_SHORT, sphereIndexBuffer)

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisableVertexAttribArray(texHandle)
    }

    private fun drawAtmosphereHalo(camDirX: Float, camDirY: Float, camDirZ: Float) {
        GLES20.glUseProgram(atmosphereProgram)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)

        val scaleMatrix = FloatArray(16)
        Matrix.setIdentityM(scaleMatrix, 0)
        Matrix.scaleM(scaleMatrix, 0, 1.045f, 1.045f, 1.045f)
        val haloMvp = FloatArray(16)
        Matrix.multiplyMM(haloMvp, 0, mvpMatrix, 0, scaleMatrix, 0)

        val posHandle = GLES20.glGetAttribLocation(atmosphereProgram, "aPosition")
        val mvpHandle = GLES20.glGetUniformLocation(atmosphereProgram, "uMvpMatrix")
        val camHandle = GLES20.glGetUniformLocation(atmosphereProgram, "uCameraDir")
        val sunHandle = GLES20.glGetUniformLocation(atmosphereProgram, "uSunDir")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, haloMvp, 0)
        GLES20.glUniform3f(camHandle, camDirX, camDirY, camDirZ)
        GLES20.glUniform3f(sunHandle, sunDir[0], sunDir[1], sunDir[2])

        sphereVertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 12, sphereVertexBuffer)

        sphereIndexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, sphereIndexCount, GLES20.GL_UNSIGNED_SHORT, sphereIndexBuffer)

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawSatelliteOrbits(sats: List<SatelliteLiveState>, selectedId: Int?) {
        if (sats.isEmpty()) return
        GLES20.glUseProgram(lineProgram)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val posHandle = GLES20.glGetAttribLocation(lineProgram, "aPosition")
        val mvpHandle = GLES20.glGetUniformLocation(lineProgram, "uMvpMatrix")
        val colorHandle = GLES20.glGetUniformLocation(lineProgram, "uColor")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glEnableVertexAttribArray(posHandle)

        for (sat in sats) {
            val pts = sat.orbitPoints
            if (pts.size < 6) continue
            if (orbitBuffer.capacity() < pts.size) {
                orbitBuffer = allocateFloatBuffer(pts.size)
            }
            orbitBuffer.clear()
            orbitBuffer.put(pts)
            orbitBuffer.position(0)
            GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 12, orbitBuffer)

            val isHighlighted = sat.noradId == selectedId || sat.noradId == 25544
            val baseColor = when {
                sat.noradId == selectedId -> selectedColor
                sat.category == SatelliteCategory.STATIONS_AND_TELESCOPES -> stationColor
                else -> scienceColor
            }
            val alpha = when {
                sat.noradId == selectedId -> 0.85f
                sat.noradId == 25544 -> 0.48f
                else -> 0.22f
            }
            GLES20.glLineWidth(if (isHighlighted) 3.0f else 1.3f)
            GLES20.glUniform4f(colorHandle, baseColor[0], baseColor[1], baseColor[2], alpha)
            GLES20.glDrawArrays(GLES20.GL_LINE_STRIP, 0, pts.size / 3)
        }

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawSatelliteMarkers(sats: List<SatelliteLiveState>, selectedId: Int?) {
        if (sats.isEmpty()) return
        GLES20.glUseProgram(pointProgram)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val posHandle = GLES20.glGetAttribLocation(pointProgram, "aPosition")
        val mvpHandle = GLES20.glGetUniformLocation(pointProgram, "uMvpMatrix")
        val sizeHandle = GLES20.glGetUniformLocation(pointProgram, "uPointSize")
        val colorHandle = GLES20.glGetUniformLocation(pointProgram, "uColor")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glEnableVertexAttribArray(posHandle)

        val ordered = sats.sortedBy { if (it.noradId == selectedId) 1 else 0 }
        for (sat in ordered) {
            pointBuffer.clear()
            pointBuffer.put(sat.glX)
            pointBuffer.put(sat.glY)
            pointBuffer.put(sat.glZ)
            pointBuffer.position(0)
            GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 12, pointBuffer)

            val isSelected = sat.noradId == selectedId
            val isIss = sat.noradId == 25544
            val baseColor = when {
                isSelected -> selectedColor
                sat.category == SatelliteCategory.STATIONS_AND_TELESCOPES -> stationColor
                else -> scienceColor
            }
            val sizePx = when {
                isSelected -> 26f * density
                isIss -> 20f * density
                else -> 14f * density
            }
            GLES20.glUniform1f(sizeHandle, sizePx)
            GLES20.glUniform4f(colorHandle, baseColor[0], baseColor[1], baseColor[2], 1f)
            GLES20.glDrawArrays(GLES20.GL_POINTS, 0, 1)
        }

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun buildSphereGeometry(stacks: Int, slices: Int) {
        val vertexCount = (stacks + 1) * (slices + 1)
        val vertices = FloatArray(vertexCount * 3)
        val texCoords = FloatArray(vertexCount * 2)
        val indices = ShortArray(stacks * slices * 6)

        var vIdx = 0
        var tIdx = 0
        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val lat = (PI / 2.0) - v * PI
            val cosLat = cos(lat).toFloat()
            val sinLat = sin(lat).toFloat()
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val lon = -PI + u * (2.0 * PI)
                vertices[vIdx++] = cosLat * cos(lon).toFloat()
                vertices[vIdx++] = sinLat
                vertices[vIdx++] = -cosLat * sin(lon).toFloat()
                texCoords[tIdx++] = u
                texCoords[tIdx++] = v
            }
        }

        var idx = 0
        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val topLeft = (i * stride + j).toShort()
                val topRight = (topLeft + 1).toShort()
                val bottomLeft = ((i + 1) * stride + j).toShort()
                val bottomRight = (bottomLeft + 1).toShort()
                indices[idx++] = topLeft
                indices[idx++] = bottomLeft
                indices[idx++] = topRight
                indices[idx++] = topRight
                indices[idx++] = bottomLeft
                indices[idx++] = bottomRight
            }
        }

        sphereIndexCount = indices.size
        sphereVertexBuffer = allocateFloatBuffer(vertices.size).apply {
            put(vertices)
            position(0)
        }
        sphereTexBuffer = allocateFloatBuffer(texCoords.size).apply {
            put(texCoords)
            position(0)
        }
        sphereIndexBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .apply {
                put(indices)
                position(0)
            }
    }

    private fun loadTexture(bitmap: Bitmap): Int {
        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        val texId = texIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        return texId
    }

    private fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun allocateFloatBuffer(capacity: Int): FloatBuffer =
        ByteBuffer.allocateDirect(capacity * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()

    private fun normalizeDeg(deg: Float): Float {
        var d = ((deg + 180f) % 360f + 360f) % 360f - 180f
        if (d < -180f) d += 360f
        return d
    }

    private fun shortestAngleDiff(fromDeg: Float, toDeg: Float): Float {
        return normalizeDeg(toDeg - fromDeg)
    }

    companion object {
        private const val EARTH_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPosition;
            attribute vec2 aTexCoord;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            void main() {
                vNormal = normalize(aPosition);
                vTexCoord = aTexCoord;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val EARTH_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform vec3 uSunDir;
            uniform vec3 uCameraDir;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            void main() {
                vec4 texColor = texture2D(uTexture, vTexCoord);
                vec3 n = normalize(vNormal);
                vec3 sun = normalize(uSunDir);
                float ndotl = dot(n, sun);
                float dayFactor = smoothstep(-0.14, 0.22, ndotl);
                float terminator = exp(-ndotl * ndotl * 24.0);
                vec3 halfVec = normalize(sun + normalize(uCameraDir));
                float spec = pow(max(dot(n, halfVec), 0.0), 24.0) * smoothstep(0.05, 0.35, ndotl);
                vec3 dayColor = texColor.rgb * (0.72 + 0.48 * max(ndotl, 0.0)) + vec3(0.10, 0.20, 0.34) * spec;
                vec3 nightColor = texColor.rgb * 0.28 + vec3(0.015, 0.028, 0.055);
                vec3 color = mix(nightColor, dayColor, dayFactor);
                color += vec3(0.18, 0.09, 0.04) * terminator * 0.32;
                gl_FragColor = vec4(color, 1.0);
            }
        """

        private const val ATMOSPHERE_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPosition;
            varying vec3 vNormal;
            void main() {
                vNormal = normalize(aPosition);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val ATMOSPHERE_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uCameraDir;
            uniform vec3 uSunDir;
            varying vec3 vNormal;
            void main() {
                vec3 n = normalize(vNormal);
                float rim = pow(clamp(1.0 - max(dot(n, normalize(uCameraDir)), 0.0), 0.0, 1.0), 3.0);
                float sunBias = 0.45 + 0.55 * smoothstep(-0.4, 0.6, dot(n, normalize(uSunDir)));
                gl_FragColor = vec4(0.28, 0.64, 1.0, rim * 0.68 * sunBias);
            }
        """

        private const val SOLID_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPosition;
            void main() {
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val SOLID_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """

        private const val POINT_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform float uPointSize;
            attribute vec3 aPosition;
            void main() {
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
                gl_PointSize = uPointSize;
            }
        """

        private const val POINT_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                vec2 d = gl_PointCoord - vec2(0.5);
                float dist = length(d);
                if (dist > 0.5) discard;
                float core = 1.0 - smoothstep(0.14, 0.26, dist);
                float glow = pow(max(0.0, 1.0 - dist * 2.0), 1.8);
                vec3 rgb = mix(uColor.rgb * 0.9, vec3(1.0), core * 0.85);
                gl_FragColor = vec4(rgb, clamp(core + glow * 0.65, 0.0, 1.0) * uColor.a);
            }
        """
    }
}

private class InteractiveEarthSurfaceView(
    context: Context,
    private val renderer: Earth3DRenderer,
    private val pickRadiusPx: Float,
    private val onUserDrag: () -> Unit,
    private val onSatelliteTapped: (Int) -> Unit
) : GLSurfaceView(context) {

    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var downTimeMs = 0L
    private var movedDistancePx = 0f
    private var activePointerId = MotionEvent.INVALID_POINTER_ID

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                renderer.zoomBy(detector.scaleFactor)
                return true
            }
        }
    )

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                activePointerId = event.getPointerId(0)
                downX = event.x
                downY = event.y
                lastX = event.x
                lastY = event.y
                downTimeMs = System.currentTimeMillis()
                movedDistancePx = 0f
            }
            MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                if (!scaleDetector.isInProgress) {
                    val idx = event.findPointerIndex(activePointerId)
                    if (idx >= 0) {
                        val x = event.getX(idx)
                        val y = event.getY(idx)
                        val dx = x - lastX
                        val dy = y - lastY
                        movedDistancePx += hypot(dx, dy)
                        if (abs(dx) > 0.1f || abs(dy) > 0.1f) {
                            onUserDrag()
                            renderer.dragByPixels(dx, dy)
                        }
                        lastX = x
                        lastY = y
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                val duration = System.currentTimeMillis() - downTimeMs
                if (movedDistancePx < 24f && duration < 320L && !scaleDetector.isInProgress) {
                    val picked = renderer.pickSatelliteAt(event.x, event.y, pickRadiusPx)
                    if (picked != null) {
                        onSatelliteTapped(picked)
                    }
                }
                activePointerId = MotionEvent.INVALID_POINTER_ID
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                activePointerId = MotionEvent.INVALID_POINTER_ID
            }
        }
        return true
    }
}

@Composable
fun Earth3DGlobeView(
    satellites: List<SatelliteLiveState>,
    selectedNoradId: Int?,
    trackedNoradId: Int?,
    onSatelliteSelected: (Int) -> Unit,
    onUserDrag: () -> Unit,
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current

    val clearColorArgb = MaterialTheme.colorScheme.surfaceContainerLowest.toArgb()
    val oceanColorArgb = 0xFF0A2442.toInt()
    val landColorArgb = MaterialTheme.colorScheme.secondaryContainer.toArgb()
    val coastColorArgb = MaterialTheme.colorScheme.primary.toArgb()
    val gridColorArgb = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f).toArgb()

    val stationColorVec = remember { floatArrayOf(0.32f, 0.85f, 1.0f) }
    val scienceColorVec = remember { floatArrayOf(0.45f, 0.94f, 0.68f) }
    val selectedColorVec = remember { floatArrayOf(1.0f, 0.78f, 0.28f) }

    val renderer = remember {
        Earth3DRenderer(
            context = context.applicationContext,
            clearColorArgb = clearColorArgb,
            oceanColorArgb = oceanColorArgb,
            landColorArgb = landColorArgb,
            coastColorArgb = coastColorArgb,
            gridColorArgb = gridColorArgb,
            stationColor = stationColorVec,
            scienceColor = scienceColorVec,
            selectedColor = selectedColorVec,
            density = density
        )
    }

    var hintDismissed by remember { mutableStateOf(false) }

    val glSurfaceRef = remember { mutableStateOf<InteractiveEarthSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner, isActive) {
        val view = glSurfaceRef.value
        if (isActive) {
            view?.onResume()
        } else {
            view?.onPause()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (isActive) glSurfaceRef.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceRef.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceRef.value?.onPause()
        }
    }

    val cornerPx = with(LocalDensity.current) { 24.dp.toPx() }
    val pickRadiusPx = with(LocalDensity.current) { 36.dp.toPx() }
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.clip(RoundedCornerShape(24.dp))
    ) {
        AndroidView(
            factory = { ctx ->
                InteractiveEarthSurfaceView(
                    context = ctx,
                    renderer = renderer,
                    pickRadiusPx = pickRadiusPx,
                    onUserDrag = onUserDrag,
                    onSatelliteTapped = { id ->
                        hintDismissed = true
                        onSatelliteSelected(id)
                    }
                ).apply {
                    clipToOutline = true
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            outline.setRoundRect(0, 0, view.width, view.height, cornerPx)
                        }
                    }
                    glSurfaceRef.value = this
                }
            },
            update = { view ->
                renderer.updateScene(satellites, selectedNoradId, trackedNoradId)
                if (isActive) {
                    view.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                } else {
                    view.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surfaceHigh.copy(alpha = 0.86f),
            border = BorderStroke(0.8.dp, outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendRow(color = Color(0xFF52D9FF), label = "Stations & Telescopes")
                LegendRow(color = Color(0xFF73F0AD), label = "Science & Weather")
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    val tracked = satellites.firstOrNull { it.noradId == (trackedNoradId ?: 25544) }
                    renderer.resetCamera(
                        latDeg = tracked?.latitude ?: 20.0,
                        lonDeg = tracked?.longitude ?: 0.0
                    )
                    onResetCamera()
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = surfaceHigh.copy(alpha = 0.9f),
                    contentColor = primaryColor
                ),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Center camera",
                    modifier = Modifier.size(18.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = surfaceHigh.copy(alpha = 0.9f),
                border = BorderStroke(0.8.dp, outlineVariant.copy(alpha = 0.4f))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { renderer.setZoomStep(-0.45f) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Zoom in",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = { renderer.setZoomStep(0.45f) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Zoom out",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (!hintDismissed) {
            Surface(
                shape = RoundedCornerShape(50),
                color = surfaceHigh.copy(alpha = 0.85f),
                border = BorderStroke(0.8.dp, outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = "Drag to rotate • Tap satellite for info",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 10.sp
        )
    }
}
