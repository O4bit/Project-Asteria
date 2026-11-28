package space.o4bit.projectasteria.ui.components.backgrounds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val MoonGlowColorDark = Color(0xFFFFA726)
private val MoonCoreColorDark = Color(0xFFFFE082)
private val MoonGlowColorLight = Color(0xFFFF6D00)
private val MoonCoreColorLight = Color(0xFFFFAB40)

private val StarColorDark = Color(0xFFFFF8E1)
private val StarColorLight = Color(0xFFBF360C)

private val WebColorDark = Color(0xFFFFCC80)
private val WebColorLight = Color(0xFF4E342E)

private val BatColorDark = Color(0xFF140A1E)
private val BatRimColorDark = Color(0xFFFF8A65)
private val BatColorLight = Color(0xFF2B1538)
private val BatRimColorLight = Color(0xFFFF6E40)
private val BatEyeColor = Color(0xFFFF3D00)

private class HalloweenStar(
    val x: Float,
    val y: Float,
    val size: Float,
    val baseAlpha: Float,
    var phase: Float,
    val twinkleSpeed: Float,
    val isCross: Boolean
)

private class ShootingStar(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 0.8f,
    var cooldown: Float = 3.5f
)

private class Bat(
    var x: Float,
    var y: Float,
    val depth: Float,
    val baseScale: Float,
    val speedX: Float,
    val bobAmp: Float,
    var bobPhase: Float,
    val bobSpeed: Float,
    var wingPhase: Float,
    val wingSpeed: Float,
    val direction: Int
)

private class SpiderState(
    var dropProgress: Float = 0.35f,
    var phase: Float = 0f,
    var swingPhase: Float = 0f
)

