package space.o4bit.projectasteria.data.satellite

import space.o4bit.projectasteria.data.local.SatelliteElementEntity
import space.o4bit.projectasteria.data.model.satellite.SatelliteCatalog
import space.o4bit.projectasteria.data.model.satellite.SatelliteCategory
import space.o4bit.projectasteria.data.model.satellite.SatelliteLiveState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object OrbitalPropagator {
    private const val MU = 398600.4418
    private const val EARTH_RADIUS_KM = 6378.137
    private const val J2 = 1.08262668e-3
    private const val TWO_PI = 2.0 * PI

    fun propagate(
        element: SatelliteElementEntity,
        nowMillis: Long = System.currentTimeMillis(),
        orbitSamples: Int = 72
    ): SatelliteLiveState {
        val defaultCategory = SatelliteCategory.fromId(element.category)
        val metadata = SatelliteCatalog.metadataFor(element.noradId, element.name, defaultCategory)

        val safeMeanMotion = element.meanMotion.coerceAtLeast(0.1)
        val dtSec = (nowMillis - element.epochMillis) / 1000.0
        val n0 = safeMeanMotion * TWO_PI / 86400.0
        val a = (MU / (n0 * n0)).pow(1.0 / 3.0)
        val e = element.eccentricity.coerceIn(0.0, 0.9)
        val iRad = Math.toRadians(element.inclination)
        val cosI = cos(iRad)
        val sinI = sin(iRad)

        val p = (a * (1.0 - e * e)).coerceAtLeast(EARTH_RADIUS_KM + 100.0)
        val reOverP = EARTH_RADIUS_KM / p
        val j2Factor = 1.5 * J2 * reOverP * reOverP * n0
        val raanDot = -j2Factor * cosI
        val argPerigeeDot = j2Factor * (2.0 - 2.5 * sinI * sinI)

        val raanRad = Math.toRadians(element.raan) + raanDot * dtSec
        val omegaRad = Math.toRadians(element.argPerigee) + argPerigeeDot * dtSec
        val mCurrent = Math.toRadians(element.meanAnomaly) + n0 * dtSec
        val gmst = gmstRadians(nowMillis)
        val cosG = cos(gmst)
        val sinG = sin(gmst)

        val cosO = cos(raanRad)
        val sinO = sin(raanRad)
        val cosW = cos(omegaRad)
        val sinW = sin(omegaRad)

        val px = cosO * cosW - sinO * sinW * cosI
        val qx = -cosO * sinW - sinO * cosW * cosI
        val py = sinO * cosW + cosO * sinW * cosI
        val qy = -sinO * sinW + cosO * cosW * cosI
        val pz = sinW * sinI
        val qz = cosW * sinI

        val sqrtOneMinusE2 = sqrt(1.0 - e * e)
        val eccentricAnomaly = solveKepler(mCurrent, e)
        val cosE = cos(eccentricAnomaly)
        val sinE = sin(eccentricAnomaly)
        val xOrb = a * (cosE - e)
        val yOrb = a * sqrtOneMinusE2 * sinE
        val radiusKm = (a * (1.0 - e * cosE)).coerceAtLeast(EARTH_RADIUS_KM + 120.0)

        val xEci = px * xOrb + qx * yOrb
        val yEci = py * xOrb + qy * yOrb
        val zEci = pz * xOrb + qz * yOrb

        val xEcef = xEci * cosG + yEci * sinG
        val yEcef = -xEci * sinG + yEci * cosG
        val zEcef = zEci

        val lonRad = atan2(yEcef, xEcef)
        val rHoriz = hypot(xEcef, yEcef)
        val latRad = atan2(zEcef, rHoriz)
        val altitudeKm = (radiusKm - EARTH_RADIUS_KM).coerceAtLeast(120.0)
        val velocityKms = sqrt((MU * (2.0 / radiusKm - 1.0 / a)).coerceAtLeast(0.0))
        val periodMinutes = 1440.0 / safeMeanMotion

        val orbitRegime = when {
            altitudeKm < 2000.0 -> "LEO"
            altitudeKm < 35000.0 -> "MEO"
            else -> "GEO"
        }

        val visualR = visualRadius(altitudeKm)
        val unitGlX = (cos(latRad) * cos(lonRad)).toFloat()
        val unitGlY = sin(latRad).toFloat()
        val unitGlZ = (-cos(latRad) * sin(lonRad)).toFloat()

        val sunVec = subsolarUnitVector(nowMillis)
        val rx = unitGlX * (radiusKm / EARTH_RADIUS_KM).toFloat()
        val ry = unitGlY * (radiusKm / EARTH_RADIUS_KM).toFloat()
        val rz = unitGlZ * (radiusKm / EARTH_RADIUS_KM).toFloat()
        val dotSun = rx * sunVec[0] + ry * sunVec[1] + rz * sunVec[2]
        val isSunlit = if (dotSun >= 0f) {
            true
        } else {
            val perpSq = (rx * rx + ry * ry + rz * rz) - dotSun * dotSun
            perpSq >= 1.0f
        }

        val ringVertices = FloatArray((orbitSamples + 1) * 3)
        for (idx in 0..orbitSamples) {
            val anom = (idx % orbitSamples).toDouble() / orbitSamples * TWO_PI + eccentricAnomaly
            val ce = cos(anom)
            val se = sin(anom)
            val xo = a * (ce - e)
            val yo = a * sqrtOneMinusE2 * se
            val rSample = (a * (1.0 - e * ce)).coerceAtLeast(EARTH_RADIUS_KM + 120.0)
            val altSample = (rSample - EARTH_RADIUS_KM).coerceAtLeast(120.0)

            val xe = px * xo + qx * yo
            val ye = py * xo + qy * yo
            val ze = pz * xo + qz * yo

            val xef = xe * cosG + ye * sinG
            val yef = -xe * sinG + ye * cosG
            val zef = ze

            val sampleLon = atan2(yef, xef)
            val sampleLat = atan2(zef, hypot(xef, yef))
            val sampleVisR = visualRadius(altSample)

            val base = idx * 3
            ringVertices[base] = (cos(sampleLat) * cos(sampleLon)).toFloat() * sampleVisR
            ringVertices[base + 1] = sin(sampleLat).toFloat() * sampleVisR
            ringVertices[base + 2] = (-cos(sampleLat) * sin(sampleLon)).toFloat() * sampleVisR
        }

        return SatelliteLiveState(
            noradId = element.noradId,
            name = metadata.displayName,
            category = metadata.category,
            agency = metadata.agency,
            launchYear = metadata.launchYear,
            description = metadata.description,
            imageUrl = metadata.imageUrl,
            infoUrl = metadata.infoUrl,
            orbitRegime = orbitRegime,
            latitude = Math.toDegrees(latRad),
            longitude = Math.toDegrees(lonRad),
            altitudeKm = altitudeKm,
            velocityKms = velocityKms,
            periodMinutes = periodMinutes,
            inclinationDeg = element.inclination,
            isSunlit = isSunlit,
            glX = unitGlX * visualR,
            glY = unitGlY * visualR,
            glZ = unitGlZ * visualR,
            orbitPoints = ringVertices
        )
    }

    fun visualRadius(altitudeKm: Double): Float =
        1.0f + 0.08f + (0.21 * ln(1.0 + altitudeKm.coerceAtLeast(120.0) / 400.0)).toFloat()

    fun subsolarUnitVector(nowMillis: Long): FloatArray {
        val jd = nowMillis / 86_400_000.0 + 2440587.5
        val n = jd - 2451545.0
        val l = (280.460 + 0.9856474 * n) % 360.0
        val g = Math.toRadians((357.528 + 0.9856003 * n) % 360.0)
        val lambda = Math.toRadians(l + 1.915 * sin(g) + 0.020 * sin(2.0 * g))
        val epsilon = Math.toRadians(23.439 - 0.0000004 * n)

        val ra = atan2(cos(epsilon) * sin(lambda), cos(lambda))
        val dec = kotlin.math.asin((sin(epsilon) * sin(lambda)).coerceIn(-1.0, 1.0))
        val gmst = gmstRadians(nowMillis)
        val subsolarLon = normalizeAngle(ra - gmst)

        val sx = (cos(dec) * cos(subsolarLon)).toFloat()
        val sy = sin(dec).toFloat()
        val sz = (-cos(dec) * sin(subsolarLon)).toFloat()
        return floatArrayOf(sx, sy, sz)
    }

    private fun gmstRadians(nowMillis: Long): Double {
        val julianDate = nowMillis / 86_400_000.0 + 2440587.5
        val t = (julianDate - 2451545.0) / 36525.0
        val gmstDeg = 280.46061837 + 360.98564736629 * (julianDate - 2451545.0) + 0.000387933 * t * t
        val normalizedDeg = ((gmstDeg % 360.0) + 360.0) % 360.0
        return Math.toRadians(normalizedDeg)
    }

    private fun normalizeAngle(rad: Double): Double {
        var r = ((rad % TWO_PI) + TWO_PI) % TWO_PI
        if (r > PI) r -= TWO_PI
        return r
    }

    private fun solveKepler(meanAnomalyRad: Double, eccentricity: Double): Double {
        val m = ((meanAnomalyRad % TWO_PI) + TWO_PI) % TWO_PI
        var eAnom = m + eccentricity * sin(m)
        repeat(8) {
            val f = eAnom - eccentricity * sin(eAnom) - m
            val fp = (1.0 - eccentricity * cos(eAnom)).coerceAtLeast(1e-6)
            eAnom -= f / fp
        }
        return eAnom
    }
}
