package space.o4bit.projectasteria.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import space.o4bit.projectasteria.data.local.CelestialBodyEntity
import space.o4bit.projectasteria.data.model.solarsystem.CelestialBodyImageProvider
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun CelestialBodyVisual(
    body: CelestialBodyEntity,
    modifier: Modifier = Modifier,
    showStarfield: Boolean = true,
    preferProceduralOnly: Boolean = false,
    animate: Boolean = false
) {
    val directPhotoUrl = remember(body.id, body.englishName) {
        CelestialBodyImageProvider.resolveDirectPhotoUrl(body)
    }

    Box(modifier = modifier) {
        CelestialBodyArtwork(
            body = body,
            showStarfield = showStarfield,
            animate = animate,
            modifier = Modifier.fillMaxSize()
        )
        if (!preferProceduralOnly && !directPhotoUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(directPhotoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = body.englishName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun CelestialBodyArtwork(
    body: CelestialBodyEntity,
    modifier: Modifier = Modifier,
    showStarfield: Boolean = true,
    animate: Boolean = false
) {
    val seed = remember(body.id, body.englishName) {
        abs((body.id.lowercase() + "#" + body.englishName.lowercase()).hashCode()).coerceAtLeast(1)
    }

    val transition = if (animate) {
        rememberInfiniteTransition(label = "celestialBodyMotion")
    } else null

    val driftState = transition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "celestialDrift"
    )
    val pulseState = transition?.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "celestialPulse"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = min(w, h)
        if (minDim <= 0f) return@Canvas
        val center = Offset(w / 2f, h / 2f)
        val phase = driftState?.value ?: 0f
        val pulse = pulseState?.value ?: 1f

        if (showStarfield) {
            drawSpaceBackdrop(seed, w, h, center, minDim, body, phase)
        }

        val normId = body.id.trim().lowercase()
        val normName = body.englishName.trim().lowercase()
        val typeLower = body.bodyType.trim().lowercase()

        when {
            normId == "soleil" || normName == "sun" -> drawSun(center, minDim, phase, pulse)
            normId == "mercure" || normName == "mercury" -> drawMercury(center, minDim, seed)
            normId == "venus" || normName == "venus" -> drawVenus(center, minDim, seed, phase)
            normId == "terre" || normName == "earth" -> drawEarth(center, minDim, seed, phase)
            normId == "mars" || normName == "mars" -> drawMars(center, minDim, seed)
            normId == "jupiter" || normName == "jupiter" -> drawJupiter(center, minDim, phase)
            normId == "saturne" || normName == "saturn" -> drawSaturn(center, minDim, phase)
            normId == "uranus" || normName == "uranus" -> drawUranus(center, minDim)
            normId == "neptune" || normName == "neptune" -> drawNeptune(center, minDim, phase)
            normId == "pluton" || normName == "pluto" -> drawPluto(center, minDim)
            normId == "haumea" || normName == "haumea" -> drawHaumea(center, minDim)
            normId == "ceres" || normName == "ceres" -> drawCeres(center, minDim, seed)
            normId == "lune" || normName == "moon" -> drawLunarBody(center, minDim, seed)
            normId == "io" -> drawIo(center, minDim, seed, pulse)
            normId == "europe" || normName == "europa" -> drawEuropa(center, minDim, seed)
            normId == "titan" -> drawTitan(center, minDim)
            normId == "encelade" || normName == "enceladus" -> drawEnceladus(center, minDim, pulse)
            typeLower == "star" -> drawProceduralStar(body, center, minDim, seed, phase, pulse)
            typeLower == "comet" -> drawProceduralComet(center, minDim, seed, pulse)
            typeLower == "deep sky" || typeLower == "deep sky object" -> drawProceduralDeepSky(body, center, minDim, seed, phase, pulse)
            typeLower == "exoplanet" -> drawProceduralExoplanet(body, center, minDim, seed, phase, pulse)
            typeLower == "dwarf planet" -> drawProceduralDwarfPlanet(center, minDim, seed)
            typeLower == "moon" -> {
                if (body.meanRadius >= 250.0) {
                    drawSphericalMoon(center, minDim, seed)
                } else {
                    drawProceduralAsteroid(body, center, minDim, seed)
                }
            }
            typeLower == "planet" -> drawProceduralExoplanet(body, center, minDim, seed, phase, pulse)
            else -> drawProceduralAsteroid(body, center, minDim, seed)
        }
    }
}

private fun DrawScope.drawSpaceBackdrop(
    seed: Int,
    w: Float,
    h: Float,
    center: Offset,
    minDim: Float,
    body: CelestialBodyEntity,
    phase: Float
) {
    val (accentPrimary, accentSecondary) = when (body.bodyType.lowercase()) {
        "star" -> Color(0xFF28183D) to Color(0xFF141838)
        "exoplanet" -> Color(0xFF122342) to Color(0xFF1C1336)
        "deep sky", "deep sky object" -> Color(0xFF22133B) to Color(0xFF0C2438)
        "comet" -> Color(0xFF0B2938) to Color(0xFF151C36)
        else -> Color(0xFF0E182D) to Color(0xFF141229)
    }
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(accentPrimary, Color(0xFF060912), Color(0xFF020409)),
            center = center,
            radius = minDim * 1.05f
        ),
        size = Size(w, h)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accentSecondary.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(w * (0.25f + (seed % 5) * 0.12f), h * (0.28f + ((seed / 7) % 4) * 0.14f)),
            radius = minDim * 0.72f
        ),
        radius = minDim * 0.72f,
        center = Offset(w * (0.25f + (seed % 5) * 0.12f), h * (0.28f + ((seed / 7) % 4) * 0.14f))
    )
    val starCount = 34
    for (i in 0 until starCount) {
        val h1 = abs((seed * 31 + i * 997).hashCode())
        val h2 = abs((seed * 73 + i * 409).hashCode())
        val sx = (h1 % 1000) / 1000f * w
        val sy = (h2 % 1000) / 1000f * h
        val starRadius = (0.55f + (h1 % 5) * 0.34f) * (minDim / 120f).coerceIn(0.6f, 2.2f)
        val twinkle = 0.82f + 0.18f * sin(phase * 2f * PI.toFloat() * (1 + i % 3) + i)
        val alpha = (0.22f + (h2 % 68) / 100f) * twinkle
        val starColor = when (i % 6) {
            0 -> Color(0xFFBAD7FF).copy(alpha = alpha)
            1 -> Color(0xFFFFE4B5).copy(alpha = alpha)
            2 -> Color(0xFFE1BEE7).copy(alpha = alpha)
            else -> Color.White.copy(alpha = alpha)
        }
        val starOffset = Offset(sx, sy)
        drawCircle(color = starColor, radius = starRadius, center = starOffset)
        if (i % 11 == 0) {
            val glintLen = starRadius * 4.2f
            drawLine(
                color = starColor.copy(alpha = alpha * 0.55f),
                start = Offset(sx - glintLen, sy),
                end = Offset(sx + glintLen, sy),
                strokeWidth = (starRadius * 0.5f).coerceAtLeast(0.8f)
            )
            drawLine(
                color = starColor.copy(alpha = alpha * 0.55f),
                start = Offset(sx, sy - glintLen),
                end = Offset(sx, sy + glintLen),
                strokeWidth = (starRadius * 0.5f).coerceAtLeast(0.8f)
            )
        }
    }
}

