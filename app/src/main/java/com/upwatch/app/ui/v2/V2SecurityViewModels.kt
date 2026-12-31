package com.upwatch.app.ui.v2

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upwatch.app.data.prefs.SecretStore
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.remote.SecurityConnectionResult
import com.upwatch.app.data.remote.SecurityConnectionTester
import com.upwatch.app.data.repository.DemoDataController
import com.upwatch.app.domain.logic.SecurityDemo
import com.upwatch.app.domain.logic.SecurityLogic
import com.upwatch.app.domain.model.AttackCategory
import com.upwatch.app.domain.model.AttackLog
import com.upwatch.app.domain.model.GeoRule
import com.upwatch.app.domain.model.IpRule
import com.upwatch.app.domain.model.IpRuleAction
import com.upwatch.app.domain.model.LogExportFormat
import com.upwatch.app.domain.model.SecurityConfig
import com.upwatch.app.domain.model.SecurityProvider
import com.upwatch.app.domain.model.SecurityTone
import com.upwatch.app.domain.model.TrafficLiveSnapshot
import com.upwatch.app.domain.model.TrafficRange
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private suspend fun SecretStore.readToken(provider: SecurityProvider): String = try {
    get(provider.secretKey).orEmpty()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    ""
}

private fun statusToneOf(label: String): SecurityTone = when {
    label.startsWith("Terhubung") || label.contains("aktif") -> SecurityTone.NORMAL
    else -> SecurityTone.NEUTRAL
}

// ---------------------------------------------------------------------------
// Integrasi Keamanan (WAF)
// ---------------------------------------------------------------------------

enum class SecuritySavePhase { IDLE, SAVING, SAVED }

data class SecurityIntegrationUiState(
    val isLoading: Boolean = true,
    val demoActive: Boolean = false,
    val provider: SecurityProvider = SecurityProvider.CLOUDFLARE,
    val zones: Map<SecurityProvider, String> = emptyMap(),
    val tokens: Map<SecurityProvider, String> = emptyMap(),
    val statuses: Map<SecurityProvider, String> = emptyMap(),
    val statusTones: Map<SecurityProvider, SecurityTone> = emptyMap(),
    val testing: SecurityProvider? = null,
    val ddosAlert: Boolean = true,
    val bruteForceAlert: Boolean = true,
    val underAttackMode: Boolean = false,
    val blockAiScrapers: Boolean = false,
    val ipRules: List<IpRule> = emptyList(),
    val ipAction: IpRuleAction = IpRuleAction.BLOCK,
    val ipInput: String = "",
    val ipError: String? = null,
    val geoRules: Map<String, GeoRule> = emptyMap(),
    val connectedProviders: Set<SecurityProvider> = emptySet(),
    val savePhase: SecuritySavePhase = SecuritySavePhase.IDLE,
    val message: String? = null,
)

