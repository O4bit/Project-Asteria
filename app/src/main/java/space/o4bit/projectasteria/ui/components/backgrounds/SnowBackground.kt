package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class SnowDustMote(
    var x: Float,
    var y: Float,
    val size: Float,
    val baseAlpha: Float,
    val driftSpeedX: Float,
    val driftSpeedY: Float,
    var phase: Float,
    val phaseSpeed: Float
)

private class Snowflake(
    var x: Float,
    var y: Float,
    var z: Float,
    var size: Float,
    var fallSpeed: Float,
    var swayAmp: Float,
    var swayPhase: Float,
    var swaySpeed: Float,
    var rotation: Float,
    var rotSpeed: Float,
    var isCrystal: Boolean
)

private fun resetSnowflake(
    flake: Snowflake,
    rng: Random,
    initialY: Float? = null,
    isHero: Boolean = false
) {
    flake.x = rng.nextFloat() * 1.3f - 0.15f
    flake.y = initialY ?: (-0.08f - rng.nextFloat() * 0.15f)
    flake.swayPhase = rng.nextFloat() * PI.toFloat() * 2f
    flake.rotation = rng.nextFloat() * 360f

    if (isHero) {
        flake.z = 0.08f + rng.nextFloat() * 0.18f
        flake.isCrystal = true
        flake.size = 18f + rng.nextFloat() * 12f
        flake.fallSpeed = 0.032f + rng.nextFloat() * 0.018f
        flake.swayAmp = 0.018f + rng.nextFloat() * 0.018f
        flake.swaySpeed = 0.7f + rng.nextFloat() * 0.7f
        flake.rotSpeed = (if (rng.nextBoolean()) 1f else -1f) * (10f + rng.nextFloat() * 16f)
        return
    }

    val zRaw = rng.nextFloat()
    val z = (1f - (1f - zRaw) * (1f - zRaw)).coerceIn(0.18f, 1f)
    flake.z = z

    flake.isCrystal = z < 0.58f
    flake.size = if (flake.isCrystal) {
        7f + (1f - (z - 0.18f) / 0.40f) * 11f
    } else {
        2.2f + (1f - z) * 4.5f
    }

    flake.fallSpeed = (0.018f + (1f - z) * 0.048f) * (0.85f + rng.nextFloat() * 0.3f)
    flake.swayAmp = 0.006f + (1f - z) * 0.020f
    flake.swaySpeed = 0.7f + rng.nextFloat() * 1.2f
    flake.rotSpeed = (if (rng.nextBoolean()) 1f else -1f) * (8f + rng.nextFloat() * 22f)
}

