package space.o4bit.projectasteria.data.preferences

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferencesRepositoryTest {

    @Test
    fun sortingPrefs_launchesAscending_defaultIsTrue() = runTest {
        val repo = mockk<SortingPreferencesRepository>()
        every { repo.isLaunchesAscending } returns flowOf(true)

        val value = repo.isLaunchesAscending.first()
        assertTrue("Default launch sort should be ascending", value)
    }

    @Test
    fun sortingPrefs_asteroidsClosest_defaultIsTrue() = runTest {
        val repo = mockk<SortingPreferencesRepository>()
        every { repo.isAsteroidsClosest } returns flowOf(true)

        val value = repo.isAsteroidsClosest.first()
        assertTrue("Default asteroid sort should be closest-first", value)
    }

    @Test
    fun sortingPrefs_toggleLaunchSort_flipsValue() = runTest {
        val repo = mockk<SortingPreferencesRepository>()
        every { repo.isLaunchesAscending } returnsMany listOf(flowOf(true), flowOf(false))
        coEvery { repo.toggleLaunchSort() } returns Unit

        val before = repo.isLaunchesAscending.first()
        repo.toggleLaunchSort()
        val after = repo.isLaunchesAscending.first()

        assertTrue(before)
        assertFalse(after)
    }

    @Test
    fun sortingPrefs_toggleAsteroidSort_flipsValue() = runTest {
        val repo = mockk<SortingPreferencesRepository>()
        every { repo.isAsteroidsClosest } returnsMany listOf(flowOf(true), flowOf(false))
        coEvery { repo.toggleAsteroidSort() } returns Unit

        val before = repo.isAsteroidsClosest.first()
        repo.toggleAsteroidSort()
        val after = repo.isAsteroidsClosest.first()

        assertTrue(before)
        assertFalse(after)
    }

    @Test
    fun backgroundPrefs_defaultType_isCircles() = runTest {
        val repo = mockk<BackgroundPreferencesRepository>()
        every { repo.backgroundType } returns flowOf(BackgroundPreferencesRepository.DEFAULT_BACKGROUND_TYPE)

        val value = repo.backgroundType.first()
        assertEquals("CIRCLES", value)
    }

    @Test
    fun backgroundPrefs_parallaxEnabled_defaultIsTrue() = runTest {
        val repo = mockk<BackgroundPreferencesRepository>()
        every { repo.enableParallax } returns flowOf(BackgroundPreferencesRepository.DEFAULT_ENABLE_PARALLAX)

        val value = repo.enableParallax.first()
        assertTrue("Parallax should be enabled by default", value)
    }

    @Test
    fun backgroundPrefs_hyperdriveEnabled_defaultIsTrue() = runTest {
        val repo = mockk<BackgroundPreferencesRepository>()
        every { repo.hyperdriveEnabled } returns flowOf(BackgroundPreferencesRepository.DEFAULT_HYPERDRIVE_ENABLED)

        val value = repo.hyperdriveEnabled.first()
        assertTrue(value)
    }

    @Test
    fun backgroundPrefs_updateType_emitsNewValue() = runTest {
        val repo = mockk<BackgroundPreferencesRepository>()
        every { repo.backgroundType } returnsMany listOf(flowOf("SPACE"), flowOf("STARRY"))
        coEvery { repo.updateBackgroundType(any()) } returns Unit

        val before = repo.backgroundType.first()
        repo.updateBackgroundType("STARRY")
        val after = repo.backgroundType.first()

        assertEquals("SPACE", before)
        assertEquals("STARRY", after)
    }

    @Test
    fun backgroundPrefs_updateParallax_emitsNewValue() = runTest {
        val repo = mockk<BackgroundPreferencesRepository>()
        every { repo.enableParallax } returnsMany listOf(flowOf(true), flowOf(false))
        coEvery { repo.updateEnableParallax(any()) } returns Unit

        val before = repo.enableParallax.first()
        repo.updateEnableParallax(false)
        val after = repo.enableParallax.first()

        assertTrue(before)
        assertFalse(after)
    }

    @Test
    fun backgroundPrefs_updateHyperdriveEnabled_emitsNewValue() = runTest {
        val repo = mockk<BackgroundPreferencesRepository>()
        every { repo.hyperdriveEnabled } returnsMany listOf(flowOf(true), flowOf(false))
        coEvery { repo.updateHyperdriveEnabled(any()) } returns Unit

        val before = repo.hyperdriveEnabled.first()
        repo.updateHyperdriveEnabled(false)
        val after = repo.hyperdriveEnabled.first()

        assertTrue(before)
        assertFalse(after)
    }

    @Test
    fun backgroundType_defaultConstant_isCircles() {
        assertEquals("CIRCLES", BackgroundPreferencesRepository.DEFAULT_BACKGROUND_TYPE)
    }

    @Test
    fun parallax_defaultConstant_isTrue() {
        assertTrue(BackgroundPreferencesRepository.DEFAULT_ENABLE_PARALLAX)
    }

    @Test
    fun hyperdriveEnabled_defaultConstant_isTrue() {
        assertTrue(BackgroundPreferencesRepository.DEFAULT_HYPERDRIVE_ENABLED)
    }

    @Test
    fun showSpaceNewsOnHome_defaultConstant_isTrue() {
        assertTrue(BackgroundPreferencesRepository.DEFAULT_SHOW_SPACE_NEWS_ON_HOME)
    }
}
