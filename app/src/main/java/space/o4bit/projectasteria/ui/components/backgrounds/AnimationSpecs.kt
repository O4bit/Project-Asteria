package space.o4bit.projectasteria.ui.components.backgrounds

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

internal val LocalPauseBackgroundMotion = compositionLocalOf<() -> Boolean> { { false } }
internal const val BACKGROUND_FRAME_INTERVAL_MS = 0L

internal object AnimationSpecs {
    fun slowFloat(durationMs: Int) = infiniteRepeatable<Float>(
        animation = tween(durationMs, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse
    )

    fun mediumOscillate(durationMs: Int) = infiniteRepeatable<Float>(
        animation = tween(durationMs, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse
    )

    fun sway(durationMs: Int) = infiniteRepeatable<Float>(
        animation = tween(durationMs, easing = EaseInOutSine),
        repeatMode = RepeatMode.Reverse
    )

    fun continuousRotation(durationMs: Int) = infiniteRepeatable<Float>(
        animation = tween(durationMs, easing = LinearEasing),
        repeatMode = RepeatMode.Restart
    )
}

@Composable
internal fun rememberCompletionPulse(triggerPulse: Long = 0L): State<Float> {
    val pulseAnim = remember { Animatable(0f) }

    LaunchedEffect(triggerPulse) {
        if (triggerPulse > 0L) {
            pulseAnim.snapTo(1f)
            pulseAnim.animateTo(0f, tween(1400, easing = FastOutSlowInEasing))
        }
    }

    return remember { derivedStateOf { pulseAnim.value } }
}

@Composable
internal fun BackgroundStepEffect(
    speedMultiplier: Float = 1f,
    onStep: (dtSeconds: Float, effectiveSpeed: Float) -> Unit
): State<Long> {
    val currentSpeed = rememberUpdatedState(speedMultiplier)
    val currentOnStep = rememberUpdatedState(onStep)
    val frameTick = remember { mutableLongStateOf(0L) }
    val isResumed by rememberIsResumed()
    val currentPauseMotion = rememberUpdatedState(LocalPauseBackgroundMotion.current)

    LaunchedEffect(isResumed) {
        if (!isResumed) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (currentPauseMotion.value()) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                if (lastNanos != 0L && nanos <= lastNanos) {
                    return@withFrameNanos
                }
                val dt = if (lastNanos == 0L) 0.016f
                else ((nanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                lastNanos = nanos

                currentOnStep.value(dt, currentSpeed.value)
                frameTick.longValue = nanos
            }
        }
    }

    return frameTick
}

@Composable
fun rememberIsResumed(): State<Boolean> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val resumed = remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resumed.value = true
                Lifecycle.Event.ON_PAUSE -> resumed.value = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return resumed
}

@Composable
fun rememberAnimatedTime(
    speedMultiplier: Float,
    respectPause: Boolean = true
): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    val targetSpeed = remember { mutableFloatStateOf(speedMultiplier) }
    val isResumed by rememberIsResumed()
    val currentPauseMotion = rememberUpdatedState(LocalPauseBackgroundMotion.current)
    val currentRespectPause = rememberUpdatedState(respectPause)
    SideEffect { targetSpeed.floatValue = speedMultiplier }
    LaunchedEffect(isResumed) {
        if (!isResumed) return@LaunchedEffect
        var lastFrameMs = withInfiniteAnimationFrameMillis { it }
        var currentSpeed = targetSpeed.floatValue
        while (true) {
            withInfiniteAnimationFrameMillis { frameMs ->
                if (currentRespectPause.value && currentPauseMotion.value()) {
                    lastFrameMs = frameMs
                    return@withInfiniteAnimationFrameMillis
                }
                if (frameMs <= lastFrameMs) return@withInfiniteAnimationFrameMillis
                val delta = (frameMs - lastFrameMs).coerceIn(0L, 64L).toFloat()
                lastFrameMs = frameMs
                currentSpeed += (targetSpeed.floatValue - currentSpeed) * (delta / 1000f) * 2.5f
                time.floatValue += delta * currentSpeed
            }
        }
    }
    return time
}

data class ParallaxState(
    val tiltX: State<Float>,
    val tiltY: State<Float>
)

private class ParallaxTargets {
    @Volatile
    var targetX: Float = 0f