@Composable
fun SnowBackground(
    modifier: Modifier = Modifier,
    enableParallax: Boolean = true,
    speedMultiplier: Float = 1f,
    completionPulse: Long = 0L
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val parallaxState = rememberParallaxState(enableParallax)

    val flakeCoreColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF1565C0)
    val flakeRimColor = if (isDark) Color(0xFFB3E5FC) else Color(0xFF0277BD)
    val dustColor = if (isDark) Color(0xFFE1F5FE) else Color(0xFF0288D1)
    val vignetteColor = if (isDark) Color(0xFF81D4FA) else Color(0xFF29B6F6)

    val dustMotes = remember {
        val rng = Random(77)
        List(35) {
            SnowDustMote(
                x = rng.nextFloat() * 1.2f - 0.1f,
                y = rng.nextFloat() * 1.2f - 0.1f,
                size = 1.2f + rng.nextFloat() * 2.2f,
                baseAlpha = 0.12f + rng.nextFloat() * 0.25f,
                driftSpeedX = (rng.nextFloat() - 0.5f) * 0.008f,
                driftSpeedY = 0.004f + rng.nextFloat() * 0.010f,
                phase = rng.nextFloat() * PI.toFloat() * 2f,
                phaseSpeed = 0.8f + rng.nextFloat() * 1.4f
            )
        }
    }

    val flakes = remember {
        val rng = Random(2025)
        val regular = List(82) {
            Snowflake(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, false).also {
                resetSnowflake(it, rng, initialY = rng.nextFloat() * 1.15f - 0.1f, isHero = false)
            }
        }
        val heroes = List(8) { idx ->
            Snowflake(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, true).also {
                val startY = ((idx + rng.nextFloat()) / 8f) * 1.15f - 0.1f
                resetSnowflake(it, rng, initialY = startY, isHero = true)
            }
        }
        (regular + heroes).sortedByDescending { it.z }
    }

    val crystalArmAngles = remember {
        FloatArray(6) { i -> (i * 60.0 * PI / 180.0).toFloat() }
    }
    val crystalBranchLengths = remember { floatArrayOf(0.45f, 0.72f) }
    val crystalBranchScales = remember { floatArrayOf(0.36f, 0.24f) }
    val crystalBranchAngles = remember {
        Array(6) { i ->
            val base = i * 60.0
            floatArrayOf(
                ((base - 55.0) * PI / 180.0).toFloat(),
                ((base + 55.0) * PI / 180.0).toFloat()
            )
        }
    }

    val crystalPath = remember { Path() }
    val rng = remember { Random(9999) }
    val pulseState = rememberCompletionPulse(completionPulse)

    val frameTick = BackgroundStepEffect(speedMultiplier) { dt, speed ->
        val gustBoost = 1f + pulseState.value * 3.2f
        val effectiveSpeed = speed * gustBoost
        val windBoost = pulseState.value * 0.08f

        dustMotes.forEach { mote ->
            mote.x += (mote.driftSpeedX + windBoost * 0.4f) * dt * effectiveSpeed
            mote.y += mote.driftSpeedY * dt * effectiveSpeed
            mote.phase += mote.phaseSpeed * dt

            if (mote.y > 1.12f) mote.y = -0.1f
            if (mote.x < -0.15f) mote.x = 1.12f
            if (mote.x > 1.15f) mote.x = -0.12f
        }

        flakes.forEach { flake ->
            val depthFactor = 1.15f - flake.z * 0.7f
            flake.y += flake.fallSpeed * dt * effectiveSpeed
            flake.swayPhase += flake.swaySpeed * dt * (1f + pulseState.value * 0.8f)
            flake.x += (sin(flake.swayPhase) * flake.swayAmp + windBoost * depthFactor) * dt
            flake.rotation = (flake.rotation + flake.rotSpeed * dt * (1f + pulseState.value * 1.5f)) % 360f

            val isHero = flake.z < 0.18f && flake.size >= 18f
            if (flake.y > 1.12f) {
                resetSnowflake(flake, rng, initialY = null, isHero = isHero)
            } else if (flake.x > 1.2f) {
                flake.x = -0.15f
            } else if (flake.x < -0.2f) {
                flake.x = 1.15f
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
        val density = drawContext.density.density

        val topGlowAlpha = if (isDark) 0.12f else 0.16f
        val bottomGlowAlpha = if (isDark) 0.16f else 0.22f

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    vignetteColor.copy(alpha = topGlowAlpha),
                    Color.Transparent
                ),
                startY = 0f,
                endY = height * 0.38f
            ),
            size = Size(width, height * 0.38f)
        )

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    vignetteColor.copy(alpha = bottomGlowAlpha)
                ),
                startY = height * 0.65f,
                endY = height
            ),
            topLeft = Offset(0f, height * 0.65f),
            size = Size(width, height * 0.35f)
        )

        val dustParallaxX = tiltX * 18f
        val dustParallaxY = tiltY * 12f
        dustMotes.forEach { mote ->
            val cx = mote.x * width + dustParallaxX
            val cy = mote.y * height + dustParallaxY
            if (cx < -20f || cx > width + 20f || cy < -20f || cy > height + 20f) return@forEach

            val twinkle = (sin(mote.phase) + 1f) * 0.5f
            val alpha = (mote.baseAlpha * (0.4f + twinkle * 0.6f)).coerceIn(0f, 1f)
            val r = mote.size * density

            drawCircle(
                color = dustColor.copy(alpha = alpha * 0.3f),
                radius = r * 2.2f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = flakeCoreColor.copy(alpha = alpha),
                radius = r * 0.7f,
                center = Offset(cx, cy)
            )
        }

        flakes.forEach { flake ->
            val depthStrength = 1f - flake.z * 0.82f
            val px = flake.x * width + tiltX * 65f * depthStrength
            val py = flake.y * height + tiltY * 40f * depthStrength
            val radiusPx = flake.size * density

            if (px < -radiusPx * 2f || px > width + radiusPx * 2f ||
                py < -radiusPx * 2f || py > height + radiusPx * 2f
            ) return@forEach

            val baseAlpha = (0.30f + depthStrength * 0.65f).coerceIn(0.2f, 0.95f)

            if (flake.isCrystal) {
                drawCrystalSnowflake(
                    cx = px,
                    cy = py,
                    radius = radiusPx,
                    rotation = flake.rotation,
                    coreColor = flakeCoreColor,
                    rimColor = flakeRimColor,
                    alpha = baseAlpha,
                    armAngles = crystalArmAngles,
                    branchLengths = crystalBranchLengths,
                    branchScales = crystalBranchScales,
                    branchAngles = crystalBranchAngles,
                    scratchPath = crystalPath
                )
            } else {
                drawCircle(
                    color = flakeRimColor.copy(alpha = baseAlpha * 0.28f),
                    radius = radiusPx * 1.7f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = flakeCoreColor.copy(alpha = baseAlpha * 0.85f),
                    radius = radiusPx * 0.75f,
                    center = Offset(px, py)
                )
            }
        }
    }
}

