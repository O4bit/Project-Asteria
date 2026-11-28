package space.o4bit.projectasteria.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import kotlin.math.sin

@Composable
fun CelestialBodyVisual(
    body: CelestialBodyEntity,
    modifier: Modifier = Modifier,
    showStarfield: Boolean = true,
    preferProceduralOnly: Boolean = false
) {
    val hasDirectPhoto = remember(body.id, body.englishName) {
        CelestialBodyImageProvider.hasDirectPhotograph(body)
    }
    val resolvedUrl = remember(body.id, body.imageUrl) {
        body.imageUrl.ifBlank { CelestialBodyImageProvider.resolveImageUrl(body) }
    }

    Box(modifier = modifier) {
        CelestialBodyArtwork(
            body = body,
            showStarfield = showStarfield,
            modifier = Modifier.fillMaxSize()
        )
        if (!preferProceduralOnly && resolvedUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(resolvedUrl)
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
    showStarfield: Boolean = true
) {
    val seed = remember(body.id, body.englishName) {
        abs((body.id.lowercase() + "#" + body.englishName.lowercase()).hashCode()).coerceAtLeast(1)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = min(w, h)
        if (minDim <= 0f) return@Canvas
        val center = Offset(w / 2f, h / 2f)

        if (showStarfield) {
            drawSpaceBackdrop(seed, w, h, center, minDim, body)
        }

        val normId = body.id.trim().lowercase()
        val normName = body.englishName.trim().lowercase()
        val typeLower = body.bodyType.trim().lowercase()

        when {
            normId == "soleil" || normName == "sun" -> drawSun(center, minDim)
            normId == "mercure" || normName == "mercury" -> drawMercury(center, minDim, seed)
            normId == "venus" || normName == "venus" -> drawVenus(center, minDim, seed)
            normId == "terre" || normName == "earth" -> drawEarth(center, minDim, seed)
            normId == "mars" || normName == "mars" -> drawMars(center, minDim, seed)
            normId == "jupiter" || normName == "jupiter" -> drawJupiter(center, minDim)
            normId == "saturne" || normName == "saturn" -> drawSaturn(center, minDim)
            normId == "uranus" || normName == "uranus" -> drawUranus(center, minDim)
            normId == "neptune" || normName == "neptune" -> drawNeptune(center, minDim)
            normId == "pluton" || normName == "pluto" -> drawPluto(center, minDim)
            normId == "haumea" || normName == "haumea" -> drawHaumea(center, minDim)
            normId == "ceres" || normName == "ceres" -> drawCeres(center, minDim, seed)
            normId == "lune" || normName == "moon" -> drawLunarBody(center, minDim, seed)
            normId == "io" -> drawIo(center, minDim, seed)
            normId == "europe" || normName == "europa" -> drawEuropa(center, minDim, seed)
            normId == "titan" -> drawTitan(center, minDim)
            normId == "encelade" || normName == "enceladus" -> drawEnceladus(center, minDim)
            typeLower == "star" -> drawProceduralStar(body, center, minDim, seed)
            typeLower == "comet" -> drawProceduralComet(center, minDim, seed)
            typeLower == "deep sky" || typeLower == "deep sky object" -> drawProceduralDeepSky(body, center, minDim, seed)
            typeLower == "exoplanet" -> drawProceduralExoplanet(body, center, minDim, seed)
            typeLower == "dwarf planet" -> drawProceduralDwarfPlanet(body, center, minDim, seed)
            typeLower == "moon" -> {
                if (body.meanRadius >= 250.0) {
                    drawSphericalMoon(body, center, minDim, seed)
                } else {
                    drawProceduralAsteroid(body, center, minDim, seed)
                }
            }
            typeLower == "planet" -> drawProceduralExoplanet(body, center, minDim, seed)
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
    body: CelestialBodyEntity
) {
    val accentHue = when (body.bodyType.lowercase()) {
        "star" -> Color(0xFF1F1630)
        "exoplanet" -> Color(0xFF0E1D34)
        "deep sky", "deep sky object" -> Color(0xFF1A102E)
        "comet" -> Color(0xFF0A2430)
        else -> Color(0xFF0D1526)
    }
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(accentHue, Color(0xFF070B14), Color(0xFF04060C)),
            center = center,
            radius = minDim * 0.95f
        ),
        size = Size(w, h)
    )
    val starCount = 26
    for (i in 0 until starCount) {
        val h1 = abs((seed * 31 + i * 997).hashCode())
        val h2 = abs((seed * 73 + i * 409).hashCode())
        val sx = (h1 % 1000) / 1000f * w
        val sy = (h2 % 1000) / 1000f * h
        val starRadius = (0.6f + (h1 % 5) * 0.35f) * (minDim / 120f).coerceIn(0.6f, 2.2f)
        val alpha = 0.25f + (h2 % 70) / 100f
        val starColor = when (i % 5) {
            0 -> Color(0xFFBFD9FF).copy(alpha = alpha)
            1 -> Color(0xFFFFE5B4).copy(alpha = alpha)
            else -> Color.White.copy(alpha = alpha)
        }
        drawCircle(color = starColor, radius = starRadius, center = Offset(sx, sy))
    }
}

private fun DrawScope.drawSun(center: Offset, minDim: Float) {
    val r = minDim * 0.33f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0x88FF9800),
                Color(0x44FF5722),
                Color.Transparent
            ),
            center = center,
            radius = r * 1.65f
        ),
        radius = r * 1.65f,
        center = center
    )
    for (i in 0 until 8) {
        val angle = (i * 45f) * (PI.toFloat() / 180f)
        val flareStart = Offset(center.x + cos(angle) * r * 0.85f, center.y + sin(angle) * r * 0.85f)
        val flareEnd = Offset(center.x + cos(angle) * r * 1.32f, center.y + sin(angle) * r * 1.32f)
        drawLine(
            color = Color(0x66FFAB40),
            start = flareStart,
            end = flareEnd,
            strokeWidth = r * 0.12f
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFDE7),
                Color(0xFFFFEE58),
                Color(0xFFFF9800),
                Color(0xFFE65100)
            ),
            center = Offset(center.x - r * 0.15f, center.y - r * 0.15f),
            radius = r * 1.15f
        ),
        radius = r,
        center = center
    )
}

