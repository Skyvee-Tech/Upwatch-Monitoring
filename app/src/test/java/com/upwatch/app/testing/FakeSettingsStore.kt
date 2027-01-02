package com.upwatch.app.testing

import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.SecurityConfig
import com.upwatch.app.domain.model.SettingsOptions
import com.upwatch.app.domain.model.StatusColorSlot
import com.upwatch.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** SettingsStore palsu in-memory buat unit test ViewModel/AddEdit tanpa DataStore Android. */
class FakeSettingsStore(initial: AppSettings = AppSettings()) : SettingsStore {

    private val state = MutableStateFlow(initial)
    val current: AppSettings get() = state.value

    /** Kalau diisi, semua penulisan melempar error (buat tes jalur gagal). */
    var writeFailure: Throwable? = null

    override val settings: StateFlow<AppSettings> = state

    private fun write(transform: (AppSettings) -> AppSettings) {
        writeFailure?.let { throw it }
        state.value = transform(state.value)
    }

    override suspend fun markCleanupDone(timestamp: Long) = write { it.copy(lastCleanupAt = timestamp) }

    override suspend fun setThemeMode(mode: ThemeMode) = write { it.copy(themeMode = mode) }

    override suspend fun setDefaultIntervalMinutes(minutes: Int) = write {
        it.copy(defaultIntervalMinutes = minutes, defaultIntervalSeconds = minutes * 60)
    }

    override suspend fun setDefaultIntervalSeconds(seconds: Int) = write {
        it.copy(defaultIntervalSeconds = seconds, defaultIntervalMinutes = (seconds + 59) / 60)
    }

    override suspend fun setLiveModeEnabled(enabled: Boolean) = write { it.copy(liveModeEnabled = enabled) }

    override suspend fun setLiveModeIntervalSec(seconds: Int) = write { it.copy(liveModeIntervalSec = seconds) }

    override suspend fun setNotifyOnDown(enabled: Boolean) = write { it.copy(notifyOnDown = enabled) }

    override suspend fun setNotifyOnRecovery(enabled: Boolean) = write { it.copy(notifyOnRecovery = enabled) }

    override suspend fun setNotifyOnSlow(enabled: Boolean) = write { it.copy(notifyOnSlow = enabled) }

    override suspend fun setRetentionDays(days: Int) = write { it.copy(retentionDays = days) }

    override suspend fun setOnboardingDone(done: Boolean) = write { it.copy(onboardingDone = done) }

    override suspend fun setAmoled(enabled: Boolean) = write { it.copy(amoled = enabled) }

    override suspend fun setDynamicColor(enabled: Boolean) = write { it.copy(dynamicColor = enabled) }

    override suspend fun setAccentArgb(argb: Long) = write { it.copy(accentArgb = argb) }

    override suspend fun setSavedCustomColors(colors: List<Long>) =
        write { it.copy(savedCustomColors = colors.distinct().take(5)) }

    override suspend fun setStatusColor(slot: StatusColorSlot, argb: Long?) = write {
        when (slot) {
            StatusColorSlot.NORMAL -> it.copy(statusNormalArgb = argb)
            StatusColorSlot.SLOW -> it.copy(statusSlowArgb = argb)
            StatusColorSlot.DOWN -> it.copy(statusDownArgb = argb)
            StatusColorSlot.PAUSED -> it.copy(statusPausedArgb = argb)
        }
    }

    override suspend fun setColorBlindSafe(enabled: Boolean) = write { it.copy(colorBlindSafe = enabled) }

    override suspend fun setNotifyOnSsl(enabled: Boolean) = write { it.copy(notifyOnSsl = enabled) }

    override suspend fun setTelegramEnabled(enabled: Boolean) = write { it.copy(telegramEnabled = enabled) }

    override suspend fun setTelegramChatId(chatId: String) = write { it.copy(telegramChatId = chatId) }

    override suspend fun setWebhookEnabled(enabled: Boolean) = write { it.copy(webhookEnabled = enabled) }

    override suspend fun setWebhookUrl(url: String) = write { it.copy(webhookUrl = url) }

    override suspend fun setWebhookHeaderName(name: String) = write { it.copy(webhookHeaderName = name) }

    override suspend fun setBypassDnd(enabled: Boolean) = write { it.copy(bypassDnd = enabled) }

    override suspend fun setBackgroundId(id: String) = write { it.copy(backgroundId = id) }

    override suspend fun setCustomBackground(timestamp: Long) = write {
        it.copy(backgroundId = "custom", backgroundUpdatedAt = timestamp)
    }

    override suspend fun setLauncherIconId(id: String) = write { it.copy(launcherIconId = id) }

    override suspend fun setReduceEffects(enabled: Boolean) = write { it.copy(reduceEffects = enabled) }

    override suspend fun setNavOpacity(percent: Int) = write {
        it.copy(
            navOpacityPercent = percent.coerceIn(
                SettingsOptions.NAV_OPACITY_MIN,
                SettingsOptions.NAV_OPACITY_MAX,
            ),
        )
    }

    override suspend fun setDnsResolversJson(json: String) = write { it.copy(dnsResolversJson = json) }

    override suspend fun setLastUpdateCheckAt(timestamp: Long) = write { it.copy(lastUpdateCheckAt = timestamp) }

    override suspend fun setSecurityConfig(config: SecurityConfig) = write { it.copy(securityConfig = config) }
}