private fun DrawScope.drawSun(
    center: Offset,
    minDim: Float,
    phase: Float,
    pulse: Float
) {
    val r = minDim * 0.32f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0x99FF9800),
                Color(0x44FF5722),
                Color(0x14FF3D00),
                Color.Transparent
            ),
            center = center,
            radius = r * 1.75f * pulse
        ),
        radius = r * 1.75f * pulse,
        center = center
    )

    for (i in 0 until 6) {
        val baseAngle = (i * 60f + phase * 36f) * (PI.toFloat() / 180f)
        val p1 = Offset(center.x + cos(baseAngle - 0.16f) * r * 0.94f, center.y + sin(baseAngle - 0.16f) * r * 0.94f)
        val ctrl = Offset(center.x + cos(baseAngle) * r * (1.28f + (i % 2) * 0.12f), center.y + sin(baseAngle) * r * (1.28f + (i % 2) * 0.12f))
        val p2 = Offset(center.x + cos(baseAngle + 0.16f) * r * 0.94f, center.y + sin(baseAngle + 0.16f) * r * 0.94f)
        val loopPath = Path().apply {
            moveTo(p1.x, p1.y)
            quadraticTo(ctrl.x, ctrl.y, p2.x, p2.y)
        }
        drawPath(
            path = loopPath,
            color = Color(0x77FF8A33),
            style = Stroke(width = r * 0.055f, cap = StrokeCap.Round)
        )
    }

    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    clipPath(spherePath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFDE7),
                    Color(0xFFFFEE58),
                    Color(0xFFFF9800),
                    Color(0xFFE65100)
                ),
                center = Offset(center.x - r * 0.14f, center.y - r * 0.14f),
                radius = r * 1.15f
            ),
            radius = r,
            center = center
        )
        for (i in 0 until 14) {
            val a = ((i * 137) % 360) * (PI.toFloat() / 180f)
            val d = r * (0.18f + (i % 5) * 0.15f)
            val cellCenter = Offset(center.x + cos(a) * d, center.y + sin(a) * d)
            drawCircle(
                color = if (i % 2 == 0) Color(0x33FFF9C4) else Color(0x28D84315),
                radius = r * (0.08f + (i % 3) * 0.04f),
                center = cellCenter
            )
        }
        drawAtmosphericLimb(center, r, Color(0x88FF6D00))
    }
}

private fun DrawScope.drawMercury(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.31f
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFE0D6D2),
        midtone = Color(0xFF9C918B),
        shadow = Color(0xFF3A332F),
        atmosphere = Color(0x22CFD8DC)
    )
    clipPath(spherePath) {
        drawCratersOnSphere(center, r, seed, Color(0xFF5D544F), Color(0xFFD7CCC8), 9)
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawVenus(
    center: Offset,
    minDim: Float,
    seed: Int,
    phase: Float
) {
    val r = minDim * 0.33f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x55FFD54F), Color.Transparent),
            center = center,
            radius = r * 1.28f
        ),
        radius = r * 1.28f,
        center = center
    )
    drawBandedSphere(
        center = center,
        radius = r,
        baseColors = listOf(Color(0xFFFFF8E1), Color(0xFFFFCC80), Color(0xFFE69A45), Color(0xFF8D4E18)),
        bandColors = listOf(Color(0x55FFE0B2), Color(0x44D9822B), Color(0x66FFF8E1)),
        seed = seed,
        tiltDegrees = -8f,
        phase = phase,
        atmosphereRim = Color(0x66FFE082)
    )
}

