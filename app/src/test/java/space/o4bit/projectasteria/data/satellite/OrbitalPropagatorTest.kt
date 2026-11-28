package space.o4bit.projectasteria.data.satellite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import space.o4bit.projectasteria.data.model.satellite.SatelliteCatalog
import kotlin.math.sqrt

class OrbitalPropagatorTest {

    @Test
    fun propagate_issFallback_returnsValidLeoTelemetryAndOrbitRing() {
        val now = 1795867200000L
        val iss = SatelliteCatalog.fallbackElements(now).first { it.noradId == 25544 }

        val live = OrbitalPropagator.propagate(iss, now)

        assertEquals("ISS (Zarya)", live.name)
        assertEquals("LEO", live.orbitRegime)
        assertTrue(live.altitudeKm in 300.0..500.0)
        assertTrue(live.velocityKms in 7.3..8.0)
        assertTrue(live.periodMinutes in 88.0..96.0)
        assertTrue(live.latitude in -55.0..55.0)
        assertTrue(live.longitude in -180.0..180.0)
        assertEquals(73 * 3, live.orbitPoints.size)
        val radius = sqrt(live.glX * live.glX + live.glY * live.glY + live.glZ * live.glZ)
        assertTrue(radius > 1.08f)
    }

    @Test
    fun propagate_goes16Fallback_returnsGeoRegimeAndAltitude() {
        val now = 1795867200000L
        val goes = SatelliteCatalog.fallbackElements(now).first { it.noradId == 41866 }

        val live = OrbitalPropagator.propagate(goes, now)

        assertEquals("GEO", live.orbitRegime)
        assertTrue(live.altitudeKm in 34000.0..37500.0)
        assertTrue(live.velocityKms in 2.8..3.3)
    }

    @Test
    fun subsolarUnitVector_isNormalized() {
        val vec = OrbitalPropagator.subsolarUnitVector(1795867200000L)
        assertEquals(3, vec.size)
        val len = sqrt(vec[0] * vec[0] + vec[1] * vec[1] + vec[2] * vec[2])
        assertEquals(1.0f, len, 0.001f)
    }
}
