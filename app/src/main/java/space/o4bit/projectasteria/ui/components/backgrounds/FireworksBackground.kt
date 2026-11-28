package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val DarkThemePalettes: List<List<Color>> = listOf(
    listOf(Color(0xFFFFD54F), Color(0xFFFFAB40), Color(0xFFFFF8E1)),
    listOf(Color(0xFFFF5252), Color(0xFFFF4081), Color(0xFFFFCDD2)),
    listOf(Color(0xFF40C4FF), Color(0xFF18FFFF), Color(0xFFE0F7FA)),
    listOf(Color(0xFFE040FB), Color(0xFF7C4DFF), Color(0xFFF3E5F5)),
    listOf(Color(0xFF69F0AE), Color(0xFFFFEB3B), Color(0xFFF1F8E9))
)

private val LightThemePalettes: List<List<Color>> = listOf(
    listOf(Color(0xFFE65100), Color(0xFFF57C00), Color(0xFFFFB300)),
    listOf(Color(0xFFC62828), Color(0xFFD81B60), Color(0xFFEC407A)),
    listOf(Color(0xFF0277BD), Color(0xFF00838F), Color(0xFF039BE5)),
    listOf(Color(0xFF6A1B9A), Color(0xFF4527A0), Color(0xFF8E24AA)),
    listOf(Color(0xFF2E7D32), Color(0xFF9E9D24), Color(0xFF43A047))
)

private const val MAX_SPARKS_PER_SHELL = 42
private const val TRAIL_LENGTH = 5

private class Spark {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var prevX: Float = 0f
    var prevY: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var colorIndex: Int = 0
    var size: Float = 2.5f
    var glitters: Boolean = false
    var glitterPhase: Float = 0f
}

private enum class ShellPhase { COOLDOWN, ASCENDING, EXPLODING }

private class FireworkShell(initialCooldown: Float) {
    var phase: ShellPhase = ShellPhase.COOLDOWN
    var timer: Float = initialCooldown

    var paletteIndex: Int = 0
    var isDoubleRing: Boolean = false

    var rocketX: Float = 0.5f
    var rocketY: Float = 1.05f
    var rocketVx: Float = 0f
    var rocketVy: Float = -0.65f
    var targetY: Float = 0.3f

    val trailX = FloatArray(TRAIL_LENGTH)
    val trailY = FloatArray(TRAIL_LENGTH)
    var trailCount: Int = 0

    var burstX: Float = 0.5f
    var burstY: Float = 0.3f
    var burstAge: Float = 0f
    var burstDuration: Float = 1.6f

    val sparks: Array<Spark> = Array(MAX_SPARKS_PER_SHELL) { Spark() }
}

private class AmbientStar(
    val x: Float,
    val y: Float,
    val size: Float,
    val baseAlpha: Float,
    var phase: Float,
    val speed: Float
)

private fun launchRocket(
    shell: FireworkShell,
    rng: Random,
    paletteCount: Int,
    forceImmediate: Boolean = false
) {
    shell.phase = ShellPhase.ASCENDING
    shell.paletteIndex = rng.nextInt(paletteCount)
    shell.isDoubleRing = rng.nextFloat() < 0.42f

    shell.rocketX = 0.14f + rng.nextFloat() * 0.72f
    shell.rocketY = if (forceImmediate) 0.55f + rng.nextFloat() * 0.25f else 1.04f
    shell.targetY = 0.16f + rng.nextFloat() * 0.38f

    shell.rocketVx = (rng.nextFloat() - 0.5f) * 0.08f
    shell.rocketVy = -(0.58f + rng.nextFloat() * 0.26f)

    shell.trailCount = 0
}

private fun igniteShell(shell: FireworkShell, rng: Random) {
    shell.phase = ShellPhase.EXPLODING
    shell.burstX = shell.rocketX
    shell.burstY = shell.rocketY
    shell.burstAge = 0f
    shell.burstDuration = 1.55f + rng.nextFloat() * 0.45f

    val sparkCount = if (shell.isDoubleRing) MAX_SPARKS_PER_SHELL else 30
    val baseSpeed = 0.19f + rng.nextFloat() * 0.09f

    for (i in 0 until MAX_SPARKS_PER_SHELL) {
        val s = shell.sparks[i]
        if (i >= sparkCount) {
            s.active = false
            continue
        }
        s.active = true
        s.x = shell.burstX
        s.y = shell.burstY
        s.prevX = s.x
        s.prevY = s.y

        val isInnerRing = shell.isDoubleRing && i >= (sparkCount * 2 / 3)
        val ringCount = if (isInnerRing) (sparkCount - sparkCount * 2 / 3) else (if (shell.isDoubleRing) sparkCount * 2 / 3 else sparkCount)
        val indexInRing = if (isInnerRing) (i - sparkCount * 2 / 3) else i

        val baseAngle = (indexInRing.toFloat() / ringCount.toFloat()) * (2f * PI.toFloat())
        val angle = baseAngle + (rng.nextFloat() - 0.5f) * 0.16f
        val ringMult = if (isInnerRing) 0.52f else 1.0f
        val speed = baseSpeed * ringMult * (0.82f + rng.nextFloat() * 0.34f)

        s.vx = cos(angle) * speed
        s.vy = sin(angle) * speed

        s.colorIndex = when {
            isInnerRing -> 2
            i % 3 == 0 -> 0
            i % 3 == 1 -> 1
            else -> 2
        }
        s.size = if (isInnerRing) 2.0f + rng.nextFloat() * 1.1f else 2.4f + rng.nextFloat() * 1.6f
        s.glitters = rng.nextFloat() < 0.45f
        s.glitterPhase = rng.nextFloat() * PI.toFloat() * 2f
    }
}