private fun DrawScope.drawEarth(
    center: Offset,
    minDim: Float,
    seed: Int,
    phase: Float
) {
    val r = minDim * 0.33f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x664FC3F7), Color.Transparent),
            center = center,
            radius = r * 1.28f
        ),
        radius = r * 1.28f,
        center = center
    )
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    clipPath(spherePath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF38C4FF), Color(0xFF0277BD), Color(0xFF013A63), Color(0xFF001428)),
                center = Offset(center.x - r * 0.32f, center.y - r * 0.32f),
                radius = r * 1.38f
            ),
            radius = r,
            center = center
        )
        drawCircle(color = Color(0xD93E9E47), radius = r * 0.36f, center = Offset(center.x - r * 0.28f, center.y - r * 0.14f))
        drawCircle(color = Color(0xD95BB662), radius = r * 0.25f, center = Offset(center.x - r * 0.12f, center.y + r * 0.22f))
        drawCircle(color = Color(0xD966BB6A), radius = r * 0.29f, center = Offset(center.x + r * 0.24f, center.y + r * 0.08f))
        drawCircle(color = Color(0xCCD4A359), radius = r * 0.20f, center = Offset(center.x + r * 0.18f, center.y - r * 0.24f))

        drawOval(
            color = Color(0xEBFFFFFF),
            topLeft = Offset(center.x - r * 0.56f, center.y - r * 1.05f),
            size = Size(r * 1.12f, r * 0.30f)
        )
        drawOval(
            color = Color(0xE0FFFFFF),
            topLeft = Offset(center.x - r * 0.52f, center.y + r * 0.79f),
            size = Size(r * 1.04f, r * 0.28f)
        )
        val cloudDrift = sin(phase * 2f * PI.toFloat()) * r * 0.14f
        for (i in 0 until 4) {
            val cy = center.y + (i - 1.5f) * r * 0.36f
            val wave = Path().apply {
                val xStart = center.x - r * 1.1f + cloudDrift + (seed % 3) * r * 0.08f
                moveTo(xStart, cy)
                quadraticTo(center.x, cy - r * 0.12f, xStart + r * 1.9f, cy + r * 0.05f)
            }
            drawPath(
                path = wave,
                color = Color(0x66FFFFFF),
                style = Stroke(width = r * 0.10f, cap = StrokeCap.Round)
            )
        }
        drawAtmosphericLimb(center, r, Color(0x994FC3F7))
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawMars(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.32f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x55FF8A65), Color.Transparent),
            center = center,
            radius = r * 1.24f
        ),
        radius = r * 1.24f,
        center = center
    )
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    clipPath(spherePath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFB299), Color(0xFFE65100), Color(0xFF8D2B0B), Color(0xFF3A1004)),
                center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
                radius = r * 1.38f
            ),
            radius = r,
            center = center
        )
        drawOval(
            color = Color(0x6E4E1A07),
            topLeft = Offset(center.x - r * 0.38f, center.y - r * 0.12f),
            size = Size(r * 0.88f, r * 0.36f)
        )
        val canyonPath = Path().apply {
            moveTo(center.x - r * 0.45f, center.y + r * 0.12f)
            quadraticTo(center.x - r * 0.05f, center.y + r * 0.24f, center.x + r * 0.38f, center.y + r * 0.14f)
        }
        drawPath(
            path = canyonPath,
            color = Color(0x993E1205),
            style = Stroke(width = r * 0.055f, cap = StrokeCap.Round)
        )
        drawOval(
            color = Color(0xEBFFF8E1),
            topLeft = Offset(center.x - r * 0.42f, center.y - r * 1.02f),
            size = Size(r * 0.84f, r * 0.24f)
        )
        drawCratersOnSphere(center, r, seed, Color(0x554E1A07), Color(0x55FFCCBC), 5)
        drawAtmosphericLimb(center, r, Color(0x66FF8A65))
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawJupiter(center: Offset, minDim: Float, phase: Float) {
    val r = minDim * 0.35f
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawBandedSphere(
        center = center,
        radius = r,
        baseColors = listOf(Color(0xFFFFF8E1), Color(0xFFE0B684), Color(0xFFB86B35), Color(0xFF4E2A14)),
        bandColors = listOf(
            Color(0xB8FFF3E0),
            Color(0xB8AF5926),
            Color(0xB8FFE0B2),
            Color(0xB88D4018),
            Color(0xB8FFF8E1),
            Color(0xB8C77843)
        ),
        seed = 42,
        tiltDegrees = -3f,
        phase = phase,
        atmosphereRim = Color(0x44FFE0B2)
    )
    clipPath(spherePath) {
        val spotShift = sin(phase * 2f * PI.toFloat()) * r * 0.06f
        val spotLeft = center.x + r * 0.05f + spotShift
        val spotTop = center.y + r * 0.12f
        drawOval(
            color = Color(0xFFD84315),
            topLeft = Offset(spotLeft, spotTop),
            size = Size(r * 0.38f, r * 0.22f)
        )
        drawOval(
            color = Color(0xFFFFAB91),
            topLeft = Offset(spotLeft + r * 0.06f, spotTop + r * 0.04f),
            size = Size(r * 0.26f, r * 0.14f),
            style = Stroke(width = r * 0.028f)
        )
        drawOval(
            color = Color(0xCCBF360C),
            topLeft = Offset(spotLeft + r * 0.12f, spotTop + r * 0.07f),
            size = Size(r * 0.14f, r * 0.08f)
        )
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawSaturn(center: Offset, minDim: Float, phase: Float) {
    val r = minDim * 0.24f
    val ringTilt = -22f
    drawPlanetaryRingsBack(center, r, ringTilt, Color(0xFFEAD2A4), Color(0xFFFFE4B5))
    drawBandedSphere(
        center = center,
        radius = r,
        baseColors = listOf(Color(0xFFFFF8E1), Color(0xFFE6C280), Color(0xFFB58942), Color(0xFF4F3815)),
        bandColors = listOf(Color(0x88FFF3E0), Color(0x88C89D54), Color(0x88FFE0B2), Color(0x889C712B)),
        seed = 77,
        tiltDegrees = ringTilt,
        phase = phase,
        atmosphereRim = Color(0x44FFE0B2)
    )
    drawPlanetaryRingsFront(center, r, ringTilt, Color(0xFFEAD2A4), Color(0xFFFFE4B5))
}

private fun DrawScope.drawUranus(center: Offset, minDim: Float) {
    val r = minDim * 0.29f
    val ringTilt = 78f
    rotate(ringTilt, center) {
        drawArc(
            color = Color(0x66B2EBF2),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - r * 1.48f, center.y - r * 0.34f),
            size = Size(r * 2.96f, r * 0.68f),
            style = Stroke(width = r * 0.06f)
        )
    }
    drawBandedSphere(
        center = center,
        radius = r,
        baseColors = listOf(Color(0xFFE0F7FA), Color(0xFF4DD0E1), Color(0xFF0097A7), Color(0xFF004D56)),
        bandColors = listOf(Color(0x33B2EBF2), Color(0x3326C6DA), Color(0x33E0F7FA)),
        seed = 64,
        tiltDegrees = ringTilt - 90f,
        phase = 0f,
        atmosphereRim = Color(0x6680DEEA)
    )
    rotate(ringTilt, center) {
        drawArc(
            color = Color(0x99E0F7FA),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - r * 1.48f, center.y - r * 0.34f),
            size = Size(r * 2.96f, r * 0.68f),
            style = Stroke(width = r * 0.06f)
        )
    }
}

private fun DrawScope.drawNeptune(center: Offset, minDim: Float, phase: Float) {
    val r = minDim * 0.32f
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawBandedSphere(
        center = center,
        radius = r,
        baseColors = listOf(Color(0xFF82B1FF), Color(0xFF2962FF), Color(0xFF0D2B8C), Color(0xFF051142)),
        bandColors = listOf(Color(0x55448AFF), Color(0x661565C0), Color(0x5582B1FF)),
        seed = 99,
        tiltDegrees = -14f,
        phase = phase,
        atmosphereRim = Color(0x7782B1FF)
    )
    clipPath(spherePath) {
        drawOval(
            color = Color(0xB807195C),
            topLeft = Offset(center.x - r * 0.32f, center.y - r * 0.05f),
            size = Size(r * 0.36f, r * 0.2f)
        )
        drawOval(
            color = Color(0xCCFFFFFF),
            topLeft = Offset(center.x - r * 0.26f, center.y - r * 0.1f),
            size = Size(r * 0.44f, r * 0.055f)
        )
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawPluto(center: Offset, minDim: Float) {
    val r = minDim * 0.31f
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFEFEBE9),
        midtone = Color(0xFFA1887F),
        shadow = Color(0xFF3E2723),
        atmosphere = Color(0x4481D4FA)
    )
    clipPath(spherePath) {
        drawCircle(
            color = Color(0x885D291C),
            radius = r * 0.34f,
            center = Offset(center.x - r * 0.28f, center.y + r * 0.24f)
        )
        drawCircle(
            color = Color(0xE0FFF8E1),
            radius = r * 0.23f,
            center = Offset(center.x + r * 0.06f, center.y + r * 0.14f)
        )
        drawCircle(
            color = Color(0xE0FFF8E1),
            radius = r * 0.21f,
            center = Offset(center.x + r * 0.24f, center.y + r * 0.11f)
        )
        drawAtmosphericLimb(center, r, Color(0x5581D4FA))
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawHaumea(center: Offset, minDim: Float) {
    val rx = minDim * 0.37f
    val ry = minDim * 0.22f
    rotate(-18f, center) {
        drawOval(
            color = Color(0x66B0BEC5),
            topLeft = Offset(center.x - rx * 1.35f, center.y - ry * 0.55f),
            size = Size(rx * 2.7f, ry * 1.1f),
            style = Stroke(width = minDim * 0.02f)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFAFAFA), Color(0xFFCFD8DC), Color(0xFF455A64)),
                center = Offset(center.x - rx * 0.25f, center.y - ry * 0.25f),
                radius = rx * 1.25f
            ),
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        drawCircle(
            color = Color(0x998D3B29),
            radius = ry * 0.35f,
            center = Offset(center.x + rx * 0.25f, center.y + ry * 0.1f)
        )
    }
}