@HiltViewModel
class V2SecurityIntegrationViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    private val secretStore: SecretStore,
    private val demoData: DemoDataController,
    private val tester: SecurityConnectionTester,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SecurityIntegrationUiState())
    val uiState: StateFlow<SecurityIntegrationUiState> = _uiState.asStateFlow()
    private var feedbackJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                val persisted = settingsStore.settings.first().securityConfig
                val demo = demoData.securityDemoActive.first()
                val working = SecurityLogic.initialWorkingConfig(persisted, demo)
                val zones = working.zones.toMutableMap()
                val tokens = SecurityProvider.entries.associateWith { secretStore.readToken(it) }.toMutableMap()
                val statuses = mutableMapOf<SecurityProvider, String>()
                val tones = mutableMapOf<SecurityProvider, SecurityTone>()
                for (provider in SecurityProvider.entries) {
                    if (demo) {
                        val credentials = SecurityDemo.demoCredentials(provider)
                        zones[provider] = credentials.zoneValue
                        tokens[provider] = credentials.tokenValue
                        statuses[provider] = credentials.statusLabel
                        tones[provider] = statusToneOf(credentials.statusLabel)
                    } else {
                        statuses[provider] = if (zones[provider].isNullOrBlank()) "Belum diatur" else "Siap diuji"
                        tones[provider] = SecurityTone.NEUTRAL
                    }
                }
                _uiState.value = SecurityIntegrationUiState(
                    isLoading = false,
                    demoActive = demo,
                    provider = working.provider,
                    zones = zones,
                    tokens = tokens,
                    statuses = statuses,
                    statusTones = tones,
                    ddosAlert = working.ddosAlert,
                    bruteForceAlert = working.bruteForceAlert,
                    underAttackMode = working.underAttackMode,
                    blockAiScrapers = working.blockAiScrapers,
                    ipRules = working.ipRules.orEmpty(),
                    geoRules = working.geoRules,
                    connectedProviders = working.connectedProviders,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, message = "Gagal membaca konfigurasi keamanan") }
            }
        }
    }

    fun selectProvider(provider: SecurityProvider) {
        if (_uiState.value.provider == provider) return
        _uiState.update { it.copy(provider = provider) }
    }

    fun updateZone(value: String) = updateDraftForActive { state, provider ->
        state.copy(
            zones = state.zones + (provider to value),
            statuses = state.statuses + (provider to "Belum diuji"),
            statusTones = state.statusTones + (provider to SecurityTone.NEUTRAL),
            connectedProviders = state.connectedProviders - provider,
        )
    }

    fun updateToken(value: String) = updateDraftForActive { state, provider ->
        state.copy(
            tokens = state.tokens + (provider to value),
            statuses = state.statuses + (provider to "Belum diuji"),
            statusTones = state.statusTones + (provider to SecurityTone.NEUTRAL),
            connectedProviders = state.connectedProviders - provider,
        )
    }

    private inline fun updateDraftForActive(transform: (SecurityIntegrationUiState, SecurityProvider) -> SecurityIntegrationUiState) {
        _uiState.update { transform(it, it.provider) }
    }

    fun setDdosAlert(enabled: Boolean) = _uiState.update { it.copy(ddosAlert = enabled) }

    fun setBruteForceAlert(enabled: Boolean) = _uiState.update { it.copy(bruteForceAlert = enabled) }

    fun setUnderAttackMode(enabled: Boolean) = _uiState.update { it.copy(underAttackMode = enabled) }

    fun setBlockAiScrapers(enabled: Boolean) = _uiState.update { it.copy(blockAiScrapers = enabled) }

    fun selectIpAction(action: IpRuleAction) = _uiState.update { it.copy(ipAction = action) }

    fun onIpInputChange(value: String) = _uiState.update { it.copy(ipInput = value, ipError = null) }

    fun addIpRule() {
        val state = _uiState.value
        if (state.savePhase != SecuritySavePhase.IDLE) return
        val error = SecurityLogic.validateIpRule(state.ipInput)
        if (error != null) {
            _uiState.update { it.copy(ipError = error) }
            return
        }
        val next = SecurityLogic.addIpRule(SecurityConfig(ipRules = state.ipRules), state.ipAction, state.ipInput)
        _uiState.update { it.copy(ipRules = next.ipRules.orEmpty(), ipInput = "", ipError = null) }
    }

    fun removeIpRule(cidr: String) {
        val next = SecurityLogic.removeIpRule(SecurityConfig(ipRules = _uiState.value.ipRules), cidr)
        _uiState.update { it.copy(ipRules = next.ipRules.orEmpty()) }
    }

    fun testConnection() {
        val state = _uiState.value
        if (state.testing != null || state.savePhase != SecuritySavePhase.IDLE) return
        val provider = state.provider
        val zone = state.zones[provider].orEmpty().trim()
        val token = state.tokens[provider].orEmpty().trim()
        if (zone.isEmpty()) {
            _uiState.update {
                it.copy(
                    statuses = it.statuses + (provider to "Isi ${provider.zoneLabel} dulu"),
                    statusTones = it.statusTones + (provider to SecurityTone.DOWN),
                )
            }
            return
        }
        if (!state.demoActive && token.isEmpty()) {
            _uiState.update {
                it.copy(
                    statuses = it.statuses + (provider to "Isi ${provider.tokenLabel} dulu"),
                    statusTones = it.statusTones + (provider to SecurityTone.DOWN),
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                testing = provider,
                statuses = it.statuses + (provider to "Menguji koneksi..."),
                statusTones = it.statusTones + (provider to SecurityTone.NEUTRAL),
            )
        }
        viewModelScope.launch {
            val (label, tone) = if (state.demoActive) {
                delay(700)
                "Terhubung \u00b7 38 ms" to SecurityTone.NORMAL
            } else {
                when (val result = runConnectionTest(provider, zone, token)) {
                    is SecurityConnectionResult.Connected -> "Terhubung \u00b7 ${result.latencyMs} ms" to SecurityTone.NORMAL
                    is SecurityConnectionResult.Failed -> "Gagal \u00b7 ${result.message}" to SecurityTone.DOWN
                }
            }
            _uiState.update {
                it.copy(
                    testing = null,
                    statuses = it.statuses + (provider to label),
                    statusTones = it.statusTones + (provider to tone),
                    // Hanya uji koneksi yang berhasil yang membuka aksi mitigasi setelah disimpan.
                    connectedProviders = if (tone == SecurityTone.NORMAL) {
                        it.connectedProviders + provider
                    } else {
                        it.connectedProviders - provider
                    },
                )
            }
        }
    }

    private suspend fun runConnectionTest(provider: SecurityProvider, zone: String, token: String): SecurityConnectionResult = try {
        tester.test(provider, zone, token)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        SecurityConnectionResult.Failed("Uji koneksi gagal")
    }

    fun save() {
        val state = _uiState.value
        if (state.savePhase != SecuritySavePhase.IDLE || state.testing != null) return
        val config = SecurityConfig(
            provider = state.provider,
            zones = state.zones.filterValues { it.isNotBlank() },
            ddosAlert = state.ddosAlert,
            bruteForceAlert = state.bruteForceAlert,
            underAttackMode = state.underAttackMode,
            blockAiScrapers = state.blockAiScrapers,
            ipRules = state.ipRules,
            geoRules = state.geoRules,
            connectedProviders = state.connectedProviders,
        )
        _uiState.update { it.copy(savePhase = SecuritySavePhase.SAVING) }
        viewModelScope.launch {
            try {
                settingsStore.setSecurityConfig(config)
                for (provider in SecurityProvider.entries) {
                    secretStore.put(provider.secretKey, state.tokens[provider]?.takeIf { it.isNotBlank() })
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(savePhase = SecuritySavePhase.IDLE, message = "Gagal menyimpan konfigurasi keamanan") }
                return@launch
            }
            delay(600)
            _uiState.update { it.copy(savePhase = SecuritySavePhase.SAVED) }
            delay(1400)
            _uiState.update { if (it.savePhase == SecuritySavePhase.SAVED) it.copy(savePhase = SecuritySavePhase.IDLE) else it }
        }
    }

    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }
}