private fun DrawScope.drawCrystalSnowflake(
    cx: Float,
    cy: Float,
    radius: Float,
    rotation: Float,
    coreColor: Color,
    rimColor: Color,
    alpha: Float,
    armAngles: FloatArray,
    branchLengths: FloatArray,
    branchScales: FloatArray,
    branchAngles: Array<FloatArray>,
    scratchPath: Path
) {
    drawCircle(
        color = rimColor.copy(alpha = alpha * 0.18f),
        radius = radius * 1.25f,
        center = Offset(cx, cy)
    )

    val mainStroke = (radius * 0.105f).coerceAtLeast(1.4f)
    val branchStroke = (radius * 0.08f).coerceAtLeast(1.1f)
    val rimAlpha = (alpha * 0.55f).coerceIn(0f, 1f)
    val coreAlpha = (alpha * 0.95f).coerceIn(0f, 1f)

    withTransform({
        rotate(degrees = rotation, pivot = Offset(cx, cy))
    }) {
        scratchPath.reset()
        for (i in 0 until 6) {
            val angle = armAngles[i]
            val cosA = cos(angle)
            val sinA = sin(angle)
            val endX = cx + cosA * radius
            val endY = cy + sinA * radius
            scratchPath.moveTo(cx, cy)
            scratchPath.lineTo(endX, endY)
        }
        drawPath(
            path = scratchPath,
            color = rimColor.copy(alpha = rimAlpha),
            style = Stroke(width = mainStroke * 1.7f, cap = StrokeCap.Round)
        )
        drawPath(
            path = scratchPath,
            color = coreColor.copy(alpha = coreAlpha),
            style = Stroke(width = mainStroke, cap = StrokeCap.Round)
        )

        scratchPath.reset()
        for (i in 0 until 6) {
            val angle = armAngles[i]
            val cosA = cos(angle)
            val sinA = sin(angle)
            val sideAngles = branchAngles[i]

            for (b in branchLengths.indices) {
                val frac = branchLengths[b]
                val bScale = radius * branchScales[b]
                val bx = cx + cosA * (radius * frac)
                val by = cy + sinA * (radius * frac)

                val a1 = sideAngles[0]
                scratchPath.moveTo(bx, by)
                scratchPath.lineTo(bx + cos(a1) * bScale, by + sin(a1) * bScale)

                val a2 = sideAngles[1]
                scratchPath.moveTo(bx, by)
                scratchPath.lineTo(bx + cos(a2) * bScale, by + sin(a2) * bScale)
            }
        }
        drawPath(
            path = scratchPath,
            color = coreColor.copy(alpha = coreAlpha * 0.88f),
            style = Stroke(width = branchStroke, cap = StrokeCap.Round)
        )

        val plateR = radius * 0.22f
        scratchPath.reset()
        for (i in 0 until 6) {
            val angle = armAngles[i]
            val px = cx + cos(angle) * plateR
            val py = cy + sin(angle) * plateR
            if (i == 0) scratchPath.moveTo(px, py) else scratchPath.lineTo(px, py)
        }
        scratchPath.close()

        drawPath(
            path = scratchPath,
            color = rimColor.copy(alpha = alpha * 0.35f),
            style = Fill
        )
        drawPath(
            path = scratchPath,
            color = coreColor.copy(alpha = coreAlpha),
            style = Stroke(width = branchStroke * 0.9f, cap = StrokeCap.Round)
        )

        drawCircle(
            color = coreColor.copy(alpha = coreAlpha),
            radius = mainStroke * 0.85f,
            center = Offset(cx, cy)
        )
    }
}