private fun DrawScope.drawCeres(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.31f
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFBDBDBD),
        midtone = Color(0xFF757575),
        shadow = Color(0xFF2B2B2B),
        atmosphere = Color.Transparent
    )
    clipPath(spherePath) {
        drawCratersOnSphere(center, r, seed, Color(0xFF424242), Color(0xFF9E9E9E), 7)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0x88E0F7FA), Color.Transparent),
                center = Offset(center.x + r * 0.14f, center.y - r * 0.08f),
                radius = r * 0.14f
            ),
            radius = r * 0.14f,
            center = Offset(center.x + r * 0.14f, center.y - r * 0.08f)
        )
        drawCircle(
            color = Color(0xCCFFFFFF),
            radius = r * 0.035f,
            center = Offset(center.x + r * 0.21f, center.y - r * 0.06f)
        )
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawLunarBody(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.32f
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFEEEEEE),
        midtone = Color(0xFF9E9E9E),
        shadow = Color(0xFF303030),
        atmosphere = Color(0x18FFFFFF)
    )
    clipPath(spherePath) {
        drawCircle(color = Color(0x55424242), radius = r * 0.34f, center = Offset(center.x - r * 0.18f, center.y - r * 0.16f))
        drawCircle(color = Color(0x44424242), radius = r * 0.26f, center = Offset(center.x + r * 0.15f, center.y - r * 0.05f))
        val tycho = Offset(center.x - r * 0.12f, center.y + r * 0.45f)
        for (i in 0 until 7) {
            val a = (-140f + i * 24f) * (PI.toFloat() / 180f)
            drawLine(
                color = Color(0x44FFFFFF),
                start = tycho,
                end = Offset(tycho.x + cos(a) * r * 0.55f, tycho.y + sin(a) * r * 0.55f),
                strokeWidth = r * 0.015f
            )
        }
        drawCratersOnSphere(center, r, seed, Color(0xFF525252), Color(0xFFD6D6D6), 8)
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawIo(
    center: Offset,
    minDim: Float,
    seed: Int,
    pulse: Float
) {
    val r = minDim * 0.31f
    val plumeCenter = Offset(center.x + r * 0.48f, center.y - r * 0.85f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x6680DEEA), Color(0x22FFAB40), Color.Transparent),
            center = plumeCenter,
            radius = r * 0.42f * pulse
        ),
        radius = r * 0.42f * pulse,
        center = plumeCenter
    )
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFFFF59D),
        midtone = Color(0xFFFFB300),
        shadow = Color(0xFF6D3600),
        atmosphere = Color(0x33FFD54F)
    )
    drawCratersOnSphere(center, r, seed, Color(0xFFBF360C), Color(0xFFFFEE58), 7)
}

private fun DrawScope.drawEuropa(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.31f
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    clipPath(spherePath) {
        drawLitSphere(
            center = center,
            radius = r,
            highlight = Color(0xFFF5F9FA),
            midtone = Color(0xFFCFD8DC),
            shadow = Color(0xFF455A64),
            atmosphere = Color(0x22B2EBF2)
        )
        for (i in 0 until 8) {
            val angle = ((seed + i * 31) % 180) * (PI.toFloat() / 180f)
            val start = Offset(center.x - cos(angle) * r, center.y - sin(angle) * r * 0.75f)
            val ctrl = Offset(center.x + (i % 3 - 1) * r * 0.25f, center.y + (i % 2 * 2 - 1) * r * 0.15f)
            val end = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r * 0.75f)
            val lineae = Path().apply {
                moveTo(start.x, start.y)
                quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
            }
            drawPath(
                path = lineae,
                color = Color(0x88A15C38),
                style = Stroke(width = r * 0.028f)
            )
        }
        drawAtmosphericLimb(center, r, Color(0x4480DEEA))
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawTitan(center: Offset, minDim: Float) {
    val r = minDim * 0.33f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x664FC3F7), Color.Transparent),
            center = center,
            radius = r * 1.28f
        ),
        radius = r * 1.28f,
        center = center
    )
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFFFE082),
        midtone = Color(0xFFE68A2E),
        shadow = Color(0xFF5C2D06),
        atmosphere = Color(0x4429B6F6)
    )
    clipPath(spherePath) {
        drawAtmosphericLimb(center, r, Color(0x664FC3F7))
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawEnceladus(center: Offset, minDim: Float, pulse: Float) {
    val r = minDim * 0.30f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x88B3E5FC), Color(0x334FC3F7), Color.Transparent),
            center = Offset(center.x, center.y + r * 1.08f),
            radius = r * 0.75f * pulse
        ),
        radius = r * 0.75f * pulse,
        center = Offset(center.x, center.y + r * 1.08f)
    )
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFFFFFFF),
        midtone = Color(0xFFE1F5FE),
        shadow = Color(0xFF546E7A),
        atmosphere = Color(0x3381D4FA)
    )
    clipPath(spherePath) {
        for (i in 0 until 4) {
            val sx = center.x - r * 0.35f + i * r * 0.22f
            val stripe = Path().apply {
                moveTo(sx, center.y + r * 0.55f)
                quadraticTo(sx + r * 0.08f, center.y + r * 0.72f, sx - r * 0.04f, center.y + r * 0.92f)
            }
            drawPath(
                path = stripe,
                color = Color(0x8800ACC1),
                style = Stroke(width = r * 0.03f, cap = StrokeCap.Round)
            )
        }
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawProceduralStar(
    body: CelestialBodyEntity,
    center: Offset,
    minDim: Float,
    seed: Int,
    phase: Float,
    pulse: Float
) {
    val spec = body.spectralType.uppercase()
    val temp = body.avgTemp
    val (coreColor, midColor, coronaColor) = when {
        spec.startsWith("O") || temp >= 28000 -> Triple(Color(0xFFFFFFFF), Color(0xFF82B1FF), Color(0xFF2962FF))
        spec.startsWith("B") || temp >= 10000 -> Triple(Color(0xFFFFFFFF), Color(0xFFB3E5FC), Color(0xFF0288D1))
        spec.startsWith("A") || temp >= 7500 -> Triple(Color(0xFFFFFFFF), Color(0xFFE1F5FE), Color(0xFF4FC3F7))
        spec.startsWith("F") || temp >= 6000 -> Triple(Color(0xFFFFFDE7), Color(0xFFFFF59D), Color(0xFFFFB300))
        spec.startsWith("G") || temp >= 5000 -> Triple(Color(0xFFFFFDE7), Color(0xFFFFEE58), Color(0xFFFF8F00))
        spec.startsWith("K") || temp >= 3600 -> Triple(Color(0xFFFFF3E0), Color(0xFFFFB74D), Color(0xFFE65100))
        else -> Triple(Color(0xFFFFEBEE), Color(0xFFFF7043), Color(0xFFB71C1C))
    }

    val r = minDim * 0.29f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(coronaColor.copy(alpha = 0.72f), coronaColor.copy(alpha = 0.24f), Color.Transparent),
            center = center,
            radius = r * 1.95f * pulse
        ),
        radius = r * 1.95f * pulse,
        center = center
    )

    val spikeLen = r * 1.75f * pulse
    for (angleOffset in listOf(0f, 90f, 45f, 135f)) {
        val len = if (angleOffset % 90f == 0f) spikeLen else spikeLen * 0.65f
        val rad = (angleOffset + phase * 8f) * (PI.toFloat() / 180f)
        val dx = cos(rad) * len
        val dy = sin(rad) * len
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, midColor.copy(alpha = 0.72f), Color.Transparent),
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy)
            ),
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = r * (if (angleOffset % 90f == 0f) 0.075f else 0.045f)
        )
    }

    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    clipPath(spherePath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(coreColor, midColor, coronaColor),
                center = Offset(center.x - r * 0.12f, center.y - r * 0.12f),
                radius = r * 1.15f
            ),
            radius = r,
            center = center
        )
        for (i in 0 until 8) {
            val angle = ((seed + i * 57) % 360) * (PI.toFloat() / 180f)
            val spotDist = r * (0.20f + (i % 4) * 0.17f)
            drawCircle(
                color = if (i % 2 == 0) coreColor.copy(alpha = 0.35f) else coronaColor.copy(alpha = 0.35f),
                radius = r * (0.09f + (i % 3) * 0.04f),
                center = Offset(center.x + cos(angle) * spotDist, center.y + sin(angle) * spotDist)
            )
        }
    }
}

