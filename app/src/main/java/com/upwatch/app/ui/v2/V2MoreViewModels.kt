package com.upwatch.app.ui.v2

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upwatch.app.data.local.MonitorIconStore
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.remote.CheckHostProbeProvider
import com.upwatch.app.data.remote.CheckerFactory
import com.upwatch.app.data.remote.DnsResolverResult
import com.upwatch.app.data.remote.DohClient
import com.upwatch.app.data.remote.GlobalProbeProvider
import com.upwatch.app.data.remote.TracerouteHop
import com.upwatch.app.data.remote.TracerouteRunner
import com.upwatch.app.data.remote.TracerouteTargetException
import com.upwatch.app.data.remote.TracerouteUnsupportedException
import com.upwatch.app.data.repository.CheckRunResult
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.DnsInput
import com.upwatch.app.domain.logic.DnsResolverConfig
import com.upwatch.app.domain.logic.DnsResolverLogic
import com.upwatch.app.domain.logic.GlobalVerdict
import com.upwatch.app.domain.logic.GlobalVerdictEvaluator
import com.upwatch.app.domain.logic.IntervalOptionsLogic
import com.upwatch.app.domain.logic.MonitorFormValidation
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.MonitorValidator
import com.upwatch.app.domain.logic.UptimeCalculator
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.DeviceKind
import com.upwatch.app.domain.model.Group
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.domain.model.ResponseStats
import com.upwatch.app.domain.model.SeriesBucket
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

// ---------------------------------------------------------------------------
// Helper rentang & target (dipakai layar detail monitor)
// ---------------------------------------------------------------------------

internal val DetailRanges: List<MonitorRange> = listOf(
    MonitorRange.HOURS_1,
    MonitorRange.HOURS_24,
    MonitorRange.DAYS_7,
    MonitorRange.DAYS_30,
)

internal fun rangeShortLabel(range: MonitorRange): String = when (range) {
    MonitorRange.HOURS_1 -> "1J"
    MonitorRange.HOURS_24 -> "24J"
    MonitorRange.DAYS_7 -> "7H"
    MonitorRange.DAYS_30 -> "30H"
}

internal fun rangeLongLabel(range: MonitorRange): String = when (range) {
    MonitorRange.HOURS_1 -> "1 jam"
    MonitorRange.HOURS_24 -> "24 jam"
    MonitorRange.DAYS_7 -> "7 hari"
    MonitorRange.DAYS_30 -> "30 hari"
}

internal fun rangeAgoLabel(range: MonitorRange): String = when (range) {
    MonitorRange.HOURS_1 -> "1 jam lalu"
    MonitorRange.HOURS_24 -> "24 jam lalu"
    MonitorRange.DAYS_7 -> "7 hari lalu"
    MonitorRange.DAYS_30 -> "30 hari lalu"
}

/** Host tanpa skema/path untuk ditampilkan di info perangkat & diagnostik. */
internal fun hostOfTarget(target: String): String {
    val noScheme = target.substringAfter("://", target)
    val hostPort = noScheme.substringBefore('/').substringBefore('?').substringBefore('#')
    if (hostPort.startsWith("[")) return hostPort.substringAfter('[').substringBefore(']')
    return if (hostPort.count { it == ':' } == 1) hostPort.substringBefore(':') else hostPort
}

/** Port TCP dari target "host:port" (null untuk HTTP). */
internal fun portOfTarget(monitor: Monitor): String? {
    if (monitor.type != MonitorType.TCP) return null
    val target = monitor.target.trim()
    return target.substringAfterLast(':', "").takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
}

// ---------------------------------------------------------------------------
// Detail Monitor (3 template: Website/API, Router/Jaringan, PC/Perangkat rumah)
// ---------------------------------------------------------------------------

data class V2MonitorDetailUiState(
    val isLoading: Boolean = true,
    val monitor: Monitor? = null,
    val groupName: String? = null,
    val range: MonitorRange = MonitorRange.HOURS_24,
    val series: List<SeriesBucket> = emptyList(),
    val uptimePercent: Double? = null,
    val stats: ResponseStats? = null,
    val incidents: List<Incident> = emptyList(),
    val recentChecks: List<CheckResult> = emptyList(),
    val uptime24h: Double? = null,
    val onlineDuration24hMs: Long? = null,
    val lastErrorName: String? = null,
    val lastStatusCode: Int? = null,
    val isChecking: Boolean = false,
    val notFound: Boolean = false,
    val deleted: Boolean = false,
)

