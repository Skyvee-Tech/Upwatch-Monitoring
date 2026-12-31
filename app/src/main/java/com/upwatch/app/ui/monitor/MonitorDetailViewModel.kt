package com.upwatch.app.ui.monitor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upwatch.app.data.repository.CheckRunResult
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.ResponseStats
import com.upwatch.app.domain.model.SeriesBucket
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State layar Detail monitor (PRD §10.4-C); semua agregat mengikuti [range] yang aktif. */
data class MonitorDetailUiState(
    val isLoading: Boolean = true,
    val monitor: Monitor? = null,
    val range: MonitorRange = MonitorRange.HOURS_24,
    val series: List<SeriesBucket> = emptyList(),
    val uptimePercent: Double? = null,
    val stats: ResponseStats? = null,
    val incidents: List<Incident> = emptyList(),
    val recentChecks: List<CheckResult> = emptyList(),
    val isChecking: Boolean = false,
    val checkCompletedCount: Int = 0,
    val offlineSkippedCount: Int = 0,
    val notFound: Boolean = false,
    val deleted: Boolean = false,
)

/**
 * ViewModel Detail monitor: memuat monitor + agregat rentang terpilih, "Cek sekarang",
 * jeda/lanjut, ubah (lewat navigasi), dan hapus. Rentang disimpan di SavedStateHandle.
 */
@HiltViewModel
class MonitorDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: MonitorRepository,
) : ViewModel() {

    private val monitorId: Long = savedStateHandle.get<Long>(KEY_MONITOR_ID) ?: -1L
    private val _uiState = MutableStateFlow(MonitorDetailUiState(range = readRange()))
    val uiState: StateFlow<MonitorDetailUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        loadJob = viewModelScope.launch { loadAll() }
    }

    fun setRange(range: MonitorRange) {
        if (range == _uiState.value.range) return
        savedStateHandle[KEY_RANGE] = range.name
        _uiState.update { it.copy(range = range) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch { loadAll() }
    }

    fun checkNow() {
        val current = _uiState.value
        // Monitor dijeda nggak perlu dicek manual; tombolnya juga disabled di UI.
        if (current.isChecking || current.monitor == null || current.deleted || !current.monitor.isActive) {
            return
        }
        _uiState.update { it.copy(isChecking = true) }
        viewModelScope.launch {
            val result = try {
                repository.checkMonitor(monitorId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Gagal jaringan sudah tercatat sebagai CheckResult gagal oleh CheckRunner.
                null
            }
            _uiState.update {
                when (result) {
                    is CheckRunResult.Completed, null -> it.copy(
                        isChecking = false,
                        checkCompletedCount = it.checkCompletedCount + 1,
                    )
                    CheckRunResult.SkippedOffline -> it.copy(
                        isChecking = false,
                        offlineSkippedCount = it.offlineSkippedCount + 1,
                    )
                    CheckRunResult.SkippedPaused, CheckRunResult.MonitorDeleted ->
                        it.copy(isChecking = false)
                }
            }
            loadAll()
        }
    }

    /** Muat ulang data diam-diam, mis. saat kembali dari form Ubah atau app kembali ke depan. */
    fun refresh() {
        if (_uiState.value.isLoading) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch { loadAll() }
    }

    fun toggleActive() {
        val monitor = _uiState.value.monitor ?: return
        viewModelScope.launch {
            repository.setMonitorActive(monitorId, !monitor.isActive)
            loadAll()
        }
    }

    fun delete() {
        if (_uiState.value.deleted) return
        viewModelScope.launch {
            repository.deleteMonitor(monitorId)
            _uiState.update { it.copy(deleted = true) }
        }
    }

    private suspend fun loadAll() {
        val monitor = repository.getMonitor(monitorId)
        if (monitor == null) {
            _uiState.update { it.copy(isLoading = false, monitor = null, notFound = true) }
            return
        }
        val range = _uiState.value.range
        val now = System.currentTimeMillis()
        val since = range.sinceMillis(now)
        val series = repository.series(monitorId, since, range.bucketCount, now)
        val uptime = repository.uptimePercent(monitorId, since)
        val stats = repository.responseStats(monitorId, since)
        val incidents = repository.incidents(monitorId)
        val recent = repository.recentChecks(monitorId, MonitorRepository.DEFAULT_RECENT_LIMIT)
        _uiState.update {
            it.copy(
                isLoading = false,
                monitor = monitor,
                notFound = false,
                series = series,
                uptimePercent = uptime,
                stats = stats,
                incidents = incidents,
                recentChecks = recent,
            )
        }
    }

    private fun readRange(): MonitorRange {
        val name = savedStateHandle.get<String>(KEY_RANGE) ?: return MonitorRange.HOURS_24
        return MonitorRange.entries.firstOrNull { it.name == name } ?: MonitorRange.HOURS_24
    }

    private companion object {
        const val KEY_MONITOR_ID = "monitorId"
        const val KEY_RANGE = "range"
    }
}
