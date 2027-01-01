package com.upwatch.app.ui.v2

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upwatch.app.BuildConfig
import com.upwatch.app.data.export.DataExportManager
import com.upwatch.app.data.export.ExportOptions
import com.upwatch.app.data.local.AppBackgroundStore
import com.upwatch.app.data.prefs.SecretStore
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.remote.UpdateCheckResult
import com.upwatch.app.data.remote.UpdateChecker
import com.upwatch.app.data.remote.UpdateInfo
import com.upwatch.app.data.repository.AlertDispatcher
import com.upwatch.app.data.repository.DemoDataController
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.ExportCoverage
import com.upwatch.app.domain.logic.ExportEstimator
import com.upwatch.app.domain.logic.IntervalOptionsLogic
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.SettingsOptions
import com.upwatch.app.domain.model.StatusColorSlot
import com.upwatch.app.domain.model.ThemeMode
import com.upwatch.app.notifications.MonitorNotifier
import com.upwatch.app.ui.theme.AccentPreset
import com.upwatch.app.ui.theme.ThemeBuilder
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Pengaturan
// ---------------------------------------------------------------------------

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class Failed(val message: String) : UpdateUiState
    data object NotConfigured : UpdateUiState
}

data class ExportUiState(
    val json: Boolean = true,
    val coverage: ExportCoverage? = null,
    val exporting: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
) {
    val estimateBytes: Long? get() = coverage?.let { ExportEstimator.estimateBytes(it, json) }
}