private fun DrawScope.drawMercury(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.31f
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFD7CCC8),
        midtone = Color(0xFF9E948E),
        shadow = Color(0xFF3E3734),
        atmosphere = Color(0x22CFD8DC)
    )
    drawCratersOnSphere(center, r, seed, Color(0xFF6D635E), Color(0xFFBDB3AE), 7)
}

private fun DrawScope.drawVenus(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.33f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x44FFD54F), Color.Transparent),
            center = center,
            radius = r * 1.25f
        ),
        radius = r * 1.25f,
        center = center
    )
    drawBandedSphere(
        center = center,
        radius = r,
        baseColors = listOf(Color(0xFFFFF3E0), Color(0xFFFFCC80), Color(0xFFE69A45), Color(0xFF8D4E18)),
        bandColors = listOf(Color(0x55FFE0B2), Color(0x44D9822B), Color(0x55FFF8E1)),
        seed = seed,
        tiltDegrees = -8f
    )
}

private fun DrawScope.drawEarth(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.33f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x554FC3F7), Color.Transparent),
            center = center,
            radius = r * 1.24f
        ),
        radius = r * 1.24f,
        center = center
    )
    val spherePath = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    clipPath(spherePath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF29B6F6), Color(0xFF0277BD), Color(0xFF013A63), Color(0xFF001529)),
                center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
                radius = r * 1.35f
            ),
            radius = r,
            center = center
        )
        drawCircle(
            color = Color(0xCC43A047),
            radius = r * 0.38f,
            center = Offset(center.x - r * 0.25f, center.y - r * 0.15f)
        )
        drawCircle(
            color = Color(0xCC66BB6A),
            radius = r * 0.28f,
            center = Offset(center.x + r * 0.22f, center.y + r * 0.1f)
        )
        drawCircle(
            color = Color(0xBBD4A359),
            radius = r * 0.22f,
            center = Offset(center.x + r * 0.15f, center.y - r * 0.25f)
        )
        drawOval(
            color = Color(0xE6FFFFFF),
            topLeft = Offset(center.x - r * 0.55f, center.y - r * 1.05f),
            size = Size(r * 1.1f, r * 0.32f)
        )
        drawOval(
            color = Color(0xD9FFFFFF),
            topLeft = Offset(center.x - r * 0.5f, center.y + r * 0.78f),
            size = Size(r * 1.0f, r * 0.3f)
        )
        for (i in 0 until 3) {
            val cy = center.y + (i - 1) * r * 0.42f
            drawOval(
                color = Color(0x55FFFFFF),
                topLeft = Offset(center.x - r * 0.85f + (seed % 3) * r * 0.1f, cy - r * 0.08f),
                size = Size(r * 1.3f, r * 0.16f)
            )
        }
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawMars(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.32f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x44FF8A65), Color.Transparent),
            center = center,
            radius = r * 1.2f
        ),
        radius = r * 1.2f,
        center = center
    )
    val spherePath = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }
    clipPath(spherePath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFAB91), Color(0xFFE65100), Color(0xFF8D2B0B), Color(0xFF3A1004)),
                center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
                radius = r * 1.35f
            ),
            radius = r,
            center = center
        )
        drawOval(
            color = Color(0x664E1A07),
            topLeft = Offset(center.x - r * 0.35f, center.y - r * 0.1f),
            size = Size(r * 0.85f, r * 0.38f)
        )
        drawOval(
            color = Color(0xE6FFF8E1),
            topLeft = Offset(center.x - r * 0.42f, center.y - r * 1.02f),
            size = Size(r * 0.84f, r * 0.24f)
        )
        drawCratersOnSphere(center, r, seed, Color(0x554E1A07), Color(0x44FFCCBC), 4)
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawJupiter(center: Offset, minDim: Float) {
    val r = minDim * 0.35f
    drawBandedSphere(
        center = center,
        radius = r,
        baseColors = listOf(Color(0xFFFFF8E1), Color(0xFFE0B684), Color(0xFFB86B35), Color(0xFF4E2A14)),
        bandColors = listOf(
            Color(0xAAFFF3E0),
            Color(0xAAAF5926),
            Color(0xAAFFE0B2),
            Color(0xAA8D4018),
            Color(0xAAFFF8E1),
            Color(0xAAC77843)
        ),
        seed = 42,
        tiltDegrees = -3f
    )
    drawOval(
        color = Color(0xFFD84315),
        topLeft = Offset(center.x + r * 0.05f, center.y + r * 0.12f),
        size = Size(r * 0.38f, r * 0.22f)
    )
    drawOval(
        color = Color(0xFFFFAB91),
        topLeft = Offset(center.x + r * 0.11f, center.y + r * 0.16f),
        size = Size(r * 0.26f, r * 0.14f),
        style = Stroke(width = r * 0.03f)
    )
}

