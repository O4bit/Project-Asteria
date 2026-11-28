package space.o4bit.projectasteria.data.model.solarsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultSolarSystemDataTest {

    @Test
    fun initialBodies_containsRequiredNotableStars() {
        val bodies = DefaultSolarSystemData.initialBodies
        val starIds = listOf("sirius", "betelgeuse", "vega", "proximacentauri", "polaris")

        starIds.forEach { id ->
            val star = bodies.find { it.id == id }
            assertNotNull("Missing star with id $id", star)
            assertEquals("Star", star?.bodyType)
            assertFalse(star?.constellation.isNullOrBlank())
            assertFalse(star?.description.isNullOrBlank())
            assertTrue(star?.avgTemp ?: 0.0 > 0.0)
        }
    }

    @Test
    fun initialBodies_containsRequiredExoplanets() {
        val bodies = DefaultSolarSystemData.initialBodies
        val exoplanetIds = listOf("proximab", "trappist1e", "kepler452b")

        exoplanetIds.forEach { id ->
            val planet = bodies.find { it.id == id }
            assertNotNull("Missing exoplanet with id $id", planet)
            assertEquals("Exoplanet", planet?.bodyType)
            assertFalse(planet?.constellation.isNullOrBlank())
            assertFalse(planet?.description.isNullOrBlank())
            assertFalse(planet?.aroundPlanetName.isNullOrBlank())
            assertTrue(planet?.sideralOrbit ?: 0.0 > 0.0)
            assertTrue(planet?.distanceLightYears ?: 0.0 > 0.0)
        }
    }

    @Test
    fun initialBodies_containsRequiredDeepSkyObjects() {
        val bodies = DefaultSolarSystemData.initialBodies
        val deepSkyIds = listOf("andromeda", "orionnebula", "pleiades")

        deepSkyIds.forEach { id ->
            val dso = bodies.find { it.id == id }
            assertNotNull("Missing deep sky object with id $id", dso)
            assertEquals("Deep Sky", dso?.bodyType)
            assertFalse(dso?.constellation.isNullOrBlank())
            assertFalse(dso?.description.isNullOrBlank())
            assertFalse(dso?.dimension.isNullOrBlank())
            assertTrue(dso?.distanceLightYears ?: 0.0 > 0.0)
        }
    }

    @Test
    fun initialBodies_allIdsAreUnique() {
        val bodies = DefaultSolarSystemData.initialBodies
        val ids = bodies.map { it.id }
        val uniqueIds = ids.toSet()

        assertEquals(ids.size, uniqueIds.size)
    }

    @Test
    fun initialBodies_allEntriesHaveValidNamesAndTypes() {
        val bodies = DefaultSolarSystemData.initialBodies

        bodies.forEach { body ->
            assertTrue(body.id.isNotBlank())
            assertTrue(body.englishName.isNotBlank())
            assertTrue(body.bodyType.isNotBlank())
        }
    }

    @Test
    fun initialBodies_containsEnrichedSun() {
        val sun = DefaultSolarSystemData.initialBodies.find { it.id == "soleil" }
        assertNotNull(sun)
        assertEquals("Sun", sun?.englishName)
        assertEquals("Star", sun?.bodyType)
        assertEquals("G2V", sun?.spectralType)
        assertFalse(sun?.description.isNullOrBlank())
    }

    @Test
    fun fromDto_preservesFallbackTelemetry_whenDtoFieldsAreNull() {
        val fallback = DefaultSolarSystemData.initialBodies.first { it.id == "soleil" }
        val dto = CelestialBodyDto(
            id = "soleil",
            name = "Soleil",
            englishName = "Sun",
            isPlanet = false,
            bodyType = "Star"
        )
        val entity = space.o4bit.projectasteria.data.local.CelestialBodyEntity.fromDto(dto, fallback)
        assertEquals("G2V", entity.spectralType)
        assertEquals(fallback.description, entity.description)
        assertEquals(fallback.distanceLightYears, entity.distanceLightYears, 0.0001)
    }

    @Test
    fun initialBodies_exceedsOneThousandCelestialBodies() {
        val bodies = DefaultSolarSystemData.initialBodies
        assertTrue(bodies.size >= 1000)
    }

    @Test
    fun initialBodies_containsDiverseCelestialCategories() {
        val bodies = DefaultSolarSystemData.initialBodies
        val types = bodies.map { it.bodyType }.toSet()
        assertTrue(types.contains("Planet"))
        assertTrue(types.contains("Dwarf Planet"))
        assertTrue(types.contains("Moon"))
        assertTrue(types.contains("Asteroid"))
        assertTrue(types.contains("Comet"))
        assertTrue(types.contains("Star"))
        assertTrue(types.contains("Exoplanet"))
        assertTrue(types.contains("Deep Sky"))
    }

    @Test
    fun initialBodies_containsLargeNumberOfExoplanetsAndAsteroids() {
        val bodies = DefaultSolarSystemData.initialBodies
        val exoplanets = bodies.filter { it.bodyType == "Exoplanet" }
        val asteroids = bodies.filter { it.bodyType == "Asteroid" || it.bodyType == "Comet" }
        val moons = bodies.filter { it.bodyType == "Moon" }
        assertTrue(exoplanets.size >= 400)
        assertTrue(asteroids.size >= 300)
        assertTrue(moons.size >= 100)
    }

    @Test
    fun initialBodies_allEntitiesHaveUniqueAndNonBlankIds() {
        val bodies = DefaultSolarSystemData.initialBodies
        val ids = bodies.map { it.id }
        assertEquals(bodies.size, ids.toSet().size)
        assertTrue(ids.all { it.isNotBlank() })
    }

    @Test
    fun initialBodies_allEntitiesHaveValidNamesAndTypes() {
        val bodies = DefaultSolarSystemData.initialBodies
        assertTrue(bodies.all { it.englishName.isNotBlank() })
        assertTrue(bodies.all { it.name.isNotBlank() })
        assertTrue(bodies.all { it.bodyType.isNotBlank() })
    }

    @Test
    fun initialBodies_majorPlanetsAreEightAndPreserved() {
        val bodies = DefaultSolarSystemData.initialBodies
        val planets = bodies.filter { it.isPlanet }
        assertEquals(8, planets.size)
        val planetNames = planets.map { it.englishName }.toSet()
        assertTrue(planetNames.contains("Mercury"))
        assertTrue(planetNames.contains("Venus"))
        assertTrue(planetNames.contains("Earth"))
        assertTrue(planetNames.contains("Mars"))
        assertTrue(planetNames.contains("Jupiter"))
        assertTrue(planetNames.contains("Saturn"))
        assertTrue(planetNames.contains("Uranus"))
        assertTrue(planetNames.contains("Neptune"))
    }

    @Test
    fun initialBodies_all1204EntitiesHaveValidImageUrls() {
        val bodies = DefaultSolarSystemData.initialBodies
        assertEquals(1204, bodies.size)
        val httpsPrefix = "https:" + "/" + "/"
        bodies.forEach { body ->
            assertTrue("Missing imageUrl for ${body.id}", body.imageUrl.isNotBlank())
            assertTrue("Invalid imageUrl for ${body.id}: ${body.imageUrl}", body.imageUrl.startsWith(httpsPrefix))
            val resolved = CelestialBodyImageProvider.resolveImageUrl(body)
            assertTrue(resolved.startsWith(httpsPrefix))
        }
    }

    @Test
    fun majorPlanetsAndNotableBodies_haveDirectPhotographs() {
        val bodies = DefaultSolarSystemData.initialBodies
        val photographedIds = listOf(
            "soleil", "mercure", "venus", "terre", "mars", "jupiter", "saturne", "uranus", "neptune",
            "pluton", "ceres", "lune", "io", "europe", "ganymede", "callisto", "titan", "encelade",
            "triton", "4vesta", "101955bennu", "1phalley", "andromeda", "orionnebula", "pleiades"
        )
        photographedIds.forEach { id ->
            val entity = bodies.first { it.id == id }
            assertTrue("Expected direct photograph for $id", CelestialBodyImageProvider.hasDirectPhotograph(entity))
        }
    }

    @Test
    fun fromDto_resolvesOrPreservesImageUrl() {
        val customUrl = "https:" + "/" + "/example.com/planet.jpg"
        val dtoWithCustomUrl = CelestialBodyDto(
            id = "custom_world",
            name = "Custom World",
            englishName = "Custom World",
            isPlanet = true,
            bodyType = "Planet",
            imageUrl = customUrl
        )
        val entityCustom = space.o4bit.projectasteria.data.local.CelestialBodyEntity.fromDto(dtoWithCustomUrl, null)
        assertEquals(customUrl, entityCustom.imageUrl)

        val dtoWithoutUrl = CelestialBodyDto(
            id = "mars",
            name = "Mars",
            englishName = "Mars",
            isPlanet = true,
            bodyType = "Planet"
        )
        val entityMars = space.o4bit.projectasteria.data.local.CelestialBodyEntity.fromDto(dtoWithoutUrl, null)
        assertTrue(entityMars.imageUrl.isNotBlank())
        assertEquals(CelestialBodyImageProvider.resolveImageUrl("mars", "Mars", "Planet"), entityMars.imageUrl)
    }

    @Test
    fun initialBodies_all1204BodiesHaveResolvedImageUrls() {
        val bodies = DefaultSolarSystemData.initialBodies
        assertTrue(bodies.size >= 1000)
        bodies.forEach { body ->
            val url = CelestialBodyImageProvider.resolveImageUrl(body)
            assertTrue("Body ${body.id} has blank imageUrl", url.isNotBlank())
            assertTrue("Body ${body.id} imageUrl must start with https://", url.startsWith("https://"))
        }
    }
}
