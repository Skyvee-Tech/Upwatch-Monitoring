package com.upwatch.app.ui.v2

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.AlertGrouping
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.StatsCalculator
import com.upwatch.app.domain.logic.StatsData
import com.upwatch.app.domain.logic.UptimeCalculator
import com.upwatch.app.domain.model.AlertEvent
import com.upwatch.app.domain.model.AlertType
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Group
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.displayStatus
import com.upwatch.app.domain.model.WeekdayHourFailures
import com.upwatch.app.ui.v2.kit.errorLabel
import com.upwatch.app.ui.v2.kit.relativeText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal const val DAY_MS = 24L * 60L * 60L * 1_000L

/** Jalankan check untuk banyak monitor dengan batas 4 paralel supaya jaringan & DB tidak dibanjiri. */
internal suspend fun checkMonitorsConcurrently(
    repository: MonitorRepository,
    ids: List<Long>,
    concurrency: Int = 4,
) {
    if (ids.isEmpty()) return
    val semaphore = Semaphore(concurrency)
    coroutineScope {
        ids.map { id ->
            async {
                semaphore.withPermit {
                    try {
                        repository.checkMonitor(id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Satu monitor gagal dicek tidak boleh menghentikan monitor lain.
                    }
                }
            }
        }.awaitAll()
    }
}

// ---------------------------------------------------------------------------
// Root (badge notifikasi)
// ---------------------------------------------------------------------------

@HiltViewModel
class V2RootViewModel @Inject constructor(
    repository: MonitorRepository,
    liveModeController: com.upwatch.app.core.live.LiveModeController,
    private val updateManager: UpdateManager,
) : ViewModel() {
    val unreadCount: StateFlow<Int> = repository.observeUnreadAlertCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val isLive: StateFlow<Boolean> = liveModeController.isLive

    val updateState: StateFlow<UpdateUiState> = updateManager.state
    val updateDownloadState: StateFlow<UpdateDownloadState> = updateManager.downloadState
    val updatePromptVisible: StateFlow<Boolean> = updateManager.promptVisible

    init {
        // Cek tiap aplikasi dibuka supaya popup update muncul lagi setelah aplikasi ditutup.
        updateManager.check()
    }

    fun dismissUpdatePrompt() = updateManager.dismissPrompt()
    fun downloadUpdate() = updateManager.startDownload()
    fun cancelUpdateDownload() = updateManager.cancelDownload()
    fun installUpdate(context: android.content.Context): InstallOutcome = updateManager.install(context)
}

// ---------------------------------------------------------------------------
// Home
// ---------------------------------------------------------------------------

enum class HomeFilter(val label: String) {
    ALL("Semua"),
    PROBLEM("Bermasalah"),
    UP("Normal"),
    ;
}

enum class DayBar { UP, SLOW, DOWN, PAUSED, NONE }

data class HomeExtras(
    val uptime24h: Double?,
    val bars: List<DayBar>,
    val lastErrorName: String?,
)

data class HomeMonitorItem(
    val monitor: Monitor,
    val status: MonitorDisplayStatus,
    val uptime24h: Double?,
    val bars: List<DayBar>,
    val lastErrorName: String? = null,
)

data class HomeBanner(
    val monitorId: Long,
    val count: Int,
    val body: String,
)

data class V2HomeUiState(
    val isLoading: Boolean = true,
    val items: List<HomeMonitorItem> = emptyList(),
    val filter: HomeFilter = HomeFilter.ALL,
    val updatedAt: Long? = null,
    val isChecking: Boolean = false,
) {
    val total: Int get() = items.size
    val upCount: Int get() = items.count { it.status == MonitorDisplayStatus.UP }
    val downCount: Int get() = items.count { it.status == MonitorDisplayStatus.DOWN }
    val slowCount: Int get() = items.count { it.status == MonitorDisplayStatus.DEGRADED }
    val pausedCount: Int get() = items.count { it.status == MonitorDisplayStatus.PAUSED }
    val problemCount: Int get() = downCount + slowCount
    val averageMs: Int?
        get() = items.mapNotNull { it.monitor.takeIf { m -> m.displayStatus() != MonitorDisplayStatus.PAUSED && m.displayStatus() != MonitorDisplayStatus.DOWN }?.lastResponseTimeMs }
            .takeIf { it.isNotEmpty() }?.average()?.roundToInt()
    val visibleItems: List<HomeMonitorItem>
        get() = when (filter) {
            HomeFilter.ALL -> items
            HomeFilter.PROBLEM -> items.filter { it.status == MonitorDisplayStatus.DOWN || it.status == MonitorDisplayStatus.DEGRADED }
            HomeFilter.UP -> items.filter { it.status == MonitorDisplayStatus.UP }
        }
    /** Persentase sehat = monitor normal dibagi monitor aktif (bukan dijeda); null bila belum ada. */
    val healthPercent: Int?
        get() {
            val active = total - pausedCount
            return if (active <= 0) null else (upCount * 100.0 / active).roundToInt()
        }
}

private fun buildDayBars(checks: List<CheckResult>, slowThresholdMs: Int, isActive: Boolean, now: Long): List<DayBar> {
    if (!isActive) return List(7) { DayBar.PAUSED }
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val byDay = checks.groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
    return (6 downTo 0).map { offset ->
        val dayChecks = byDay[today.minusDays(offset.toLong())].orEmpty()
        when {
            dayChecks.isEmpty() -> DayBar.NONE
            dayChecks.any { !it.isSuccess } -> DayBar.DOWN
            dayChecks.any { (it.responseTimeMs ?: 0) > slowThresholdMs } -> DayBar.SLOW
            else -> DayBar.UP
        }
    }
}

internal suspend fun loadHomeExtras(
    repository: MonitorRepository,
    monitors: List<Monitor>,
    now: Long = System.currentTimeMillis(),
): Map<Long, HomeExtras> {
    val checks7d = try {
        repository.checksSince(now - 7 * DAY_MS)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyMap()
    }
    val cutoff24 = now - DAY_MS
    return monitors.associate { monitor ->
        val checks = checks7d[monitor.id].orEmpty()
        val last24 = checks.filter { it.timestamp >= cutoff24 }
        val lastError = checks.filter { !it.isSuccess }.maxByOrNull { it.timestamp }?.errorType?.name
        monitor.id to HomeExtras(
            uptime24h = UptimeCalculator.uptimePercent(last24),
            bars = buildDayBars(checks, monitor.slowThresholdMs, monitor.isActive, now),
            lastErrorName = lastError,
        )
    }
}

@HiltViewModel
class V2HomeViewModel @Inject constructor(
    private val repository: MonitorRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(V2HomeUiState())
    val uiState: StateFlow<V2HomeUiState> = _uiState.asStateFlow()

    private var monitors: List<Monitor> = emptyList()
    private var extras: Map<Long, HomeExtras> = emptyMap()
    private var loadJob: Job? = null
    private var checkJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                repository.observeMonitors().collectLatest { latest ->
                    monitors = latest
                    loadJob?.cancel()
                    loadJob = launch {
                        val fresh = loadHomeExtras(repository, latest)
                        extras = fresh
                        rebuild()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    private fun rebuild() {
        val now = System.currentTimeMillis()
        val items = monitors.map { monitor ->
            val extra = extras[monitor.id]
            HomeMonitorItem(
                monitor = monitor,
                status = monitor.displayStatus(),
                uptime24h = extra?.uptime24h,
                bars = extra?.bars ?: List(7) { DayBar.NONE },
                lastErrorName = extra?.lastErrorName,
            )
        }
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            items = items,
            updatedAt = monitors.mapNotNull { it.lastCheckedAt }.maxOrNull(),
        )
    }

    fun setFilter(filter: HomeFilter) {
        _uiState.value = _uiState.value.copy(filter = filter)
    }

    fun checkAll() {
        if (checkJob?.isActive == true) return
        val ids = monitors.filter { it.isActive }.map { it.id }
        if (ids.isEmpty()) return
        checkJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isChecking = true)
            try {
                checkMonitorsConcurrently(repository, ids)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Kegagalan satu check sudah tercatat di hasil masing-masing monitor.
            } finally {
                checkJob = null
                _uiState.value = _uiState.value.copy(isChecking = false)
                rebuild()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                extras = loadHomeExtras(repository, monitors)
                rebuild()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
    }

    fun banner(now: Long): HomeBanner? {
        val state = _uiState.value
        val firstDown = state.items.firstOrNull { it.status == MonitorDisplayStatus.DOWN } ?: return null
        val relative = relativeText(firstDown.monitor.lastCheckedAt, now)
        val err = errorLabel(firstDown.lastErrorName).replaceFirstChar { it.lowercase() }
        return HomeBanner(
            monitorId = firstDown.monitor.id,
            count = state.downCount,
            body = "${firstDown.monitor.name} $err \u00b7 Terakhir dicek $relative",
        )
    }
}

// ---------------------------------------------------------------------------
// Grup
// ---------------------------------------------------------------------------

data class GroupCardItem(
    val group: Group,
    val monitorCount: Int,
    val downCount: Int,
    val slowCount: Int,
    val pausedCount: Int,
    val isPcGroup: Boolean = false,
    val usesDeviceUnit: Boolean = false,
) {
    val problemCount: Int get() = downCount + slowCount
    val statusText: String
        get() = when {
            problemCount > 0 -> "$problemCount bermasalah"
            pausedCount > 0 -> "$pausedCount dijeda"
            monitorCount == 0 -> "Belum ada monitor"
            else -> "Semua normal"
        }
    val statusKind: Int // 0 normal, 1 masalah, 2 dijeda
        get() = when {
            problemCount > 0 -> 1
            pausedCount > 0 -> 2
            else -> 0
        }
}

data class V2GroupsUiState(
    val isLoading: Boolean = true,
    val cards: List<GroupCardItem> = emptyList(),
    val totalMonitors: Int = 0,
    val problemMonitors: Int = 0,
    val isChecking: Boolean = false,
    val checkingGroupId: Long? = null,
)

@HiltViewModel
class V2GroupsViewModel @Inject constructor(
    private val repository: MonitorRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(V2GroupsUiState())
    val uiState: StateFlow<V2GroupsUiState> = _uiState.asStateFlow()
    private var monitors: List<Monitor> = emptyList()
    private var checkJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                combine(repository.observeGroups(), repository.observeMonitors()) { groups, list -> groups to list }
                    .collectLatest { (groups, list) ->
                        monitors = list
                        val cards = groups.map { group ->
                            val members = list.filter { it.groupId == group.id }
                            val kinds = members.map { it.deviceKind }
                            val nameLower = group.name.lowercase()
                            val pc = (members.isNotEmpty() && kinds.all { it == com.upwatch.app.domain.model.DeviceKind.HOME_DEVICE }) ||
                                "pc" in nameLower || "laptop" in nameLower
                            val networkDevices = members.isNotEmpty() && kinds.all { it == com.upwatch.app.domain.model.DeviceKind.ROUTER_NETWORK }
                            GroupCardItem(
                                group = group,
                                monitorCount = members.size,
                                downCount = members.count { it.displayStatus() == MonitorDisplayStatus.DOWN },
                                slowCount = members.count { it.displayStatus() == MonitorDisplayStatus.DEGRADED },
                                pausedCount = members.count { it.displayStatus() == MonitorDisplayStatus.PAUSED },
                                isPcGroup = pc,
                                usesDeviceUnit = pc || networkDevices || "jaringan" in nameLower || "router" in nameLower,
                            )
                        }
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            cards = cards,
                            totalMonitors = list.size,
                            problemMonitors = list.count {
                                val s = it.displayStatus()
                                s == MonitorDisplayStatus.DOWN || s == MonitorDisplayStatus.DEGRADED
                            },
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun addGroup(name: String, iconKey: String, onDone: (Long) -> Unit = {}) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            try {
                val id = repository.addGroup(clean, iconKey)
                onDone(id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
    }

    fun checkAll() {
        runCheck(ids = monitors.filter { it.isActive }.map { it.id }, groupId = null)
    }

    fun checkGroup(groupId: Long) {
        runCheck(
            ids = monitors.filter { it.isActive && it.groupId == groupId }.map { it.id },
            groupId = groupId,
        )
    }

    private fun runCheck(ids: List<Long>, groupId: Long?) {
        if (checkJob?.isActive == true || ids.isEmpty()) return
        checkJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isChecking = true, checkingGroupId = groupId)
            try {
                checkMonitorsConcurrently(repository, ids)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            } finally {
                checkJob = null
                _uiState.value = _uiState.value.copy(isChecking = false, checkingGroupId = null)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Detail Grup
// ---------------------------------------------------------------------------

data class V2GroupDetailUiState(
    val isLoading: Boolean = true,
    val group: Group? = null,
    val items: List<HomeMonitorItem> = emptyList(),
    val isChecking: Boolean = false,
    val deleted: Boolean = false,
    val notFound: Boolean = false,
) {
    val subtitle: String
        get() {
            return when {
                isPcGroup -> "${items.size} Perangkat \u00b7 LAN & Wake-on-LAN"
                isNetworkGroup -> "${items.size} Perangkat \u00b7 TCP & Port"
                else -> "${items.size} Monitor"
            }
        }
    val pausedCount: Int get() = items.count { it.status == MonitorDisplayStatus.PAUSED }
    val normalCount: Int get() = items.count { it.status == MonitorDisplayStatus.UP }
    val slowCount: Int get() = items.count { it.status == MonitorDisplayStatus.DEGRADED }
    val downCount: Int get() = items.count { it.status == MonitorDisplayStatus.DOWN }
    val isPcGroup: Boolean
        get() {
            val nameLower = group?.name?.lowercase().orEmpty()
            return (items.isNotEmpty() && items.all { it.monitor.deviceKind == com.upwatch.app.domain.model.DeviceKind.HOME_DEVICE }) ||
                "pc" in nameLower || "laptop" in nameLower
        }
    val isNetworkGroup: Boolean
        get() {
            val nameLower = group?.name?.lowercase().orEmpty()
            return (items.isNotEmpty() && items.all { it.monitor.deviceKind == com.upwatch.app.domain.model.DeviceKind.ROUTER_NETWORK }) ||
                "jaringan" in nameLower || "router" in nameLower
        }
    /** Rata-rata respons terakhir monitor yang sedang terukur (bukan down/dijeda); null bila belum ada. */
    val averageResponseMs: Int?
        get() = items.mapNotNull { it.monitor.lastResponseTimeMs }
            .takeIf { it.isNotEmpty() }?.average()?.roundToInt()
}

internal fun protocolSummary(monitors: List<Monitor>): String {
    val hasHttp = monitors.any { it.type == com.upwatch.app.domain.model.MonitorType.HTTP }
    val hasTcp = monitors.any { it.type == com.upwatch.app.domain.model.MonitorType.TCP }
    val hasHttps = monitors.any { it.isHttps }
    val onlyHome = monitors.isNotEmpty() && monitors.all {
        it.type == com.upwatch.app.domain.model.MonitorType.TCP &&
            it.deviceKind == com.upwatch.app.domain.model.DeviceKind.HOME_DEVICE
    }
    return when {
        monitors.isEmpty() -> ""
        onlyHome -> "LAN & Wake-on-LAN"
        hasHttp && hasTcp -> "TCP & HTTP"
        hasHttp && hasHttps -> "HTTP & HTTPS"
        hasHttp -> "HTTP"
        else -> "TCP"
    }
}

@HiltViewModel
class V2GroupDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MonitorRepository,
) : ViewModel() {

    private val groupId: Long = savedStateHandle.get<Long>("groupId") ?: -1L
    private val _uiState = MutableStateFlow(V2GroupDetailUiState())
    val uiState: StateFlow<V2GroupDetailUiState> = _uiState.asStateFlow()
    private var monitors: List<Monitor> = emptyList()
    private var checkJob: Job? = null
    private var deleted = false

    init {
        viewModelScope.launch {
            try {
                combine(repository.observeGroups(), repository.observeMonitors()) { groups, list -> groups to list }
                    .collectLatest { (groups, list) ->
                        val group = groups.firstOrNull { it.id == groupId }
                        if (group == null) {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                group = null,
                                notFound = !deleted,
                                deleted = deleted,
                            )
                            return@collectLatest
                        }
                        monitors = list.filter { it.groupId == groupId }
                        val extras = loadHomeExtras(repository, monitors)
                        val items = monitors.map { monitor ->
                            val extra = extras[monitor.id]
                            HomeMonitorItem(
                                monitor = monitor,
                                status = monitor.displayStatus(),
                                uptime24h = extra?.uptime24h,
                                bars = extra?.bars ?: List(7) { DayBar.NONE },
                                lastErrorName = extra?.lastErrorName,
                            )
                        }
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            group = group,
                            items = items,
                            notFound = false,
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun checkGroup() {
        if (checkJob?.isActive == true) return
        val ids = monitors.filter { it.isActive }.map { it.id }
        if (ids.isEmpty()) return
        checkJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isChecking = true)
            try {
                checkMonitorsConcurrently(repository, ids)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            } finally {
                checkJob = null
                _uiState.value = _uiState.value.copy(isChecking = false)
            }
        }
    }

    fun updateGroup(name: String, iconKey: String) {
        val group = _uiState.value.group ?: return
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.updateGroup(group.copy(name = clean.take(30), iconKey = iconKey))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
    }

    fun deleteGroup() {
        if (deleted) return
        viewModelScope.launch {
            try {
                deleted = true
                repository.deleteGroup(groupId)
                _uiState.value = _uiState.value.copy(deleted = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                deleted = false
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Notifikasi
// ---------------------------------------------------------------------------

enum class AlertTab(val label: String) {
    ALL("Semua"),
    UNREAD("Belum dibaca"),
}

data class AlertSection(
    val title: String,
    val summary: String,
    val alerts: List<AlertEvent>,
)

data class V2NotificationsUiState(
    val isLoading: Boolean = true,
    val tab: AlertTab = AlertTab.ALL,
    val sections: List<AlertSection> = emptyList(),
    val counts: Map<AlertTab, Int> = emptyMap(),
    val total: Int = 0,
    val channelsSummary: String = "",
    val message: String? = null,
)

@HiltViewModel
class V2NotificationsViewModel @Inject constructor(
    private val repository: MonitorRepository,
    settingsStore: SettingsStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(V2NotificationsUiState())
    val uiState: StateFlow<V2NotificationsUiState> = _uiState.asStateFlow()
    private var alerts: List<AlertEvent> = emptyList()
    private var settings: AppSettings = AppSettings()

    init {
        viewModelScope.launch {
            try {
                combine(repository.observeAlerts(), settingsStore.settings) { list, s -> list to s }
                    .collectLatest { (list, s) ->
                        alerts = list
                        settings = s
                        rebuild()
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    private fun rebuild() {
        val now = System.currentTimeMillis()
        val tab = _uiState.value.tab
        val filtered = alerts.filter { matches(it, tab) }
        val sections = AlertGrouping.group(filtered, now).map { group ->
            AlertSection(
                title = group.title,
                summary = AlertGrouping.sectionSummary(group.alerts),
                alerts = group.alerts,
            )
        }
        val counts = AlertTab.entries.associateWith { t -> alerts.count { matches(it, t) } }
        _uiState.value = V2NotificationsUiState(
            isLoading = false,
            tab = tab,
            sections = sections,
            counts = counts,
            total = alerts.size,
            channelsSummary = channelSummary(settings),
            message = _uiState.value.message,
        )
    }

    private fun matches(alert: AlertEvent, tab: AlertTab): Boolean = when (tab) {
        AlertTab.ALL -> true
        AlertTab.UNREAD -> !alert.isRead
    }

    private fun channelSummary(s: AppSettings): String {
        val parts = buildList {
            if (s.notifyOnDown || s.notifyOnRecovery || s.notifyOnSlow || s.notifyOnSsl) add("Push")
            if (s.telegramEnabled) add("Telegram")
            if (s.webhookEnabled) add("Webhook")
        }
        return if (parts.isEmpty()) "Belum ada saluran aktif" else parts.joinToString(" & ") + " aktif"
    }

    fun selectTab(tab: AlertTab) {
        if (_uiState.value.tab == tab) return
        _uiState.value = _uiState.value.copy(tab = tab)
        rebuild()
    }

    fun markAllRead() {
        if ((_uiState.value.counts[AlertTab.UNREAD] ?: 0) == 0) return
        viewModelScope.launch {
            try {
                repository.markAllAlertsRead()
                _uiState.value = _uiState.value.copy(message = "Semua notifikasi sudah dibaca")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menandai notifikasi")
            }
        }
    }

    fun markRead(alert: AlertEvent) {
        if (alert.isRead) return
        viewModelScope.launch {
            try {
                repository.markAlertRead(alert.id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
    }

    /** Hapus semua riwayat notifikasi (setelah konfirmasi di layar). */
    fun clearHistory() {
        viewModelScope.launch {
            try {
                repository.clearAlertHistory()
                _uiState.value = _uiState.value.copy(message = "Riwayat notifikasi dihapus")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menghapus riwayat notifikasi")
            }
        }
    }

    fun messageShown() {
        _uiState.value = _uiState.value.copy(message = null)
    }
}

// ---------------------------------------------------------------------------
// Statistik
// ---------------------------------------------------------------------------

data class V2StatsUiState(
    val isLoading: Boolean = true,
    val range: MonitorRange = MonitorRange.HOURS_24,
    val data: StatsData? = null,
    val downDurations: Map<Long, Long> = emptyMap(),
    val isEmpty: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class V2StatsViewModel @Inject constructor(
    private val repository: MonitorRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(V2StatsUiState())
    val uiState: StateFlow<V2StatsUiState> = _uiState.asStateFlow()
    private var selectedRange = MonitorRange.HOURS_24
    private var loadJob: Job? = null

    init {
        reload()
    }

    fun setRange(range: MonitorRange) {
        if (range !in ALLOWED_RANGES || range == selectedRange) return
        selectedRange = range
        reload()
    }

    fun refresh() {
        reload()
    }

    private fun reload() {
        loadJob?.cancel()
        val range = selectedRange
        loadJob = viewModelScope.launch {
            try {
                val monitors = repository.observeMonitors().first()
                val now = System.currentTimeMillis()
                val checks = repository.checksSince(range.sinceMillis(now))
                val incidents = repository.allIncidents(range.sinceMillis(now))
                val heat: List<WeekdayHourFailures> = repository.failuresByWeekdayHour(MonitorRange.DAYS_30.sinceMillis(now))
                val data = StatsCalculator.build(
                    monitors = monitors,
                    checksByMonitor = checks,
                    incidents = incidents,
                    range = range,
                    nowMillis = now,
                    heatmapFailures = heat,
                )
                val durations = incidents.groupBy { it.monitorId }
                    .mapValues { (_, list) -> list.sumOf { (it.endedAt ?: now) - it.startedAt } }
                _uiState.value = V2StatsUiState(
                    isLoading = false,
                    range = range,
                    data = data,
                    downDurations = durations,
                    isEmpty = monitors.isEmpty(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = V2StatsUiState(isLoading = false, range = range, error = e.message)
            }
        }
    }

    private companion object {
        val ALLOWED_RANGES = listOf(MonitorRange.HOURS_24, MonitorRange.DAYS_7, MonitorRange.DAYS_30)
    }
}