private fun DrawScope.drawSaturn(center: Offset, minDim: Float) {
    val r = minDim * 0.25f
    val ringTilt = -22f
    rotate(ringTilt, center) {
        drawArc(
            color = Color(0x99E6C994),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - r * 1.75f, center.y - r * 0.52f),
            size = Size(r * 3.5f, r * 1.04f),
            style = Stroke(width = r * 0.22f)
        )
        drawArc(
            color = Color(0xCCFFE0B2),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - r * 1.42f, center.y - r * 0.4f),
            size = Size(r * 2.84f, r * 0.8f),
            style = Stroke(width = r * 0.16f)
        )
    }
    drawBandedSphere(
        center = center,
        radius = r,
        baseColors = listOf(Color(0xFFFFF8E1), Color(0xFFE6C280), Color(0xFFB58942), Color(0xFF4F3815)),
        bandColors = listOf(Color(0x88FFF3E0), Color(0x88C89D54), Color(0x88FFE0B2), Color(0x889C712B)),
        seed = 77,
        tiltDegrees = ringTilt
    )
    rotate(ringTilt, center) {
        drawArc(
            color = Color(0xDDFFE0B2),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - r * 1.42f, center.y - r * 0.4f),
            size = Size(r * 2.84f, r * 0.8f),
            style = Stroke(width = r * 0.16f)
        )
        drawArc(
            color = Color(0xAAE6C994),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - r * 1.75f, center.y - r * 0.52f),
            size = Size(r * 3.5f, r * 1.04f),
            style = Stroke(width = r * 0.22f)
        )
    }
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
            topLeft = Offset(center.x - r * 1.45f, center.y - r * 0.32f),
            size = Size(r * 2.9f, r * 0.64f),
            style = Stroke(width = r * 0.07f)
        )
    }
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFE0F7FA),
        midtone = Color(0xFF4DD0E1),
        shadow = Color(0xFF006064),
        atmosphere = Color(0x4480DEEA)
    )
    rotate(ringTilt, center) {
        drawArc(
            color = Color(0x99E0F7FA),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - r * 1.45f, center.y - r * 0.32f),
            size = Size(r * 2.9f, r * 0.64f),
            style = Stroke(width = r * 0.07f)
        )
    }
}