@Composable
fun HalloweenBackground(
    modifier: Modifier = Modifier,
    enableParallax: Boolean = true,
    speedMultiplier: Float = 1f,
    completionPulse: Long = 0L
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val parallaxState = rememberParallaxState(enableParallax)

    val stars = remember {
        val rng = Random(1031)
        List(48) { idx ->
            HalloweenStar(
                x = rng.nextFloat() * 1.1f - 0.05f,
                y = rng.nextFloat() * 0.85f,
                size = if (idx < 6) 2.6f + rng.nextFloat() * 1.4f else 1.0f + rng.nextFloat() * 1.6f,
                baseAlpha = if (idx < 6) 0.65f + rng.nextFloat() * 0.3f else 0.25f + rng.nextFloat() * 0.5f,
                phase = rng.nextFloat() * PI.toFloat() * 2f,
                twinkleSpeed = 0.9f + rng.nextFloat() * 2.2f,
                isCross = idx < 6
            )
        }
    }

    val shootingStar = remember { ShootingStar() }

    val bats = remember {
        val rng = Random(666)
        List(9) { idx ->
            val depth = (idx.toFloat() / 8f).coerceIn(0.15f, 1f)
            val dir = if (idx % 2 == 0) 1 else -1
            Bat(
                x = rng.nextFloat() * 1.4f - 0.2f,
                y = 0.12f + rng.nextFloat() * 0.62f,
                depth = depth,
                baseScale = 0.55f + depth * 0.75f,
                speedX = (0.045f + depth * 0.065f) * (0.85f + rng.nextFloat() * 0.3f),
                bobAmp = 0.012f + depth * 0.020f,
                bobPhase = rng.nextFloat() * PI.toFloat() * 2f,
                bobSpeed = 1.6f + rng.nextFloat() * 1.2f,
                wingPhase = rng.nextFloat() * PI.toFloat() * 2f,
                wingSpeed = 7.5f + rng.nextFloat() * 3.5f,
                direction = dir
            )
        }
    }

    val spider = remember { SpiderState() }

    val batPath = remember { Path() }
    val moonFullPath = remember { Path() }
    val moonCutPath = remember { Path() }
    val moonCrescentPath = remember { Path() }
    val webPath = remember { Path() }

    val rng = remember { Random(3110) }
    val pulseState = rememberCompletionPulse(completionPulse)

    val frameTick = BackgroundStepEffect(speedMultiplier) { dt, speed ->
        val pulseBoost = 1f + pulseState.value * 2.5f
        val effectiveSpeed = speed * pulseBoost

        stars.forEach { s ->
            s.phase += s.twinkleSpeed * dt
        }

        val ss = shootingStar
        if (ss.active) {
            ss.life += dt
            ss.x += ss.vx * dt
            ss.y += ss.vy * dt
            if (ss.life >= ss.maxLife) {
                ss.active = false
                ss.cooldown = 5f + rng.nextFloat() * 7f
            }
        } else {
            ss.cooldown -= dt * effectiveSpeed
            if (ss.cooldown <= 0f) {
                ss.active = true
                ss.life = 0f
                ss.maxLife = 0.65f + rng.nextFloat() * 0.35f
                ss.x = 0.15f + rng.nextFloat() * 0.55f
                ss.y = 0.05f + rng.nextFloat() * 0.25f
                val dir = if (rng.nextBoolean()) 1f else -1f
                ss.vx = dir * (0.45f + rng.nextFloat() * 0.25f)
                ss.vy = 0.22f + rng.nextFloat() * 0.15f
            }
        }

        bats.forEach { bat ->
            bat.x += bat.speedX * bat.direction * dt * effectiveSpeed
            bat.bobPhase += bat.bobSpeed * dt * effectiveSpeed
            bat.wingPhase += bat.wingSpeed * dt * effectiveSpeed

            if (bat.direction > 0 && bat.x > 1.25f) {
                bat.x = -0.22f
                bat.y = 0.10f + rng.nextFloat() * 0.65f
            } else if (bat.direction < 0 && bat.x < -0.25f) {
                bat.x = 1.22f
                bat.y = 0.10f + rng.nextFloat() * 0.65f
            }
        }

        spider.phase += dt * 0.65f * effectiveSpeed
        spider.swingPhase += dt * 2.1f * effectiveSpeed
        val wave = (sin(spider.phase) + sin(spider.phase * 0.47f) * 0.5f) / 1.5f
        spider.dropProgress = (0.42f + wave * 0.28f).coerceIn(0.15f, 0.72f)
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

        val starColor = if (isDark) StarColorDark else StarColorLight
        val moonGlowColor = if (isDark) MoonGlowColorDark else MoonGlowColorLight
        val moonCoreColor = if (isDark) MoonCoreColorDark else MoonCoreColorLight
        val webColor = if (isDark) WebColorDark else WebColorLight
        val batBodyColor = if (isDark) BatColorDark else BatColorLight
        val batRimColor = if (isDark) BatRimColorDark else BatRimColorLight

        val starParallaxX = tiltX * 14f
        val starParallaxY = tiltY * 10f
        stars.forEach { s ->
            val sx = s.x * width + starParallaxX
            val sy = s.y * height + starParallaxY
            val twinkle = (sin(s.phase) + 1f) * 0.5f
            val alpha = (s.baseAlpha * (0.35f + twinkle * 0.65f)).coerceIn(0f, 1f)
            val r = s.size * density

            if (s.isCross) {
                val arm = r * (2.2f + twinkle * 0.9f)
                drawCircle(
                    color = moonGlowColor.copy(alpha = alpha * 0.25f),
                    radius = arm * 1.1f,
                    center = Offset(sx, sy)
                )
                drawLine(
                    color = starColor.copy(alpha = alpha),
                    start = Offset(sx - arm, sy),
                    end = Offset(sx + arm, sy),
                    strokeWidth = 1.2f * density,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = starColor.copy(alpha = alpha),
                    start = Offset(sx, sy - arm),
                    end = Offset(sx, sy + arm),
                    strokeWidth = 1.2f * density,
                    cap = StrokeCap.Round
                )
            } else {
                drawCircle(
                    color = starColor.copy(alpha = alpha),
                    radius = r,
                    center = Offset(sx, sy)
                )
            }
        }

        val ss = shootingStar
        if (ss.active) {
            val t = (ss.life / ss.maxLife).coerceIn(0f, 1f)
            val alpha = sin(t * PI.toFloat()) * (if (isDark) 0.85f else 0.7f)
            val headX = ss.x * width
            val headY = ss.y * height
            val tailLen = 95f * density
            val speedNorm = hypot(ss.vx, ss.vy).coerceAtLeast(0.001f)
            val tailX = headX - (ss.vx / speedNorm) * tailLen
            val tailY = headY - (ss.vy / speedNorm) * tailLen

            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, moonCoreColor.copy(alpha = alpha)),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY)
                ),
                start = Offset(tailX, tailY),
                end = Offset(headX, headY),
                strokeWidth = 2.2f * density,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = starColor.copy(alpha = alpha),
                radius = 2.6f * density,
                center = Offset(headX, headY)
            )
        }

        val moonCenterX = width * 0.78f + tiltX * 26f
        val moonCenterY = height * 0.19f + tiltY * 18f
        val moonRadius = minDim * 0.135f
        val pulseGlow = 1f + pulseState.value * 0.35f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    moonGlowColor.copy(alpha = (if (isDark) 0.32f else 0.24f) * pulseGlow),
                    moonGlowColor.copy(alpha = (if (isDark) 0.11f else 0.08f) * pulseGlow),
                    Color.Transparent
                ),
                center = Offset(moonCenterX, moonCenterY),
                radius = moonRadius * 3.1f * pulseGlow
            ),
            radius = moonRadius * 3.1f * pulseGlow,
            center = Offset(moonCenterX, moonCenterY)
        )

        moonFullPath.reset()
        moonFullPath.addOval(
            androidx.compose.ui.geometry.Rect(
                center = Offset(moonCenterX, moonCenterY),
                radius = moonRadius
            )
        )
        moonCutPath.reset()
        moonCutPath.addOval(
            androidx.compose.ui.geometry.Rect(
                center = Offset(
                    moonCenterX - moonRadius * 0.42f,
                    moonCenterY - moonRadius * 0.18f
                ),
                radius = moonRadius * 0.88f
            )
        )
        moonCrescentPath.op(moonFullPath, moonCutPath, PathOperation.Difference)

        drawPath(
            path = moonCrescentPath,
            color = moonGlowColor.copy(alpha = if (isDark) 0.45f else 0.35f),
            style = Stroke(width = 4f * density)
        )
        drawPath(
            path = moonCrescentPath,
            color = moonCoreColor.copy(alpha = if (isDark) 0.92f else 0.85f),
            style = Fill
        )

        val webAlpha = if (isDark) 0.22f else 0.26f
        val webMaxRadius = minDim * 0.44f
        drawCornerSpiderWeb(
            webPath = webPath,
            webRadius = webMaxRadius,
            color = webColor.copy(alpha = webAlpha),
            strokeWidth = 1.15f * density,
            tiltOffsetX = tiltX * 10f,
            tiltOffsetY = tiltY * 10f
        )

        val anchorSpokeAngle = (32.0 * PI / 180.0).toFloat()
        val anchorRingRadius = webMaxRadius * 0.42f
        val anchorX = cos(anchorSpokeAngle) * anchorRingRadius + tiltX * 10f
        val anchorY = sin(anchorSpokeAngle) * anchorRingRadius + tiltY * 10f

        val maxDropDistance = height * 0.28f
        val threadLen = maxDropDistance * spider.dropProgress
        val swingAngle = sin(spider.swingPhase) * 0.09f
        val spiderX = anchorX + sin(swingAngle) * threadLen + tiltX * 22f
        val spiderY = anchorY + cos(swingAngle) * threadLen + tiltY * 14f

        drawLine(
            color = webColor.copy(alpha = webAlpha * 1.35f),
            start = Offset(anchorX, anchorY),
            end = Offset(spiderX, spiderY),
            strokeWidth = 1.1f * density
        )
        drawCuteSpider(
            cx = spiderX,
            cy = spiderY,
            scale = density * 1.05f,
            bodyColor = batBodyColor,
            rimColor = batRimColor,
            legPhase = spider.swingPhase * 2f
        )

        bats.forEach { bat ->
            val parallaxStrength = 0.4f + bat.depth * 0.8f
            val bx = bat.x * width + tiltX * 55f * parallaxStrength
            val by = (bat.y + sin(bat.bobPhase) * bat.bobAmp) * height + tiltY * 35f * parallaxStrength
            val scale = bat.baseScale * density

            if (bx < -80f * scale || bx > width + 80f * scale) return@forEach

            val bankDegrees = (cos(bat.bobPhase) * 9f + sin(bat.wingPhase) * 4f) * bat.direction
            val flap = sin(bat.wingPhase)
            val alpha = (0.45f + bat.depth * 0.50f).coerceIn(0.4f, 0.95f)

            drawBatSilhouette(
                path = batPath,
                cx = bx,
                cy = by,
                scale = scale,
                flap = flap,
                bankDegrees = bankDegrees,
                facingRight = bat.direction > 0,
                bodyColor = batBodyColor.copy(alpha = alpha),
                rimColor = batRimColor.copy(alpha = alpha * 0.55f),
                drawEyes = bat.depth > 0.62f,
                eyeAlpha = alpha
            )
        }
    }
}