private fun DrawScope.drawProceduralExoplanet(
    body: CelestialBodyEntity,
    center: Offset,
    minDim: Float,
    seed: Int,
    phase: Float,
    pulse: Float
) {
    val temp = body.avgTemp
    val radiusKm = body.meanRadius
    val descLower = body.description.lowercase()
    val hasRings = (radiusKm > 14000.0 && seed % 3 == 0) || descLower.contains("ring")
    val r = if (hasRings) minDim * 0.24f else minDim * 0.33f
    val tilt = ((seed % 50) - 25).toFloat()

    val palettes = listOf(
        listOf(Color(0xFFE1F5FE), Color(0xFF29B6F6), Color(0xFF0277BD), Color(0xFF012A4A)),
        listOf(Color(0xFFF3E5F5), Color(0xFFAB47BC), Color(0xFF6A1B9A), Color(0xFF280640)),
        listOf(Color(0xFFE0F2F1), Color(0xFF26A69A), Color(0xFF00695C), Color(0xFF002924)),
        listOf(Color(0xFFFFF3E0), Color(0xFFFFA726), Color(0xFFD84315), Color(0xFF4E1505)),
        listOf(Color(0xFFFFEBEE), Color(0xFFEF5350), Color(0xFFC62828), Color(0xFF4A0A0A)),
        listOf(Color(0xFFE8EAF6), Color(0xFF5C6BC0), Color(0xFF283593), Color(0xFF0E133D)),
        listOf(Color(0xFFFBE9E7), Color(0xFFFF7043), Color(0xFF8D6E63), Color(0xFF2E1F1B)),
        listOf(Color(0xFFE0F7FA), Color(0xFF26C6DA), Color(0xFF1565C0), Color(0xFF071E3D))
    )

    val chosenPalette = when {
        temp >= 1000.0 || descLower.contains("lava") || descLower.contains("molten") ->
            listOf(Color(0xFFFFF59D), Color(0xFFFF5722), Color(0xFF4E1A07), Color(0xFF1A0702))
        temp in 190.0..330.0 || descLower.contains("habitable") || descLower.contains("ocean") ->
            palettes[0]
        temp in 1.0..189.0 || descLower.contains("icy") || descLower.contains("frozen") ->
            palettes[7]
        else -> palettes[seed % palettes.size]
    }

    if (hasRings) {
        drawPlanetaryRingsBack(center, r, tilt, chosenPalette[1], chosenPalette[0])
    }

    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }

    if (temp >= 1000.0 || descLower.contains("lava") || descLower.contains("molten")) {
        drawLitSphere(
            center = center,
            radius = r,
            highlight = Color(0xFFFF8A65),
            midtone = Color(0xFF3E190E),
            shadow = Color(0xFF140704),
            atmosphere = Color(0x66FF3D00)
        )
        clipPath(spherePath) {
            for (i in 0 until 6) {
                val yOff = center.y + (i - 2.5f) * r * 0.28f
                val crack = Path().apply {
                    moveTo(center.x - r * 0.9f, yOff + ((seed + i * 19) % 5 - 2) * r * 0.08f)
                    quadraticTo(
                        center.x + ((seed + i * 41) % 7 - 3) * r * 0.1f,
                        yOff + ((seed + i * 11) % 5 - 2) * r * 0.12f,
                        center.x + r * 0.9f,
                        yOff - ((seed + i * 29) % 5 - 2) * r * 0.08f
                    )
                }
                drawPath(
                    path = crack,
                    color = Color(0xCCFF6D00).copy(alpha = (0.72f * pulse).coerceIn(0.4f, 0.95f)),
                    style = Stroke(width = r * 0.06f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = crack,
                    color = Color(0xEEFFF59D),
                    style = Stroke(width = r * 0.022f, cap = StrokeCap.Round)
                )
            }
            drawAtmosphericLimb(center, r, Color(0x88FF3D00))
            drawTerminatorShadow(center, r)
        }
    } else if (radiusKm >= 9000.0 || descLower.contains("gas") || descLower.contains("giant") || descLower.contains("neptune")) {
        drawBandedSphere(
            center = center,
            radius = r,
            baseColors = chosenPalette,
            bandColors = listOf(
                chosenPalette[0].copy(alpha = 0.45f),
                chosenPalette[2].copy(alpha = 0.55f),
                chosenPalette[1].copy(alpha = 0.45f),
                chosenPalette[3].copy(alpha = 0.45f)
            ),
            seed = seed,
            tiltDegrees = tilt,
            phase = phase,
            atmosphereRim = chosenPalette[1].copy(alpha = 0.45f)
        )
        clipPath(spherePath) {
            val vortexPos = Offset(center.x + ((seed % 5) - 2) * r * 0.14f, center.y + ((seed % 3) - 1) * r * 0.18f)
            drawOval(
                color = chosenPalette[0].copy(alpha = 0.55f),
                topLeft = Offset(vortexPos.x - r * 0.16f, vortexPos.y - r * 0.09f),
                size = Size(r * 0.32f, r * 0.18f)
            )
            drawTerminatorShadow(center, r)
        }
    } else {
        drawLitSphere(
            center = center,
            radius = r,
            highlight = chosenPalette[0],
            midtone = chosenPalette[1],
            shadow = chosenPalette[3],
            atmosphere = chosenPalette[1].copy(alpha = 0.35f)
        )
        clipPath(spherePath) {
            val landmassColor = if (temp in 190.0..330.0) Color(0xAA43A047) else chosenPalette[2].copy(alpha = 0.6f)
            for (i in 0 until 4) {
                val angle = ((seed + i * 97) % 360) * (PI.toFloat() / 180f)
                val patchCenter = Offset(
                    center.x + cos(angle) * r * 0.34f,
                    center.y + sin(angle) * r * 0.34f
                )
                drawCircle(
                    color = landmassColor,
                    radius = r * (0.20f + (i % 3) * 0.09f),
                    center = patchCenter
                )
            }
            if (temp in 180.0..350.0) {
                val cloudDrift = sin(phase * 2f * PI.toFloat()) * r * 0.12f
                for (i in 0 until 3) {
                    val cy = center.y + (i - 1) * r * 0.38f
                    val ribbon = Path().apply {
                        moveTo(center.x - r * 0.9f + cloudDrift, cy)
                        quadraticTo(center.x, cy - r * 0.10f, center.x + r * 0.9f + cloudDrift, cy + r * 0.05f)
                    }
                    drawPath(
                        path = ribbon,
                        color = Color(0x55FFFFFF),
                        style = Stroke(width = r * 0.08f, cap = StrokeCap.Round)
                    )
                }
            } else {
                drawCratersOnSphere(center, r, seed, chosenPalette[3].copy(alpha = 0.55f), chosenPalette[0].copy(alpha = 0.38f), 4)
            }
            drawAtmosphericLimb(center, r, chosenPalette[0].copy(alpha = 0.55f))
            drawTerminatorShadow(center, r)
        }
    }

    if (hasRings) {
        drawPlanetaryRingsFront(center, r, tilt, chosenPalette[1], chosenPalette[0])
    }
}

