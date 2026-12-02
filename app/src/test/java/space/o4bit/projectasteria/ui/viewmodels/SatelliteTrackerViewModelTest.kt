package space.o4bit.projectasteria.ui.viewmodels

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import space.o4bit.projectasteria.data.local.SatelliteElementEntity
import space.o4bit.projectasteria.data.model.satellite.SatelliteCatalog
import space.o4bit.projectasteria.data.model.satellite.SatelliteCategory
import space.o4bit.projectasteria.data.repository.SatelliteRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SatelliteTrackerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: SatelliteRepository
    private lateinit var elementsFlow: MutableStateFlow<List<SatelliteElementEntity>>

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        elementsFlow = MutableStateFlow(SatelliteCatalog.fallbackElements())
        repository = mockk(relaxed = true)
        every { repository.elements } returns elementsFlow
        coEvery { repository.refreshIfStale(any()) } returns false
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun selectCategory_filtersVisibleSatellites() = runTest {
        val vm = SatelliteTrackerViewModel(repository, enableTicker = false)
        vm.setActive(false)
        advanceUntilIdle()

        assertEquals(10, vm.uiState.value.visibleSatellites.size)

        vm.selectCategory(SatelliteCategory.STATIONS_AND_TELESCOPES)
        assertTrue(vm.uiState.value.visibleSatellites.isNotEmpty())
        assertTrue(vm.uiState.value.visibleSatellites.all { it.category == SatelliteCategory.STATIONS_AND_TELESCOPES })

        vm.selectCategory(SatelliteCategory.SCIENCE_AND_WEATHER)
        assertTrue(vm.uiState.value.visibleSatellites.isNotEmpty())
        assertTrue(vm.uiState.value.visibleSatellites.all { it.category == SatelliteCategory.SCIENCE_AND_WEATHER })
    }

    @Test
    fun selectionAndTracking_updateStateCleanly() = runTest {
        val vm = SatelliteTrackerViewModel(repository, enableTicker = false)
        vm.setActive(false)
        advanceUntilIdle()

        vm.selectSatellite(20580)
        assertEquals(20580, vm.uiState.value.selectedNoradId)
        assertEquals("Hubble Space Telescope", vm.uiState.value.selectedSatellite?.name)

        vm.toggleTracking(20580)
        assertEquals(20580, vm.uiState.value.trackedNoradId)

        vm.toggleTracking(20580)
        assertNull(vm.uiState.value.trackedNoradId)

        vm.dismissDetail()
        assertNull(vm.uiState.value.selectedNoradId)
        runCurrent()
    }

    @Test
    fun trackingFromDetailsClosesSheetAndKeepsTargetHighlighted() = runTest {
        val vm = SatelliteTrackerViewModel(repository, enableTicker = false)
        advanceUntilIdle()

        vm.selectSatellite(20580)
        assertEquals(25544, vm.uiState.value.trackedNoradId)

        vm.toggleTracking(20580, dismissDetailOnStart = true)
        assertNull(vm.uiState.value.selectedNoradId)
        assertEquals(20580, vm.uiState.value.trackedNoradId)
        assertEquals(20580, vm.uiState.value.highlightedSatellite?.noradId)

        vm.selectSatellite(20580)
        vm.toggleTracking(20580, dismissDetailOnStart = true)
        assertNull(vm.uiState.value.trackedNoradId)
        assertEquals(20580, vm.uiState.value.selectedNoradId)
    }
}
