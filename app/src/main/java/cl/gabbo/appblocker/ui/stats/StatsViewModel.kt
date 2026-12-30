package cl.gabbo.appblocker.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.gabbo.appblocker.data.AppUsage
import cl.gabbo.appblocker.data.BlockDayCount
import cl.gabbo.appblocker.data.BlockReasonCount
import cl.gabbo.appblocker.data.DayUsage
import cl.gabbo.appblocker.data.StatsAggregator
import cl.gabbo.appblocker.data.StatsRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class StatsData(
    val todaySeconds: Long,
    val weekUsage: List<DayUsage>,
    val topApps: List<AppUsage>,
    val weekBlockCount: Int,
    val blockDays: List<BlockDayCount>,
    val blockReasons: List<BlockReasonCount>,
)

sealed interface StatsUiState {
    data object Loading : StatsUiState
    data class Success(val data: StatsData) : StatsUiState
    data class Error(val message: String?) : StatsUiState
}

class StatsViewModel(
    statsRepository: StatsRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val statsData: Flow<StatsData> = combine(
        statsRepository.observeTodayTotalSeconds(),
        statsRepository.observeWeekUsage(),
        statsRepository.observeTopApps(),
        statsRepository.observeBlockEvents(),
    ) { todaySeconds, weekUsage, topApps, events ->
        StatsData(
            todaySeconds = todaySeconds,
            weekUsage = weekUsage,
            topApps = topApps,
            weekBlockCount = events.size,
            blockDays = StatsAggregator.blockDayCounts(
                today = LocalDate.now(clock),
                events = events,
                zone = clock.zone,
            ),
            blockReasons = StatsAggregator.blockReasonCounts(events),
        )
    }

    val uiState: StateFlow<StatsUiState> = statsData
        .map<StatsData, StatsUiState> { StatsUiState.Success(it) }
        .catch { error -> emit(StatsUiState.Error(error.message)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StatsUiState.Loading,
        )
}