private fun DrawScope.drawProceduralDwarfPlanet(
    center: Offset,
    minDim: Float,
    seed: Int
) {
    val r = minDim * 0.30f
    val palettes = listOf(
        Triple(Color(0xFFF5F5F5), Color(0xFFB0BEC5), Color(0xFF37474F)),
        Triple(Color(0xFFFFCCBC), Color(0xFFA15C48), Color(0xFF3E1B12)),
        Triple(Color(0xFFD7CCC8), Color(0xFF8D6E63), Color(0xFF3E2723)),
        Triple(Color(0xFFE0F7FA), Color(0xFF78909C), Color(0xFF263238))
    )
    val (hi, mid, sh) = palettes[seed % palettes.size]
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawLitSphere(center, r, hi, mid, sh, hi.copy(alpha = 0.25f))
    clipPath(spherePath) {
        drawCratersOnSphere(center, r, seed, sh.copy(alpha = 0.65f), hi.copy(alpha = 0.55f), 6)
        drawAtmosphericLimb(center, r, hi.copy(alpha = 0.35f))
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawSphericalMoon(
    center: Offset,
    minDim: Float,
    seed: Int
) {
    val r = minDim * 0.30f
    val palettes = listOf(
        Triple(Color(0xFFECEFF1), Color(0xFF90A4AE), Color(0xFF263238)),
        Triple(Color(0xFFD7CCC8), Color(0xFF8D6E63), Color(0xFF3E2723)),
        Triple(Color(0xFFE0F2F1), Color(0xFF80CBC4), Color(0xFF1B3B38)),
        Triple(Color(0xFFF5F5F5), Color(0xFF9E9E9E), Color(0xFF2B2B2B))
    )
    val (hi, mid, sh) = palettes[seed % palettes.size]
    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    drawLitSphere(center, r, hi, mid, sh, Color.Transparent)
    clipPath(spherePath) {
        drawCratersOnSphere(center, r, seed, sh.copy(alpha = 0.7f), hi.copy(alpha = 0.55f), 7)
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawProceduralAsteroid(
    body: CelestialBodyEntity,
    center: Offset,
    minDim: Float,
    seed: Int
) {
    val isInterstellar = body.id.lowercase().contains("oumuamua")
    val isMetallic = body.id.lowercase().contains("psyche") || body.density > 5.0
    val (hiColor, midColor, lowColor) = when {
        isMetallic -> Triple(Color(0xFFECEFF1), Color(0xFF90A4AE), Color(0xFF37474F))
        body.density in 0.1..2.0 -> Triple(Color(0xFFBDBDBD), Color(0xFF616161), Color(0xFF212121))
        else -> Triple(Color(0xFFD7CCC8), Color(0xFF8D7B72), Color(0xFF3A302B))
    }

    val baseR = minDim * 0.31f
    val vertices = 16
    val path = Path()
    val aspectX = if (isInterstellar) 1.38f else (0.85f + (seed % 30) / 100f)
    val aspectY = if (isInterstellar) 0.42f else (0.72f + ((seed / 7) % 30) / 100f)

    for (i in 0 until vertices) {
        val angle = (i.toFloat() / vertices) * 2f * PI.toFloat()
        val wobble = 0.82f + (abs((seed * 17 + i * 131).hashCode()) % 34) / 100f
        val rx = baseR * aspectX * wobble
        val ry = baseR * aspectY * wobble
        val px = center.x + cos(angle) * rx
        val py = center.y + sin(angle) * ry
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()

    val rotAngle = ((seed % 120) - 60).toFloat()
    rotate(rotAngle, center) {
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(hiColor, midColor, lowColor),
                center = Offset(center.x - baseR * 0.28f, center.y - baseR * 0.28f),
                radius = baseR * 1.45f
            )
        )
        clipPath(path) {
            drawCratersOnSphere(center, baseR * 0.9f, seed, lowColor.copy(alpha = 0.72f), hiColor.copy(alpha = 0.45f), 6)
            drawTerminatorShadow(center, baseR * 1.25f)
        }
        drawPath(
            path = path,
            color = hiColor.copy(alpha = 0.32f),
            style = Stroke(width = minDim * 0.01f)
        )
    }
}

private fun DrawScope.drawProceduralComet(
    center: Offset,
    minDim: Float,
    seed: Int,
    pulse: Float
) {
    val headCenter = Offset(center.x - minDim * 0.16f, center.y + minDim * 0.14f)
    val ionTailPath = Path().apply {
        moveTo(headCenter.x, headCenter.y)
        lineTo(center.x + minDim * 0.45f, center.y - minDim * 0.41f)
        lineTo(center.x + minDim * 0.30f, center.y - minDim * 0.46f)
        close()
    }
    drawPath(
        path = ionTailPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xBF40C4FF), Color(0x5500B0FF), Color.Transparent),
            start = headCenter,
            end = Offset(center.x + minDim * 0.42f, center.y - minDim * 0.42f)
        )
    )
    val dustTailPath = Path().apply {
        moveTo(headCenter.x, headCenter.y)
        quadraticTo(
            center.x + minDim * 0.10f,
            center.y - minDim * 0.05f,
            center.x + minDim * 0.46f,
            center.y - minDim * 0.20f
        )
        lineTo(center.x + minDim * 0.37f, center.y - minDim * 0.36f)
        close()
    }
    drawPath(
        path = dustTailPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xDDFFE082), Color(0x66FFCA28), Color.Transparent),
            start = headCenter,
            end = Offset(center.x + minDim * 0.42f, center.y - minDim * 0.28f)
        )
    )
    val comaR = minDim * 0.23f * pulse
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xBB64FFDA), Color(0x4400E5FF), Color.Transparent),
            center = headCenter,
            radius = comaR
        ),
        radius = comaR,
        center = headCenter
    )
    drawCircle(
        color = Color(0xFFF5F7FA),
        radius = minDim * 0.052f + (seed % 3) * 0.5f,
        center = headCenter
    )
}

