package com.upwatch.app.ui.monitor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.remote.CheckerFactory
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.MonitorFormValidation
import com.upwatch.app.domain.logic.MonitorValidator
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/** Pilihan interval pengecekan yang diizinkan PRD §6. */
val IntervalOptions: List<Int> = listOf(15, 30, 60, 180)

/** State lengkap form Tambah/Ubah monitor; field mentah disimpan sebagai teks biar validasi live. */
data class AddEditMonitorUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val loadError: String? = null,
    val name: String = "",
    val type: MonitorType = MonitorType.HTTP,
    val target: String = "",
    val intervalMinutes: Int = 15,
    val advancedExpanded: Boolean = false,
    val httpMethod: HttpMethod = HttpMethod.GET,
    val timeoutText: String = "10000",
    val expectedStatusMinText: String = "200",
    val expectedStatusMaxText: String = "399",
    val keyword: String = "",
    val slowThresholdText: String = "2000",
    val failureThreshold: Int = 1,
    val ignoreSslErrors: Boolean = false,
    val validation: MonitorFormValidation = MonitorFormValidation(),
    val isTesting: Boolean = false,
    val testResult: CheckResult? = null,
    val testError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
    val saved: Boolean = false,
)

/**
 * ViewModel form Tambah/Ubah monitor (FR-01/FR-02): validasi live, tes tanpa simpan,
 * simpan + check pertama, dan pemulihan form lewat SavedStateHandle.
 */