private fun DrawScope.drawNeptune(center: Offset, minDim: Float) {
    val r = minDim * 0.32f
    drawBandedSphere(
        center = center,
        radius = r,
        baseColors = listOf(Color(0xFF82B1FF), Color(0xFF2962FF), Color(0xFF0D2B8C), Color(0xFF051142)),
        bandColors = listOf(Color(0x55448AFF), Color(0x661565C0), Color(0x4482B1FF)),
        seed = 99,
        tiltDegrees = -14f
    )
    drawOval(
        color = Color(0xAA081B5E),
        topLeft = Offset(center.x - r * 0.32f, center.y - r * 0.05f),
        size = Size(r * 0.36f, r * 0.2f)
    )
    drawOval(
        color = Color(0xAAFFFFFF),
        topLeft = Offset(center.x - r * 0.26f, center.y - r * 0.1f),
        size = Size(r * 0.42f, r * 0.06f)
    )
}

private fun DrawScope.drawPluto(center: Offset, minDim: Float) {
    val r = minDim * 0.31f
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFEFEBE9),
        midtone = Color(0xFFA1887F),
        shadow = Color(0xFF3E2723),
        atmosphere = Color(0x3381D4FA)
    )
    drawCircle(
        color = Color(0xD9FFF8E1),
        radius = r * 0.24f,
        center = Offset(center.x + r * 0.05f, center.y + r * 0.15f)
    )
    drawCircle(
        color = Color(0xD9FFF8E1),
        radius = r * 0.22f,
        center = Offset(center.x + r * 0.24f, center.y + r * 0.12f)
    )
}

private fun DrawScope.drawHaumea(center: Offset, minDim: Float) {
    val rx = minDim * 0.37f
    val ry = minDim * 0.22f
    rotate(-18f, center) {
        drawOval(
            color = Color(0x55B0BEC5),
            topLeft = Offset(center.x - rx * 1.35f, center.y - ry * 0.55f),
            size = Size(rx * 2.7f, ry * 1.1f),
            style = Stroke(width = minDim * 0.02f)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFAFAFA), Color(0xFFCFD8DC), Color(0xFF546E7A)),
                center = Offset(center.x - rx * 0.25f, center.y - ry * 0.25f),
                radius = rx * 1.2f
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
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFBDBDBD),
        midtone = Color(0xFF757575),
        shadow = Color(0xFF2B2B2B),
        atmosphere = Color.Transparent
    )
    drawCratersOnSphere(center, r, seed, Color(0xFF424242), Color(0xFF9E9E9E), 5)
    drawCircle(
        color = Color(0xFFFFFFFF),
        radius = r * 0.065f,
        center = Offset(center.x + r * 0.14f, center.y - r * 0.08f)
    )
    drawCircle(
        color = Color(0xCCFFFFFF),
        radius = r * 0.035f,
        center = Offset(center.x + r * 0.21f, center.y - r * 0.06f)
    )
}

private fun DrawScope.drawLunarBody(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.32f
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFEEEEEE),
        midtone = Color(0xFF9E9E9E),
        shadow = Color(0xFF303030),
        atmosphere = Color(0x18FFFFFF)
    )
    drawCircle(
        color = Color(0x55424242),
        radius = r * 0.34f,
        center = Offset(center.x - r * 0.18f, center.y - r * 0.16f)
    )
    drawCircle(
        color = Color(0x44424242),
        radius = r * 0.26f,
        center = Offset(center.x + r * 0.15f, center.y - r * 0.05f)
    )
    drawCratersOnSphere(center, r, seed, Color(0xFF525252), Color(0xFFD6D6D6), 6)
}

private fun DrawScope.drawIo(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.31f
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFFFF59D),
        midtone = Color(0xFFFFB300),
        shadow = Color(0xFF6D3600),
        atmosphere = Color(0x33FFD54F)
    )
    drawCratersOnSphere(center, r, seed, Color(0xFFBF360C), Color(0xFFFFEE58), 6)
}