private fun DrawScope.drawProceduralDeepSky(
    body: CelestialBodyEntity,
    center: Offset,
    minDim: Float,
    seed: Int,
    phase: Float,
    pulse: Float
) {
    val descLower = (body.englishName + " " + body.description).lowercase()
    when {
        descLower.contains("black hole") || body.id.contains("sagittarius") || body.id.contains("m87") -> {
            val r = minDim * 0.21f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD54F), Color(0xAAFF6D00), Color(0x33BF360C), Color.Transparent),
                    center = center,
                    radius = r * 1.55f * pulse
                ),
                radius = r * 1.55f * pulse,
                center = center
            )
            rotate(-18f, center) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF8E1), Color(0xFFFF8F00), Color(0x99BF360C), Color.Transparent),
                        center = Offset(center.x - r * 0.3f, center.y),
                        radius = r * 2.1f
                    ),
                    topLeft = Offset(center.x - r * 2.0f, center.y - r * 0.56f),
                    size = Size(r * 4.0f, r * 1.12f)
                )
            }
            drawCircle(color = Color.Black, radius = r * 0.78f, center = center)
            drawCircle(
                color = Color(0xFFFFE082),
                radius = r * 0.80f,
                center = center,
                style = Stroke(width = r * 0.085f)
            )
            rotate(-18f, center) {
                drawArc(
                    color = Color(0xE6FFF3E0),
                    startAngle = 8f,
                    sweepAngle = 164f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 1.92f, center.y - r * 0.48f),
                    size = Size(r * 3.84f, r * 0.96f),
                    style = Stroke(width = r * 0.14f, cap = StrokeCap.Round)
                )
            }
        }
        descLower.contains("globular") -> {
            val r = minDim * 0.36f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFDE7), Color(0xAAFFB74D), Color(0x385C6BC0), Color.Transparent),
                    center = center,
                    radius = r * 1.05f
                ),
                radius = r * 1.05f,
                center = center
            )
            for (i in 0 until 54) {
                val h = abs((seed * 41 + i * 173).hashCode())
                val angle = (h % 360) * (PI.toFloat() / 180f)
                val dist = (((h / 360) % 100) / 100f).pow(1.4f) * r * 0.94f
                val starColor = if (i % 4 == 0) Color(0xFFBBDEFB) else Color(0xFFFFF59D)
                drawCircle(
                    color = starColor.copy(alpha = 0.88f),
                    radius = (minDim * 0.011f).coerceAtLeast(1.2f),
                    center = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
                )
            }
        }
        descLower.contains("cluster") || descLower.contains("pleiades") -> {
            val r = minDim * 0.35f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x774FC3F7), Color(0x331E88E5), Color.Transparent),
                    center = center,
                    radius = r * 1.15f
                ),
                radius = r * 1.15f,
                center = center
            )
            for (i in 0 until 10) {
                val h = abs((seed * 23 + i * 251).hashCode())
                val sx = center.x + ((h % 100) / 50f - 1f) * r * 0.65f
                val sy = center.y + (((h / 100) % 100) / 50f - 1f) * r * 0.65f
                val sr = minDim * (0.025f + (i % 3) * 0.011f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFF81D4FA), Color.Transparent),
                        center = Offset(sx, sy),
                        radius = sr * 3.4f * pulse
                    ),
                    radius = sr * 3.4f * pulse,
                    center = Offset(sx, sy)
                )
                drawLine(
                    color = Color(0xAAFFFFFF),
                    start = Offset(sx - sr * 2.6f, sy),
                    end = Offset(sx + sr * 2.6f, sy),
                    strokeWidth = sr * 0.35f
                )
                drawLine(
                    color = Color(0xAAFFFFFF),
                    start = Offset(sx, sy - sr * 2.6f),
                    end = Offset(sx, sy + sr * 2.6f),
                    strokeWidth = sr * 0.35f
                )
                drawCircle(color = Color.White, radius = sr * 0.7f, center = Offset(sx, sy))
            }
        }
        descLower.contains("nebula") || descLower.contains("remnant") -> {
            val r = minDim * 0.36f
            val nebPalettes = listOf(
                Triple(Color(0xCCEC407A), Color(0xAA26C6DA), Color(0xAA7E57C2)),
                Triple(Color(0xCC26A69A), Color(0xAAFF7043), Color(0xAA42A5F5)),
                Triple(Color(0xCCAB47BC), Color(0xAAEC407A), Color(0xAAFFA726))
            )
            val (c1, c2, c3) = nebPalettes[seed % nebPalettes.size]
            for (i in 0 until 6) {
                val angle = (i * 60f + (seed % 45) + phase * 10f) * (PI.toFloat() / 180f)
                val offset = Offset(center.x + cos(angle) * r * 0.26f, center.y + sin(angle) * r * 0.26f)
                val cloudColor = when (i % 3) {
                    0 -> c1
                    1 -> c2
                    else -> c3
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(cloudColor, cloudColor.copy(alpha = 0.28f), Color.Transparent),
                        center = offset,
                        radius = r * (0.72f + (i % 2) * 0.20f)
                    ),
                    radius = r * (0.72f + (i % 2) * 0.20f),
                    center = offset
                )
            }
            if (descLower.contains("ring") || descLower.contains("planetary")) {
                drawOval(
                    color = Color(0xD980DEEA),
                    topLeft = Offset(center.x - r * 0.56f, center.y - r * 0.43f),
                    size = Size(r * 1.12f, r * 0.86f),
                    style = Stroke(width = r * 0.14f)
                )
                drawOval(
                    color = Color(0xAAFF7043),
                    topLeft = Offset(center.x - r * 0.65f, center.y - r * 0.50f),
                    size = Size(r * 1.30f, r * 1.00f),
                    style = Stroke(width = r * 0.06f)
                )
            }
            drawCircle(color = Color.White, radius = minDim * 0.025f, center = center)
        }
        else -> {
            val r = minDim * 0.36f
            val tilt = ((seed % 60) - 30).toFloat()
            val armColor = if (seed % 2 == 0) Color(0xBB82B1FF) else Color(0xBBCE93D8)
            rotate(tilt + phase * 6f, center) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x9990CAF9), armColor.copy(alpha = 0.45f), Color.Transparent),
                        center = center,
                        radius = r * 1.18f
                    ),
                    topLeft = Offset(center.x - r * 1.12f, center.y - r * 0.54f),
                    size = Size(r * 2.24f, r * 1.08f)
                )
                for (arm in 0 until 2) {
                    val baseTheta = arm * PI.toFloat()
                    val armPath = Path()
                    val steps = 28
                    for (s in 0..steps) {
                        val t = s.toFloat() / steps
                        val theta = baseTheta + t * 1.65f * PI.toFloat()
                        val rad = r * (0.14f + t * 0.88f)
                        val px = center.x + cos(theta) * rad
                        val py = center.y + sin(theta) * rad * 0.52f
                        if (s == 0) armPath.moveTo(px, py) else armPath.lineTo(px, py)
                    }
                    drawPath(
                        path = armPath,
                        color = armColor.copy(alpha = 0.72f),
                        style = Stroke(width = r * 0.11f, cap = StrokeCap.Round)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFDE7), Color(0xFFFFCC80), Color.Transparent),
                        center = center,
                        radius = r * 0.46f
                    ),
                    radius = r * 0.46f,
                    center = center
                )
            }
        }
    }
}

