package space.o4bit.projectasteria.ui.components.backgrounds

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.random.Random

private const val CodeDigits = "00110110123456789ABCDEF/<>:"
private val transmissions = listOf("ASTERIA", "HELLO EARTH", "LOOK UP", "IN ORBIT")
private val glyphs = (CodeDigits + transmissions.joinToString("", transform = { it.replace(" ", "") }))
    .toList().distinct().joinToString("")

private data class RainStream(val offset: Float, val rowsPerSecond: Float, val salt: Int)

@Composable
internal fun MatrixBackground(
    modifier: Modifier = Modifier,
    enableParallax: Boolean,
    speedMultiplier: Float,
    completionPulse: Long = 0L
) {
    val glyphHeight = with(LocalDensity.current) { 15.dp.roundToPx().coerceAtLeast(1) }
    val atlas = remember(glyphHeight) { makeGlyphAtlas(glyphHeight) }
    val palette = MaterialTheme.colorScheme
    val primaryInk = palette.primary.toArgb()
    val otherInk = palette.tertiary.toArgb()
    val colors = remember(primaryInk, otherInk) {
        listOf(primaryInk, otherInk).map { PorterDuffColorFilter(it, PorterDuff.Mode.SRC_IN) }
    }
    val dark = palette.background.luminance() < 0.5f
    val streams = remember {
        val seed = Random(2471)
        List(84) { RainStream(seed.nextFloat(), seed.nextFloat() * 6f + 4f, seed.nextInt(0, 60_000)) }
    }
    val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
    val from = remember { Rect() }
    val to = remember { RectF() }
    val time = rememberAnimatedTime(speedMultiplier, respectPause = false)
    val pulse = rememberCompletionPulse(completionPulse)
    val tilt = rememberParallaxState(enableParallax, sensitivity = 0.24f)

    Canvas(modifier.fillMaxSize()) {
        val columnWidth = glyphHeight * 1.08f
        val columns = (size.width / columnWidth).toInt().coerceIn(1, streams.size / 2)
        val rowHeight = glyphHeight * 1.05f
        val tailSize = 13
        val travel = size.height / rowHeight + 2 * tailSize
        val xOffset = tilt.tiltX.value * 14.dp.toPx()
        val yOffset = tilt.tiltY.value * 14.dp.toPx()
        val elapsed = time.value / 1000f
        val changes = (elapsed * 5).toInt()
        val brightness = (if (dark) 108 else 87) + (pulse.value * 65f).toInt()
        drawIntoCanvas { composeCanvas ->
            val canvas = composeCanvas.nativeCanvas
            for (column in 0 until columns) {
                paint.colorFilter = colors[if (column % 4 == 0) 1 else 0]
                val x = (column + 0.5f) * (size.width / columns) - glyphHeight / 2f + xOffset
                repeat(2) { track ->
                    val stream = streams[column * 2 + track]
                    val motion = stream.offset * travel + elapsed * stream.rowsPerSecond
                    val revolution = floor(motion / travel).toInt()
                    val headRow = motion % travel - tailSize
                    val phrase = if ((stream.salt + revolution) % 17 == 0) {
                        transmissions[(stream.salt + revolution) % transmissions.size]
                    } else null
                    for (step in 0 until tailSize) {
                        val y = (headRow - step) * rowHeight + yOffset
                        if (y + glyphHeight < 0f || y >= size.height) continue
                        val character = if (phrase != null && step < phrase.length) {
                            phrase[phrase.lastIndex - step]
                        } else CodeDigits[(stream.salt + changes * (step % 4 + 1) + step * 29) % CodeDigits.length]
                        val index = glyphs.indexOf(character)
                        if (index < 0) continue
                        val glyphX = index * glyphHeight
                        from.set(glyphX, 0, glyphX + glyphHeight, glyphHeight)
                        to.set(x, y, x + glyphHeight, y + glyphHeight)
                        paint.alpha = (brightness * (tailSize - step)) / tailSize
                        canvas.drawBitmap(atlas, from, to, paint)
                    }
                }
            }
        }
    }
}

private fun makeGlyphAtlas(cell: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(cell * glyphs.length, cell, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
        textSize = cell * 0.92f
    }
    val baseline = (cell - ink.ascent() - ink.descent()) / 2f
    glyphs.forEachIndexed { index, glyph ->
        canvas.drawText(glyph.toString(), (index + 0.5f) * cell, baseline, ink)
    }
    return bitmap
}