@Composable
fun FireworksBackground(
    modifier: Modifier = Modifier,
    enableParallax: Boolean = true,
    speedMultiplier: Float = 1f,
    completionPulse: Long = 0L
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palettes = if (isDark) DarkThemePalettes else LightThemePalettes

    val parallaxState = rememberParallaxState(enableParallax)

    val ambientStars = remember {
        val rng = Random(2026)
        List(36) {
            AmbientStar(
                x = rng.nextFloat() * 1.1f - 0.05f,
                y = rng.nextFloat() * 0.9f,
                size = 1.0f + rng.nextFloat() * 1.6f,
                baseAlpha = 0.15f + rng.nextFloat() * 0.35f,
                phase = rng.nextFloat() * PI.toFloat() * 2f,
                speed = 0.8f + rng.nextFloat() * 1.8f
            )
        }
    }

    val shells = remember {
        val rng = Random(1231)
        List(6) { idx ->
            FireworkShell(initialCooldown = idx * 0.55f).also { shell ->
                if (idx < 2) {
                    launchRocket(shell, rng, DarkThemePalettes.size, forceImmediate = true)
                    shell.rocketY = shell.targetY
                    igniteShell(shell, rng)
                    shell.burstAge = idx * 0.35f
                }
            }
        }
    }

    val rng = remember { Random(7777) }
    val pulseState = rememberCompletionPulse(completionPulse)

    val frameTick = BackgroundStepEffect(speedMultiplier) { dt, speed ->
        val effectiveSpeed = speed * (1f + pulseState.value * 1.8f)

        ambientStars.forEach { star ->
            star.phase += star.speed * dt
        }

        if (pulseState.value > 0.7f) {
            shells.forEach { shell ->
                if (shell.phase == ShellPhase.COOLDOWN && shell.timer > 0.12f) {
                    shell.timer = rng.nextFloat() * 0.12f
                }
            }
        }

        shells.forEach { shell ->
            when (shell.phase) {
                ShellPhase.COOLDOWN -> {
                    shell.timer -= dt * effectiveSpeed
                    if (shell.timer <= 0f) {
                        launchRocket(shell, rng, palettes.size)
                    }
                }

                ShellPhase.ASCENDING -> {
                    for (t in (TRAIL_LENGTH - 1) downTo 1) {
                        shell.trailX[t] = shell.trailX[t - 1]
                        shell.trailY[t] = shell.trailY[t - 1]
                    }
                    shell.trailX[0] = shell.rocketX
                    shell.trailY[0] = shell.rocketY
                    if (shell.trailCount < TRAIL_LENGTH) shell.trailCount++

                    shell.rocketX += shell.rocketVx * dt * effectiveSpeed
                    shell.rocketY += shell.rocketVy * dt * effectiveSpeed
                    shell.rocketVy += 0.22f * dt * effectiveSpeed

                    if (shell.rocketY <= shell.targetY || shell.rocketVy >= -0.05f) {
                        igniteShell(shell, rng)
                    }
                }

                ShellPhase.EXPLODING -> {
                    shell.burstAge += dt * effectiveSpeed
                    val drag = 1f - (1.85f * dt).coerceAtMost(0.25f)
                    val gravity = 0.14f * dt * effectiveSpeed

                    for (i in 0 until MAX_SPARKS_PER_SHELL) {
                        val s = shell.sparks[i]
                        if (!s.active) continue
                        s.prevX = s.x
                        s.prevY = s.y
                        s.vx *= drag
                        s.vy = s.vy * drag + gravity
                        s.x += s.vx * dt * effectiveSpeed
                        s.y += s.vy * dt * effectiveSpeed
                        s.glitterPhase += 18f * dt
                    }

                    if (shell.burstAge >= shell.burstDuration) {
                        shell.phase = ShellPhase.COOLDOWN
                        shell.timer = 0.25f + rng.nextFloat() * 1.15f
                    }
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val tick = frameTick.value
        if (tick < 0L) return@Canvas

        val tiltX = parallaxState.tiltX.value
        val tiltY = parallaxState.tiltY.value

        val width = size.width
        val height = size.height
        val minDim = minOf(width, height)
        val density = drawContext.density.density

        val starBaseColor = if (isDark) Color(0xFFFFF8E1) else Color(0xFF5D4037)
        val starOffsetX = tiltX * 14f
        val starOffsetY = tiltY * 10f
        ambientStars.forEach { star ->
            val sx = star.x * width + starOffsetX
            val sy = star.y * height + starOffsetY
            val twinkle = (sin(star.phase) + 1f) * 0.5f
            val alpha = (star.baseAlpha * (0.35f + twinkle * 0.65f)).coerceIn(0f, 1f)
            drawCircle(
                color = starBaseColor.copy(alpha = alpha),
                radius = star.size * density,
                center = Offset(sx, sy)
            )
        }

        val parallaxOffsetX = tiltX * 38f
        val parallaxOffsetY = tiltY * 26f
        val aspectScaleY = width / height.coerceAtLeast(1f)

        shells.forEach { shell ->
            val palette = palettes[shell.paletteIndex % palettes.size]
            val primaryColor = palette[0]
            val secondaryColor = palette[1]
            val coreWhite = palette[2]

            when (shell.phase) {
                ShellPhase.COOLDOWN -> Unit

                ShellPhase.ASCENDING -> {
                    val headX = shell.rocketX * width + parallaxOffsetX
                    val headY = shell.rocketY * height + parallaxOffsetY

                    if (shell.trailCount > 0) {
                        val tailIdx = shell.trailCount - 1
                        val tailX = shell.trailX[tailIdx] * width + parallaxOffsetX
                        val tailY = shell.trailY[tailIdx] * height + parallaxOffsetY

                        drawLine(
                            color = secondaryColor.copy(alpha = 0.45f),
                            start = Offset(tailX, tailY),
                            end = Offset(headX, headY),
                            strokeWidth = 2.4f * density,
                            cap = StrokeCap.Round
                        )
                    }

                    for (t in 0 until shell.trailCount) {
                        val frac = 1f - (t.toFloat() / TRAIL_LENGTH.toFloat())
                        val tx = shell.trailX[t] * width + parallaxOffsetX
                        val ty = shell.trailY[t] * height + parallaxOffsetY
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.55f * frac),
                            radius = (2.2f * frac) * density,
                            center = Offset(tx, ty)
                        )
                    }

                    drawCircle(
                        color = primaryColor.copy(alpha = 0.38f),
                        radius = 7.5f * density,
                        center = Offset(headX, headY)
                    )
                    drawCircle(
                        color = coreWhite,
                        radius = 2.8f * density,
                        center = Offset(headX, headY)
                    )
                }

                ShellPhase.EXPLODING -> {
                    val progress = (shell.burstAge / shell.burstDuration).coerceIn(0f, 1f)
                    val fade = (1f - progress * progress).coerceIn(0f, 1f)

                    val centerX = shell.burstX * width + parallaxOffsetX
                    val centerY = shell.burstY * height + parallaxOffsetY

                    if (progress < 0.28f) {
                        val flashT = 1f - (progress / 0.28f)
                        val flashRadius = minDim * (0.06f + (1f - flashT) * 0.20f)
                        drawCircle(
                            color = primaryColor.copy(alpha = flashT * (if (isDark) 0.28f else 0.20f)),
                            radius = flashRadius,
                            center = Offset(centerX, centerY)
                        )
                        drawCircle(
                            color = coreWhite.copy(alpha = flashT * 0.55f),
                            radius = flashRadius * 0.28f,
                            center = Offset(centerX, centerY)
                        )
                    }

                    for (i in 0 until MAX_SPARKS_PER_SHELL) {
                        val s = shell.sparks[i]
                        if (!s.active) continue

                        val dx = s.x - shell.burstX
                        val dy = (s.y - shell.burstY) * aspectScaleY
                        val prevDx = s.prevX - shell.burstX
                        val prevDy = (s.prevY - shell.burstY) * aspectScaleY

                        val sx = centerX + dx * width
                        val sy = centerY + dy * height
                        val tailX = centerX + (sx - (centerX + prevDx * width)) * -2.6f + dx * width
                        val tailY = centerY + (sy - (centerY + prevDy * height)) * -2.6f + dy * height

                        val sparkColor = palette[s.colorIndex % palette.size]

                        val glitterMult = if (s.glitters && progress > 0.35f) {
                            0.35f + 0.65f * ((sin(s.glitterPhase) + 1f) * 0.5f)
                        } else {
                            1f
                        }

                        val alpha = (fade * glitterMult).coerceIn(0f, 1f)
                        if (alpha <= 0.02f) continue

                        val r = s.size * density * (0.55f + 0.45f * fade)

                        drawLine(
                            color = sparkColor.copy(alpha = alpha * 0.65f),
                            start = Offset(tailX, tailY),
                            end = Offset(sx, sy),
                            strokeWidth = (r * 0.95f).coerceAtLeast(1.1f),
                            cap = StrokeCap.Round
                        )

                        drawCircle(
                            color = sparkColor.copy(alpha = alpha * 0.32f),
                            radius = r * 2.1f,
                            center = Offset(sx, sy)
                        )

                        drawCircle(
                            color = coreWhite.copy(alpha = (alpha * 1.1f).coerceAtMost(1f)),
                            radius = (r * 0.75f).coerceAtLeast(1.0f),
                            center = Offset(sx, sy)
                        )
                    }
                }
            }
        }
    }
}
