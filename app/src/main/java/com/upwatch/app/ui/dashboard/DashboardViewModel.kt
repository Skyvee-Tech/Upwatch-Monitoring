package com.upwatch.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upwatch.app.core.live.LiveModeController
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.displayStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Filter chip dashboard (PRD §10.4-A): Semua / Down / Lambat (DEGRADED) / Up / Dijeda. */
enum class DashboardFilter { ALL, DOWN, SLOW, UP, PAUSED }

/** Ringkasan angka di atas daftar monitor. `averageResponseMs` null kalau belum ada respons tercatat. */
data class DashboardSummary(
    val total: Int,
    val up: Int,
    val down: Int,
    val averageResponseMs: Int?,
    // Check terbaru dari semua monitor visible (nggak ikut filter) buat "Terakhir dicek ... lalu".
    val lastCheckedAt: Long? = null,
)

/** Satu kartu monitor di dashboard: status tampilan + sparkline 30 check terakhir + uptime 24 jam. */
data class DashboardMonitorItem(
    val monitor: Monitor,
    val displayStatus: MonitorDisplayStatus,
    val sparkline: List<CheckResult>,
    val uptime24hPercent: Double?,
)

/** State layar dashboard; Loading/Empty/Error/Content saling eksklusif (FR-15). */
sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data object Empty : DashboardUiState
    data class Error(val message: String?) : DashboardUiState
    data class Content(
        val summary: DashboardSummary,
        val monitors: List<DashboardMonitorItem>,
        val activeFilter: DashboardFilter,
        val isRefreshing: Boolean = false,
    ) : DashboardUiState
}

/** Data monitor yang lagi menunggu snackbar undo sebelum dihapus permanen. */
data class PendingDeletion(
    val monitorId: Long,
    val monitorName: String,
)