private fun DrawScope.drawCornerSpiderWeb(
    webPath: Path,
    webRadius: Float,
    color: Color,
    strokeWidth: Float,
    tiltOffsetX: Float,
    tiltOffsetY: Float
) {
    val originX = -6f + tiltOffsetX * 0.3f
    val originY = -6f + tiltOffsetY * 0.3f
    val spokeCount = 7
    val ringCount = 5

    webPath.reset()

    val spokeAngles = FloatArray(spokeCount) { i ->
        val frac = i.toFloat() / (spokeCount - 1).toFloat()
        (frac * (PI / 2.0)).toFloat()
    }

    for (i in 0 until spokeCount) {
        val a = spokeAngles[i]
        val endX = originX + cos(a) * webRadius + tiltOffsetX
        val endY = originY + sin(a) * webRadius + tiltOffsetY
        webPath.moveTo(originX, originY)
        webPath.lineTo(endX, endY)
    }

    for (r in 1..ringCount) {
        val ringFrac = r.toFloat() / ringCount.toFloat()
        val ringR = webRadius * ringFrac * ringFrac.let { 0.35f + it * 0.65f }

        for (i in 0 until spokeCount - 1) {
            val a1 = spokeAngles[i]
            val a2 = spokeAngles[i + 1]
            val aMid = (a1 + a2) * 0.5f

            val x1 = originX + cos(a1) * ringR + tiltOffsetX * ringFrac
            val y1 = originY + sin(a1) * ringR + tiltOffsetY * ringFrac
            val x2 = originX + cos(a2) * ringR + tiltOffsetX * ringFrac
            val y2 = originY + sin(a2) * ringR + tiltOffsetY * ringFrac

            val sagR = ringR * 0.90f
            val cx = originX + cos(aMid) * sagR + tiltOffsetX * ringFrac
            val cy = originY + sin(aMid) * sagR + tiltOffsetY * ringFrac

            if (i == 0) webPath.moveTo(x1, y1)
            webPath.quadraticTo(cx, cy, x2, y2)
        }
    }

    drawPath(
        path = webPath,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawCuteSpider(
    cx: Float,
    cy: Float,
    scale: Float,
    bodyColor: Color,
    rimColor: Color,
    legPhase: Float
) {
    val abdomenR = 5.5f * scale
    val headR = 3.4f * scale
    val headY = cy + abdomenR * 0.95f

    val legStroke = (1.25f * scale).coerceAtLeast(1f)
    for (side in -1..1 step 2) {
        for (legIdx in 0 until 4) {
            val wiggle = sin(legPhase + legIdx * 0.9f) * 1.4f * scale
            val spreadY = (legIdx - 1.5f) * 3.0f * scale
            val kneeX = cx + side * (8.5f * scale)
            val kneeY = cy + spreadY - 2.2f * scale + wiggle * 0.5f
            val footX = cx + side * (13.5f * scale)
            val footY = cy + spreadY + 3.2f * scale + wiggle

            drawLine(
                color = bodyColor,
                start = Offset(cx + side * 2f * scale, cy + spreadY * 0.35f),
                end = Offset(kneeX, kneeY),
                strokeWidth = legStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = bodyColor,
                start = Offset(kneeX, kneeY),
                end = Offset(footX, footY),
                strokeWidth = legStroke,
                cap = StrokeCap.Round
            )
        }
    }

    drawCircle(
        color = rimColor.copy(alpha = 0.45f),
        radius = abdomenR + 1.1f * scale,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = bodyColor,
        radius = abdomenR,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = bodyColor,
        radius = headR,
        center = Offset(cx, headY)
    )

    val eyeOffsetX = 1.25f * scale
    val eyeY = headY + 0.8f * scale
    val eyeR = (0.95f * scale).coerceAtLeast(0.9f)
    drawCircle(color = BatEyeColor, radius = eyeR, center = Offset(cx - eyeOffsetX, eyeY))
    drawCircle(color = BatEyeColor, radius = eyeR, center = Offset(cx + eyeOffsetX, eyeY))
}

private fun DrawScope.drawBatSilhouette(
    path: Path,
    cx: Float,
    cy: Float,
    scale: Float,
    flap: Float,
    bankDegrees: Float,
    facingRight: Boolean,
    bodyColor: Color,
    rimColor: Color,
    drawEyes: Boolean,
    eyeAlpha: Float
) {
    val span = 22f * scale
    val bodyH = 6.5f * scale
    val tipLift = -flap * 11f * scale
    val midLift = -flap * 5.5f * scale

    withTransform({
        rotate(degrees = bankDegrees, pivot = Offset(cx, cy))
        if (!facingRight) {
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset(cx, cy))
        }
    }) {
        path.reset()
        path.moveTo(cx, cy - bodyH * 0.55f)
        path.lineTo(cx - 2.2f * scale, cy - bodyH * 1.05f)
        path.lineTo(cx - 3.6f * scale, cy - bodyH * 0.45f)

        path.cubicTo(
            cx - span * 0.35f, cy - bodyH * 0.9f + midLift,
            cx - span * 0.72f, cy - bodyH * 0.6f + tipLift,
            cx - span, cy + tipLift
        )
        path.quadraticTo(
            cx - span * 0.76f, cy + bodyH * 0.15f + tipLift * 0.55f,
            cx - span * 0.58f, cy + bodyH * 0.55f + midLift * 0.5f
        )
        path.quadraticTo(
            cx - span * 0.40f, cy + bodyH * 0.10f + midLift * 0.3f,
            cx - span * 0.24f, cy + bodyH * 0.62f
        )
        path.quadraticTo(
            cx - span * 0.12f, cy + bodyH * 0.25f,
            cx, cy + bodyH * 0.85f
        )

        path.quadraticTo(
            cx + span * 0.12f, cy + bodyH * 0.25f,
            cx + span * 0.24f, cy + bodyH * 0.62f
        )
        path.quadraticTo(
            cx + span * 0.40f, cy + bodyH * 0.10f + midLift * 0.3f,
            cx + span * 0.58f, cy + bodyH * 0.55f + midLift * 0.5f
        )
        path.quadraticTo(
            cx + span * 0.76f, cy + bodyH * 0.15f + tipLift * 0.55f,
            cx + span, cy + tipLift
        )
        path.cubicTo(
            cx + span * 0.72f, cy - bodyH * 0.6f + tipLift,
            cx + span * 0.35f, cy - bodyH * 0.9f + midLift,
            cx + 3.6f * scale, cy - bodyH * 0.45f
        )

        path.lineTo(cx + 2.2f * scale, cy - bodyH * 1.05f)
        path.close()

        drawPath(
            path = path,
            color = rimColor,
            style = Stroke(width = (1.3f * scale).coerceAtLeast(0.9f), cap = StrokeCap.Round)
        )
        drawPath(
            path = path,
            color = bodyColor,
            style = Fill
        )

        if (drawEyes) {
            val eyeR = (0.95f * scale).coerceAtLeast(0.8f)
            val eyeY = cy - bodyH * 0.32f
            drawCircle(
                color = BatEyeColor.copy(alpha = eyeAlpha * 0.9f),
                radius = eyeR,
                center = Offset(cx - 1.35f * scale, eyeY)
            )
            drawCircle(
                color = BatEyeColor.copy(alpha = eyeAlpha * 0.9f),
                radius = eyeR,
                center = Offset(cx + 1.35f * scale, eyeY)
            )
        }
    }
}
