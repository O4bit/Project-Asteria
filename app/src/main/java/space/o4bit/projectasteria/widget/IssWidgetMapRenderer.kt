package space.o4bit.projectasteria.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.local.SatelliteElementEntity
import space.o4bit.projectasteria.data.model.iss.IssPosition
import space.o4bit.projectasteria.data.model.satellite.SatelliteCatalog
import space.o4bit.projectasteria.data.satellite.OrbitalPropagator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object IssWidgetMapRenderer {

    private data class CachedTexturePair(
        val width: Int,
        val height: Int,
        val dayPixels: IntArray,
        val nightPixels: IntArray
    )

    @Volatile
    private var cachedTextures: CachedTexturePair? = null

    private fun getOrLoadTextures(context: Context, widthPx: Int, heightPx: Int): CachedTexturePair {
        val current = cachedTextures
        if (current != null && current.width == widthPx && current.height == heightPx) {
            return current
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = 2
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val dayRaw = BitmapFactory.decodeResource(context.resources, R.drawable.earth_day_map, options)
        val nightRaw = BitmapFactory.decodeResource(context.resources, R.drawable.earth_night_map, options)

        val dayScaled = Bitmap.createScaledBitmap(dayRaw, widthPx, heightPx, true)
        val nightScaled = Bitmap.createScaledBitmap(nightRaw, widthPx, heightPx, true)
        if (dayRaw !== dayScaled) dayRaw.recycle()
        if (nightRaw !== nightScaled) nightRaw.recycle()

        val total = widthPx * heightPx
        val dayPixels = IntArray(total)
        val nightPixels = IntArray(total)
        dayScaled.getPixels(dayPixels, 0, widthPx, 0, 0, widthPx, heightPx)
        nightScaled.getPixels(nightPixels, 0, widthPx, 0, 0, widthPx, heightPx)
        dayScaled.recycle()
        nightScaled.recycle()

        return CachedTexturePair(widthPx, heightPx, dayPixels, nightPixels).also {
            cachedTextures = it
        }
    }

    fun generateMapBitmap(
        context: Context,
        widthPx: Int = 720,
        heightPx: Int = 360,
        issPosition: IssPosition? = null,
        satelliteElement: SatelliteElementEntity? = null,
        nowMillis: Long = System.currentTimeMillis(),
        isSunlitFallback: Boolean = true
    ): Bitmap {
        val textures = getOrLoadTextures(context, widthPx, heightPx)
        val sunVec = OrbitalPropagator.subsolarUnitVector(nowMillis)
        val sx = sunVec[0]
        val sy = sunVec[1]
        val sz = sunVec[2]

        val outPixels = IntArray(widthPx * heightPx)
        val rowCosLat = FloatArray(heightPx)
        val rowSinLat = FloatArray(heightPx)
        val colCosLon = FloatArray(widthPx)
        val colSinLon = FloatArray(widthPx)

        for (y in 0 until heightPx) {
            val lat = (0.5 - (y + 0.5) / heightPx) * PI
            rowCosLat[y] = cos(lat).toFloat()
            rowSinLat[y] = sin(lat).toFloat()
        }
        for (x in 0 until widthPx) {
            val lon = ((x + 0.5) / widthPx * 2.0 - 1.0) * PI
            colCosLon[x] = cos(lon).toFloat()
            colSinLon[x] = sin(lon).toFloat()
        }

        val dayPixels = textures.dayPixels
        val nightPixels = textures.nightPixels

        var idx = 0
        for (y in 0 until heightPx) {
            val cosLat = rowCosLat[y]
            val sinLat = rowSinLat[y]
            for (x in 0 until widthPx) {
                val dot = cosLat * (colCosLon[x] * sx - colSinLon[x] * sz) + sinLat * sy
                val t = ((dot + 0.12f) / 0.24f).coerceIn(0f, 1f)
                val smooth = t * t * (3f - 2f * t)
                val twilight = if (abs(dot) < 0.08f) (1f - abs(dot) / 0.08f) * 0.22f else 0f

                val dp = dayPixels[idx]
                val np = nightPixels[idx]

                val dr = (dp ushr 16) and 0xFF
                val dg = (dp ushr 8) and 0xFF
                val db = dp and 0xFF

                val nr = ((np ushr 16) and 0xFF) * 1.18f
                val ng = ((np ushr 8) and 0xFF) * 1.12f
                val nb = (np and 0xFF) * 1.25f

                val r = ((nr + (dr - nr) * smooth) + twilight * 215f).toInt().coerceIn(0, 255)
                val g = ((ng + (dg - ng) * smooth) + twilight * 125f).toInt().coerceIn(0, 255)
                val b = ((nb + (db - nb) * smooth) + twilight * 45f).toInt().coerceIn(0, 255)

                outPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                idx++
            }
        }

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(outPixels, 0, widthPx, 0, 0, widthPx, heightPx)

        val canvas = Canvas(bitmap)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()

        drawGraticule(canvas, w, h)

        val element = satelliteElement ?: SatelliteCatalog.fallbackElements(nowMillis).firstOrNull { it.noradId == 25544 }
        val fallbackState = element?.let { OrbitalPropagator.propagate(it, nowMillis, orbitSamples = 4) }

        val targetLat = issPosition?.latitude ?: fallbackState?.latitude ?: 0.0
        val targetLon = issPosition?.longitude ?: fallbackState?.longitude ?: 0.0
        val sunlit = issPosition?.visibility?.equals("daylight", ignoreCase = true)
            ?: fallbackState?.isSunlit
            ?: isSunlitFallback

        val trackPoints = buildGroundTrackPoints(
            targetLat = targetLat,
            targetLon = targetLon,
            nowMillis = nowMillis,
            element = element,
            fallbackState = fallbackState
        )
        drawGroundTrack(canvas, w, h, trackPoints)
        drawIssMarker(canvas, w, h, targetLat, targetLon, sunlit)

        return bitmap
    }

    private fun drawGraticule(canvas: Canvas, w: Float, h: Float) {
        val minorGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, 180, 220, 255)
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        val equatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(56, 180, 225, 255)
            strokeWidth = 1.2f
            style = Paint.Style.STROKE
        }
        for (lat in listOf(-60.0, -30.0, 0.0, 30.0, 60.0)) {
            val py = latToY(lat, h)
            canvas.drawLine(0f, py, w, py, if (lat == 0.0) equatorPaint else minorGridPaint)
        }
        for (lon in listOf(-120.0, -60.0, 0.0, 60.0, 120.0)) {
            val px = lonToX(lon, w)
            canvas.drawLine(px, 0f, px, h, minorGridPaint)
        }
    }

    private data class TrackSample(
        val lat: Double,
        val lon: Double,
        val isPast: Boolean
    )

    private fun buildGroundTrackPoints(
        targetLat: Double,
        targetLon: Double,
        nowMillis: Long,
        element: SatelliteElementEntity?,
        fallbackState: space.o4bit.projectasteria.data.model.satellite.SatelliteLiveState?
    ): List<TrackSample> {
        val periodMinutes = if (element != null && element.meanMotion > 0.0) {
            (1440.0 / element.meanMotion.coerceAtLeast(0.5)).coerceIn(70.0, 1440.0)
        } else {
            92.68
        }
        val stepMinutes = periodMinutes / 60.0
        val stepsEachWay = 30
        if (element != null && fallbackState != null) {
            val latDiff = abs(fallbackState.latitude - targetLat)
            val rawLonDiff = wrapLon(targetLon - fallbackState.longitude)
            if (latDiff < 10.0) {
                val result = ArrayList<TrackSample>(stepsEachWay * 2 + 1)
                for (i in -stepsEachWay..stepsEachWay) {
                    val dtMillis = (i * stepMinutes * 60_000.0).toLong()
                    val sample = OrbitalPropagator.propagate(element, nowMillis + dtMillis, orbitSamples = 4)
                    result.add(
                        TrackSample(
                            lat = sample.latitude,
                            lon = wrapLon(sample.longitude + rawLonDiff),
                            isPast = i < 0
                        )
                    )
                }
                return result
            }
        }

        val incRad = Math.toRadians(51.6416)
        val clampedRatio = (sin(Math.toRadians(targetLat)) / sin(incRad)).coerceIn(-1.0, 1.0)
        val basePhase = asin(clampedRatio)
        val baseNodeLon = targetLon - Math.toDegrees(atan2(cos(incRad) * sin(basePhase), cos(basePhase)))
        val orbitMinutes = 92.68
        val earthSpinDegPerMin = 360.0 / 1436.068

        val result = ArrayList<TrackSample>(stepsEachWay * 2 + 1)
        for (i in -stepsEachWay..stepsEachWay) {
            val dtMin = i * stepMinutes
            val u = basePhase + (dtMin / orbitMinutes) * 2.0 * PI
            val latRad = asin(sin(incRad) * sin(u))
            val lonOrbDeg = Math.toDegrees(atan2(cos(incRad) * sin(u), cos(u)))
            val lonDeg = wrapLon(baseNodeLon + lonOrbDeg - dtMin * earthSpinDegPerMin)
            result.add(
                TrackSample(
                    lat = Math.toDegrees(latRad),
                    lon = lonDeg,
                    isPast = i < 0
                )
            )
        }
        return result
    }

    private fun drawGroundTrack(canvas: Canvas, w: Float, h: Float, samples: List<TrackSample>) {
        val pastPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(135, 125, 211, 252)
            strokeWidth = 2.4f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
        }
        val futurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 56, 189, 248)
            strokeWidth = 3.0f
            style = Paint.Style.STROKE
        }

        val pastPath = Path()
        val futurePath = Path()
        var prevSample: TrackSample? = null

        for (sample in samples) {
            val x = lonToX(sample.lon, w)
            val y = latToY(sample.lat, h)
            val targetPath = if (sample.isPast) pastPath else futurePath

            val prev = prevSample
            val wrappedAcrossEdge = prev == null || abs(sample.lon - prev.lon) > 180.0
            if (wrappedAcrossEdge || (!sample.isPast && prev.isPast)) {
                if (prev != null && abs(sample.lon - prev.lon) <= 180.0 && !sample.isPast && prev.isPast) {
                    pastPath.lineTo(x, y)
                }
                targetPath.moveTo(x, y)
            } else {
                targetPath.lineTo(x, y)
            }
            prevSample = sample
        }

        canvas.drawPath(pastPath, pastPaint)
        canvas.drawPath(futurePath, futurePaint)
    }

    private fun drawIssMarker(
        canvas: Canvas,
        w: Float,
        h: Float,
        lat: Double,
        lon: Double,
        sunlit: Boolean
    ) {
        val x = lonToX(lon, w)
        val y = latToY(lat, h)
        val accent = if (sunlit) Color.rgb(255, 209, 102) else Color.rgb(56, 189, 248)
        val footprintRadius = min(w, h) * 0.14f

        val footprintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, Color.red(accent), Color.green(accent), Color.blue(accent))
            style = Paint.Style.FILL
        }
        val footprintStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent))
            strokeWidth = 1.6f
            style = Paint.Style.STROKE
        }
        canvas.drawCircle(x, y, footprintRadius, footprintFill)
        canvas.drawCircle(x, y, footprintRadius, footprintStroke)

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                x, y, 22f,
                intArrayOf(
                    Color.argb(190, Color.red(accent), Color.green(accent), Color.blue(accent)),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawCircle(x, y, 22f, haloPaint)

        val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.FILL
        }
        canvas.drawCircle(x, y, 7.5f, outerRingPaint)
        canvas.drawCircle(x, y, 5.0f, corePaint)
    }

    private fun lonToX(lonDeg: Double, width: Float): Float =
        (((lonDeg + 180.0) / 360.0) * width).toFloat().coerceIn(0f, width)

    private fun latToY(latDeg: Double, height: Float): Float =
        (((90.0 - latDeg) / 180.0) * height).toFloat().coerceIn(0f, height)

    private fun wrapLon(lonDeg: Double): Double {
        var v = ((lonDeg + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        if (v == -180.0 && lonDeg > 0.0) v = 180.0
        return v
    }
}