/**
 * ViewModel dashboard (MVVM): ngumpulin data dari MonitorRepository dan nyediain state siap tampil.
 * UI cuma baca `uiState`/`pendingDeletion` dan manggil aksi di bawah; nggak ada logika DB di composable.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: MonitorRepository,
    liveModeController: LiveModeController,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private data class MonitorDetails(
        val sparkline: List<CheckResult>,
        val uptime24hPercent: Double?,
    )

    /** Indikator LIVE di top bar; true saat loop Live mode benar-benar berjalan (foreground + aktif). */
    val isLive: StateFlow<Boolean> = liveModeController.isLive

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _pendingDeletion = MutableStateFlow<PendingDeletion?>(null)
    val pendingDeletion: StateFlow<PendingDeletion?> = _pendingDeletion.asStateFlow()

    // null = DataStore belum terbaca; UI nunggu dulu sebelum memutuskan dialog penjelasan izin.
    private val _onboardingDone = MutableStateFlow<Boolean?>(null)
    val onboardingDone: StateFlow<Boolean?> = _onboardingDone.asStateFlow()

    private var monitors: List<Monitor> = emptyList()
    private val details = mutableMapOf<Long, MonitorDetails>()
    private var activeFilter: DashboardFilter = DashboardFilter.ALL
    private var isRefreshing: Boolean = false
    private var pendingDeleteId: Long? = null
    private var pendingDeleteJob: Job? = null
    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                settingsStore.settings.collect { settings ->
                    _onboardingDone.value = settings.onboardingDone
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Gagal baca setting cukup bikin dialog izin nggak muncul otomatis.
            }
        }
        viewModelScope.launch {
            try {
                // collectLatest: tiap tabel monitor berubah (Room Flow), data turunan dihitung ulang.
                repository.observeMonitors().collectLatest { latest ->
                    loadDashboard(latest)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = DashboardUiState.Error(e.message)
            }
        }
    }

    /** Tandai dialog penjelasan izin sudah tampil sekali (PRD §6 onboardingDone). */
    fun markOnboardingDone() {
        viewModelScope.launch {
            try {
                settingsStore.setOnboardingDone(true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Gagal simpan cukup dicoba lagi saat dashboard dibuka berikutnya.
            }
        }
    }

    private suspend fun loadDashboard(latest: List<Monitor>) {
        val cutoff = System.currentTimeMillis() - UPTIME_WINDOW_MS
        // Query per monitor dijalankan berurutan; jumlah monitor dibatasi 50 jadi masih ringan.
        val freshDetails = latest.associate { monitor ->
            monitor.id to MonitorDetails(
                // recentChecks urut terbaru -> terbaru dulu; dibalik supaya grafik kiri ke kanan.
                sparkline = repository.recentChecks(monitor.id, SPARKLINE_POINT_COUNT).reversed(),
                uptime24hPercent = repository.uptimePercent(monitor.id, cutoff),
            )
        }
        monitors = latest
        details.clear()
        details.putAll(freshDetails)
        rebuildState()
    }

    private fun rebuildState() {
        val hiddenId = pendingDeleteId
        val visible = if (hiddenId == null) monitors else monitors.filter { it.id != hiddenId }
        if (visible.isEmpty()) {
            _uiState.value = DashboardUiState.Empty
            return
        }

        val items = visible.map { monitor ->
            val detail = details[monitor.id]
            DashboardMonitorItem(
                monitor = monitor,
                displayStatus = monitor.displayStatus(),
                sparkline = detail?.sparkline.orEmpty(),
                uptime24hPercent = detail?.uptime24hPercent,
            )
        }
        val responseTimes = items.mapNotNull { it.monitor.lastResponseTimeMs }
        val summary = DashboardSummary(
            total = items.size,
            up = items.count { it.displayStatus == MonitorDisplayStatus.UP },
            down = items.count { it.displayStatus == MonitorDisplayStatus.DOWN },
            averageResponseMs = responseTimes.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            lastCheckedAt = items.mapNotNull { it.monitor.lastCheckedAt }.maxOrNull(),
        )
        _uiState.value = DashboardUiState.Content(
            summary = summary,
            monitors = items.filter { matchesFilter(it.displayStatus, activeFilter) },
            activeFilter = activeFilter,
            isRefreshing = isRefreshing,
        )
    }

    private fun matchesFilter(status: MonitorDisplayStatus, filter: DashboardFilter): Boolean = when (filter) {
        DashboardFilter.ALL -> true
        DashboardFilter.DOWN -> status == MonitorDisplayStatus.DOWN
        DashboardFilter.SLOW -> status == MonitorDisplayStatus.DEGRADED
        DashboardFilter.UP -> status == MonitorDisplayStatus.UP
        DashboardFilter.PAUSED -> status == MonitorDisplayStatus.PAUSED
    }

    /** Ganti filter chip; daftar langsung disaring ulang tanpa query DB lagi. */
    fun setFilter(filter: DashboardFilter) {
        activeFilter = filter
        if (monitors.isNotEmpty()) rebuildState()
    }

    /** Pull-to-refresh: cek semua monitor aktif (bukan paused / yang lagi menunggu dihapus). */
    fun refreshAll() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            updateRefreshing(true)
            try {
                val targetIds = monitors
                    .filter { it.isActive && it.id != pendingDeleteId }
                    .map { it.id }
                val semaphore = Semaphore(MAX_CONCURRENT_CHECKS)
                coroutineScope {
                    targetIds.map { id ->
                        async {
                            // Batasi 4 check paralel supaya nggak membanjiri jaringan/DB.
                            semaphore.withPermit { repository.checkMonitor(id) }
                        }
                    }.awaitAll()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = DashboardUiState.Error(e.message)
            } finally {
                refreshJob = null
                updateRefreshing(false)
            }
        }
    }

    private fun updateRefreshing(value: Boolean) {
        isRefreshing = value
        val current = _uiState.value
        if (current is DashboardUiState.Content) {
            _uiState.value = current.copy(isRefreshing = value)
        }
    }

    fun pauseMonitor(monitorId: Long) {
        setMonitorActive(monitorId, isActive = false)
    }

    fun resumeMonitor(monitorId: Long) {
        setMonitorActive(monitorId, isActive = true)
    }

    private fun setMonitorActive(monitorId: Long, isActive: Boolean) {
        viewModelScope.launch {
            try {
                repository.setMonitorActive(monitorId, isActive)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = DashboardUiState.Error(e.message)
            }
        }
    }

    /** Sembunyikan monitor langsung; penghapusan permanen ditunda UNDO_TIMEOUT_MS biar bisa di-undo. */
    fun deleteMonitor(monitorId: Long) {
        if (monitorId == pendingDeleteId) return
        val target = monitors.firstOrNull { it.id == monitorId } ?: return

        // Kalau ada penghapusan lain yang belum di-undo, selesaikan dulu supaya cuma satu undo aktif.
        finalizePreviousPendingDelete()

        pendingDeleteId = monitorId
        _pendingDeletion.value = PendingDeletion(monitorId = monitorId, monitorName = target.name)
        rebuildState()

        pendingDeleteJob = viewModelScope.launch {
            delay(UNDO_TIMEOUT_MS)
            commitPendingDelete(monitorId)
        }
    }

    /** Batalkan penghapusan yang lagi menunggu; monitor & riwayatnya tetap utuh di DB. */
    fun undoDelete() {
        val job = pendingDeleteJob ?: return
        job.cancel()
        pendingDeleteJob = null
        pendingDeleteId = null
        _pendingDeletion.value = null
        rebuildState()
    }

    private fun finalizePreviousPendingDelete() {
        val oldId = pendingDeleteId ?: return
        pendingDeleteJob?.cancel()
        pendingDeleteJob = null
        pendingDeleteId = null
        _pendingDeletion.value = null
        // Buang dari snapshot lokal dulu supaya monitor lama nggak sempat muncul lagi.
        monitors = monitors.filterNot { it.id == oldId }
        details.remove(oldId)
        viewModelScope.launch {
            try {
                repository.deleteMonitor(oldId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Monitor lama mungkin sudah kehapus dari sumber lain; abaikan.
            }
        }
    }

    private suspend fun commitPendingDelete(monitorId: Long) {
        if (pendingDeleteId != monitorId) return
        pendingDeleteJob = null
        try {
            repository.deleteMonitor(monitorId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            pendingDeleteId = null
            _pendingDeletion.value = null
            _uiState.value = DashboardUiState.Error(e.message)
            return
        }
        monitors = monitors.filterNot { it.id == monitorId }
        details.remove(monitorId)
        pendingDeleteId = null
        _pendingDeletion.value = null
        rebuildState()
    }

    companion object {
        const val SPARKLINE_POINT_COUNT = 30
        const val UNDO_TIMEOUT_MS = 5_000L
        const val MAX_CONCURRENT_CHECKS = 4
        private const val UPTIME_WINDOW_MS = 24L * 60L * 60L * 1_000L
    }
}