@HiltViewModel
class AddEditMonitorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: MonitorRepository,
    private val checkerFactory: CheckerFactory,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val monitorId: Long = readMonitorId()
    private val isEditing: Boolean = monitorId > 0L

    private val _uiState = MutableStateFlow(AddEditMonitorUiState(isEditing = isEditing))
    val uiState: StateFlow<AddEditMonitorUiState> = _uiState.asStateFlow()

    private var originalMonitor: Monitor? = null
    private var existingMonitors: List<Monitor> = emptyList()
    private var testJob: Job? = null

    init {
        val restored = savedStateHandle.get<Boolean>(KEY_INITIALIZED) == true
        if (isEditing) {
            val base = if (restored) formStateFromHandle() else AddEditMonitorUiState()
            _uiState.value = base.copy(isEditing = true, isLoading = true)
            loadOriginal(applyToForm = !restored)
        } else {
            val base = if (restored) formStateFromHandle() else AddEditMonitorUiState()
            _uiState.value = base.copy(isEditing = false, isLoading = false)
            savedStateHandle[KEY_INITIALIZED] = true
            revalidate()
            applyDefaultInterval()
        }
        observeExistingMonitors()
    }

    /** Form tambah baru pakai interval default dari Pengaturan; pilihan user yang eksplisit menang. */
    private fun applyDefaultInterval() {
        viewModelScope.launch {
            try {
                val minutes = settingsStore.settings.first().defaultIntervalMinutes
                if (minutes !in IntervalOptions || savedStateHandle.get<Int>(KEY_INTERVAL) != null) {
                    return@launch
                }
                savedStateHandle[KEY_INTERVAL] = minutes
                _uiState.value = _uiState.value.copy(intervalMinutes = minutes)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Gagal baca setting cukup pakai default 15 dari state awal.
            }
        }
    }

    // --- Aksi field ---

    fun onNameChange(value: String) {
        savedStateHandle[KEY_NAME] = value
        updateField { it.copy(name = value) }
    }

    fun onTypeChange(value: MonitorType) {
        savedStateHandle[KEY_TYPE] = value.name
        updateField { it.copy(type = value) }
    }

    fun onTargetChange(value: String) {
        savedStateHandle[KEY_TARGET] = value
        updateField { it.copy(target = value) }
    }

    fun onIntervalChange(minutes: Int) {
        if (minutes !in IntervalOptions) return
        savedStateHandle[KEY_INTERVAL] = minutes
        updateField { it.copy(intervalMinutes = minutes) }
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
        updateField { it.copy(timeoutText = value) }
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

    // --- Aksi utama ---

    /** Jalankan satu check tanpa menyimpan (FR-02); dibatasi timeout monitor + 1 detik. */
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
                // Checker langsung (bukan CheckRunner) supaya satu percobaan dan hasil <= timeout + 1 dtk.
                val result = withTimeout(monitor.timeoutMs + TEST_TIMEOUT_GRACE_MS) {
                    checkerFactory.create(monitor.type).check(monitor)
                }
                _uiState.value = _uiState.value.copy(isTesting = false, testResult = result)
            } catch (_: TimeoutCancellationException) {
                // Pesan ramah dirakit UI dari errorType supaya teks tetap di strings.xml.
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

    /** Simpan form; monitor baru langsung menjalani check pertama sebelum layar ditutup. */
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
                        // Harus selesai sebelum pop: viewModelScope ikut mati saat route ditutup.
                        repository.checkMonitor(id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Monitor sudah tersimpan; kegagalan cek pertama bukan alasan bikin duplikat.
                    }
                }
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

    private fun updateField(transform: (AddEditMonitorUiState) -> AddEditMonitorUiState) {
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

    private fun validate(state: AddEditMonitorUiState): MonitorFormValidation = MonitorValidator.validate(
        name = state.name,
        type = state.type,
        target = state.target,
        timeoutText = state.timeoutText,
        statusMinText = state.expectedStatusMinText,
        statusMaxText = state.expectedStatusMaxText,
        slowThresholdText = state.slowThresholdText,
        existingTargets = existingMonitors
            .filter { it.id != monitorId }
            .map { it.type to it.target },
        isNew = !isEditing,
        monitorCount = existingMonitors.size,
    )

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
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        loadFailed = true,
                        loadError = null,
                    )
                    return@launch
                }
                originalMonitor = monitor
                val current = _uiState.value
                val next = if (applyToForm) {
                    current.copy(
                        isEditing = true,
                        isLoading = false,
                        loadFailed = false,
                        loadError = null,
                        name = monitor.name,
                        type = monitor.type,
                        target = monitor.target,
                        intervalMinutes = monitor.intervalMinutes.takeIf { it in IntervalOptions } ?: 15,
                        httpMethod = monitor.httpMethod,
                        timeoutText = monitor.timeoutMs.toString(),
                        expectedStatusMinText = monitor.expectedStatusMin.toString(),
                        expectedStatusMaxText = monitor.expectedStatusMax.toString(),
                        keyword = monitor.keyword.orEmpty(),
                        slowThresholdText = monitor.slowThresholdMs.toString(),
                        failureThreshold = monitor.failureThreshold.coerceIn(1, 3),
                        ignoreSslErrors = monitor.ignoreSslErrors,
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
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    loadFailed = true,
                    loadError = e.message,
                )
            }
        }
    }

    private fun buildMonitor(state: AddEditMonitorUiState, original: Monitor?): Monitor {
        val validation = state.validation
        val timeout = state.timeoutText.trim().toIntOrNull() ?: DEFAULT_TIMEOUT_MS
        val statusMin = state.expectedStatusMinText.trim().toIntOrNull() ?: DEFAULT_STATUS_MIN
        val statusMax = state.expectedStatusMaxText.trim().toIntOrNull() ?: DEFAULT_STATUS_MAX
        val slow = state.slowThresholdText.trim().toIntOrNull() ?: DEFAULT_SLOW_THRESHOLD_MS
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
            intervalMinutes = state.intervalMinutes,
            intervalSeconds = state.intervalMinutes * 60,
            timeoutMs = timeout,
            expectedStatusMin = if (state.type == MonitorType.HTTP) statusMin else DEFAULT_STATUS_MIN,
            expectedStatusMax = if (state.type == MonitorType.HTTP) statusMax else DEFAULT_STATUS_MAX,
            keyword = if (state.type == MonitorType.HTTP) state.keyword.trim().ifBlank { null } else null,
            slowThresholdMs = slow,
            failureThreshold = state.failureThreshold.coerceIn(1, 3),
            ignoreSslErrors = if (state.type == MonitorType.HTTP) state.ignoreSslErrors else false,
        )
    }

    private fun readMonitorId(): Long = when (val raw = savedStateHandle.get<Any>(KEY_MONITOR_ID)) {
        is Long -> raw
        is Int -> raw.toLong()
        is String -> raw.toLongOrNull() ?: -1L
        else -> -1L
    }

    private fun formStateFromHandle(): AddEditMonitorUiState = AddEditMonitorUiState(
        isEditing = isEditing,
        name = savedStateHandle.get<String>(KEY_NAME) ?: "",
        type = enumFromHandle(KEY_TYPE, MonitorType.HTTP),
        target = savedStateHandle.get<String>(KEY_TARGET) ?: "",
        intervalMinutes = (savedStateHandle.get<Int>(KEY_INTERVAL) ?: 15).takeIf { it in IntervalOptions } ?: 15,
        advancedExpanded = savedStateHandle.get<Boolean>(KEY_ADVANCED) ?: false,
        httpMethod = enumFromHandle(KEY_METHOD, HttpMethod.GET),
        timeoutText = savedStateHandle.get<String>(KEY_TIMEOUT) ?: DEFAULT_TIMEOUT_MS.toString(),
        expectedStatusMinText = savedStateHandle.get<String>(KEY_STATUS_MIN) ?: DEFAULT_STATUS_MIN.toString(),
        expectedStatusMaxText = savedStateHandle.get<String>(KEY_STATUS_MAX) ?: DEFAULT_STATUS_MAX.toString(),
        keyword = savedStateHandle.get<String>(KEY_KEYWORD) ?: "",
        slowThresholdText = savedStateHandle.get<String>(KEY_SLOW) ?: DEFAULT_SLOW_THRESHOLD_MS.toString(),
        failureThreshold = (savedStateHandle.get<Int>(KEY_FAILURE_THRESHOLD) ?: 1).coerceIn(1, 3),
        ignoreSslErrors = savedStateHandle.get<Boolean>(KEY_IGNORE_SSL) ?: false,
    )

    private fun persistForm(state: AddEditMonitorUiState) {
        savedStateHandle[KEY_NAME] = state.name
        savedStateHandle[KEY_TYPE] = state.type.name
        savedStateHandle[KEY_TARGET] = state.target
        savedStateHandle[KEY_INTERVAL] = state.intervalMinutes
        savedStateHandle[KEY_ADVANCED] = state.advancedExpanded
        savedStateHandle[KEY_METHOD] = state.httpMethod.name
        savedStateHandle[KEY_TIMEOUT] = state.timeoutText
        savedStateHandle[KEY_STATUS_MIN] = state.expectedStatusMinText
        savedStateHandle[KEY_STATUS_MAX] = state.expectedStatusMaxText
        savedStateHandle[KEY_KEYWORD] = state.keyword
        savedStateHandle[KEY_SLOW] = state.slowThresholdText
        savedStateHandle[KEY_FAILURE_THRESHOLD] = state.failureThreshold
        savedStateHandle[KEY_IGNORE_SSL] = state.ignoreSslErrors
    }

    private inline fun <reified T : Enum<T>> enumFromHandle(key: String, default: T): T {
        val name = savedStateHandle.get<String>(key) ?: return default
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    private companion object {
        const val KEY_MONITOR_ID = "monitorId"
        const val KEY_INITIALIZED = "form_initialized"
        const val KEY_NAME = "form_name"
        const val KEY_TYPE = "form_type"
        const val KEY_TARGET = "form_target"
        const val KEY_INTERVAL = "form_interval"
        const val KEY_ADVANCED = "form_advanced"
        const val KEY_METHOD = "form_method"
        const val KEY_TIMEOUT = "form_timeout"
        const val KEY_STATUS_MIN = "form_status_min"
        const val KEY_STATUS_MAX = "form_status_max"
        const val KEY_KEYWORD = "form_keyword"
        const val KEY_SLOW = "form_slow"
        const val KEY_FAILURE_THRESHOLD = "form_failure_threshold"
        const val KEY_IGNORE_SSL = "form_ignore_ssl"

        const val DEFAULT_TIMEOUT_MS = 10_000
        const val DEFAULT_STATUS_MIN = 200
        const val DEFAULT_STATUS_MAX = 399
        const val DEFAULT_SLOW_THRESHOLD_MS = 2_000
        const val TEST_TIMEOUT_GRACE_MS = 1_000L
    }
}
