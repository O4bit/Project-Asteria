package space.o4bit.projectasteria.ui.components

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Outline
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

private const val MIN_GLOBE_DISTANCE = 1.65f
private const val DEFAULT_GLOBE_DISTANCE = 3.15f
private const val MAX_GLOBE_DISTANCE = 4.45f
private const val DEFAULT_FULLSCREEN_GLOBE_DISTANCE = 4.8f
private const val MAX_FULLSCREEN_GLOBE_DISTANCE = 10.5f

internal data class EarthCameraState(
    val yawDeg: Float,
    val pitchDeg: Float,
    val distance: Float
)

internal class EarthCameraMemory {
    var state: EarthCameraState? = null
}

private data class EarthCameraFocus(
    val startedAtMs: Long,
    val yawOffsetDeg: Float,
    val pitchOffsetDeg: Float
)

private data class EarthTextureSet(
    val dayBitmap: Bitmap,
    val nightBitmap: Bitmap,
    val cloudsBitmap: Bitmap
)

private object EarthTextureCache {
    @Volatile
    private var cachedSet: EarthTextureSet? = null

    fun getOrCreate(context: Context): EarthTextureSet {
        cachedSet?.takeIf {
            !it.dayBitmap.isRecycled && !it.nightBitmap.isRecycled && !it.cloudsBitmap.isRecycled
        }?.let { return it }

        val options = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val day = BitmapFactory.decodeResource(context.resources, R.drawable.earth_day_map, options)
        val night = BitmapFactory.decodeResource(context.resources, R.drawable.earth_night_map, options)
        val clouds = BitmapFactory.decodeResource(context.resources, R.drawable.earth_clouds_map, options)
        val set = EarthTextureSet(dayBitmap = day, nightBitmap = night, cloudsBitmap = clouds)
        cachedSet = set
        return set
    }
}