private fun DrawScope.drawEuropa(center: Offset, minDim: Float, seed: Int) {
    val r = minDim * 0.31f
    val spherePath = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(center.x - r, center.y - r, center.x + r, center.y + r))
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
        for (i in 0 until 6) {
            val angle = ((seed + i * 37) % 180) * (PI.toFloat() / 180f)
            val start = Offset(center.x - cos(angle) * r, center.y - sin(angle) * r * 0.7f)
            val end = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r * 0.7f)
            drawLine(
                color = Color(0x77A15C38),
                start = start,
                end = end,
                strokeWidth = r * 0.03f
            )
        }
        drawTerminatorShadow(center, r)
    }
}

private fun DrawScope.drawTitan(center: Offset, minDim: Float) {
    val r = minDim * 0.33f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x664FC3F7), Color.Transparent),
            center = center,
            radius = r * 1.24f
        ),
        radius = r * 1.24f,
        center = center
    )
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFFFE082),
        midtone = Color(0xFFE68A2E),
        shadow = Color(0xFF5C2D06),
        atmosphere = Color(0x4429B6F6)
    )
}

private fun DrawScope.drawEnceladus(center: Offset, minDim: Float) {
    val r = minDim * 0.30f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x66B3E5FC), Color.Transparent),
            center = Offset(center.x, center.y + r * 1.05f),
            radius = r * 0.65f
        ),
        radius = r * 0.65f,
        center = Offset(center.x, center.y + r * 1.05f)
    )
    drawLitSphere(
        center = center,
        radius = r,
        highlight = Color(0xFFFFFFFF),
        midtone = Color(0xFFE1F5FE),
        shadow = Color(0xFF546E7A),
        atmosphere = Color(0x3381D4FA)
    )
}

private fun DrawScope.drawProceduralStar(
    body: CelestialBodyEntity,
    center: Offset,
    minDim: Float,
    seed: Int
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

    val r = minDim * 0.30f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(coronaColor.copy(alpha = 0.65f), coronaColor.copy(alpha = 0.2f), Color.Transparent),
            center = center,
            radius = r * 1.85f
        ),
        radius = r * 1.85f,
        center = center
    )

    val spikeLen = r * 1.65f
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, midColor.copy(alpha = 0.7f), Color.Transparent),
            start = Offset(center.x - spikeLen, center.y),
            end = Offset(center.x + spikeLen, center.y)
        ),
        start = Offset(center.x - spikeLen, center.y),
        end = Offset(center.x + spikeLen, center.y),
        strokeWidth = r * 0.08f
    )
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, midColor.copy(alpha = 0.7f), Color.Transparent),
            start = Offset(center.x, center.y - spikeLen),
            end = Offset(center.x, center.y + spikeLen)
        ),
        start = Offset(center.x, center.y - spikeLen),
        end = Offset(center.x, center.y + spikeLen),
        strokeWidth = r * 0.08f
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(coreColor, midColor, coronaColor),
            center = Offset(center.x - r * 0.12f, center.y - r * 0.12f),
            radius = r * 1.15f
        ),
        radius = r,
        center = center
    )

    for (i in 0 until 5) {
        val angle = ((seed + i * 72) % 360) * (PI.toFloat() / 180f)
        val spotDist = r * (0.25f + (i % 3) * 0.18f)
        drawCircle(
            color = coreColor.copy(alpha = 0.35f),
            radius = r * 0.12f,
            center = Offset(center.x + cos(angle) * spotDist, center.y + sin(angle) * spotDist)
        )
    }
}

