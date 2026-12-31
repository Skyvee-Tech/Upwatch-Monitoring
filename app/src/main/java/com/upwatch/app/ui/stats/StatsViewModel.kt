package com.upwatch.app.ui.stats

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.StatsCalculator
import com.upwatch.app.domain.logic.StatsData
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** State layar Statistik (PRD 10.4-D). */
sealed interface StatsUiState {
    data object Loading : StatsUiState
    data object Empty : StatsUiState
    data class Error(val message: String?) : StatsUiState
    data class Content(
        val range: MonitorRange,
        val data: StatsData,
    ) : StatsUiState
}

/**
 * ViewModel Statistik: memuat seluruh monitor + agregat rentang terpilih (24J/7H/30H).
 * Heatmap selalu memakai 30 hari; pilihan rentang disimpan di [SavedStateHandle].
 */
@HiltViewModel
class StatsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: MonitorRepository,
) : ViewModel() {

    private var selectedRange: MonitorRange = readSavedRange()
    private val _uiState = MutableStateFlow<StatsUiState>(StatsUiState.Loading)
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        loadJob = viewModelScope.launch { load(selectedRange) }
    }

    /** Hanya rentang Statistik yang valid; 1J diabaikan diam-diam (PRD hanya 24J/7H/30H). */
    fun setRange(range: MonitorRange) {
        if (range !in ALLOWED_RANGES) return
        selectedRange = range
        savedStateHandle[KEY_RANGE] = range.name
        reload()
    }

    /**
     * Muat ulang data tanpa menyentuh Loading selama masih ada konten, supaya tidak berkedip
     * saat kembali dari background atau keluar dari layar lain. Dari Error, tampilkan Loading.
     */
    fun refresh() {
        if (_uiState.value is StatsUiState.Error) {
            _uiState.value = StatsUiState.Loading
        }
        reload()
    }

    private fun reload() {
        // Batalkan pemuatan lama supaya hasil rentang lama tidak menimpa pilihan terbaru.
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load(selectedRange) }
    }

    private suspend fun load(range: MonitorRange) {
        try {
            val monitors = repository.observeMonitors().first()
            if (monitors.isEmpty()) {
                _uiState.value = StatsUiState.Empty
                return
            }
            val now = System.currentTimeMillis()
            val checks = repository.checksSince(range.sinceMillis(now))
            val incidents = repository.allIncidents(range.sinceMillis(now))
            val heatmapFailures = repository.failuresByWeekdayHour(MonitorRange.DAYS_30.sinceMillis(now))
            val data = StatsCalculator.build(
                monitors = monitors,
                checksByMonitor = checks,
                incidents = incidents,
                range = range,
                nowMillis = now,
                heatmapFailures = heatmapFailures,
            )
            _uiState.value = StatsUiState.Content(range = range, data = data)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.value = StatsUiState.Error(e.message)
        }
    }

    private fun readSavedRange(): MonitorRange {
        val saved = savedStateHandle.get<String>(KEY_RANGE)
        return saved?.let { name ->
            MonitorRange.entries.firstOrNull { it.name == name && it in ALLOWED_RANGES }
        } ?: MonitorRange.HOURS_24
    }

    private companion object {
        const val KEY_RANGE = "range"
        val ALLOWED_RANGES = listOf(
            MonitorRange.HOURS_24,
            MonitorRange.DAYS_7,
            MonitorRange.DAYS_30,
        )
    }
}