// ---------------------------------------------------------------------------
// Keamanan Server
// ---------------------------------------------------------------------------

data class SecurityServerUiState(
    val isLoading: Boolean = true,
    val demoActive: Boolean = false,
    val config: SecurityConfig = SecurityConfig(),
    val lastSyncLabel: String? = null,
    val syncing: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class V2SecurityServerViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    private val secretStore: SecretStore,
    private val demoData: DemoDataController,
    private val tester: SecurityConnectionTester,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SecurityServerUiState())
    val uiState: StateFlow<SecurityServerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                settingsStore.settings.collect { settings ->
                    _uiState.update { it.copy(isLoading = false, config = settings.securityConfig) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, message = "Gagal membaca pengaturan keamanan") }
            }
        }
        viewModelScope.launch {
            try {
                demoData.securityDemoActive.collect { demo ->
                    _uiState.update { state ->
                        state.copy(
                            demoActive = demo,
                            lastSyncLabel = when {
                                demo -> state.lastSyncLabel ?: "Sinkron 1 mnt lalu"
                                else -> null
                            },
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
    }

    fun selectProvider(provider: SecurityProvider) {
        if (_uiState.value.config.provider == provider) return
        updateConfig { it.copy(provider = provider) }
    }

    fun setUnderAttackMode(enabled: Boolean) = updateConfig(requireConnected = true) {
        it.copy(underAttackMode = enabled)
    }

    fun setBlockAiScrapers(enabled: Boolean) = updateConfig(requireConnected = true) {
        it.copy(blockAiScrapers = enabled)
    }

    fun cycleGeoRule(code: String) = updateConfig(requireConnected = true) {
        SecurityLogic.cycleGeoRule(it, code)
    }

    private fun updateConfig(
        requireConnected: Boolean = false,
        transform: (SecurityConfig) -> SecurityConfig,
    ) {
        val current = _uiState.value
        if (requireConnected && !SecurityLogic.canControl(current.config, current.demoActive)) {
            _uiState.update {
                it.copy(message = "Hubungkan ${current.config.provider.displayName} di Integrasi Keamanan dulu.")
            }
            return
        }
        val previous = current.config
        val next = transform(previous)
        _uiState.update { it.copy(config = next) }
        viewModelScope.launch {
            try {
                settingsStore.setSecurityConfig(next)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(config = previous, message = "Gagal menyimpan pengaturan keamanan") }
            }
        }
    }

    fun pullData() {
        val state = _uiState.value
        if (state.syncing) return
        _uiState.update { it.copy(syncing = true) }
        viewModelScope.launch {
            if (state.demoActive) {
                delay(900)
                _uiState.update { it.copy(syncing = false, lastSyncLabel = "Sinkron baru saja") }
                return@launch
            }
            val provider = state.config.provider
            try {
                val zone = state.config.zones[provider].orEmpty()
                val token = secretStore.readToken(provider)
                if (zone.isBlank() || token.isBlank()) {
                    _uiState.update {
                        it.copy(
                            syncing = false,
                            message = "Lengkapi kredensial ${provider.displayName} di Integrasi Keamanan",
                        )
                    }
                    return@launch
                }
                when (val result = tester.test(provider, zone, token)) {
                    is SecurityConnectionResult.Connected -> {
                        val verified = _uiState.value.config.let { config ->
                            if (provider in config.connectedProviders) config
                            else config.copy(connectedProviders = config.connectedProviders + provider)
                        }
                        runCatching { settingsStore.setSecurityConfig(verified) }
                        _uiState.update {
                            it.copy(
                                config = verified,
                                syncing = false,
                                lastSyncLabel = "Sinkron baru saja",
                                message = "Koneksi ${provider.displayName} terverifikasi (${result.latencyMs} ms)",
                            )
                        }
                    }
                    is SecurityConnectionResult.Failed -> _uiState.update {
                        it.copy(syncing = false, message = result.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(syncing = false, message = "Gagal menghubungi penyedia keamanan") }
            }
        }
    }

    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }
}

// ---------------------------------------------------------------------------
// Analisis Trafik
// ---------------------------------------------------------------------------

data class TrafficAnalysisUiState(
    val isLoading: Boolean = true,
    val demoActive: Boolean = false,
    val range: TrafficRange = TrafficRange.DAY,
    val aiBlocked: Boolean = false,
    val live: TrafficLiveSnapshot? = null,
    val message: String? = null,
)

@HiltViewModel
class V2TrafficAnalysisViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    private val demoData: DemoDataController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrafficAnalysisUiState())
    val uiState: StateFlow<TrafficAnalysisUiState> = _uiState.asStateFlow()
    private var liveJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                settingsStore.settings.collect { settings ->
                    _uiState.update { it.copy(aiBlocked = settings.securityConfig.blockAiScrapers) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
        viewModelScope.launch {
            try {
                demoData.securityDemoActive.collect { demo ->
                    liveJob?.cancel()
                    liveJob = null
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            demoActive = demo,
                            live = if (demo) SecurityDemo.initialLiveSnapshot() else null,
                        )
                    }
                    if (demo) startLiveTicker()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun setRange(range: TrafficRange) {
        _uiState.update { it.copy(range = range) }
    }

    fun toggleAiBlock() {
        val target = !_uiState.value.aiBlocked
        _uiState.update { it.copy(aiBlocked = target) }
        viewModelScope.launch {
            try {
                val current = settingsStore.settings.first().securityConfig
                settingsStore.setSecurityConfig(current.copy(blockAiScrapers = target))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(aiBlocked = !target, message = "Gagal menyimpan pengaturan blokir AI")
                }
            }
        }
    }

    private fun startLiveTicker() {
        liveJob = viewModelScope.launch {
            var seed = 20261230L
            var eventIndex = 3
            while (true) {
                delay(1500)
                seed = seed * 6364136223846793005L + 1442695040888963407L
                val a = ((seed ushr 33).toInt() and 0x7fffffff)
                val b = ((seed ushr 17).toInt() and 0x7fffffff)
                val c = ((seed ushr 9).toInt() and 0x7fffffff)
                val rps = 114 + a % 68
                val connections = 31 + b % 19
                val latency = 19 + c % 14
                val event = SecurityDemo.streamEvents[eventIndex % SecurityDemo.streamEvents.size]
                eventIndex++
                _uiState.update { state ->
                    val live = state.live ?: return@update state
                    state.copy(
                        live = SecurityDemo.advanceLiveSnapshot(live, rps, connections, latency, event),
                    )
                }
            }
        }
    }

    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }
}

// ---------------------------------------------------------------------------
// Log Serangan
// ---------------------------------------------------------------------------

data class AttackLogUiState(
    val isLoading: Boolean = true,
    val demoActive: Boolean = false,
    val aiBlocked: Boolean = false,
    val provider: SecurityProvider = SecurityProvider.CLOUDFLARE,
    val query: String = "",
    val category: AttackCategory? = null,
    val rows: List<AttackLog> = emptyList(),
    val pulling: Boolean = false,
    val footerMessage: String? = null,
    val message: String? = null,
)

@HiltViewModel
class V2AttackLogViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    private val secretStore: SecretStore,
    private val demoData: DemoDataController,
    private val tester: SecurityConnectionTester,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AttackLogUiState())
    val uiState: StateFlow<AttackLogUiState> = _uiState.asStateFlow()
    private var footerJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                combine(settingsStore.settings, demoData.securityDemoActive) { settings, demo ->
                    Triple(settings.securityConfig.blockAiScrapers, settings.securityConfig.provider, demo)
                }.collect { (aiBlocked, provider, demo) ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            aiBlocked = aiBlocked,
                            provider = provider,
                            demoActive = demo,
                        ).withFilteredRows()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, message = "Gagal membaca log serangan") }
            }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value).withFilteredRows() }
    }

    fun selectCategory(category: AttackCategory?) {
        if (_uiState.value.category == category) return
        _uiState.update { it.copy(category = category).withFilteredRows() }
    }

    private fun AttackLogUiState.withFilteredRows(): AttackLogUiState {
        val all = if (demoActive) SecurityDemo.attackLogs(aiBlocked) else emptyList()
        return copy(rows = SecurityLogic.filterAttackLogs(all, query, category))
    }

    fun pullLogs() {
        val state = _uiState.value
        if (state.pulling) return
        _uiState.update { it.copy(pulling = true) }
        viewModelScope.launch {
            if (state.demoActive) {
                delay(700)
                _uiState.update { it.copy(pulling = false) }
                showFooter("Log Diperbarui", 1400)
                return@launch
            }
            try {
                val config = settingsStore.settings.first().securityConfig
                val provider = config.provider
                val zone = config.zones[provider].orEmpty()
                val token = secretStore.readToken(provider)
                if (zone.isBlank() || token.isBlank()) {
                    _uiState.update {
                        it.copy(
                            pulling = false,
                            message = "Lengkapi kredensial ${provider.displayName} di Integrasi Keamanan",
                        )
                    }
                    return@launch
                }
                when (val result = tester.test(provider, zone, token)) {
                    is SecurityConnectionResult.Connected -> _uiState.update {
                        it.copy(pulling = false, message = "Koneksi ${provider.displayName} terverifikasi (${result.latencyMs} ms)")
                    }
                    is SecurityConnectionResult.Failed -> _uiState.update {
                        it.copy(pulling = false, message = result.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(pulling = false, message = "Gagal menghubungi penyedia keamanan") }
            }
        }
    }

    /** Dipanggil saat tombol ekspor ditekan; SAF lalu menulis isi [AttackLogExport]. */
    fun startExport(format: LogExportFormat) {
        showFooter("Log ${format.label} siap diekspor", 1500)
    }

    fun exportFinished(format: LogExportFormat, success: Boolean) {
        _uiState.update {
            it.copy(message = if (success) "Log ${format.label} tersimpan" else "Gagal menyimpan log ${format.label}")
        }
    }

    private fun showFooter(text: String, durationMs: Long) {
        footerJob?.cancel()
        _uiState.update { it.copy(footerMessage = text) }
        footerJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { if (it.footerMessage == text) it.copy(footerMessage = null) else it }
        }
    }

    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }
}
