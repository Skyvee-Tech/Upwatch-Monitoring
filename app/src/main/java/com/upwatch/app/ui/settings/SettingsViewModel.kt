package com.upwatch.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.repository.DemoDataController
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.SettingsOptions
import com.upwatch.app.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pesan sekali tampil (snackbar) hasil aksi Pengaturan; teks dirakit UI dari strings.xml. */
sealed interface SettingsMessage {
    data object Error : SettingsMessage
    data object HistoryCleared : SettingsMessage
    data class DemoSeeded(val monitorCount: Int) : SettingsMessage
    data class DemoDeleted(val monitorCount: Int) : SettingsMessage
}

/** State layar Pengaturan (PRD §10.4-E). */
data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val isClearingHistory: Boolean = false,
    val isDemoBusy: Boolean = false,
    val message: SettingsMessage? = null,
)

/** ViewModel Pengaturan: baca/tulis setting, hapus riwayat, dan aksi data demo debug (FR-12/13/14). */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    private val repository: MonitorRepository,
    private val demoData: DemoDataController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                settingsStore.settings.collect { settings ->
                    _uiState.update { it.copy(settings = settings) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(message = SettingsMessage.Error) }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) = writeSetting { settingsStore.setThemeMode(mode) }

    fun setDefaultIntervalMinutes(minutes: Int) {
        if (minutes !in SettingsOptions.DefaultIntervalMinutes) return
        writeSetting { settingsStore.setDefaultIntervalMinutes(minutes) }
    }

    fun setLiveModeEnabled(enabled: Boolean) = writeSetting { settingsStore.setLiveModeEnabled(enabled) }

    fun setLiveModeIntervalSec(seconds: Int) {
        if (seconds !in SettingsOptions.LiveModeIntervalSec) return
        writeSetting { settingsStore.setLiveModeIntervalSec(seconds) }
    }

    fun setNotifyOnDown(enabled: Boolean) = writeSetting { settingsStore.setNotifyOnDown(enabled) }

    fun setNotifyOnRecovery(enabled: Boolean) = writeSetting { settingsStore.setNotifyOnRecovery(enabled) }

    fun setNotifyOnSlow(enabled: Boolean) = writeSetting { settingsStore.setNotifyOnSlow(enabled) }

    fun setRetentionDays(days: Int) {
        if (days !in SettingsOptions.RetentionDays) return
        writeSetting { settingsStore.setRetentionDays(days) }
    }

    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }

    /** Hapus semua riwayat check & insiden lewat konfirmasi di UI; monitor tetap utuh. */
    fun clearHistory() {
        if (_uiState.value.isClearingHistory) return
        _uiState.update { it.copy(isClearingHistory = true) }
        viewModelScope.launch {
            try {
                repository.clearAllHistory()
                _uiState.update {
                    it.copy(isClearingHistory = false, message = SettingsMessage.HistoryCleared)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isClearingHistory = false, message = SettingsMessage.Error)
                }
            }
        }
    }

    fun seedDemoData() {
        if (_uiState.value.isDemoBusy) return
        _uiState.update { it.copy(isDemoBusy = true) }
        viewModelScope.launch {
            try {
                val ids = demoData.seedDemoData(System.currentTimeMillis())
                _uiState.update {
                    it.copy(isDemoBusy = false, message = SettingsMessage.DemoSeeded(ids.size))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isDemoBusy = false, message = SettingsMessage.Error)
                }
            }
        }
    }

    fun deleteDemoData() {
        if (_uiState.value.isDemoBusy) return
        _uiState.update { it.copy(isDemoBusy = true) }
        viewModelScope.launch {
            try {
                val count = demoData.deleteDemoData()
                _uiState.update {
                    it.copy(isDemoBusy = false, message = SettingsMessage.DemoDeleted(count))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isDemoBusy = false, message = SettingsMessage.Error)
                }
            }
        }
    }

    private fun writeSetting(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(message = SettingsMessage.Error) }
            }
        }
    }
}
