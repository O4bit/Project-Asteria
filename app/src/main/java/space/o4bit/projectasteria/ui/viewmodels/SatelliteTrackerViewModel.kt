package space.o4bit.projectasteria.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.data.local.SatelliteElementEntity
import space.o4bit.projectasteria.data.model.iss.IssPosition
import space.o4bit.projectasteria.data.model.satellite.SatelliteCategory
import space.o4bit.projectasteria.data.model.satellite.SatelliteLiveState
import space.o4bit.projectasteria.data.repository.SatelliteRepository
import space.o4bit.projectasteria.data.satellite.OrbitalPropagator

data class SatelliteTrackerUiState(
    val satellites: List<SatelliteLiveState> = emptyList(),
    val visibleSatellites: List<SatelliteLiveState> = emptyList(),
    val selectedCategory: SatelliteCategory? = null,
    val selectedNoradId: Int? = null,
    val trackedNoradId: Int? = 25544,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
) {
    val selectedSatellite: SatelliteLiveState?
        get() = selectedNoradId?.let { id -> satellites.firstOrNull { it.noradId == id } }

    val highlightedSatellite: SatelliteLiveState?
        get() = selectedSatellite
            ?: trackedNoradId?.let { id -> visibleSatellites.firstOrNull { it.noradId == id } }
            ?: visibleSatellites.firstOrNull()
}

class SatelliteTrackerViewModel(
    private val repository: SatelliteRepository,
    private val enableTicker: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow(SatelliteTrackerUiState())
    val uiState: StateFlow<SatelliteTrackerUiState> = _uiState.asStateFlow()

    private var cachedElements: List<SatelliteElementEntity> = emptyList()
    private var latestIssPosition: IssPosition? = null
    private var issUpdateIntervalMs: Long = IssUpdateInterval.FIVE_SEC.intervalMs
    private var isScreenActive = true

    init {
        observeElements()
        if (enableTicker) {
            startPropagationTicker()
        }
        syncInitialData()
    }

    private fun observeElements() {
        viewModelScope.launch {
            repository.elements.collect { items ->
                cachedElements = items
                recomputePositions()
            }
        }
    }

    private fun syncInitialData() {
        viewModelScope.launch {
            repository.ensureSeeded()
            refresh(force = false)
        }
    }

    private fun startPropagationTicker() {
        viewModelScope.launch {
            while (isActive) {
                if (isScreenActive && cachedElements.isNotEmpty()) {
                    recomputePositions()
                }
                delay(1_000L)
            }
        }
    }

    fun setActive(active: Boolean) {
        isScreenActive = active
        if (active && cachedElements.isNotEmpty()) {
            recomputePositions()
        }
    }

    fun updateLiveIssPosition(position: IssPosition?) {
        latestIssPosition = position
        if (cachedElements.isNotEmpty()) {
            recomputePositions()
        }
    }

    fun setIssUpdateIntervalMs(intervalMs: Long) {
        issUpdateIntervalMs = intervalMs
    }

    fun selectCategory(category: SatelliteCategory?) {
        _uiState.update { current ->
            val filtered = filterByCategory(current.satellites, category)
            current.copy(
                selectedCategory = category,
                visibleSatellites = filtered
            )
        }
    }

    fun selectSatellite(noradId: Int) {
        _uiState.update { it.copy(selectedNoradId = noradId) }
    }

    fun dismissDetail() {
        _uiState.update { it.copy(selectedNoradId = null) }
    }

    fun toggleTracking(noradId: Int, dismissDetailOnStart: Boolean = false) {
        _uiState.update { current ->
            val next = if (current.trackedNoradId == noradId) null else noradId
            current.copy(
                trackedNoradId = next,
                selectedNoradId = if (next != null && dismissDetailOnStart) null else current.selectedNoradId
            )
        }
    }

    fun focusSatellite(noradId: Int) {
        _uiState.update { it.copy(trackedNoradId = noradId) }
    }

    fun clearTracking() {
        _uiState.update { current ->
            if (current.trackedNoradId == null) current else current.copy(trackedNoradId = null)
        }
    }

    fun refresh(force: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            try {
                repository.refreshIfStale(force = force)
                _uiState.update { it.copy(isRefreshing = false, errorMessage = null) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        errorMessage = e.localizedMessage ?: "Failed to refresh orbital data"
                    )
                }
            }
        }
    }

    private fun recomputePositions() {
        val elements = cachedElements
        if (elements.isEmpty()) return
        val now = System.currentTimeMillis()
        val liveIss = latestIssPosition
        val propagated = elements.map { element ->
            val base = OrbitalPropagator.propagate(element, now)
            if (element.noradId == 25544 && liveIss != null && kotlin.math.abs(now - (liveIss.timestamp * 1000L)) <= (issUpdateIntervalMs + 15_000L)) {
                val latRad = Math.toRadians(liveIss.latitude)
                val lonRad = Math.toRadians(liveIss.longitude)
                val visR = OrbitalPropagator.visualRadius(liveIss.altitude)
                base.copy(
                    latitude = liveIss.latitude,
                    longitude = liveIss.longitude,
                    altitudeKm = liveIss.altitude,
                    velocityKms = liveIss.velocity / 3600.0,
                    glX = (kotlin.math.cos(latRad) * kotlin.math.cos(lonRad)).toFloat() * visR,
                    glY = kotlin.math.sin(latRad).toFloat() * visR,
                    glZ = (-kotlin.math.cos(latRad) * kotlin.math.sin(lonRad)).toFloat() * visR
                )
            } else {
                base
            }
        }
        _uiState.update { current ->
            current.copy(
                satellites = propagated,
                visibleSatellites = filterByCategory(propagated, current.selectedCategory)
            )
        }
    }

    private fun filterByCategory(
        items: List<SatelliteLiveState>,
        category: SatelliteCategory?
    ): List<SatelliteLiveState> =
        if (category == null) items else items.filter { it.category == category }

    class Factory(
        private val repository: SatelliteRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SatelliteTrackerViewModel(repository) as T
        }
    }
}
