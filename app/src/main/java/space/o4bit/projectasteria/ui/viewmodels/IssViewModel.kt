package space.o4bit.projectasteria.ui.viewmodels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import space.o4bit.projectasteria.data.model.iss.IssPosition
import space.o4bit.projectasteria.data.repository.IssRepository
enum class IssUpdateInterval(val label: String, val intervalMs: Long) {
    TWO_SEC("2 sec", 2_000L),
    FIVE_SEC("5 sec", 5_000L),
    TEN_SEC("10 sec", 10_000L),
    THIRTY_SEC("30 sec", 30_000L),
    ONE_MIN("1 min", 60_000L)
}
data class IssUiState(
    val location: IssPosition? = null,
    val isLive: Boolean = false,
    val lastUpdateTime: Long = 0L,
    val errorMessage: String? = null,
    val orbitTrail: List<IssPosition> = emptyList(),
    val updateInterval: IssUpdateInterval = IssUpdateInterval.FIVE_SEC
)
private const val MAX_TRAIL = 60
class IssViewModel(
    private val repository: IssRepository = IssRepository()
) : ViewModel() {
    private val _ticker = MutableStateFlow(0)
    private val _intervalFlow = MutableStateFlow(IssUpdateInterval.FIVE_SEC)
    private val _isActiveFlow = MutableStateFlow(true)
    val updateInterval: StateFlow<IssUpdateInterval> = _intervalFlow
    private var lastLocation: IssPosition? = null
    private var lastSuccessfulTime = 0L
    private val trail = ArrayDeque<IssPosition>(MAX_TRAIL)

    fun refresh() {
        _ticker.update { it + 1 }
    }
    fun setUpdateInterval(interval: IssUpdateInterval) {
        _intervalFlow.update { interval }
        _ticker.update { it + 1 }
    }
    fun setActive(active: Boolean) {
        _isActiveFlow.update { active }
    }
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<IssUiState> = combine(_intervalFlow, _ticker, _isActiveFlow) { interval, _, isActive ->
        interval to isActive
    }.flatMapLatest { (interval, active) ->
        flow {
            if (!active) {
                emit(IssUiState(
                    location = lastLocation,
                    isLive = lastLocation != null,
                    lastUpdateTime = lastSuccessfulTime,
                    errorMessage = null,
                    orbitTrail = trail.toList(),
                    updateInterval = interval
                ))
                return@flow
            }
            var backoffDelay = interval.intervalMs
            val maxDelay = 60_000L
            emit(IssUiState(
                location = lastLocation,
                isLive = false,
                lastUpdateTime = lastSuccessfulTime,
                errorMessage = null,
                orbitTrail = trail.toList(),
                updateInterval = interval
            ))
            while (currentCoroutineContext().isActive) {
                try {
                    val location = repository.getIssPosition()
                    lastSuccessfulTime = System.currentTimeMillis()
                    if (hasMeaningfulChange(lastLocation, location)) {
                        trail.addFirst(location)
                        if (trail.size > MAX_TRAIL) trail.removeLast()
                        lastLocation = location
                    }
                    emit(IssUiState(
                        location = location,
                        isLive = true,
                        lastUpdateTime = lastSuccessfulTime,
                        errorMessage = null,
                        orbitTrail = trail.toList(),
                        updateInterval = interval
                    ))
                    backoffDelay = interval.intervalMs
                } catch (e: Exception) {
                    emit(IssUiState(
                        location = lastLocation,
                        isLive = false,
                        lastUpdateTime = lastSuccessfulTime,
                        errorMessage = "Signal lost. Retrying in ${backoffDelay / 1000}s...",
                        orbitTrail = trail.toList(),
                        updateInterval = interval
                    ))
                    backoffDelay = (backoffDelay * 2).coerceAtMost(maxDelay)
                }
                delay(backoffDelay)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = IssUiState()
    )
    private fun hasMeaningfulChange(old: IssPosition?, new: IssPosition): Boolean {
        if (old == null) return true
        val latDiff = Math.abs(old.latitude - new.latitude)
        val lonDiff = Math.abs(old.longitude - new.longitude)
        return latDiff > 0.001 || lonDiff > 0.001
    }
}