private fun DrawScope.drawProceduralExoplanet(
    body: CelestialBodyEntity,
    center: Offset,
    minDim: Float,
    seed: Int
) {
    val temp = body.avgTemp
    val radiusKm = body.meanRadius
    val descLower = body.description.lowercase()
    val hasRings = (radiusKm > 14000.0 && seed % 3 == 0) || descLower.contains("ring")
    val r = if (hasRings) minDim * 0.25f else minDim * 0.33f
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

    val ringColor = chosenPalette[1].copy(alpha = 0.65f)
    if (hasRings) {
        rotate(tilt, center) {
            drawArc(
                color = ringColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(center.x - r * 1.65f, center.y - r * 0.45f),
                size = Size(r * 3.3f, r * 0.9f),
                style = Stroke(width = r * 0.18f)
            )
        }
    }

    if (temp >= 1000.0 || descLower.contains("lava")) {
        drawLitSphere(
            center = center,
            radius = r,
            highlight = Color(0xFFFF8A65),
            midtone = Color(0xFF3E190E),
            shadow = Color(0xFF140704),
            atmosphere = Color(0x55FF3D00)
        )
        val spherePath = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(center.x - r, center.y - r, center.x + r, center.y + r))
        }
        clipPath(spherePath) {
            for (i in 0 until 5) {
                val yOff = center.y + (i - 2) * r * 0.32f
                drawArc(
                    color = Color(0xCCFFAB00),
                    startAngle = 15f + (seed + i * 29) % 90,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.75f, yOff - r * 0.3f),
                    size = Size(r * 1.5f, r * 0.6f),
                    style = Stroke(width = r * 0.045f)
                )
            }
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
            tiltDegrees = tilt
        )
    } else {
        drawLitSphere(
            center = center,
            radius = r,
            highlight = chosenPalette[0],
            midtone = chosenPalette[1],
            shadow = chosenPalette[3],
            atmosphere = chosenPalette[1].copy(alpha = 0.3f)
        )
        val spherePath = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(center.x - r, center.y - r, center.x + r, center.y + r))
        }
        clipPath(spherePath) {
            for (i in 0 until 3) {
                val angle = ((seed + i * 113) % 360) * (PI.toFloat() / 180f)
                val patchCenter = Offset(
                    center.x + cos(angle) * r * 0.32f,
                    center.y + sin(angle) * r * 0.32f
                )
                drawCircle(
                    color = chosenPalette[2].copy(alpha = 0.55f),
                    radius = r * (0.24f + (i % 2) * 0.1f),
                    center = patchCenter
                )
            }
            drawTerminatorShadow(center, r)
        }
    }

    if (hasRings) {
        rotate(tilt, center) {
            drawArc(
                color = chosenPalette[0].copy(alpha = 0.8f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(center.x - r * 1.65f, center.y - r * 0.45f),
                size = Size(r * 3.3f, r * 0.9f),
                style = Stroke(width = r * 0.18f)
            )
        }
    }
}

private fun DrawScope.drawProceduralDwarfPlanet(
    body: CelestialBodyEntity,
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
    drawLitSphere(center, r, hi, mid, sh, hi.copy(alpha = 0.2f))
    drawCratersOnSphere(center, r, seed, sh.copy(alpha = 0.6f), hi.copy(alpha = 0.5f), 5)
}

private fun DrawScope.drawSphericalMoon(
    body: CelestialBodyEntity,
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
    drawLitSphere(center, r, hi, mid, sh, Color.Transparent)
    drawCratersOnSphere(center, r, seed, sh.copy(alpha = 0.65f), hi.copy(alpha = 0.5f), 6)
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
    val vertices = 14
    val path = Path()
    val aspectX = if (isInterstellar) 1.35f else (0.85f + (seed % 30) / 100f)
    val aspectY = if (isInterstellar) 0.42f else (0.72f + ((seed / 7) % 30) / 100f)

    for (i in 0 until vertices) {
        val angle = (i.toFloat() / vertices) * 2f * PI.toFloat()
        val wobble = 0.84f + (abs((seed * 17 + i * 131).hashCode()) % 32) / 100f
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
            val craterCount = 5
            for (c in 0 until craterCount) {
                val ch = abs((seed * 53 + c * 293).hashCode())
                val cx = center.x + ((ch % 100) / 50f - 1f) * baseR * 0.55f
                val cy = center.y + (((ch / 100) % 100) / 50f - 1f) * baseR * 0.45f
                val cr = baseR * (0.09f + (ch % 10) * 0.012f)
                drawCircle(color = lowColor.copy(alpha = 0.7f), radius = cr, center = Offset(cx, cy))
                drawCircle(
                    color = hiColor.copy(alpha = 0.45f),
                    radius = cr,
                    center = Offset(cx - cr * 0.15f, cy - cr * 0.15f),
                    style = Stroke(width = baseR * 0.025f)
                )
            }
        }
        drawPath(
            path = path,
            color = hiColor.copy(alpha = 0.35f),
            style = Stroke(width = minDim * 0.012f)
        )
    }
}