private class Earth3DRenderer(
    private val context: Context,
    private val stationColor: FloatArray,
    private val scienceColor: FloatArray,
    private val selectedColor: FloatArray,
    private val density: Float,
    private val isFullscreen: Boolean
) : GLSurfaceView.Renderer {

    private val defaultDistance = if (isFullscreen) DEFAULT_FULLSCREEN_GLOBE_DISTANCE else DEFAULT_GLOBE_DISTANCE
    private val maxDistance = if (isFullscreen) MAX_FULLSCREEN_GLOBE_DISTANCE else MAX_GLOBE_DISTANCE

    private var earthProgram = 0
    private var cloudsProgram = 0
    private var atmosphereProgram = 0
    private var starProgram = 0
    private var lineProgram = 0
    private var pointProgram = 0

    private var dayTextureId = 0
    private var nightTextureId = 0
    private var cloudsTextureId = 0

    private lateinit var sphereVertexBuffer: FloatBuffer
    private lateinit var sphereTexBuffer: FloatBuffer
    private lateinit var sphereIndexBuffer: ShortBuffer
    private var sphereIndexCount = 0

    private lateinit var starBuffer: FloatBuffer
    private var starCount = 0

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val lock = Any()

    private var viewportWidth = 1
    private var viewportHeight = 1

    private var yawDeg = 18f
    private var pitchDeg = 22f
    private var distance = defaultDistance
    private var targetDistance = defaultDistance
    private var velYaw = 0f
    private var velPitch = 0f

    private var targetYawDeg: Float? = null
    private var targetPitchDeg: Float? = null
    private var cameraFocus: EarthCameraFocus? = null

    private var satellitesSnapshot: List<SatelliteLiveState> = emptyList()
    private var selectedNoradIdSnapshot: Int? = null
    private var trackedNoradIdSnapshot: Int? = null
    private var showAllOrbitsSnapshot = false

    private var pointBuffer: FloatBuffer = allocateFloatBuffer(3)
    private var orbitBuffer: FloatBuffer = allocateFloatBuffer(256 * 3)

    private var sunDir = floatArrayOf(1f, 0.25f, 0.2f)
    private var lastSunUpdateMs = 0L
    private val startTimeMs = SystemClock.uptimeMillis()

    fun updateScene(
        satellites: List<SatelliteLiveState>,
        selectedNoradId: Int?,
        trackedNoradId: Int?,
        showAllOrbits: Boolean
    ) {
        synchronized(lock) {
            satellitesSnapshot = satellites
            selectedNoradIdSnapshot = selectedNoradId
            showAllOrbitsSnapshot = showAllOrbits
            val tracked = satellites.firstOrNull { it.noradId == trackedNoradId }
            if (tracked != null) {
                val longitude = tracked.longitude.toFloat()
                val latitude = tracked.latitude.toFloat().coerceIn(-89f, 89f)
                if (trackedNoradIdSnapshot != trackedNoradId || targetYawDeg == null) {
                    val markerRadius = hypot(hypot(tracked.glX, tracked.glY), tracked.glZ)
                    val focusDistance = if (isFullscreen) targetDistance else 2.85f
                    targetDistance = focusDistance.coerceAtLeast(markerRadius + 0.6f)
                    if (ValueAnimator.areAnimatorsEnabled()) {
                        cameraFocus = EarthCameraFocus(
                            startedAtMs = SystemClock.uptimeMillis(),
                            yawOffsetDeg = -shortestAngleDiff(yawDeg, longitude),
                            pitchOffsetDeg = pitchDeg - latitude
                        )
                    } else {
                        yawDeg = normalizeDeg(longitude)
                        pitchDeg = latitude
                        distance = targetDistance
                    }
                }
                targetYawDeg = longitude
                targetPitchDeg = latitude
                velYaw = 0f
                velPitch = 0f
            } else {
                targetYawDeg = null
                targetPitchDeg = null
                cameraFocus = null
            }
            trackedNoradIdSnapshot = trackedNoradId
        }
    }

    fun dragByPixels(dxPx: Float, dyPx: Float) {
        synchronized(lock) {
            val minDim = min(viewportWidth, viewportHeight).coerceAtLeast(360).toFloat()
            val zoomFactor = ((distance - 0.85f) / (DEFAULT_GLOBE_DISTANCE - 0.85f)).coerceIn(0.30f, 1.45f)
            val degPerPx = (108f / minDim) * zoomFactor
            val dYaw = (-dxPx * degPerPx).coerceIn(-12f, 12f)
            val dPitch = (dyPx * degPerPx).coerceIn(-10f, 10f)
            yawDeg = normalizeDeg(yawDeg + dYaw)
            pitchDeg = (pitchDeg + dPitch).coerceIn(-82f, 82f)
            velYaw = (velYaw * 0.42f + dYaw * 0.58f).coerceIn(-3.6f, 3.6f)
            velPitch = (velPitch * 0.42f + dPitch * 0.58f).coerceIn(-2.6f, 2.6f)
            targetYawDeg = null
            targetPitchDeg = null
            cameraFocus = null
            trackedNoradIdSnapshot = null
        }
    }

    fun cancelVelocity() {
        synchronized(lock) {
            velYaw = 0f
            velPitch = 0f
        }
    }

    fun zoomBy(scaleFactor: Float) {
        synchronized(lock) {
            val safeScale = scaleFactor.coerceIn(0.86f, 1.16f)
            targetDistance = (targetDistance / safeScale).coerceIn(MIN_GLOBE_DISTANCE, maxDistance)
        }
    }

    fun setZoomStep(delta: Float) {
        synchronized(lock) {
            targetDistance = (targetDistance + delta).coerceIn(MIN_GLOBE_DISTANCE, maxDistance)
        }
    }

    fun getCameraState(): EarthCameraState = synchronized(lock) {
        EarthCameraState(yawDeg = yawDeg, pitchDeg = pitchDeg, distance = distance)
    }

    fun setCameraState(state: EarthCameraState) {
        synchronized(lock) {
            yawDeg = normalizeDeg(state.yawDeg)
            pitchDeg = state.pitchDeg.coerceIn(-82f, 82f)
            distance = state.distance.coerceIn(MIN_GLOBE_DISTANCE, maxDistance)
            targetDistance = distance
            cameraFocus = null
            velYaw = 0f
            velPitch = 0f
        }
    }

    fun resetCamera(latDeg: Double = 20.0, lonDeg: Double = 0.0) {
        synchronized(lock) {
            targetDistance = defaultDistance
            yawDeg = lonDeg.toFloat()
            pitchDeg = latDeg.toFloat().coerceIn(-75f, 75f)
            cameraFocus = null
            velYaw = 0f
            velPitch = 0f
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
        GLES20.glClearColor(6f / 255f, 9f / 255f, 17f / 255f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        buildSphereGeometry(stacks = 72, slices = 128)
        buildStarfield(count = 320)

        earthProgram = buildProgram(EARTH_VERTEX_SHADER, EARTH_FRAGMENT_SHADER)
        cloudsProgram = buildProgram(CLOUDS_VERTEX_SHADER, CLOUDS_FRAGMENT_SHADER)
        atmosphereProgram = buildProgram(ATMOSPHERE_VERTEX_SHADER, ATMOSPHERE_FRAGMENT_SHADER)
        starProgram = buildProgram(STAR_VERTEX_SHADER, STAR_FRAGMENT_SHADER)
        lineProgram = buildProgram(SOLID_VERTEX_SHADER, SOLID_FRAGMENT_SHADER)
        pointProgram = buildProgram(POINT_VERTEX_SHADER, POINT_FRAGMENT_SHADER)

        val textures = EarthTextureCache.getOrCreate(context)
        dayTextureId = loadTexture(textures.dayBitmap)
        nightTextureId = loadTexture(textures.nightBitmap)
        cloudsTextureId = loadTexture(textures.cloudsBitmap)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, safeW, safeH)
        val aspect = safeW.toFloat() / safeH.toFloat()
        val verticalFovDeg = if (aspect < 1f) {
            val halfHorizontalTan = tan(Math.toRadians(22.0))
            Math.toDegrees(2.0 * atan(halfHorizontalTan / aspect.coerceAtLeast(0.35f).toDouble()))
                .toFloat()
                .coerceIn(42f, 76f)
        } else {
            42f
        }
        Matrix.perspectiveM(projectionMatrix, 0, verticalFovDeg, aspect, 0.3f, 35f)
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
        val frameTimeMs = SystemClock.uptimeMillis()
        val elapsedSec = (frameTimeMs - startTimeMs) / 1000f

        val sats: List<SatelliteLiveState>
        val selectedId: Int?
        val showAllOrbits: Boolean
        val camYawRad: Double
        val camPitchRad: Double
        val camDist: Float
        synchronized(lock) {
            val tYaw = targetYawDeg
            val tPitch = targetPitchDeg
            if (tYaw != null && tPitch != null) {
                val focus = cameraFocus
                if (focus != null) {
                    val progress = ((frameTimeMs - focus.startedAtMs) / 820f).coerceIn(0f, 1f)
                    val remaining = 1f - FastOutSlowInEasing.transform(progress)
                    yawDeg = normalizeDeg(tYaw + focus.yawOffsetDeg * remaining)
                    pitchDeg = (tPitch + focus.pitchOffsetDeg * remaining).coerceIn(-89f, 89f)
                    if (progress >= 1f) cameraFocus = null
                } else {
                    val deltaYaw = shortestAngleDiff(yawDeg, tYaw)
                    yawDeg = normalizeDeg(yawDeg + deltaYaw * 0.14f)
                    pitchDeg += (tPitch - pitchDeg) * 0.14f
                }
            } else if (abs(velYaw) > 0.01f || abs(velPitch) > 0.01f) {
                yawDeg = normalizeDeg(yawDeg + velYaw)
                pitchDeg = (pitchDeg + velPitch).coerceIn(-82f, 82f)
                velYaw *= 0.91f
                velPitch *= 0.91f
                if (abs(velYaw) <= 0.01f) velYaw = 0f
                if (abs(velPitch) <= 0.01f) velPitch = 0f
            }
            if (abs(targetDistance - distance) > 0.002f) {
                distance += (targetDistance - distance) * 0.28f
            } else {
                distance = targetDistance
            }
            sats = satellitesSnapshot
            selectedId = selectedNoradIdSnapshot ?: trackedNoradIdSnapshot
            showAllOrbits = showAllOrbitsSnapshot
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

        drawStarfield()
        drawEarthSphere(camDirX, camDirY, camDirZ)
        drawCloudsLayer(elapsedSec)
        drawAtmosphereHalo(camDirX, camDirY, camDirZ)
        drawSatelliteOrbits(sats, selectedId, showAllOrbits)
        drawSatelliteMarkers(sats, selectedId, elapsedSec)
    }

    private fun drawStarfield() {
        if (starCount <= 0) return
        GLES20.glUseProgram(starProgram)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        val posHandle = GLES20.glGetAttribLocation(starProgram, "aPosition")
        val sizeHandle = GLES20.glGetAttribLocation(starProgram, "aSize")
        val colorHandle = GLES20.glGetAttribLocation(starProgram, "aColor")
        val mvpHandle = GLES20.glGetUniformLocation(starProgram, "uMvpMatrix")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)

        val strideBytes = 7 * 4
        starBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, strideBytes, starBuffer)

        starBuffer.position(3)
        GLES20.glEnableVertexAttribArray(sizeHandle)
        GLES20.glVertexAttribPointer(sizeHandle, 1, GLES20.GL_FLOAT, false, strideBytes, starBuffer)

        starBuffer.position(4)
        GLES20.glEnableVertexAttribArray(colorHandle)
        GLES20.glVertexAttribPointer(colorHandle, 3, GLES20.GL_FLOAT, false, strideBytes, starBuffer)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starCount)

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisableVertexAttribArray(sizeHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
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
        val daySamplerHandle = GLES20.glGetUniformLocation(earthProgram, "uDayTexture")
        val nightSamplerHandle = GLES20.glGetUniformLocation(earthProgram, "uNightTexture")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(sunHandle, sunDir[0], sunDir[1], sunDir[2])
        GLES20.glUniform3f(camHandle, camDirX, camDirY, camDirZ)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, dayTextureId)
        GLES20.glUniform1i(daySamplerHandle, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, nightTextureId)
        GLES20.glUniform1i(nightSamplerHandle, 1)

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

    private fun drawCloudsLayer(elapsedSec: Float) {
        GLES20.glUseProgram(cloudsProgram)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        val scaleMatrix = FloatArray(16)
        Matrix.setIdentityM(scaleMatrix, 0)
        Matrix.scaleM(scaleMatrix, 0, 1.010f, 1.010f, 1.010f)
        val cloudMvp = FloatArray(16)
        Matrix.multiplyMM(cloudMvp, 0, mvpMatrix, 0, scaleMatrix, 0)

        val posHandle = GLES20.glGetAttribLocation(cloudsProgram, "aPosition")
        val texHandle = GLES20.glGetAttribLocation(cloudsProgram, "aTexCoord")
        val mvpHandle = GLES20.glGetUniformLocation(cloudsProgram, "uMvpMatrix")
        val offsetHandle = GLES20.glGetUniformLocation(cloudsProgram, "uCloudOffset")
        val sunHandle = GLES20.glGetUniformLocation(cloudsProgram, "uSunDir")
        val samplerHandle = GLES20.glGetUniformLocation(cloudsProgram, "uCloudsTexture")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, cloudMvp, 0)
        GLES20.glUniform1f(offsetHandle, (elapsedSec * 0.00045f) % 1f)
        GLES20.glUniform3f(sunHandle, sunDir[0], sunDir[1], sunDir[2])

        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, cloudsTextureId)
        GLES20.glUniform1i(samplerHandle, 2)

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
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawAtmosphereHalo(camDirX: Float, camDirY: Float, camDirZ: Float) {
        GLES20.glUseProgram(atmosphereProgram)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)

        val scaleMatrix = FloatArray(16)
        Matrix.setIdentityM(scaleMatrix, 0)
        Matrix.scaleM(scaleMatrix, 0, 1.072f, 1.072f, 1.072f)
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

    private fun drawSatelliteOrbits(
        sats: List<SatelliteLiveState>,
        selectedId: Int?,
        showAllOrbits: Boolean
    ) {
        if (sats.isEmpty()) return
        GLES20.glUseProgram(lineProgram)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val posHandle = GLES20.glGetAttribLocation(lineProgram, "aPosition")
        val mvpHandle = GLES20.glGetUniformLocation(lineProgram, "uMvpMatrix")
        val colorHandle = GLES20.glGetUniformLocation(lineProgram, "uColor")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glEnableVertexAttribArray(posHandle)

        val ordered = sats.sortedBy { if (it.noradId == selectedId) 1 else 0 }
        for (sat in ordered) {
            val isSelected = sat.noradId == selectedId
            val isIss = sat.noradId == 25544
            if (!showAllOrbits && !isSelected && !isIss) continue

            val pts = sat.orbitPoints
            if (pts.size < 6) continue
            if (orbitBuffer.capacity() < pts.size) {
                orbitBuffer = allocateFloatBuffer(pts.size)
            }
            orbitBuffer.clear()
            orbitBuffer.put(pts)
            orbitBuffer.position(0)
            GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 12, orbitBuffer)

            val baseColor = when {
                isSelected -> selectedColor
                sat.category == SatelliteCategory.STATIONS_AND_TELESCOPES -> stationColor
                else -> scienceColor
            }

            if (isSelected) {
                GLES20.glLineWidth(4.5f)
                GLES20.glUniform4f(colorHandle, baseColor[0], baseColor[1], baseColor[2], 0.24f)
                GLES20.glDrawArrays(GLES20.GL_LINE_STRIP, 0, pts.size / 3)

                GLES20.glLineWidth(2.0f)
                GLES20.glUniform4f(colorHandle, baseColor[0], baseColor[1], baseColor[2], 0.90f)
                GLES20.glDrawArrays(GLES20.GL_LINE_STRIP, 0, pts.size / 3)
            } else {
                val alpha = if (isIss && !showAllOrbits) 0.08f else 0.14f
                GLES20.glLineWidth(1.2f)
                GLES20.glUniform4f(colorHandle, baseColor[0], baseColor[1], baseColor[2], alpha)
                GLES20.glDrawArrays(GLES20.GL_LINE_STRIP, 0, pts.size / 3)
            }
        }

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawSatelliteMarkers(
        sats: List<SatelliteLiveState>,
        selectedId: Int?,
        elapsedSec: Float
    ) {
        if (sats.isEmpty()) return
        GLES20.glUseProgram(pointProgram)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val posHandle = GLES20.glGetAttribLocation(pointProgram, "aPosition")
        val mvpHandle = GLES20.glGetUniformLocation(pointProgram, "uMvpMatrix")
        val sizeHandle = GLES20.glGetUniformLocation(pointProgram, "uPointSize")
        val colorHandle = GLES20.glGetUniformLocation(pointProgram, "uColor")
        val selectedHandle = GLES20.glGetUniformLocation(pointProgram, "uIsSelected")
        val pulseHandle = GLES20.glGetUniformLocation(pointProgram, "uPulse")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(pulseHandle, 0.5f + 0.5f * sin(elapsedSec * 3.6f))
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
                isSelected -> 30f * density
                isIss -> 19f * density
                else -> 13f * density
            }
            GLES20.glUniform1f(sizeHandle, sizePx)
            GLES20.glUniform1f(selectedHandle, if (isSelected) 1f else 0f)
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

    private fun buildStarfield(count: Int) {
        val rng = Random(4207L)
        val data = FloatArray(count * 7)
        val radius = 14f
        for (i in 0 until count) {
            val z = rng.nextDouble(-1.0, 1.0)
            val theta = rng.nextDouble(0.0, 2.0 * PI)
            val rxy = kotlin.math.sqrt((1.0 - z * z).coerceAtLeast(0.0))
            val base = i * 7
            data[base] = (radius * rxy * cos(theta)).toFloat()
            data[base + 1] = (radius * z).toFloat()
            data[base + 2] = (radius * rxy * sin(theta)).toFloat()
            data[base + 3] = (1.5f + rng.nextFloat() * 1.7f) * density
            val tint = rng.nextFloat()
            val (r, g, b) = when {
                tint < 0.25f -> Triple(0.80f, 0.88f, 1.0f)
                tint < 0.45f -> Triple(1.0f, 0.92f, 0.80f)
                else -> Triple(0.95f, 0.96f, 1.0f)
            }
            val bright = 0.45f + rng.nextFloat() * 0.55f
            data[base + 4] = r * bright
            data[base + 5] = g * bright
            data[base + 6] = b * bright
        }
        starCount = count
        starBuffer = allocateFloatBuffer(data.size).apply {
            put(data)
            position(0)
        }
    }

    private fun loadTexture(bitmap: Bitmap): Int {
        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        val texId = texIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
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
        private const val STAR_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPosition;
            attribute float aSize;
            attribute vec3 aColor;
            varying vec3 vColor;
            void main() {
                vColor = aColor;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
                gl_PointSize = aSize;
            }
        """

        private const val STAR_FRAGMENT_SHADER = """
            precision mediump float;
            varying vec3 vColor;
            void main() {
                vec2 d = gl_PointCoord - vec2(0.5);
                float dist = length(d);
                if (dist > 0.5) discard;
                float alpha = smoothstep(0.5, 0.05, dist);
                gl_FragColor = vec4(vColor, alpha);
            }
        """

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
            uniform sampler2D uDayTexture;
            uniform sampler2D uNightTexture;
            uniform vec3 uSunDir;
            uniform vec3 uCameraDir;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            void main() {
                vec3 dayTex = texture2D(uDayTexture, vTexCoord).rgb;
                vec3 nightTex = texture2D(uNightTexture, vTexCoord).rgb;
                vec3 n = normalize(vNormal);
                vec3 sun = normalize(uSunDir);
                vec3 camDir = normalize(uCameraDir);

                float ndotl = dot(n, sun);
                float dayFactor = smoothstep(-0.18, 0.24, ndotl);
                float terminator = exp(-ndotl * ndotl * 26.0);

                float oceanMask = smoothstep(0.03, 0.14, dayTex.b - max(dayTex.r, dayTex.g))
                    * smoothstep(0.55, 0.25, dayTex.r + dayTex.g);

                vec3 halfVec = normalize(sun + camDir);
                float fresnel = pow(clamp(1.0 - max(dot(n, camDir), 0.0), 0.0, 1.0), 3.0);
                float spec = pow(max(dot(n, halfVec), 0.0), 42.0)
                    * smoothstep(0.02, 0.35, ndotl)
                    * oceanMask
                    * (0.45 + 0.55 * fresnel);

                vec3 dayColor = dayTex * (0.28 + 0.88 * max(ndotl, 0.0)) + vec3(0.55, 0.72, 0.92) * spec;
                dayColor = mix(dayColor, vec3(0.28, 0.58, 0.95), fresnel * 0.28 * max(ndotl + 0.2, 0.0));

                vec3 nightAmbient = dayTex * vec3(0.06, 0.09, 0.16);
                vec3 cityLights = nightTex * vec3(1.55, 1.38, 1.05);
                vec3 nightColor = nightAmbient + cityLights;

                vec3 color = mix(nightColor, dayColor, dayFactor);
                color += vec3(0.28, 0.11, 0.04) * terminator * 0.36;
                gl_FragColor = vec4(color, 1.0);
            }
        """

        private const val CLOUDS_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform float uCloudOffset;
            attribute vec3 aPosition;
            attribute vec2 aTexCoord;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            void main() {
                vNormal = normalize(aPosition);
                vTexCoord = vec2(aTexCoord.x + uCloudOffset, aTexCoord.y);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val CLOUDS_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uCloudsTexture;
            uniform vec3 uSunDir;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            void main() {
                float cloud = smoothstep(0.20, 0.78, texture2D(uCloudsTexture, vTexCoord).r);
                if (cloud < 0.02) discard;
                float ndotl = dot(normalize(vNormal), normalize(uSunDir));
                float sunLight = smoothstep(-0.18, 0.32, ndotl);
                float terminator = exp(-ndotl * ndotl * 24.0);
                vec3 dayCloud = vec3(0.95, 0.97, 1.0);
                vec3 nightCloud = vec3(0.14, 0.20, 0.34);
                vec3 cloudColor = mix(nightCloud, dayCloud, sunLight) + vec3(0.22, 0.11, 0.05) * terminator;
                float alpha = cloud * mix(0.14, 0.68, sunLight);
                gl_FragColor = vec4(cloudColor, alpha);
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
                float ndotv = clamp(dot(n, normalize(uCameraDir)), 0.0, 1.0);
                float rim = pow(1.0 - ndotv, 3.2) * smoothstep(1.0, 0.3, 1.0 - ndotv);
                float sunBias = 0.28 + 0.72 * smoothstep(-0.35, 0.55, dot(n, normalize(uSunDir)));
                gl_FragColor = vec4(0.30, 0.66, 1.0, rim * 0.62 * sunBias);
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
            uniform float uIsSelected;
            uniform float uPulse;
            void main() {
                vec2 d = gl_PointCoord - vec2(0.5);
                float dist = length(d);
                if (dist > 0.5) discard;
                float core = 1.0 - smoothstep(0.11, 0.21, dist);
                float glow = pow(max(0.0, 1.0 - dist * 2.1), 2.2) * 0.65;
                float ringRadius = 0.33 + 0.07 * uPulse;
                float ring = uIsSelected * (1.0 - smoothstep(0.0, 0.045, abs(dist - ringRadius))) * 0.85;
                vec3 rgb = mix(uColor.rgb, vec3(1.0), core * 0.82);
                float alpha = clamp(core + glow + ring, 0.0, 1.0) * uColor.a;
                gl_FragColor = vec4(rgb, alpha);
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
    private var wasScaling = false
    private var multiTouchCooldownUntilMs = 0L
    private val touchSlopPx = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                wasScaling = true
                renderer.cancelVelocity()
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                renderer.cancelVelocity()
                renderer.zoomBy(detector.scaleFactor)
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                multiTouchCooldownUntilMs = SystemClock.uptimeMillis() + 140L
                renderer.cancelVelocity()
            }
        }
    )

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        val now = SystemClock.uptimeMillis()
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                renderer.cancelVelocity()
                wasScaling = false
                activePointerId = event.getPointerId(0)
                downX = event.x
                downY = event.y
                lastX = event.x
                lastY = event.y
                downTimeMs = now
                movedDistancePx = 0f
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                wasScaling = true
                movedDistancePx = 999f
                renderer.cancelVelocity()
                val idx = event.findPointerIndex(activePointerId)
                if (idx >= 0) {
                    lastX = event.getX(idx)
                    lastY = event.getY(idx)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val idx = event.findPointerIndex(activePointerId)
                if (idx >= 0) {
                    val x = event.getX(idx)
                    val y = event.getY(idx)
                    if (scaleDetector.isInProgress || event.pointerCount > 1 || now < multiTouchCooldownUntilMs) {
                        renderer.cancelVelocity()
                        lastX = x
                        lastY = y
                    } else {
                        val dx = (x - lastX).coerceIn(-72f, 72f)
                        val dy = (y - lastY).coerceIn(-72f, 72f)
                        movedDistancePx += hypot(dx, dy)
                        if (abs(dx) > 0.25f || abs(dy) > 0.25f) {
                            onUserDrag()
                            renderer.dragByPixels(dx, dy)
                        }
                        lastX = x
                        lastY = y
                    }
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val pointerIndex = event.actionIndex
                val pointerId = event.getPointerId(pointerIndex)
                val newIndex = if (pointerIndex == 0) 1 else 0
                if (newIndex < event.pointerCount) {
                    if (pointerId == activePointerId) {
                        activePointerId = event.getPointerId(newIndex)
                    }
                    val activeIdx = event.findPointerIndex(activePointerId).takeIf { it >= 0 } ?: newIndex
                    lastX = event.getX(activeIdx)
                    lastY = event.getY(activeIdx)
                }
                multiTouchCooldownUntilMs = now + 140L
                renderer.cancelVelocity()
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                val duration = now - downTimeMs
                val tapMaxDist = max(24f, touchSlopPx * 1.5f)
                if (!wasScaling && movedDistancePx < tapMaxDist && duration < 320L &&
                    !scaleDetector.isInProgress && now >= multiTouchCooldownUntilMs
                ) {
                    renderer.cancelVelocity()
                    val picked = renderer.pickSatelliteAt(event.x, event.y, pickRadiusPx)
                    if (picked != null) {
                        onSatelliteTapped(picked)
                    }
                }
                activePointerId = MotionEvent.INVALID_POINTER_ID
                wasScaling = false
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                renderer.cancelVelocity()
                activePointerId = MotionEvent.INVALID_POINTER_ID
                wasScaling = false
            }
        }
        return true
    }
}

