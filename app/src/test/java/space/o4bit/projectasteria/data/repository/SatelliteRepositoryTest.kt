package space.o4bit.projectasteria.data.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import space.o4bit.projectasteria.data.api.SatelliteOrbitService
import space.o4bit.projectasteria.data.local.SatelliteElementDao
import space.o4bit.projectasteria.data.model.satellite.CelesTrakGpDto
import space.o4bit.projectasteria.data.model.satellite.SatelliteCatalog

class SatelliteRepositoryTest {

    private lateinit var dao: SatelliteElementDao
    private lateinit var service: SatelliteOrbitService
    private lateinit var repository: SatelliteRepository

    @Before
    fun setUp() {
        dao = mockk(relaxed = true)
        service = mockk()
        repository = SatelliteRepository(dao, service)
    }

    @Test
    fun ensureSeeded_insertsFallbackWhenEmpty() = runTest {
        coEvery { dao.getAllOnce() } returns emptyList()

        repository.ensureSeeded()

        coVerify(exactly = 1) { dao.upsertAll(match { it.size >= 10 }) }
    }

    @Test
    fun ensureSeeded_skipsWhenDaoHasRows() = runTest {
        coEvery { dao.getAllOnce() } returns SatelliteCatalog.fallbackElements()

        repository.ensureSeeded()

        coVerify(exactly = 0) { dao.upsertAll(any()) }
    }

    @Test
    fun refreshIfStale_forceFetchesGroupsAndUpsertsSatellites() = runTest {
        coEvery { dao.getAllOnce() } returns SatelliteCatalog.fallbackElements()
        coEvery { service.getGroup("stations", any()) } returns listOf(
            CelesTrakGpDto(
                objectName = "ISS (ZARYA)",
                epoch = "2026-11-28T12:00:00",
                meanMotion = 15.5,
                eccentricity = 0.0005,
                inclination = 51.64,
                raOfAscNode = 200.0,
                argOfPericenter = 100.0,
                meanAnomaly = 40.0,
                noradCatId = 25544
            )
        )
        coEvery { service.getGroup("science", any()) } returns listOf(
            CelesTrakGpDto(
                objectName = "TERRA",
                epoch = "2026-11-28T12:00:00",
                meanMotion = 14.57,
                eccentricity = 0.0001,
                inclination = 98.2,
                raOfAscNode = 290.0,
                argOfPericenter = 88.0,
                meanAnomaly = 120.0,
                noradCatId = 25994
            )
        )
        coEvery { service.getGroup("weather", any()) } returns emptyList()

        val updated = repository.refreshIfStale(force = true)

        assertTrue(updated)
        coVerify {
            dao.upsertAll(match { list ->
                list.any { it.noradId == 25544 } && list.any { it.noradId == 25994 }
            })
        }
    }

    @Test
    fun refreshIfStale_returnsFalseWhenAllGroupsFailOffline() = runTest {
        coEvery { dao.getAllOnce() } returns SatelliteCatalog.fallbackElements()
        coEvery { dao.getLastCachedTime() } returns 0L
        coEvery { service.getGroup(any(), any()) } throws RuntimeException("Offline")

        val updated = repository.refreshIfStale(force = true)

        assertFalse(updated)
    }

    @Test
    fun curatedCatalog_hasValidImageAndInfoUrls() {
        val entries = SatelliteCatalog.curatedEntriesList
        assertTrue(entries.isNotEmpty())
        entries.forEach { entry ->
            val imageUrl = entry.imageUrl
            val infoUrl = entry.infoUrl
            assertTrue("Missing imageUrl for ${entry.displayName}", !imageUrl.isNullOrBlank())
            assertTrue("Non-https imageUrl for ${entry.displayName}: $imageUrl", imageUrl!!.startsWith("https://"))
            assertFalse("Broken 640px thumbnail URL for ${entry.displayName}: $imageUrl", imageUrl.contains("/640px-"))
            assertTrue("Missing infoUrl for ${entry.displayName}", !infoUrl.isNullOrBlank())
            assertTrue("Non-https infoUrl for ${entry.displayName}: $infoUrl", infoUrl!!.startsWith("https://"))
        }
    }
}