private fun DrawScope.drawPlanetaryRingsBack(
    center: Offset,
    planetRadius: Float,
    ringTilt: Float,
    outerRingColor: Color,
    innerRingColor: Color
) {
    rotate(ringTilt, center) {
        drawArc(
            color = outerRingColor.copy(alpha = 0.62f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - planetRadius * 1.80f, center.y - planetRadius * 0.52f),
            size = Size(planetRadius * 3.60f, planetRadius * 1.04f),
            style = Stroke(width = planetRadius * 0.19f)
        )
        drawArc(
            color = innerRingColor.copy(alpha = 0.78f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - planetRadius * 1.42f, center.y - planetRadius * 0.40f),
            size = Size(planetRadius * 2.84f, planetRadius * 0.80f),
            style = Stroke(width = planetRadius * 0.16f)
        )
        drawArc(
            color = Color(0x66000000),
            startAngle = 195f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(center.x - planetRadius * 1.72f, center.y - planetRadius * 0.48f),
            size = Size(planetRadius * 3.44f, planetRadius * 0.96f),
            style = Stroke(width = planetRadius * 0.34f)
        )
    }
}

private fun DrawScope.drawPlanetaryRingsFront(
    center: Offset,
    planetRadius: Float,
    ringTilt: Float,
    outerRingColor: Color,
    innerRingColor: Color
) {
    rotate(ringTilt, center) {
        drawArc(
            color = innerRingColor.copy(alpha = 0.88f),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - planetRadius * 1.42f, center.y - planetRadius * 0.40f),
            size = Size(planetRadius * 2.84f, planetRadius * 0.80f),
            style = Stroke(width = planetRadius * 0.16f)
        )
        drawArc(
            color = outerRingColor.copy(alpha = 0.72f),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - planetRadius * 1.80f, center.y - planetRadius * 0.52f),
            size = Size(planetRadius * 3.60f, planetRadius * 1.04f),
            style = Stroke(width = planetRadius * 0.19f)
        )
    }
}

private fun DrawScope.drawLitSphere(
    center: Offset,
    radius: Float,
    highlight: Color,
    midtone: Color,
    shadow: Color,
    atmosphere: Color
) {
    if (atmosphere.alpha > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(atmosphere, Color.Transparent),
                center = center,
                radius = radius * 1.24f
            ),
            radius = radius * 1.24f,
            center = center
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlight, midtone, shadow),
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f),
            radius = radius * 1.38f
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawBandedSphere(
    center: Offset,
    radius: Float,
    baseColors: List<Color>,
    bandColors: List<Color>,
    seed: Int,
    tiltDegrees: Float,
    phase: Float = 0f,
    atmosphereRim: Color = Color.Transparent
) {
    val spherePath = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    clipPath(spherePath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = baseColors,
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                radius = radius * 1.38f
            ),
            radius = radius,
            center = center
        )
        rotate(tiltDegrees, center) {
            val bandCount = 7
            val bandHeight = (radius * 2f) / bandCount
            val driftX = sin(phase * 2f * PI.toFloat()) * radius * 0.18f
            for (i in 0 until bandCount) {
                val bandCenterY = center.y - radius + (i + 0.5f) * bandHeight
                val waveAmp = radius * 0.055f
                val bandPath = Path().apply {
                    val left = center.x - radius * 1.3f
                    val right = center.x + radius * 1.3f
                    moveTo(left, bandCenterY - bandHeight * 0.32f)
                    quadraticTo(
                        center.x + driftX,
                        bandCenterY - bandHeight * 0.32f + waveAmp * (if (i % 2 == 0) 1f else -1f),
                        right,
                        bandCenterY - bandHeight * 0.32f
                    )
                    lineTo(right, bandCenterY + bandHeight * 0.32f)
                    quadraticTo(
                        center.x + driftX,
                        bandCenterY + bandHeight * 0.32f + waveAmp * (if (i % 2 == 0) -1f else 1f),
                        left,
                        bandCenterY + bandHeight * 0.32f
                    )
                    close()
                }
                val color = bandColors[(i + seed) % bandColors.size]
                drawPath(path = bandPath, color = color)
            }
        }
        if (atmosphereRim.alpha > 0f) {
            drawAtmosphericLimb(center, radius, atmosphereRim)
        }
        drawTerminatorShadow(center, radius)
    }
}

private fun DrawScope.drawAtmosphericLimb(
    center: Offset,
    radius: Float,
    rimColor: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.76f to Color.Transparent,
                0.93f to rimColor.copy(alpha = rimColor.alpha * 0.45f),
                1.0f to rimColor
            ),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawTerminatorShadow(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Transparent, Color(0x88000000)),
            center = Offset(center.x - radius * 0.35f, center.y - radius * 0.35f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawCratersOnSphere(
    center: Offset,
    radius: Float,
    seed: Int,
    darkColor: Color,
    rimColor: Color,
    count: Int
) {
    val spherePath = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    clipPath(spherePath) {
        for (i in 0 until count) {
            val h = abs((seed * 37 + i * 199).hashCode())
            val angle = (h % 360) * (PI.toFloat() / 180f)
            val dist = sqrt(((h / 360) % 72) / 100f) * radius * 0.78f
            val cr = radius * (0.075f + (h % 9) * 0.014f)
            val cPos = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
            drawCircle(color = darkColor, radius = cr, center = cPos)
            drawCircle(
                color = rimColor,
                radius = cr,
                center = Offset(cPos.x - cr * 0.14f, cPos.y - cr * 0.14f),
                style = Stroke(width = radius * 0.022f)
            )
        }
    }
}