data class V2SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val updateState: UpdateUiState = UpdateUiState.Idle,
    val exportState: ExportUiState = ExportUiState(),
    val isClearingHistory: Boolean = false,
    val isDemoBusy: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class V2SettingsViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    private val repository: MonitorRepository,
    private val demoData: DemoDataController,
    private val updateChecker: UpdateChecker,
    private val exportManager: DataExportManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(V2SettingsUiState())
    val uiState: StateFlow<V2SettingsUiState> = _uiState.asStateFlow()
    private var exportJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                settingsStore.settings.collect { settings ->
                    _uiState.value = _uiState.value.copy(settings = settings)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal membaca pengaturan")
            }
        }
        checkUpdate(manual = false)
    }

    // --- Setting umum ---

    fun setNotifyOnDown(enabled: Boolean) = writeSetting { settingsStore.setNotifyOnDown(enabled) }
    fun setNotifyOnRecovery(enabled: Boolean) = writeSetting { settingsStore.setNotifyOnRecovery(enabled) }
    fun setNotifyOnSlow(enabled: Boolean) = writeSetting { settingsStore.setNotifyOnSlow(enabled) }
    fun setNotifyOnSsl(enabled: Boolean) = writeSetting { settingsStore.setNotifyOnSsl(enabled) }
    fun setLiveModeEnabled(enabled: Boolean) = writeSetting { settingsStore.setLiveModeEnabled(enabled) }

    fun setDefaultIntervalSeconds(seconds: Int) {
        if (!IntervalOptionsLogic.isValidSeconds(seconds)) return
        writeSetting { settingsStore.setDefaultIntervalSeconds(seconds) }
    }

    /** Master switch Notifikasi Push: DOWN, pulih, lambat, dan SSL ikut saklar yang sama. */
    fun setPushEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsStore.setNotifyOnDown(enabled)
                settingsStore.setNotifyOnRecovery(enabled)
                settingsStore.setNotifyOnSlow(enabled)
                settingsStore.setNotifyOnSsl(enabled)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menyimpan pengaturan")
            }
        }
    }

    fun setRetentionDays(days: Int) {
        if (days !in SettingsOptions.RetentionDays) return
        writeSetting { settingsStore.setRetentionDays(days) }
    }

    fun messageShown() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    // --- Riwayat & data demo ---

    fun clearHistory() {
        if (_uiState.value.isClearingHistory) return
        _uiState.value = _uiState.value.copy(isClearingHistory = true)
        viewModelScope.launch {
            try {
                repository.clearAllHistory()
                _uiState.value = _uiState.value.copy(
                    isClearingHistory = false,
                    message = "Semua riwayat berhasil dihapus",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isClearingHistory = false,
                    message = "Gagal menghapus riwayat",
                )
            }
        }
    }

    fun seedDemoData() {
        if (_uiState.value.isDemoBusy) return
        _uiState.value = _uiState.value.copy(isDemoBusy = true)
        viewModelScope.launch {
            try {
                val ids = demoData.seedDemoData(System.currentTimeMillis())
                _uiState.value = _uiState.value.copy(
                    isDemoBusy = false,
                    message = "Data demo ditambahkan (${ids.size} monitor)",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isDemoBusy = false, message = "Gagal menambah data demo")
            }
        }
    }

    fun deleteDemoData() {
        if (_uiState.value.isDemoBusy) return
        _uiState.value = _uiState.value.copy(isDemoBusy = true)
        viewModelScope.launch {
            try {
                val count = demoData.deleteDemoData()
                _uiState.value = _uiState.value.copy(
                    isDemoBusy = false,
                    message = "Data demo dihapus ($count monitor)",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isDemoBusy = false, message = "Gagal menghapus data demo")
            }
        }
    }

    // --- Pembaruan aplikasi ---

    fun checkUpdate(manual: Boolean = true) {
        if (_uiState.value.updateState == UpdateUiState.Checking) return
        _uiState.value = _uiState.value.copy(updateState = UpdateUiState.Checking)
        viewModelScope.launch {
            val result = try {
                updateChecker.check(manual)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                UpdateCheckResult.Failed("Tidak bisa memeriksa pembaruan")
            }
            val next = when (result) {
                UpdateCheckResult.NotConfigured -> UpdateUiState.NotConfigured
                UpdateCheckResult.UpToDate -> UpdateUiState.UpToDate
                is UpdateCheckResult.Available -> UpdateUiState.Available(result.info)
                is UpdateCheckResult.Failed -> UpdateUiState.Failed(result.message)
            }
            _uiState.value = _uiState.value.copy(updateState = next)
        }
    }

    // --- Ekspor data ---

    fun openExport() {
        _uiState.value = _uiState.value.copy(
            exportState = _uiState.value.exportState.copy(
                error = null,
                exporting = false,
                saved = false,
                coverage = null,
            ),
        )
        refreshCoverage()
    }

    fun setExportJson(json: Boolean) {
        _uiState.value = _uiState.value.copy(
            exportState = _uiState.value.exportState.copy(json = json, error = null, saved = false),
        )
    }

    private fun refreshCoverage() {
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            val now = System.currentTimeMillis()
            val coverage = try {
                exportManager.estimateCoverage(now - EXPORT_RANGE_DAYS * DAY_MS, now)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            _uiState.value = _uiState.value.copy(
                exportState = _uiState.value.exportState.copy(coverage = coverage),
            )
        }
    }

    fun exportFileName(): String {
        val exp = _uiState.value.exportState
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        return "upwatch-export-$stamp.${if (exp.json) "json" else "csv"}"
    }

    fun exportMimeType(): String = if (_uiState.value.exportState.json) "application/json" else "text/csv"

    fun exportTo(uri: android.net.Uri) {
        val exp = _uiState.value.exportState
        if (exp.exporting) return
        _uiState.value = _uiState.value.copy(exportState = exp.copy(exporting = true, error = null, saved = false))
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            // JSON = struktur lengkap (konfigurasi + riwayat + insiden 30 hari); CSV = tabel riwayat saja.
            val options = ExportOptions(
                json = exp.json,
                includeChecks = true,
                includeConfig = exp.json,
                includeIncidents = exp.json,
                fromMillis = now - EXPORT_RANGE_DAYS * DAY_MS,
                toMillis = now,
            )
            val result = exportManager.export(uri, options, BuildConfig.VERSION_NAME)
            _uiState.value = if (result.isSuccess) {
                _uiState.value.copy(
                    exportState = _uiState.value.exportState.copy(exporting = false, saved = true, error = null),
                )
            } else {
                _uiState.value.copy(
                    exportState = _uiState.value.exportState.copy(
                        exporting = false,
                        saved = false,
                        error = "Gagal mengekspor data. Coba lagi.",
                    ),
                )
            }
        }
    }

    /** Dipanggil UI setelah label "Tersimpan!" ditampilkan 1,2 detik. */
    fun exportSavedShown() {
        _uiState.value = _uiState.value.copy(
            exportState = _uiState.value.exportState.copy(saved = false),
        )
    }

    fun exportFailed(message: String?) {
        _uiState.value = _uiState.value.copy(
            exportState = _uiState.value.exportState.copy(
                exporting = false,
                saved = false,
                error = message ?: "Gagal mengekspor data",
            ),
        )
    }

    private companion object {
        const val EXPORT_RANGE_DAYS = 30L
    }

    private fun writeSetting(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menyimpan pengaturan")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Tema & Warna
// ---------------------------------------------------------------------------

data class V2ThemeUiState(
    val settings: AppSettings = AppSettings(),
    val message: String? = null,
)

@HiltViewModel
class V2ThemeViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(V2ThemeUiState())
    val uiState: StateFlow<V2ThemeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                settingsStore.settings.collect { settings ->
                    _uiState.value = _uiState.value.copy(settings = settings)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal membaca pengaturan tema")
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) = writeSetting { settingsStore.setThemeMode(mode) }
    fun setAmoled(enabled: Boolean) = writeSetting { settingsStore.setAmoled(enabled) }
    fun setDynamicColor(enabled: Boolean) = writeSetting { settingsStore.setDynamicColor(enabled) }
    fun setAccent(argb: Long) = writeSetting { settingsStore.setAccentArgb(argb) }
    fun setStatusColor(slot: StatusColorSlot, argb: Long?) = writeSetting { settingsStore.setStatusColor(slot, argb) }
    fun setColorBlindSafe(enabled: Boolean) = writeSetting { settingsStore.setColorBlindSafe(enabled) }
    fun setBackgroundId(id: String) = writeSetting { settingsStore.setBackgroundId(id) }
    fun setReduceEffects(enabled: Boolean) = writeSetting { settingsStore.setReduceEffects(enabled) }

    /** Simpan foto galeri sebagai latar kustom (menimpa foto lama) lalu aktifkan. */
    fun pickBackgroundPhoto(uri: Uri) {
        viewModelScope.launch {
            try {
                if (!AppBackgroundStore.save(appContext, uri)) {
                    _uiState.value = _uiState.value.copy(message = "Gagal membaca foto. Coba foto lain.")
                    return@launch
                }
                settingsStore.setCustomBackground(System.currentTimeMillis())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menyimpan foto latar")
            }
        }
    }

    fun setLauncherIcon(id: String) {
        viewModelScope.launch {
            try {
                settingsStore.setLauncherIconId(id)
                runCatching { com.upwatch.app.core.LauncherIconManager.apply(appContext, id) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal mengganti ikon launcher")
            }
        }
    }

    /** Simpan warna kustom: pakai sebagai aksen sekaligus masukkan ke daftar tersimpan (maks. 5). */
    fun saveCustomColor(argb: Long) {
        viewModelScope.launch {
            try {
                settingsStore.setAccentArgb(argb)
                val current = settingsStore.settings.first().savedCustomColors
                if (argb in current) return@launch
                val next = (current + argb).takeLast(ThemeBuilder.MAX_SAVED_CUSTOM_COLORS)
                settingsStore.setSavedCustomColors(next)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menyimpan warna")
            }
        }
    }

    /** Kembalikan warna status & palet ramah buta warna ke default (aksen tetap). */
    fun resetStatusColors() {
        viewModelScope.launch {
            try {
                StatusColorSlot.entries.forEach { slot -> settingsStore.setStatusColor(slot, null) }
                settingsStore.setColorBlindSafe(false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal mengembalikan warna default")
            }
        }
    }

    fun messageShown() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    private fun writeSetting(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menyimpan pengaturan tema")
            }
        }
    }
}