private fun DrawScope.drawProceduralComet(
    center: Offset,
    minDim: Float,
    seed: Int
) {
    val headCenter = Offset(center.x - minDim * 0.16f, center.y + minDim * 0.12f)
    val ionTailPath = Path().apply {
        moveTo(headCenter.x, headCenter.y)
        lineTo(center.x + minDim * 0.44f, center.y - minDim * 0.40f)
        lineTo(center.x + minDim * 0.32f, center.y - minDim * 0.44f)
        close()
    }
    drawPath(
        path = ionTailPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xAA40C4FF), Color(0x4400B0FF), Color.Transparent),
            start = headCenter,
            end = Offset(center.x + minDim * 0.42f, center.y - minDim * 0.42f)
        )
    )
    val dustTailPath = Path().apply {
        moveTo(headCenter.x, headCenter.y)
        quadraticTo(
            center.x + minDim * 0.10f,
            center.y - minDim * 0.05f,
            center.x + minDim * 0.45f,
            center.y - minDim * 0.22f
        )
        lineTo(center.x + minDim * 0.38f, center.y - minDim * 0.36f)
        close()
    }
    drawPath(
        path = dustTailPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xCCFFE082), Color(0x55FFCA28), Color.Transparent),
            start = headCenter,
            end = Offset(center.x + minDim * 0.42f, center.y - minDim * 0.28f)
        )
    )
    val comaR = minDim * 0.22f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xAA64FFDA), Color(0x3300E5FF), Color.Transparent),
            center = headCenter,
            radius = comaR
        ),
        radius = comaR,
        center = headCenter
    )
    drawCircle(
        color = Color(0xFFECEFF1),
        radius = minDim * 0.055f + (seed % 3) * 0.5f,
        center = headCenter
    )
}