    @Volatile
    var targetY: Float = 0f
}

@Composable
fun rememberParallaxState(
    enableParallax: Boolean,
    sensitivity: Float = 0.6f
): ParallaxState {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    return rememberParallaxState(
        enableParallax = enableParallax,
        sensitivity = sensitivity,
        context = context,
        coroutineScope = coroutineScope
    )
}

@Composable
fun rememberParallaxState(
    enableParallax: Boolean,
    sensitivity: Float = 0.5f,
    context: Context,
    @Suppress("UNUSED_PARAMETER") coroutineScope: CoroutineScope
): ParallaxState {
    val tiltXState = remember { mutableFloatStateOf(0f) }
    val tiltYState = remember { mutableFloatStateOf(0f) }
    val targets = remember { ParallaxTargets() }
    val isResumed by rememberIsResumed()
    val active = enableParallax && isResumed
    val sensitivityState = remember { mutableFloatStateOf(sensitivity) }
    SideEffect { sensitivityState.floatValue = sensitivity }

    LaunchedEffect(enableParallax) {
        if (!enableParallax) {
            targets.targetX = 0f
            targets.targetY = 0f
            tiltXState.floatValue = 0f
            tiltYState.floatValue = 0f
        }
    }

    DisposableEffect(active, context) {
        if (!active) {
            return@DisposableEffect onDispose { }
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose { }
        val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val sensor = gravitySensor ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose { }
        val isRawAccelerometer = gravitySensor == null

        var filteredX = 0f
        var filteredY = 0f
        var baselineX = 0f
        var baselineY = 0f
        var isCalibrated = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values[0]
                val rawY = event.values[1]
                if (!isCalibrated) {
                    filteredX = rawX
                    filteredY = rawY
                    baselineX = rawX
                    baselineY = rawY
                    isCalibrated = true
                    return
                }
                if (isRawAccelerometer) {
                    filteredX += (rawX - filteredX) * 0.14f
                    filteredY += (rawY - filteredY) * 0.14f
                } else {
                    filteredX += (rawX - filteredX) * 0.35f
                    filteredY += (rawY - filteredY) * 0.35f
                }

                baselineX += (filteredX - baselineX) * 0.0025f
                baselineY += (filteredY - baselineY) * 0.0025f

                val deltaX = filteredX - baselineX
                val deltaY = filteredY - baselineY
                val deadzone = 0.18f
                val adjX = if (abs(deltaX) < deadzone) 0f else deltaX - sign(deltaX) * deadzone
                val adjY = if (abs(deltaY) < deadzone) 0f else deltaY - sign(deltaY) * deadzone

                val scale = sensitivityState.floatValue.coerceIn(0f, 1.5f)
                val normX = (adjX / (3.8f + abs(adjX))).coerceIn(-1f, 1f) * scale
                val normY = (adjY / (3.8f + abs(adjY))).coerceIn(-1f, 1f) * scale

                targets.targetX = normX
                targets.targetY = normY
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (accuracy == SensorManager.SENSOR_STATUS_ACCURACY_HIGH ||
                    accuracy == SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
                ) {
                    isCalibrated = false
                }
            }
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val pauseMotion = LocalPauseBackgroundMotion.current
    LaunchedEffect(active, pauseMotion) {
        if (!active) return@LaunchedEffect
        var lastFrameMs = withInfiniteAnimationFrameMillis { it }
        while (true) {
            withInfiniteAnimationFrameMillis { frameMs ->
                val dtSec = ((frameMs - lastFrameMs).coerceIn(1L, 64L)) / 1000f
                lastFrameMs = frameMs
                if (pauseMotion()) return@withInfiniteAnimationFrameMillis
                val alpha = 1f - exp(-dtSec * 6.5f)
                val curX = tiltXState.floatValue
                val curY = tiltYState.floatValue
                val dx = targets.targetX - curX
                val dy = targets.targetY - curY
                if (abs(dx) > 0.0003f) {
                    tiltXState.floatValue = curX + dx * alpha
                }
                if (abs(dy) > 0.0003f) {
                    tiltYState.floatValue = curY + dy * alpha
                }
            }
        }
    }

    return remember {
        ParallaxState(
            tiltX = tiltXState,
            tiltY = tiltYState
        )
    }
}