/** Nama preset aksen untuk ringkasan di Pengaturan ("Gelap · Aksen Merah"). */
fun accentLabel(argb: Long): String {
    val preset = AccentPreset.fromStoredArgb(argb)
    return preset?.label ?: "Kustom"
}

// ---------------------------------------------------------------------------
// Saluran Peringatan
// ---------------------------------------------------------------------------

sealed interface ChannelTestState {
    data object Sending : ChannelTestState
    data class Done(val ok: Boolean, val message: String) : ChannelTestState
}

data class V2ChannelsUiState(
    val settings: AppSettings = AppSettings(),
    val telegramToken: String = "",
    val telegramChatId: String = "",
    val webhookUrl: String = "",
    val webhookHeaderName: String = "",
    val webhookHeaderValue: String = "",
    val telegramTest: ChannelTestState? = null,
    val webhookTest: ChannelTestState? = null,
    val httpConfirmed: Boolean = false,
    val pendingHttpAction: String? = null,
    val message: String? = null,
) {
    val telegramError: String? get() = (telegramTest as? ChannelTestState.Done)?.takeIf { !it.ok }?.message
    val webhookError: String? get() = (webhookTest as? ChannelTestState.Done)?.takeIf { !it.ok }?.message
}

@HiltViewModel
class V2ChannelsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsStore: SettingsStore,
    private val secretStore: SecretStore,
    private val dispatcher: AlertDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(V2ChannelsUiState())
    val uiState: StateFlow<V2ChannelsUiState> = _uiState.asStateFlow()

    private var seeded = false
    private var tokenJob: Job? = null
    private var headerValueJob: Job? = null
    private var chatIdJob: Job? = null
    private var webhookUrlJob: Job? = null
    private var headerNameJob: Job? = null

    init {
        _uiState.value = _uiState.value.copy(
            telegramToken = runCatching { secretStore.get(SecretStore.TELEGRAM_TOKEN) }.getOrNull().orEmpty(),
            webhookHeaderValue = runCatching { secretStore.get(SecretStore.WEBHOOK_HEADER_VALUE) }.getOrNull().orEmpty(),
        )
        viewModelScope.launch {
            try {
                settingsStore.settings.collect { settings ->
                    if (!seeded) {
                        seeded = true
                        _uiState.value = _uiState.value.copy(
                            settings = settings,
                            telegramChatId = settings.telegramChatId,
                            webhookUrl = settings.webhookUrl,
                            webhookHeaderName = settings.webhookHeaderName,
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(settings = settings)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal membaca pengaturan")
            }
        }
    }

    // --- Push ---

    val pushEnabled: Boolean
        get() = _uiState.value.settings.let { it.notifyOnDown || it.notifyOnRecovery || it.notifyOnSlow || it.notifyOnSsl }

    fun setPushEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsStore.setNotifyOnDown(enabled)
                settingsStore.setNotifyOnRecovery(enabled)
                settingsStore.setNotifyOnSlow(enabled)
                settingsStore.setNotifyOnSsl(enabled)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menyimpan pengaturan")
            }
        }
    }

    // --- Tembus Jangan Ganggu ---

    /** Aktif hanya bila izin Akses Jangan Ganggu benar-benar diberikan; channel langsung disinkronkan. */
    fun setBypassDnd(enabled: Boolean) {
        viewModelScope.launch {
            try {
                val granted = MonitorNotifier.hasDndPolicyAccess(appContext)
                if (enabled && !granted) {
                    _uiState.value = _uiState.value.copy(message = "Beri izin Akses Jangan Ganggu dulu.")
                    return@launch
                }
                settingsStore.setBypassDnd(enabled)
                MonitorNotifier.syncChannels(appContext, enabled)
                _uiState.value = _uiState.value.copy(
                    message = if (enabled) {
                        "Notifikasi bisa menembus mode Prioritas."
                    } else {
                        "Tembus Jangan Ganggu dimatikan."
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menyimpan pengaturan")
            }
        }
    }

    /** Dipanggil saat layar kembali aktif: cabut bypass kalau izin sistem sudah dicabut. */
    fun syncDndPermission() {
        viewModelScope.launch {
            runCatching {
                val granted = MonitorNotifier.hasDndPolicyAccess(appContext)
                val pref = settingsStore.settings.first().bypassDnd
                if (pref && !granted) settingsStore.setBypassDnd(false)
                MonitorNotifier.syncChannels(appContext, pref && granted)
            }
        }
    }

    // --- Telegram ---

    fun setTelegramEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(settings = _uiState.value.settings.copy(telegramEnabled = enabled))
        writeSetting { settingsStore.setTelegramEnabled(enabled) }
    }

    fun onTelegramTokenChange(value: String) {
        _uiState.value = _uiState.value.copy(telegramToken = value, telegramTest = null)
        tokenJob?.cancel()
        tokenJob = viewModelScope.launch {
            delay(350)
            runCatching { secretStore.put(SecretStore.TELEGRAM_TOKEN, value.ifBlank { null }) }
        }
    }

    fun onTelegramChatIdChange(value: String) {
        _uiState.value = _uiState.value.copy(telegramChatId = value, telegramTest = null)
        chatIdJob?.cancel()
        chatIdJob = viewModelScope.launch {
            delay(350)
            runCatching { settingsStore.setTelegramChatId(value.trim()) }
        }
    }

    fun testTelegram() {
        val state = _uiState.value
        if (state.telegramTest == ChannelTestState.Sending) return
        tokenJob?.cancel()
        chatIdJob?.cancel()
        runCatching { secretStore.put(SecretStore.TELEGRAM_TOKEN, state.telegramToken.trim().ifBlank { null }) }
        _uiState.value = state.copy(telegramTest = ChannelTestState.Sending)
        viewModelScope.launch {
            runCatching { settingsStore.setTelegramChatId(state.telegramChatId.trim()) }
            val result = dispatcher.sendTelegramTest(state.telegramToken.trim(), state.telegramChatId.trim())
            _uiState.value = _uiState.value.copy(
                telegramTest = ChannelTestState.Done(result.success, result.message),
            )
        }
    }

    // --- Webhook ---

    private fun needsHttpConfirm(url: String): Boolean =
        url.trim().startsWith("http://", ignoreCase = true) && !_uiState.value.httpConfirmed

    fun setWebhookEnabled(enabled: Boolean) {
        if (enabled && needsHttpConfirm(_uiState.value.webhookUrl)) {
            _uiState.value = _uiState.value.copy(pendingHttpAction = ACTION_ENABLE)
            return
        }
        applyWebhookEnabled(enabled)
    }

    private fun applyWebhookEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(settings = _uiState.value.settings.copy(webhookEnabled = enabled))
        writeSetting { settingsStore.setWebhookEnabled(enabled) }
    }

    fun onWebhookUrlChange(value: String) {
        _uiState.value = _uiState.value.copy(webhookUrl = value, webhookTest = null)
        val isHttp = value.trim().startsWith("http://", ignoreCase = true)
        if (!isHttp && _uiState.value.httpConfirmed) {
            _uiState.value = _uiState.value.copy(httpConfirmed = false)
        }
        webhookUrlJob?.cancel()
        webhookUrlJob = viewModelScope.launch {
            delay(350)
            runCatching { settingsStore.setWebhookUrl(value.trim()) }
        }
    }

    fun onWebhookHeaderNameChange(value: String) {
        _uiState.value = _uiState.value.copy(webhookHeaderName = value)
        headerNameJob?.cancel()
        headerNameJob = viewModelScope.launch {
            delay(350)
            runCatching { settingsStore.setWebhookHeaderName(value.trim()) }
        }
    }

    fun onWebhookHeaderValueChange(value: String) {
        _uiState.value = _uiState.value.copy(webhookHeaderValue = value)
        headerValueJob?.cancel()
        headerValueJob = viewModelScope.launch {
            delay(350)
            runCatching { secretStore.put(SecretStore.WEBHOOK_HEADER_VALUE, value.ifBlank { null }) }
        }
    }

    fun testAllEnabled() {
        val state = _uiState.value
        val telegram = state.settings.telegramEnabled
        val webhook = state.settings.webhookEnabled
        if (!telegram && !webhook) {
            _uiState.value = state.copy(message = "Aktifkan minimal satu saluran dulu.")
            return
        }
        if (telegram) testTelegram()
        if (webhook) testWebhook()
    }

    fun testWebhook() {
        val state = _uiState.value
        if (state.webhookTest == ChannelTestState.Sending) return
        if (needsHttpConfirm(state.webhookUrl)) {
            _uiState.value = state.copy(pendingHttpAction = ACTION_TEST)
            return
        }
        runWebhookTest()
    }

    private fun runWebhookTest() {
        val state = _uiState.value
        webhookUrlJob?.cancel()
        headerNameJob?.cancel()
        headerValueJob?.cancel()
        _uiState.value = state.copy(webhookTest = ChannelTestState.Sending)
        viewModelScope.launch {
            runCatching { settingsStore.setWebhookUrl(state.webhookUrl.trim()) }
            runCatching { settingsStore.setWebhookHeaderName(state.webhookHeaderName.trim()) }
            runCatching { secretStore.put(SecretStore.WEBHOOK_HEADER_VALUE, state.webhookHeaderValue.trim().ifBlank { null }) }
            val result = dispatcher.sendWebhookTest(
                url = state.webhookUrl.trim(),
                headerName = state.webhookHeaderName.trim().takeIf { it.isNotBlank() },
                headerValue = state.webhookHeaderValue.trim().takeIf { it.isNotBlank() },
            )
            _uiState.value = _uiState.value.copy(
                webhookTest = ChannelTestState.Done(result.success, result.message),
            )
        }
    }

    fun confirmHttp() {
        val pending = _uiState.value.pendingHttpAction
        _uiState.value = _uiState.value.copy(httpConfirmed = true, pendingHttpAction = null)
        when (pending) {
            ACTION_ENABLE -> applyWebhookEnabled(true)
            ACTION_TEST -> runWebhookTest()
        }
    }

    fun cancelHttp() {
        _uiState.value = _uiState.value.copy(pendingHttpAction = null)
    }

    fun messageShown() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    private fun writeSetting(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(message = "Gagal menyimpan pengaturan")
            }
        }
    }

    private companion object {
        const val ACTION_ENABLE = "enable"
        const val ACTION_TEST = "test"
    }
}