private fun DrawScope.drawProceduralDeepSky(
    body: CelestialBodyEntity,
    center: Offset,
    minDim: Float,
    seed: Int
) {
    val descLower = (body.englishName + " " + body.description).lowercase()
    when {
        descLower.contains("black hole") || body.id.contains("sagittarius") || body.id.contains("m87") -> {
            val r = minDim * 0.22f
            rotate(-20f, center) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF59D), Color(0xFFFF6D00), Color(0x99BF360C), Color.Transparent),
                        center = center,
                        radius = r * 1.9f
                    ),
                    topLeft = Offset(center.x - r * 1.85f, center.y - r * 0.65f),
                    size = Size(r * 3.7f, r * 1.3f)
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD54F), Color(0xFFFF6D00), Color.Transparent),
                    center = center,
                    radius = r * 1.35f
                ),
                radius = r * 1.35f,
                center = center
            )
            drawCircle(color = Color.Black, radius = r * 0.75f, center = center)
            drawCircle(
                color = Color(0xFFFFE082),
                radius = r * 0.78f,
                center = center,
                style = Stroke(width = r * 0.08f)
            )
        }
        descLower.contains("globular") -> {
            val r = minDim * 0.36f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF9C4), Color(0x99FFB74D), Color(0x335C6BC0), Color.Transparent),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
            for (i in 0 until 45) {
                val h = abs((seed * 41 + i * 173).hashCode())
                val angle = (h % 360) * (PI.toFloat() / 180f)
                val dist = ((h / 360) % 100) / 100f * r * 0.92f
                val starColor = if (i % 4 == 0) Color(0xFFBBDEFB) else Color(0xFFFFF59D)
                drawCircle(
                    color = starColor.copy(alpha = 0.85f),
                    radius = (minDim * 0.012f).coerceAtLeast(1.2f),
                    center = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
                )
            }
        }
        descLower.contains("cluster") || descLower.contains("pleiades") -> {
            val r = minDim * 0.34f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x664FC3F7), Color(0x221E88E5), Color.Transparent),
                    center = center,
                    radius = r * 1.1f
                ),
                radius = r * 1.1f,
                center = center
            )
            for (i in 0 until 9) {
                val h = abs((seed * 23 + i * 251).hashCode())
                val sx = center.x + ((h % 100) / 50f - 1f) * r * 0.65f
                val sy = center.y + (((h / 100) % 100) / 50f - 1f) * r * 0.65f
                val sr = minDim * (0.025f + (i % 3) * 0.012f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFF81D4FA), Color.Transparent),
                        center = Offset(sx, sy),
                        radius = sr * 3.2f
                    ),
                    radius = sr * 3.2f,
                    center = Offset(sx, sy)
                )
                drawCircle(color = Color.White, radius = sr * 0.7f, center = Offset(sx, sy))
            }
        }
        descLower.contains("nebula") || descLower.contains("remnant") -> {
            val r = minDim * 0.36f
            val nebPalettes = listOf(
                Triple(Color(0xCCEC407A), Color(0x9926C6DA), Color(0xAA7E57C2)),
                Triple(Color(0xCC26A69A), Color(0x99FF7043), Color(0xAA42A5F5)),
                Triple(Color(0xCCAB47BC), Color(0x99EC407A), Color(0xAAFFA726))
            )
            val (c1, c2, c3) = nebPalettes[seed % nebPalettes.size]
            for (i in 0 until 4) {
                val angle = (i * 90f + (seed % 45)) * (PI.toFloat() / 180f)
                val offset = Offset(center.x + cos(angle) * r * 0.22f, center.y + sin(angle) * r * 0.22f)
                val cloudColor = when (i % 3) {
                    0 -> c1
                    1 -> c2
                    else -> c3
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(cloudColor, cloudColor.copy(alpha = 0.25f), Color.Transparent),
                        center = offset,
                        radius = r * 0.85f
                    ),
                    radius = r * 0.85f,
                    center = offset
                )
            }
            if (descLower.contains("ring") || descLower.contains("planetary")) {
                drawOval(
                    color = Color(0xCC80DEEA),
                    topLeft = Offset(center.x - r * 0.55f, center.y - r * 0.42f),
                    size = Size(r * 1.1f, r * 0.84f),
                    style = Stroke(width = r * 0.14f)
                )
            }
            drawCircle(color = Color.White, radius = minDim * 0.025f, center = center)
        }
        else -> {
            val r = minDim * 0.36f
            val tilt = ((seed % 60) - 30).toFloat()
            val armColor = if (seed % 2 == 0) Color(0xAA82B1FF) else Color(0xAACE93D8)
            rotate(tilt, center) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x9990CAF9), armColor.copy(alpha = 0.45f), Color.Transparent),
                        center = center,
                        radius = r * 1.15f
                    ),
                    topLeft = Offset(center.x - r * 1.1f, center.y - r * 0.52f),
                    size = Size(r * 2.2f, r * 1.04f)
                )
                for (arm in 0 until 2) {
                    val startAngle = arm * 180f
                    drawArc(
                        color = armColor,
                        startAngle = startAngle,
                        sweepAngle = 145f,
                        useCenter = false,
                        topLeft = Offset(center.x - r * 0.85f, center.y - r * 0.38f),
                        size = Size(r * 1.7f, r * 0.76f),
                        style = Stroke(width = r * 0.12f)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF9C4), Color(0xFFFFCC80), Color.Transparent),
                        center = center,
                        radius = r * 0.45f
                    ),
                    radius = r * 0.45f,
                    center = center
                )
            }
        }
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
                radius = radius * 1.22f
            ),
            radius = radius * 1.22f,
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
    tiltDegrees: Float
) {
    val spherePath = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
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
            val bandCount = 6
            val bandHeight = (radius * 2f) / bandCount
            for (i in 0 until bandCount) {
                val top = center.y - radius + i * bandHeight
                val color = bandColors[(i + seed) % bandColors.size]
                drawRect(
                    color = color,
                    topLeft = Offset(center.x - radius * 1.2f, top),
                    size = Size(radius * 2.4f, bandHeight * 0.65f)
                )
            }
        }
        drawTerminatorShadow(center, radius)
    }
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
        addOval(androidx.compose.ui.geometry.Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    clipPath(spherePath) {
        for (i in 0 until count) {
            val h = abs((seed * 37 + i * 199).hashCode())
            val angle = (h % 360) * (PI.toFloat() / 180f)
            val dist = ((h / 360) % 65) / 100f * radius
            val cr = radius * (0.08f + (h % 9) * 0.014f)
            val cPos = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
            drawCircle(color = darkColor, radius = cr, center = cPos)
            drawCircle(
                color = rimColor,
                radius = cr,
                center = Offset(cPos.x - cr * 0.12f, cPos.y - cr * 0.12f),
                style = Stroke(width = radius * 0.02f)
            )
        }
    }
}