@HiltViewModel
class V2MonitorDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: MonitorRepository,
) : ViewModel() {

    private val monitorId: Long = savedStateHandle.get<Long>("monitorId") ?: -1L
    private val _uiState = MutableStateFlow(V2MonitorDetailUiState(range = readRange()))
    val uiState: StateFlow<V2MonitorDetailUiState> = _uiState.asStateFlow()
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
        if (current.isChecking || current.monitor == null || current.deleted || !current.monitor.isActive) return
        _uiState.update { it.copy(isChecking = true) }
        viewModelScope.launch {
            try {
                repository.checkMonitor(monitorId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Kegagalan jaringan sudah dicatat CheckRunner sebagai hasil check.
            }
            _uiState.update { it.copy(isChecking = false) }
            loadAll()
        }
    }

    fun refresh() {
        if (_uiState.value.isLoading) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch { loadAll() }
    }

    fun toggleActive() {
        val monitor = _uiState.value.monitor ?: return
        viewModelScope.launch {
            try {
                repository.setMonitorActive(monitorId, !monitor.isActive)
                loadAll()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
    }

    fun delete() {
        if (_uiState.value.deleted) return
        viewModelScope.launch {
            try {
                repository.deleteMonitor(monitorId)
                _uiState.update { it.copy(deleted = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(deleted = true) }
            }
        }
    }

    private suspend fun loadAll() {
        val monitor = try {
            repository.getMonitor(monitorId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (monitor == null) {
            _uiState.update { it.copy(isLoading = false, monitor = null, notFound = true) }
            return
        }
        val range = _uiState.value.range
        val now = System.currentTimeMillis()
        val since = range.sinceMillis(now)
        val groups = runCatching { repository.getAllGroups() }.getOrDefault(emptyList())
        val series = runCatching { repository.series(monitorId, since, range.bucketCount, now) }.getOrDefault(emptyList())
        val uptime = runCatching { repository.uptimePercent(monitorId, since) }.getOrNull()
        val stats = runCatching { repository.responseStats(monitorId, since) }.getOrNull()
        val incidents = runCatching { repository.incidents(monitorId) }.getOrDefault(emptyList())
        // Tampilan detail dibatasi 15 cek terbaru; riwayat lengkap tetap tersimpan di database.
        val recent = runCatching { repository.recentChecks(monitorId, MAX_DISPLAYED_CHECKS) }.getOrDefault(emptyList())
        val last24 = runCatching {
            repository.checksSince(now - DAY_MS)[monitorId].orEmpty().filter { it.timestamp >= now - DAY_MS }
        }.getOrDefault(emptyList())
        val uptime24 = UptimeCalculator.uptimePercent(last24)
        val onlineMs = uptime24?.let { (DAY_MS * it / 100.0).toLong() }
        val lastError = last24.lastOrNull { !it.isSuccess }?.errorType?.name
            ?: recent.firstOrNull { !it.isSuccess }?.errorType?.name
        val lastStatus = recent.firstOrNull { it.statusCode != null }?.statusCode
        _uiState.update {
            it.copy(
                isLoading = false,
                monitor = monitor,
                groupName = groups.firstOrNull { g -> g.id == monitor.groupId }?.name,
                notFound = false,
                series = series,
                uptimePercent = uptime,
                stats = stats,
                incidents = incidents,
                recentChecks = recent,
                uptime24h = uptime24,
                onlineDuration24hMs = onlineMs,
                lastErrorName = lastError,
                lastStatusCode = lastStatus,
            )
        }
    }

    private fun readRange(): MonitorRange {
        val name = savedStateHandle.get<String>(KEY_RANGE) ?: return MonitorRange.HOURS_24
        return MonitorRange.entries.firstOrNull { it.name == name } ?: MonitorRange.HOURS_24
    }

    private companion object {
        const val KEY_RANGE = "v2_range"
        const val MAX_DISPLAYED_CHECKS = 15
    }
}

// ---------------------------------------------------------------------------
// Tambah / Ubah Monitor
// ---------------------------------------------------------------------------

val V2IntervalOptions: List<Int> = listOf(15, 30, 60, 180)

data class V2AddEditMonitorUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val loadError: String? = null,
    val name: String = "",
    val type: MonitorType = MonitorType.HTTP,
    val target: String = "",
    val deviceKind: DeviceKind = DeviceKind.WEBSITE_API,
    val groupId: Long? = null,
    val groups: List<Group> = emptyList(),
    val addingGroup: Boolean = false,
    val newGroupName: String = "",
    val customIconPath: String? = null,
    val isIconBusy: Boolean = false,
    val iconError: String? = null,
    val intervalSeconds: Int = 900,
    val advancedExpanded: Boolean = false,
    val httpMethod: HttpMethod = HttpMethod.GET,
    val timeoutSecondsText: String = "10",
    val expectedStatusMinText: String = "200",
    val expectedStatusMaxText: String = "399",
    val keyword: String = "",
    val slowThresholdText: String = "2000",
    val failureThreshold: Int = 1,
    val ignoreSslErrors: Boolean = false,
    val checkSsl: Boolean = true,
    val sslWarnDaysText: String = "14",
    val validation: MonitorFormValidation = MonitorFormValidation(),
    val isTesting: Boolean = false,
    val testResult: CheckResult? = null,
    val testError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
    val saved: Boolean = false,
) {
    val selectedGroup: Group? get() = groups.firstOrNull { it.id == groupId }
}

@HiltViewModel
class V2AddEditMonitorViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val savedStateHandle: SavedStateHandle,
    private val repository: MonitorRepository,
    private val checkerFactory: CheckerFactory,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val monitorId: Long = readMonitorId()
    private val isEditing: Boolean = monitorId > 0L
    private val prefillTarget: String? = savedStateHandle.get<String>("target")
    private val prefillGroupId: Long? = savedStateHandle.get<Long>("groupId")?.takeIf { it > 0L }
    private val prefillKind: String? = savedStateHandle.get<String>("kind")

    private val _uiState = MutableStateFlow(V2AddEditMonitorUiState(isEditing = isEditing))
    val uiState: StateFlow<V2AddEditMonitorUiState> = _uiState.asStateFlow()

    private var originalMonitor: Monitor? = null
    private var existingMonitors: List<Monitor> = emptyList()
    private var testJob: Job? = null
    private var intervalTouched = false

    init {
        val restored = savedStateHandle.get<Boolean>(KEY_INITIALIZED) == true
        if (isEditing) {
            val base = if (restored) formStateFromHandle() else V2AddEditMonitorUiState()
            _uiState.value = base.copy(isEditing = true, isLoading = true)
            loadOriginal(applyToForm = !restored)
        } else {
            val base = if (restored) {
                formStateFromHandle()
            } else {
                V2AddEditMonitorUiState(
                    target = prefillTarget.orEmpty(),
                    groupId = prefillGroupId,
                    deviceKind = DeviceKind.entries.firstOrNull { it.name == prefillKind } ?: DeviceKind.WEBSITE_API,
                    type = if (prefillTarget?.startsWith("http", ignoreCase = true) == true) MonitorType.HTTP else MonitorType.HTTP,
                )
            }
            _uiState.value = base.copy(isEditing = false, isLoading = false)
            savedStateHandle[KEY_INITIALIZED] = true
            revalidate()
            // persistForm menulis interval placeholder; default dari Pengaturan dibaca setelahnya.
            applyDefaultInterval(apply = !restored)
            persistForm(_uiState.value)
        }
        observeGroups()
        observeExistingMonitors()
    }

    private fun applyDefaultInterval(apply: Boolean) {
        if (!apply) return
        viewModelScope.launch {
            try {
                val seconds = settingsStore.settings.first().defaultIntervalSeconds
                if (!IntervalOptionsLogic.isValidSeconds(seconds) || intervalTouched) return@launch
                savedStateHandle[KEY_INTERVAL_SECONDS] = seconds
                _uiState.value = _uiState.value.copy(intervalSeconds = seconds)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
    }

    // --- Aksi field ---

    fun onNameChange(value: String) {
        savedStateHandle[KEY_NAME] = value
        updateField { it.copy(name = value) }
    }

    fun onTypeChange(value: MonitorType) {
        if (_uiState.value.type == value) return
        savedStateHandle[KEY_TYPE] = value.name
        updateField {
            it.copy(
                type = value,
                deviceKind = when {
                    value == MonitorType.TCP && it.deviceKind == DeviceKind.WEBSITE_API -> DeviceKind.ROUTER_NETWORK
                    else -> it.deviceKind
                },
            )
        }
    }

    fun onTargetChange(value: String) {
        savedStateHandle[KEY_TARGET] = value
        updateField { it.copy(target = value) }
    }

    fun onDeviceKindChange(kind: DeviceKind) {
        savedStateHandle[KEY_DEVICE_KIND] = kind.name
        updateField { it.copy(deviceKind = kind) }
    }

    fun onIntervalChangeSeconds(seconds: Int) {
        if (!IntervalOptionsLogic.isValidSeconds(seconds)) return
        intervalTouched = true
        savedStateHandle[KEY_INTERVAL_SECONDS] = seconds
        updateField { it.copy(intervalSeconds = seconds) }
    }

    fun onIconPicked(uri: Uri) {
        if (_uiState.value.isIconBusy) return
        _uiState.value = _uiState.value.copy(isIconBusy = true, iconError = null)
        viewModelScope.launch {
            val path = MonitorIconStore.save(appContext, uri)
            val current = _uiState.value
            if (path == null) {
                _uiState.value = current.copy(isIconBusy = false, iconError = "Gagal membaca gambar. Coba gambar lain.")
                return@launch
            }
            val previous = current.customIconPath
            // Hapus file sementara lama yang bukan ikon asli monitor.
            if (previous != null && previous != originalMonitor?.customIconPath && previous != path) {
                MonitorIconStore.delete(previous)
            }
            val next = current.copy(isIconBusy = false, customIconPath = path, iconError = null)
            _uiState.value = next
            persistForm(next)
        }
    }

    fun onIconRemoved() {
        val current = _uiState.value
        val previous = current.customIconPath ?: return
        if (previous != originalMonitor?.customIconPath) MonitorIconStore.delete(previous)
        val next = current.copy(customIconPath = null, iconError = null)
        _uiState.value = next
        persistForm(next)
    }

    fun onGroupSelect(id: Long?) {
        savedStateHandle[KEY_GROUP_ID] = id
        updateField { it.copy(groupId = id, addingGroup = false, newGroupName = "") }
    }

    fun onToggleAddGroup() {
        _uiState.value = _uiState.value.copy(
            addingGroup = !_uiState.value.addingGroup,
            newGroupName = "",
        )
    }

    fun onNewGroupNameChange(value: String) {
        _uiState.value = _uiState.value.copy(newGroupName = value)
    }

    fun createGroup() {
        val name = _uiState.value.newGroupName.trim()
        if (name.isEmpty()) return
        viewModelScope.launch {
            try {
                val id = repository.addGroup(name.take(30), "folder")
                savedStateHandle[KEY_GROUP_ID] = id
                _uiState.value = _uiState.value.copy(
                    groupId = id,
                    addingGroup = false,
                    newGroupName = "",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(saveError = "Gagal membuat grup")
            }
        }
    }

    fun onToggleAdvanced() {
        val expanded = !_uiState.value.advancedExpanded
        savedStateHandle[KEY_ADVANCED] = expanded
        _uiState.value = _uiState.value.copy(advancedExpanded = expanded)
    }

    fun onMethodChange(value: HttpMethod) {
        savedStateHandle[KEY_METHOD] = value.name
        updateField { it.copy(httpMethod = value) }
    }

    fun onTimeoutChange(value: String) {
        savedStateHandle[KEY_TIMEOUT] = value
        updateField { it.copy(timeoutSecondsText = value) }
    }

    fun onStatusMinChange(value: String) {
        savedStateHandle[KEY_STATUS_MIN] = value
        updateField { it.copy(expectedStatusMinText = value) }
    }

    fun onStatusMaxChange(value: String) {
        savedStateHandle[KEY_STATUS_MAX] = value
        updateField { it.copy(expectedStatusMaxText = value) }
    }

    fun onKeywordChange(value: String) {
        savedStateHandle[KEY_KEYWORD] = value
        updateField { it.copy(keyword = value) }
    }

    fun onSlowThresholdChange(value: String) {
        savedStateHandle[KEY_SLOW] = value
        updateField { it.copy(slowThresholdText = value) }
    }

    fun onFailureThresholdChange(value: Int) {
        if (value !in 1..3) return
        savedStateHandle[KEY_FAILURE_THRESHOLD] = value
        updateField { it.copy(failureThreshold = value) }
    }

    fun onIgnoreSslChange(value: Boolean) {
        savedStateHandle[KEY_IGNORE_SSL] = value
        updateField { it.copy(ignoreSslErrors = value) }
    }

    fun onCheckSslChange(value: Boolean) {
        savedStateHandle[KEY_CHECK_SSL] = value
        updateField { it.copy(checkSsl = value) }
    }

    fun onSslWarnDaysChange(value: String) {
        savedStateHandle[KEY_SSL_WARN_DAYS] = value
        updateField { it.copy(sslWarnDaysText = value) }
    }

    // --- Aksi utama ---

    fun testNow() {
        val current = _uiState.value
        if (current.isTesting || current.isSaving || current.isLoading || current.loadFailed) return
        val validation = validate(current)
        if (!validation.canTest) {
            _uiState.value = current.copy(validation = validation)
            return
        }
        val monitor = buildMonitor(current.copy(validation = validation), originalMonitor)
            .copy(name = validation.normalizedName.ifBlank { "Tes" })

        testJob?.cancel()
        _uiState.value = current.copy(
            validation = validation,
            isTesting = true,
            testResult = null,
            testError = null,
            saveError = null,
        )
        testJob = viewModelScope.launch {
            try {
                // Checker langsung supaya satu percobaan dan hasil <= timeout + 1 dtk.
                val result = withTimeout(monitor.timeoutMs + TEST_TIMEOUT_GRACE_MS) {
                    checkerFactory.create(monitor.type).check(monitor)
                }
                _uiState.value = _uiState.value.copy(isTesting = false, testResult = result)
            } catch (_: TimeoutCancellationException) {
                _uiState.value = _uiState.value.copy(
                    isTesting = false,
                    testResult = CheckResult(
                        timestamp = System.currentTimeMillis(),
                        isSuccess = false,
                        errorType = CheckErrorType.TIMEOUT,
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isTesting = false, testError = e.message)
            }
        }
    }

    fun save() {
        val current = _uiState.value
        if (current.isSaving || current.isLoading || current.loadFailed) return
        val validation = validate(current)
        if (!validation.isValid) {
            _uiState.value = current.copy(validation = validation)
            return
        }
        val form = current.copy(validation = validation)
        testJob?.cancel()
        testJob = null
        _uiState.value = form.copy(isSaving = true, isTesting = false, saveError = null)
        viewModelScope.launch {
            try {
                val monitor = buildMonitor(form, originalMonitor)
                if (originalMonitor != null) {
                    repository.updateMonitor(monitor)
                } else {
                    val id = repository.addMonitor(monitor)
                    try {
                        repository.checkMonitor(id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Monitor sudah tersimpan; gagal cek pertama bukan alasan bikin duplikat.
                    }
                }
                // Ikon lama boleh dihapus setelah monitor tersimpan dengan ikon baru/kosong.
                val oldIcon = originalMonitor?.customIconPath
                if (oldIcon != null && oldIcon != monitor.customIconPath) MonitorIconStore.delete(oldIcon)
                _uiState.value = _uiState.value.copy(isSaving = false, saved = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isSaving = false, saveError = e.message)
            }
        }
    }

    fun retryLoad() {
        if (!isEditing || _uiState.value.isLoading) return
        _uiState.value = _uiState.value.copy(isLoading = true, loadFailed = false, loadError = null)
        loadOriginal(applyToForm = savedStateHandle.get<Boolean>(KEY_INITIALIZED) != true)
    }

    // --- Internal ---

    private fun updateField(transform: (V2AddEditMonitorUiState) -> V2AddEditMonitorUiState) {
        testJob?.cancel()
        testJob = null
        val next = transform(_uiState.value).copy(
            isTesting = false,
            testResult = null,
            testError = null,
            saveError = null,
        )
        _uiState.value = next.copy(validation = validate(next))
    }

    private fun revalidate() {
        _uiState.value = _uiState.value.copy(validation = validate(_uiState.value))
    }

    private fun timeoutMsFromSecondsText(text: String): String {
        val seconds = text.trim().toIntOrNull() ?: return "0"
        return (seconds * 1000).toString()
    }

    private fun validate(state: V2AddEditMonitorUiState): MonitorFormValidation = MonitorValidator.validate(
        name = state.name,
        type = state.type,
        target = state.target,
        timeoutText = timeoutMsFromSecondsText(state.timeoutSecondsText),
        statusMinText = state.expectedStatusMinText,
        statusMaxText = state.expectedStatusMaxText,
        slowThresholdText = state.slowThresholdText,
        existingTargets = existingMonitors.filter { it.id != monitorId }.map { it.type to it.target },
        isNew = !isEditing,
        monitorCount = existingMonitors.size,
    )

    private fun observeGroups() {
        viewModelScope.launch {
            try {
                repository.observeGroups().collect { groups ->
                    val current = _uiState.value
                    val selected = current.groupId?.takeIf { id -> groups.any { it.id == id } }
                        ?: current.groupId?.takeIf { it == prefillGroupId }
                        ?: if (current.isEditing) {
                            null
                        } else {
                            groups.firstOrNull { it.name.equals("Website", ignoreCase = true) }?.id ?: groups.firstOrNull()?.id
                        }
                    if (current.groupId == null && selected != null) savedStateHandle[KEY_GROUP_ID] = selected
                    _uiState.value = current.copy(groups = groups, groupId = selected)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
    }

    private fun observeExistingMonitors() {
        viewModelScope.launch {
            try {
                repository.observeMonitors().collect { monitors ->
                    existingMonitors = monitors
                    revalidate()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Gagal baca daftar cuma mematikan peringatan duplikat/batas; form tetap jalan.
            }
        }
    }

    private fun loadOriginal(applyToForm: Boolean) {
        viewModelScope.launch {
            try {
                val monitor = repository.getMonitor(monitorId)
                if (monitor == null) {
                    _uiState.value = _uiState.value.copy(isLoading = false, loadFailed = true, loadError = null)
                    return@launch
                }
                originalMonitor = monitor
                val current = _uiState.value
                val next = if (applyToForm) {
                    val seconds = ((monitor.timeoutMs + 999) / 1000).coerceAtLeast(1)
                    current.copy(
                        isEditing = true,
                        isLoading = false,
                        loadFailed = false,
                        loadError = null,
                        name = monitor.name,
                        type = monitor.type,
                        target = monitor.target,
                        deviceKind = monitor.deviceKind,
                        groupId = monitor.groupId,
                        customIconPath = monitor.customIconPath,
                        intervalSeconds = monitor.intervalSeconds
                            .takeIf { IntervalOptionsLogic.isValidSeconds(it) }
                            ?: (monitor.intervalMinutes * 60).takeIf { IntervalOptionsLogic.isValidSeconds(it) }
                            ?: 900,
                        httpMethod = monitor.httpMethod,
                        timeoutSecondsText = seconds.toString(),
                        expectedStatusMinText = monitor.expectedStatusMin.toString(),
                        expectedStatusMaxText = monitor.expectedStatusMax.toString(),
                        keyword = monitor.keyword.orEmpty(),
                        slowThresholdText = monitor.slowThresholdMs.toString(),
                        failureThreshold = monitor.failureThreshold.coerceIn(1, 3),
                        ignoreSslErrors = monitor.ignoreSslErrors,
                        checkSsl = monitor.checkSsl,
                        sslWarnDaysText = monitor.sslWarnDays.toString(),
                    ).also {
                        persistForm(it)
                        savedStateHandle[KEY_INITIALIZED] = true
                    }
                } else {
                    current.copy(isEditing = true, isLoading = false, loadFailed = false, loadError = null)
                }
                _uiState.value = next
                revalidate()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, loadFailed = true, loadError = e.message)
            }
        }
    }

    private fun buildMonitor(state: V2AddEditMonitorUiState, original: Monitor?): Monitor {
        val validation = state.validation
        val seconds = state.timeoutSecondsText.trim().toIntOrNull()
        val timeout = (seconds ?: 10) * 1000
        val statusMin = state.expectedStatusMinText.trim().toIntOrNull() ?: DEFAULT_STATUS_MIN
        val statusMax = state.expectedStatusMaxText.trim().toIntOrNull() ?: DEFAULT_STATUS_MAX
        val slow = state.slowThresholdText.trim().toIntOrNull() ?: DEFAULT_SLOW_THRESHOLD_MS
        val warnDays = state.sslWarnDaysText.trim().toIntOrNull()?.coerceIn(0, 90) ?: 14
        val base = original ?: Monitor(
            name = validation.normalizedName,
            type = state.type,
            target = validation.normalizedTarget,
            sortOrder = (existingMonitors.maxOfOrNull { it.sortOrder } ?: -1) + 1,
            createdAt = System.currentTimeMillis(),
        )
        return base.copy(
            name = validation.normalizedName,
            type = state.type,
            target = validation.normalizedTarget,
            httpMethod = if (state.type == MonitorType.HTTP) state.httpMethod else HttpMethod.GET,
            intervalMinutes = ((state.intervalSeconds + 59) / 60).coerceAtLeast(1),
            intervalSeconds = state.intervalSeconds,
            timeoutMs = timeout,
            expectedStatusMin = if (state.type == MonitorType.HTTP) statusMin else DEFAULT_STATUS_MIN,
            expectedStatusMax = if (state.type == MonitorType.HTTP) statusMax else DEFAULT_STATUS_MAX,
            keyword = if (state.type == MonitorType.HTTP) state.keyword.trim().ifBlank { null } else null,
            slowThresholdMs = slow,
            failureThreshold = state.failureThreshold.coerceIn(1, 3),
            ignoreSslErrors = if (state.type == MonitorType.HTTP) state.ignoreSslErrors else false,
            deviceKind = state.deviceKind,
            groupId = state.groupId,
            customIconPath = state.customIconPath,
            checkSsl = if (state.type == MonitorType.HTTP) state.checkSsl else false,
            sslWarnDays = warnDays,
        )
    }

    private fun readMonitorId(): Long = when (val raw = savedStateHandle.get<Any>("monitorId")) {
        is Long -> raw
        is Int -> raw.toLong()
        is String -> raw.toLongOrNull() ?: -1L
        else -> -1L
    }

    private fun formStateFromHandle(): V2AddEditMonitorUiState = V2AddEditMonitorUiState(
        isEditing = isEditing,
        name = savedStateHandle.get<String>(KEY_NAME) ?: "",
        type = enumFromHandle(KEY_TYPE, MonitorType.HTTP),
        target = savedStateHandle.get<String>(KEY_TARGET) ?: prefillTarget.orEmpty(),
        deviceKind = enumFromHandle(KEY_DEVICE_KIND, DeviceKind.WEBSITE_API),
        groupId = savedStateHandle.get<Long>(KEY_GROUP_ID) ?: prefillGroupId,
        customIconPath = savedStateHandle.get<String>(KEY_CUSTOM_ICON),
        intervalSeconds = (savedStateHandle.get<Int>(KEY_INTERVAL_SECONDS) ?: 900)
            .takeIf { IntervalOptionsLogic.isValidSeconds(it) } ?: 900,
        advancedExpanded = savedStateHandle.get<Boolean>(KEY_ADVANCED) ?: false,
        httpMethod = enumFromHandle(KEY_METHOD, HttpMethod.GET),
        timeoutSecondsText = savedStateHandle.get<String>(KEY_TIMEOUT) ?: "10",
        expectedStatusMinText = savedStateHandle.get<String>(KEY_STATUS_MIN) ?: DEFAULT_STATUS_MIN.toString(),
        expectedStatusMaxText = savedStateHandle.get<String>(KEY_STATUS_MAX) ?: DEFAULT_STATUS_MAX.toString(),
        keyword = savedStateHandle.get<String>(KEY_KEYWORD) ?: "",
        slowThresholdText = savedStateHandle.get<String>(KEY_SLOW) ?: DEFAULT_SLOW_THRESHOLD_MS.toString(),
        failureThreshold = (savedStateHandle.get<Int>(KEY_FAILURE_THRESHOLD) ?: 1).coerceIn(1, 3),
        ignoreSslErrors = savedStateHandle.get<Boolean>(KEY_IGNORE_SSL) ?: false,
        checkSsl = savedStateHandle.get<Boolean>(KEY_CHECK_SSL) ?: true,
        sslWarnDaysText = savedStateHandle.get<String>(KEY_SSL_WARN_DAYS) ?: "14",
    )

    private fun persistForm(state: V2AddEditMonitorUiState) {
        savedStateHandle[KEY_NAME] = state.name
        savedStateHandle[KEY_TYPE] = state.type.name
        savedStateHandle[KEY_TARGET] = state.target
        savedStateHandle[KEY_DEVICE_KIND] = state.deviceKind.name
        savedStateHandle[KEY_GROUP_ID] = state.groupId
        savedStateHandle[KEY_CUSTOM_ICON] = state.customIconPath
        savedStateHandle[KEY_INTERVAL_SECONDS] = state.intervalSeconds
        savedStateHandle[KEY_ADVANCED] = state.advancedExpanded
        savedStateHandle[KEY_METHOD] = state.httpMethod.name
        savedStateHandle[KEY_TIMEOUT] = state.timeoutSecondsText
        savedStateHandle[KEY_STATUS_MIN] = state.expectedStatusMinText
        savedStateHandle[KEY_STATUS_MAX] = state.expectedStatusMaxText
        savedStateHandle[KEY_KEYWORD] = state.keyword
        savedStateHandle[KEY_SLOW] = state.slowThresholdText
        savedStateHandle[KEY_FAILURE_THRESHOLD] = state.failureThreshold
        savedStateHandle[KEY_IGNORE_SSL] = state.ignoreSslErrors
        savedStateHandle[KEY_CHECK_SSL] = state.checkSsl
        savedStateHandle[KEY_SSL_WARN_DAYS] = state.sslWarnDaysText
    }

    private inline fun <reified T : Enum<T>> enumFromHandle(key: String, default: T): T {
        val name = savedStateHandle.get<String>(key) ?: return default
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    private companion object {
        const val KEY_INITIALIZED = "v2_form_initialized"
        const val KEY_NAME = "v2_form_name"
        const val KEY_TYPE = "v2_form_type"
        const val KEY_TARGET = "v2_form_target"
        const val KEY_DEVICE_KIND = "v2_form_device_kind"
        const val KEY_GROUP_ID = "v2_form_group_id"
        const val KEY_CUSTOM_ICON = "v2_form_custom_icon"
        const val KEY_INTERVAL_SECONDS = "v2_form_interval_seconds"
        const val KEY_ADVANCED = "v2_form_advanced"
        const val KEY_METHOD = "v2_form_method"
        const val KEY_TIMEOUT = "v2_form_timeout_seconds"
        const val KEY_STATUS_MIN = "v2_form_status_min"
        const val KEY_STATUS_MAX = "v2_form_status_max"
        const val KEY_KEYWORD = "v2_form_keyword"
        const val KEY_SLOW = "v2_form_slow"
        const val KEY_FAILURE_THRESHOLD = "v2_form_failure_threshold"
        const val KEY_IGNORE_SSL = "v2_form_ignore_ssl"
        const val KEY_CHECK_SSL = "v2_form_check_ssl"
        const val KEY_SSL_WARN_DAYS = "v2_form_ssl_warn_days"

        const val DEFAULT_STATUS_MIN = 200
        const val DEFAULT_STATUS_MAX = 399
        const val DEFAULT_SLOW_THRESHOLD_MS = 2_000
        const val TEST_TIMEOUT_GRACE_MS = 1_000L
    }
}

// ---------------------------------------------------------------------------
// Cek DNS
// ---------------------------------------------------------------------------

data class V2DnsUiState(
    val input: String = "api.example.com",
    val type: String = "A",
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val queriedHost: String? = null,
    val queriedType: String = "A",
    val results: List<DnsResolverResult> = emptyList(),
    val inputError: String? = null,
    val queryError: String? = null,
    val resolvers: List<DnsResolverConfig> = DnsResolverLogic.DEFAULT_ACTIVE,
    val showResolverManager: Boolean = false,
    val customName: String = "",
    val customAddress: String = "",
    val customEndpoint: String = "",
    val customError: String? = null,
    val isTestingCustom: Boolean = false,
    val resolverMessage: String? = null,
)

@HiltViewModel
class V2DnsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val dohClient: DohClient,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    // Host dari layar detail monitor (rute dns?host=...) dipakai sebagai isian awal.
    private val initialInput: String = savedStateHandle.get<String>("host")
        ?.trim()?.takeIf { it.isNotBlank() } ?: "api.example.com"
    private val _uiState = MutableStateFlow(V2DnsUiState(input = initialInput))
    val uiState: StateFlow<V2DnsUiState> = _uiState.asStateFlow()
    private var queryJob: Job? = null

    init {
        viewModelScope.launch {
            val stored = runCatching { settingsStore.settings.first().dnsResolversJson }.getOrDefault("")
            val active = DnsResolverLogic.parse(stored)
            _uiState.update { it.copy(resolvers = active) }
            check()
        }
    }

    fun toggleResolverManager() {
        _uiState.update {
            it.copy(
                showResolverManager = !it.showResolverManager,
                customError = null,
                resolverMessage = null,
            )
        }
    }

    fun toggleResolver(resolver: DnsResolverConfig) {
        val current = _uiState.value
        val next = DnsResolverLogic.toggle(current.resolvers, resolver)
        if (next == current.resolvers) {
            val message = if (current.resolvers.size == 1 && current.resolvers.any { it.id == resolver.id }) {
                "Minimal satu resolver harus aktif."
            } else {
                "Maksimal ${DnsResolverLogic.MAX_RESOLVERS} resolver aktif."
            }
            _uiState.update { it.copy(resolverMessage = message) }
            return
        }
        _uiState.update { it.copy(resolvers = next, resolverMessage = null) }
        persistResolvers(next)
        if (current.hasSearched) check()
    }

    fun removeCustomResolver(id: String) {
        val current = _uiState.value
        if (current.resolvers.size <= 1) {
            _uiState.update { it.copy(resolverMessage = "Minimal satu resolver harus aktif.") }
            return
        }
        val next = current.resolvers.filterNot { it.id == id }
        _uiState.update { it.copy(resolvers = next, resolverMessage = null) }
        persistResolvers(next)
        if (current.hasSearched) check()
    }

    fun onCustomNameChange(value: String) {
        _uiState.update { it.copy(customName = value, customError = null) }
    }

    fun onCustomAddressChange(value: String) {
        _uiState.update { it.copy(customAddress = value, customError = null) }
    }

    fun onCustomEndpointChange(value: String) {
        _uiState.update { it.copy(customEndpoint = value, customError = null) }
    }

    fun testAndAddCustomResolver() {
        val state = _uiState.value
        if (state.isTestingCustom) return
        val normalized = DnsResolverLogic.normalizeEndpoint(state.customEndpoint)
        val error = DnsResolverLogic.validateCustom(
            name = state.customName,
            address = state.customAddress,
            endpoint = state.customEndpoint,
            existing = state.resolvers,
        )
        if (error != null) {
            _uiState.update { it.copy(customError = error) }
            return
        }
        val candidate = DnsResolverConfig(
            id = DnsResolverLogic.newCustomId(state.resolvers),
            name = state.customName.trim(),
            address = state.customAddress.trim(),
            endpoint = normalized!!,
            builtIn = false,
        )
        _uiState.update { it.copy(isTestingCustom = true, customError = null, resolverMessage = null) }
        viewModelScope.launch {
            val result = runCatching { dohClient.test(candidate) }.getOrNull()
            if (result == null || !result.success) {
                _uiState.update {
                    it.copy(
                        isTestingCustom = false,
                        customError = "Uji koneksi gagal: ${result?.error ?: "tidak bisa menghubungi resolver"}.",
                    )
                }
                return@launch
            }
            val latest = _uiState.value
            val next = DnsResolverLogic.addOrReplace(latest.resolvers, candidate)
            _uiState.update {
                it.copy(
                    isTestingCustom = false,
                    resolvers = next,
                    customName = "",
                    customAddress = "",
                    customEndpoint = "",
                    customError = null,
                    resolverMessage = "${candidate.name} tersimpan dan berhasil diuji (${result.elapsedMs} ms).",
                )
            }
            persistResolvers(next)
            if (latest.hasSearched) check()
        }
    }

    private fun persistResolvers(resolvers: List<DnsResolverConfig>) {
        viewModelScope.launch {
            runCatching { settingsStore.setDnsResolversJson(DnsResolverLogic.encode(resolvers)) }
        }
    }

    fun onInputChange(value: String) {
        _uiState.update { it.copy(input = value, inputError = null) }
    }

    fun onTypeSelect(type: String) {
        if (type !in com.upwatch.app.domain.logic.DohParser.SUPPORTED_TYPES) return
        if (_uiState.value.type == type) return
        _uiState.update { it.copy(type = type) }
        if (_uiState.value.hasSearched) check()
    }

    fun check() {
        val state = _uiState.value
        val host = DnsInput.normalize(state.input)
        if (host == null) {
            queryJob?.cancel()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    hasSearched = false,
                    queriedHost = null,
                    results = emptyList(),
                    queryError = null,
                    inputError = INPUT_ERROR,
                )
            }
            return
        }
        val type = state.type
        queryJob?.cancel()
        _uiState.update {
            it.copy(
                isLoading = true,
                inputError = null,
                queryError = null,
                queriedHost = host,
                queriedType = type,
                hasSearched = true,
            )
        }
        queryJob = viewModelScope.launch {
            try {
                val results = dohClient.query(_uiState.value.resolvers, host, type)
                _uiState.update { it.copy(isLoading = false, results = results) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        results = emptyList(),
                        queryError = "Tidak bisa menghubungi resolver DNS. Periksa koneksi internet lalu coba lagi.",
                    )
                }
            }
        }
    }

    private companion object {
        const val INPUT_ERROR = "Masukkan nama domain atau alamat IP yang valid, tanpa http:// atau path."
    }
}

// ---------------------------------------------------------------------------
// Traceroute
// ---------------------------------------------------------------------------

enum class TracerouteErrorKind { UNSUPPORTED, TARGET, GENERAL }

data class V2TracerouteUiState(
    val host: String = "api.example.com",
    val maxHops: Int = TracerouteRunner.MAX_HOPS,
    val isRunning: Boolean = false,
    val hops: List<TracerouteHop> = emptyList(),
    val elapsedMs: Long = 0L,
    val error: TracerouteErrorKind? = null,
    val errorMessage: String? = null,
    val isDone: Boolean = false,
)

@HiltViewModel
class V2TracerouteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val runner: TracerouteRunner,
) : ViewModel() {

    private val host: String = savedStateHandle.get<String>("host")
        ?.trim()?.removePrefix("http://")?.removePrefix("https://")?.substringBefore('/')
        ?.takeIf { it.isNotBlank() } ?: "api.example.com"

    private val _uiState = MutableStateFlow(V2TracerouteUiState(host = host))
    val uiState: StateFlow<V2TracerouteUiState> = _uiState.asStateFlow()
    private var traceJob: Job? = null
    private var startedAt: Long = 0L

    init {
        run()
    }

    fun retry() {
        if (_uiState.value.isRunning) return
        run()
    }

    private fun run() {
        traceJob?.cancel()
        _uiState.update {
            it.copy(
                isRunning = true,
                hops = emptyList(),
                elapsedMs = 0L,
                error = null,
                errorMessage = null,
                isDone = false,
            )
        }
        startedAt = System.currentTimeMillis()
        traceJob = viewModelScope.launch {
            try {
                runner.trace(host, maxHops = _uiState.value.maxHops, waitSeconds = 2).collect { hop ->
                    _uiState.update { state ->
                        state.copy(
                            hops = state.hops + hop,
                            elapsedMs = System.currentTimeMillis() - startedAt,
                        )
                    }
                }
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        isDone = true,
                        elapsedMs = System.currentTimeMillis() - startedAt,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: TracerouteUnsupportedException) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        isDone = true,
                        error = TracerouteErrorKind.UNSUPPORTED,
                        errorMessage = "Perangkat ini belum mendukung traceroute",
                    )
                }
            } catch (_: TracerouteTargetException) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        isDone = true,
                        error = TracerouteErrorKind.TARGET,
                        errorMessage = "Host tidak ditemukan atau tidak dapat dijangkau.",
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        isDone = true,
                        error = TracerouteErrorKind.GENERAL,
                        errorMessage = "Traceroute gagal dijalankan. Coba lagi.",
                    )
                }
            }
        }
    }

    fun cancel() {
        traceJob?.cancel()
        traceJob = null
        _uiState.update {
            it.copy(
                isRunning = false,
                isDone = true,
                elapsedMs = if (startedAt > 0L) System.currentTimeMillis() - startedAt else 0L,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Cek Status Global
// ---------------------------------------------------------------------------

data class V2GlobalUiState(
    val input: String = "",
    val isRunning: Boolean = false,
    val hasResult: Boolean = false,
    val localResult: CheckResult? = null,
    val probes: List<com.upwatch.app.domain.logic.GlobalProbe> = emptyList(),
    val probesError: String? = null,
    val verdict: GlobalVerdict? = null,
    val summary: String = "",
    val averageLatencyMs: Double? = null,
    val checkedAt: Long? = null,
    val inputError: String? = null,
    val checkedUrl: String? = null,
)

@HiltViewModel
class V2GlobalViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val checkerFactory: CheckerFactory,
    private val probeProvider: GlobalProbeProvider,
) : ViewModel() {

    private val initialTarget: String = savedStateHandle.get<String>("target").orEmpty()
    private val _uiState = MutableStateFlow(V2GlobalUiState(input = initialTarget))
    val uiState: StateFlow<V2GlobalUiState> = _uiState.asStateFlow()
    val sourceName: String get() = probeProvider.sourceName
    private var job: Job? = null

    init {
        // Hanya auto-cek kalau dibuka dari detail monitor dengan target; dari Home input kosong & idle.
        if (initialTarget.isNotBlank()) check()
    }

    fun onInputChange(value: String) {
        _uiState.update { it.copy(input = value, inputError = null) }
    }

    fun retry() {
        if (_uiState.value.isRunning) return
        check()
    }

    fun check() {
        val state = _uiState.value
        if (state.isRunning) return
        val validation = MonitorValidator.validate(
            name = "Cek Status",
            type = MonitorType.HTTP,
            target = state.input.trim(),
            isNew = false,
        )
        if (validation.targetError != null) {
            _uiState.update {
                it.copy(inputError = "Masukkan tautan yang valid, diawali http:// atau https://.")
            }
            return
        }
        val url = validation.normalizedTarget
        job?.cancel()
        _uiState.update {
            it.copy(
                isRunning = true,
                inputError = null,
                hasResult = false,
                localResult = null,
                probes = emptyList(),
                probesError = null,
                verdict = null,
                summary = "",
                averageLatencyMs = null,
                checkedAt = null,
            )
        }
        job = viewModelScope.launch {
            val monitor = Monitor(name = "Cek Status", type = MonitorType.HTTP, target = url)
            val localDeferred = async {
                try {
                    withTimeout(LOCAL_TIMEOUT_MS) {
                        checkerFactory.create(MonitorType.HTTP).check(monitor)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: TimeoutCancellationException) {
                    CheckResult(
                        timestamp = System.currentTimeMillis(),
                        isSuccess = false,
                        errorType = CheckErrorType.TIMEOUT,
                    )
                } catch (_: Exception) {
                    null
                }
            }
            val probesDeferred = async {
                try {
                    Result.success(probeProvider.probe(url, MAX_PROBES))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            val local = localDeferred.await()
            val probesResult = probesDeferred.await()
            val probes = probesResult.getOrDefault(emptyList())
            val localSuccess = local?.isSuccess
            val verdict = if (probes.isNotEmpty()) GlobalVerdictEvaluator.evaluate(probes, localSuccess) else null
            val summary = if (verdict != null) {
                GlobalVerdictEvaluator.summary(verdict, hostOfTarget(url), localSuccess, probes)
            } else {
                ""
            }
            _uiState.update {
                it.copy(
                    isRunning = false,
                    hasResult = true,
                    localResult = local,
                    probes = probes,
                    probesError = if (probesResult.isFailure) GLOBAL_UNAVAILABLE else null,
                    verdict = verdict,
                    summary = summary,
                    averageLatencyMs = GlobalVerdictEvaluator.averageLatencyMs(probes),
                    checkedAt = System.currentTimeMillis(),
                    checkedUrl = url,
                )
            }
        }
    }

    companion object {
        const val GLOBAL_UNAVAILABLE = "Data lokasi belum bisa diambil. Periksa koneksi internet atau coba lagi nanti."
        const val MAX_PROBES = 5
        const val LOCAL_TIMEOUT_MS = 11_000L
    }
}