@Composable
internal fun Earth3DGlobeView(
    satellites: List<SatelliteLiveState>,
    selectedNoradId: Int?,
    trackedNoradId: Int?,
    onSatelliteSelected: (Int) -> Unit,
    onUserDrag: () -> Unit,
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    allowFullscreen: Boolean = true,
    isFullscreen: Boolean = false,
    onDismissFullscreen: (() -> Unit)? = null,
    cameraMemory: EarthCameraMemory? = null
) {
    Earth3DGlobeViewInternal(
        satellites = satellites,
        selectedNoradId = selectedNoradId,
        trackedNoradId = trackedNoradId,
        onSatelliteSelected = onSatelliteSelected,
        onUserDrag = onUserDrag,
        onResetCamera = onResetCamera,
        modifier = modifier,
        isActive = isActive,
        allowFullscreen = allowFullscreen,
        isFullscreen = isFullscreen,
        initialCamera = cameraMemory?.state,
        cameraMemory = cameraMemory,
        onDismissWithCamera = { onDismissFullscreen?.invoke() }
    )
}

@Composable
private fun Earth3DGlobeViewInternal(
    satellites: List<SatelliteLiveState>,
    selectedNoradId: Int?,
    trackedNoradId: Int?,
    onSatelliteSelected: (Int) -> Unit,
    onUserDrag: () -> Unit,
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    allowFullscreen: Boolean = true,
    isFullscreen: Boolean = false,
    initialCamera: EarthCameraState? = null,
    cameraMemory: EarthCameraMemory? = null,
    onDismissWithCamera: ((EarthCameraState) -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current

    val stationColorVec = remember { floatArrayOf(0.32f, 0.85f, 1.0f) }
    val scienceColorVec = remember { floatArrayOf(0.45f, 0.94f, 0.68f) }
    val selectedColorVec = remember { floatArrayOf(1.0f, 0.78f, 0.28f) }

    val renderer = remember {
        Earth3DRenderer(
            context = context.applicationContext,
            stationColor = stationColorVec,
            scienceColor = scienceColorVec,
            selectedColor = selectedColorVec,
            density = density,
            isFullscreen = isFullscreen
        ).apply {
            if (initialCamera != null) {
                setCameraState(initialCamera)
            }
        }
    }

    var hintDismissed by remember { mutableStateOf(false) }
    var showAllOrbits by remember { mutableStateOf(false) }
    var fullscreenCamera by remember { mutableStateOf<EarthCameraState?>(null) }
    val isGlobeFullscreen = fullscreenCamera != null
    val effectiveActive = isActive && (!isGlobeFullscreen || isFullscreen)
    var hasOpenedGlobe by remember { mutableStateOf(false) }

    LaunchedEffect(effectiveActive) {
        if (effectiveActive) hasOpenedGlobe = true
    }

    val glSurfaceRef = remember { mutableStateOf<InteractiveEarthSurfaceView?>(null) }
    val currentOnUserDrag by rememberUpdatedState(onUserDrag)
    val currentOnSatelliteSelected by rememberUpdatedState(onSatelliteSelected)

    DisposableEffect(renderer, cameraMemory) {
        onDispose {
            cameraMemory?.state = renderer.getCameraState()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceRef.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceRef.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val cornerDp = if (isFullscreen) 0.dp else 24.dp
    val cornerPx = with(LocalDensity.current) { cornerDp.toPx() }
    val pickRadiusPx = with(LocalDensity.current) { 36.dp.toPx() }
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    val containerModifier = if (isFullscreen) {
        modifier
            .fillMaxSize()
            .background(Color(0xFF060911))
    } else {
        modifier
            .clip(RoundedCornerShape(cornerDp))
            .background(Color(0xFF060911))
            .border(1.dp, outlineVariant.copy(alpha = 0.28f), RoundedCornerShape(cornerDp))
    }

    Box(modifier = containerModifier) {
        if (effectiveActive || hasOpenedGlobe) {
            AndroidView(
                factory = { ctx ->
                    InteractiveEarthSurfaceView(
                        context = ctx,
                        renderer = renderer,
                        pickRadiusPx = pickRadiusPx,
                        onUserDrag = {
                            hintDismissed = true
                            currentOnUserDrag()
                        },
                        onSatelliteTapped = { id ->
                            hintDismissed = true
                            currentOnSatelliteSelected(id)
                        }
                    ).apply {
                        if (!isFullscreen) {
                            clipToOutline = true
                            outlineProvider = object : ViewOutlineProvider() {
                                override fun getOutline(view: View, outline: Outline) {
                                    outline.setRoundRect(0, 0, view.width, view.height, cornerPx)
                                }
                            }
                        }
                        glSurfaceRef.value = this
                    }
                },
                update = { view ->
                    renderer.updateScene(satellites, selectedNoradId, trackedNoradId, showAllOrbits)
                    val mode = if (effectiveActive) {
                        GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    } else {
                        GLSurfaceView.RENDERMODE_WHEN_DIRTY
                    }
                    if (view.renderMode != mode) {
                        view.renderMode = mode
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isFullscreen) {
            IconButton(
                onClick = { onDismissWithCamera?.invoke(renderer.getCameraState()) },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = surfaceHigh.copy(alpha = 0.84f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(38.dp)
                    .border(0.8.dp, outlineVariant.copy(alpha = 0.35f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Exit fullscreen",
                    modifier = Modifier.size(18.dp)
                )
            }
        } else if (allowFullscreen) {
            IconButton(
                onClick = {
                    val snap = renderer.getCameraState()
                    fullscreenCamera = snap.copy(
                        distance = snap.distance.coerceIn(
                            DEFAULT_FULLSCREEN_GLOBE_DISTANCE, MAX_FULLSCREEN_GLOBE_DISTANCE
                        )
                    )
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = surfaceHigh.copy(alpha = 0.84f),
                    contentColor = primaryColor
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(36.dp)
                    .border(0.8.dp, outlineVariant.copy(alpha = 0.35f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = "Fullscreen 3D globe",
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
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
                    containerColor = surfaceHigh.copy(alpha = 0.84f),
                    contentColor = primaryColor
                ),
                modifier = Modifier
                    .size(36.dp)
                    .border(0.8.dp, outlineVariant.copy(alpha = 0.35f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Center camera",
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = { showAllOrbits = !showAllOrbits },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (showAllOrbits) {
                        primaryColor.copy(alpha = 0.24f)
                    } else {
                        surfaceHigh.copy(alpha = 0.84f)
                    },
                    contentColor = if (showAllOrbits) {
                        primaryColor
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                modifier = Modifier
                    .size(36.dp)
                    .border(
                        0.8.dp,
                        if (showAllOrbits) primaryColor.copy(alpha = 0.6f) else outlineVariant.copy(alpha = 0.35f),
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timeline,
                    contentDescription = "Toggle all orbital rings",
                    modifier = Modifier.size(18.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = surfaceHigh.copy(alpha = 0.84f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(0.8.dp, outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { renderer.setZoomStep(-0.36f) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Zoom in",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.width(18.dp),
                        color = outlineVariant.copy(alpha = 0.3f)
                    )
                    IconButton(
                        onClick = { renderer.setZoomStep(0.36f) },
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

        AnimatedVisibility(
            visible = !hintDismissed,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
                .padding(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = surfaceHigh.copy(alpha = 0.78f),
                border = BorderStroke(0.8.dp, outlineVariant.copy(alpha = 0.32f))
            ) {
                Text(
                    text = "Drag to spin • Pinch to zoom • Tap dot",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }

    if (!isFullscreen && fullscreenCamera != null) {
        Dialog(
            onDismissRequest = { fullscreenCamera = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                decorFitsSystemWindows = false
            )
        ) {
            val activity = context as? Activity
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            DisposableEffect(dialogWindow, activity) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
                dialogWindow?.let { win ->
                    WindowCompat.setDecorFitsSystemWindows(win, false)
                    val controller = WindowCompat.getInsetsController(win, win.decorView)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
                activity?.window?.let { win ->
                    val controller = WindowCompat.getInsetsController(win, win.decorView)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
                onDispose {
                    restoreActivityOrientation(activity)
                    dialogWindow?.let { win ->
                        WindowCompat.getInsetsController(win, win.decorView)
                            .show(WindowInsetsCompat.Type.systemBars())
                    }
                    activity?.window?.let { win ->
                        WindowCompat.getInsetsController(win, win.decorView)
                            .show(WindowInsetsCompat.Type.systemBars())
                    }
                }
            }

            Earth3DGlobeViewInternal(
                satellites = satellites,
                selectedNoradId = selectedNoradId,
                trackedNoradId = trackedNoradId,
                onSatelliteSelected = onSatelliteSelected,
                onUserDrag = onUserDrag,
                onResetCamera = onResetCamera,
                modifier = Modifier.fillMaxSize(),
                isActive = isActive,
                allowFullscreen = false,
                isFullscreen = true,
                initialCamera = fullscreenCamera,
                onDismissWithCamera = { returnedCamera ->
                    val embeddedDistance = renderer.getCameraState().distance
                    renderer.setCameraState(returnedCamera.copy(distance = embeddedDistance))
                    fullscreenCamera = null
                }
            )
        }
    }
}
