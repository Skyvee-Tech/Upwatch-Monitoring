package com.upwatch.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.upwatch.app.domain.logic.IntervalOptionsLogic
import com.upwatch.app.domain.logic.SecurityConfigJson
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.SecurityConfig
import com.upwatch.app.domain.model.SettingsOptions
import com.upwatch.app.domain.model.StatusColorSlot
import com.upwatch.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Kontrak setting aplikasi; interface supaya worker/notifier/ViewModel bisa dites tanpa DataStore. */
interface SettingsStore {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDefaultIntervalMinutes(minutes: Int)
    suspend fun setDefaultIntervalSeconds(seconds: Int)
    suspend fun setLiveModeEnabled(enabled: Boolean)
    suspend fun setLiveModeIntervalSec(seconds: Int)
    suspend fun setNotifyOnDown(enabled: Boolean)
    suspend fun setNotifyOnRecovery(enabled: Boolean)
    suspend fun setNotifyOnSlow(enabled: Boolean)
    suspend fun setRetentionDays(days: Int)
    suspend fun setOnboardingDone(done: Boolean)
    suspend fun markCleanupDone(timestamp: Long)

    // Tema & warna v2.
    suspend fun setAmoled(enabled: Boolean)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setAccentArgb(argb: Long)
    suspend fun setSavedCustomColors(colors: List<Long>)
    suspend fun setStatusColor(slot: StatusColorSlot, argb: Long?)
    suspend fun setColorBlindSafe(enabled: Boolean)

    // Saluran & pembaruan v2.
    suspend fun setNotifyOnSsl(enabled: Boolean)
    suspend fun setTelegramEnabled(enabled: Boolean)
    suspend fun setTelegramChatId(chatId: String)
    suspend fun setWebhookEnabled(enabled: Boolean)
    suspend fun setWebhookUrl(url: String)
    suspend fun setWebhookHeaderName(name: String)
    suspend fun setBypassDnd(enabled: Boolean)
    suspend fun setBackgroundId(id: String)
    suspend fun setCustomBackground(timestamp: Long)
    suspend fun setLauncherIconId(id: String)
    suspend fun setReduceEffects(enabled: Boolean)
    suspend fun setNavOpacity(percent: Int)
    suspend fun setDnsResolversJson(json: String)
    suspend fun setLastUpdateCheckAt(timestamp: Long)

    // Keamanan v2 (token API disimpan di SecretStore).
    suspend fun setSecurityConfig(config: SecurityConfig)
}

// Delegate top-level wajib cuma satu per file DataStore; file terpisah dari demo_data.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
private val THEME_MODE = stringPreferencesKey("theme_mode")
private val DEFAULT_INTERVAL_MINUTES = intPreferencesKey("default_interval_minutes")
private val DEFAULT_INTERVAL_SECONDS = intPreferencesKey("default_interval_seconds")
private val LIVE_MODE_ENABLED = booleanPreferencesKey("live_mode_enabled")
private val LIVE_MODE_INTERVAL_SEC = intPreferencesKey("live_mode_interval_sec")
private val NOTIFY_ON_DOWN = booleanPreferencesKey("notify_on_down")
private val NOTIFY_ON_RECOVERY = booleanPreferencesKey("notify_on_recovery")
private val NOTIFY_ON_SLOW = booleanPreferencesKey("notify_on_slow")
private val RETENTION_DAYS = intPreferencesKey("retention_days")
private val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
private val LAST_CLEANUP_AT = longPreferencesKey("last_cleanup_at")
private val AMOLED = booleanPreferencesKey("amoled")
private val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
private val ACCENT_ARGB = longPreferencesKey("accent_argb")
private val SAVED_CUSTOM_COLORS = stringPreferencesKey("saved_custom_colors")
private val STATUS_NORMAL_ARGB = longPreferencesKey("status_normal_argb")
private val STATUS_SLOW_ARGB = longPreferencesKey("status_slow_argb")
private val STATUS_DOWN_ARGB = longPreferencesKey("status_down_argb")
private val STATUS_PAUSED_ARGB = longPreferencesKey("status_paused_argb")
private val COLOR_BLIND_SAFE = booleanPreferencesKey("color_blind_safe")
private val NOTIFY_ON_SSL = booleanPreferencesKey("notify_on_ssl")
private val TELEGRAM_ENABLED = booleanPreferencesKey("telegram_enabled")
private val TELEGRAM_CHAT_ID = stringPreferencesKey("telegram_chat_id")
private val WEBHOOK_ENABLED = booleanPreferencesKey("webhook_enabled")
private val WEBHOOK_URL = stringPreferencesKey("webhook_url")
private val WEBHOOK_HEADER_NAME = stringPreferencesKey("webhook_header_name")
private val BYPASS_DND = booleanPreferencesKey("bypass_dnd")
private val BACKGROUND_ID = stringPreferencesKey("background_id")
private val BACKGROUND_PHOTO_AT = longPreferencesKey("background_photo_at")
private val LAUNCHER_ICON_ID = stringPreferencesKey("launcher_icon_id")
private val REDUCE_EFFECTS = booleanPreferencesKey("reduce_effects")
private val NAV_OPACITY = intPreferencesKey("nav_opacity")
private val DNS_RESOLVERS_JSON = stringPreferencesKey("dns_resolvers_json")
private val LAST_UPDATE_CHECK_AT = longPreferencesKey("last_update_check_at")
private val SECURITY_CONFIG = stringPreferencesKey("security_config")

/** Simpan setting di Preferences DataStore; nilai belum ada atau rusak jatuh ke default PRD. */
class PreferencesSettingsStore(private val dataStore: DataStore<Preferences>) : SettingsStore {

    override val settings: Flow<AppSettings> = dataStore.data.map { preferences ->
        val defaults = AppSettings()
        val defaultIntervalMinutes = preferences[DEFAULT_INTERVAL_MINUTES]
            ?.takeIf { IntervalOptionsLogic.isValidDefaultMinutes(it) }
            ?: defaults.defaultIntervalMinutes
        AppSettings(
            themeMode = preferences[THEME_MODE]
                ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
                ?: defaults.themeMode,
            defaultIntervalMinutes = defaultIntervalMinutes,
            defaultIntervalSeconds = preferences[DEFAULT_INTERVAL_SECONDS]
                ?.takeIf { IntervalOptionsLogic.isValidSeconds(it) }
                ?: defaultIntervalMinutes * 60,
            liveModeEnabled = preferences[LIVE_MODE_ENABLED] ?: defaults.liveModeEnabled,
            liveModeIntervalSec = preferences[LIVE_MODE_INTERVAL_SEC]
                ?.takeIf { it in SettingsOptions.LiveModeIntervalSec }
                ?: defaults.liveModeIntervalSec,
            notifyOnDown = preferences[NOTIFY_ON_DOWN] ?: defaults.notifyOnDown,
            notifyOnRecovery = preferences[NOTIFY_ON_RECOVERY] ?: defaults.notifyOnRecovery,
            notifyOnSlow = preferences[NOTIFY_ON_SLOW] ?: defaults.notifyOnSlow,
            retentionDays = preferences[RETENTION_DAYS]
                ?.takeIf { it in SettingsOptions.RetentionDays }
                ?: defaults.retentionDays,
            onboardingDone = preferences[ONBOARDING_DONE] ?: defaults.onboardingDone,
            lastCleanupAt = preferences[LAST_CLEANUP_AT] ?: defaults.lastCleanupAt,
            amoled = preferences[AMOLED] ?: defaults.amoled,
            dynamicColor = preferences[DYNAMIC_COLOR] ?: defaults.dynamicColor,
            accentArgb = preferences[ACCENT_ARGB] ?: defaults.accentArgb,
            savedCustomColors = preferences[SAVED_CUSTOM_COLORS]
                ?.split(',')
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?.take(5)
                ?: defaults.savedCustomColors,
            statusNormalArgb = preferences[STATUS_NORMAL_ARGB],
            statusSlowArgb = preferences[STATUS_SLOW_ARGB],
            statusDownArgb = preferences[STATUS_DOWN_ARGB],
            statusPausedArgb = preferences[STATUS_PAUSED_ARGB],
            colorBlindSafe = preferences[COLOR_BLIND_SAFE] ?: defaults.colorBlindSafe,
            notifyOnSsl = preferences[NOTIFY_ON_SSL] ?: defaults.notifyOnSsl,
            telegramEnabled = preferences[TELEGRAM_ENABLED] ?: defaults.telegramEnabled,
            telegramChatId = preferences[TELEGRAM_CHAT_ID] ?: defaults.telegramChatId,
            webhookEnabled = preferences[WEBHOOK_ENABLED] ?: defaults.webhookEnabled,
            webhookUrl = preferences[WEBHOOK_URL] ?: defaults.webhookUrl,
            webhookHeaderName = preferences[WEBHOOK_HEADER_NAME] ?: defaults.webhookHeaderName,
            bypassDnd = preferences[BYPASS_DND] ?: defaults.bypassDnd,
            backgroundId = preferences[BACKGROUND_ID] ?: defaults.backgroundId,
            backgroundUpdatedAt = preferences[BACKGROUND_PHOTO_AT] ?: defaults.backgroundUpdatedAt,
            launcherIconId = preferences[LAUNCHER_ICON_ID] ?: defaults.launcherIconId,
            reduceEffects = preferences[REDUCE_EFFECTS] ?: defaults.reduceEffects,
            navOpacityPercent = (preferences[NAV_OPACITY] ?: defaults.navOpacityPercent)
                .coerceIn(SettingsOptions.NAV_OPACITY_MIN, SettingsOptions.NAV_OPACITY_MAX),
            dnsResolversJson = preferences[DNS_RESOLVERS_JSON] ?: defaults.dnsResolversJson,
            lastUpdateCheckAt = preferences[LAST_UPDATE_CHECK_AT] ?: defaults.lastUpdateCheckAt,
            securityConfig = SecurityConfigJson.decode(preferences[SECURITY_CONFIG]),
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences -> preferences[THEME_MODE] = mode.name }
    }

    override suspend fun setDefaultIntervalMinutes(minutes: Int) {
        if (!IntervalOptionsLogic.isValidDefaultMinutes(minutes)) return
        dataStore.edit { preferences ->
            preferences[DEFAULT_INTERVAL_MINUTES] = minutes
            // Nilai detik lama dibuang supaya pembacaan kembali memakai menit ini.
            preferences.remove(DEFAULT_INTERVAL_SECONDS)
        }
    }

    override suspend fun setDefaultIntervalSeconds(seconds: Int) {
        if (!IntervalOptionsLogic.isValidSeconds(seconds)) return
        dataStore.edit { preferences ->
            preferences[DEFAULT_INTERVAL_SECONDS] = seconds
            preferences[DEFAULT_INTERVAL_MINUTES] = (seconds + 59) / 60
        }
    }

    override suspend fun setLiveModeEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[LIVE_MODE_ENABLED] = enabled }
    }

    override suspend fun setLiveModeIntervalSec(seconds: Int) {
        if (seconds !in SettingsOptions.LiveModeIntervalSec) return
        dataStore.edit { preferences -> preferences[LIVE_MODE_INTERVAL_SEC] = seconds }
    }

    override suspend fun setNotifyOnDown(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[NOTIFY_ON_DOWN] = enabled }
    }

    override suspend fun setNotifyOnRecovery(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[NOTIFY_ON_RECOVERY] = enabled }
    }

    override suspend fun setNotifyOnSlow(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[NOTIFY_ON_SLOW] = enabled }
    }

    override suspend fun setRetentionDays(days: Int) {
        if (days !in SettingsOptions.RetentionDays) return
        dataStore.edit { preferences -> preferences[RETENTION_DAYS] = days }
    }

    override suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { preferences -> preferences[ONBOARDING_DONE] = done }
    }

    override suspend fun markCleanupDone(timestamp: Long) {
        dataStore.edit { preferences -> preferences[LAST_CLEANUP_AT] = timestamp }
    }

    override suspend fun setAmoled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[AMOLED] = enabled }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setAccentArgb(argb: Long) {
        dataStore.edit { preferences -> preferences[ACCENT_ARGB] = argb }
    }

    override suspend fun setSavedCustomColors(colors: List<Long>) {
        dataStore.edit { preferences ->
            preferences[SAVED_CUSTOM_COLORS] = colors.distinct().take(5).joinToString(",")
        }
    }

    override suspend fun setStatusColor(slot: StatusColorSlot, argb: Long?) {
        val key = when (slot) {
            StatusColorSlot.NORMAL -> STATUS_NORMAL_ARGB
            StatusColorSlot.SLOW -> STATUS_SLOW_ARGB
            StatusColorSlot.DOWN -> STATUS_DOWN_ARGB
            StatusColorSlot.PAUSED -> STATUS_PAUSED_ARGB
        }
        dataStore.edit { preferences ->
            if (argb == null) preferences.remove(key) else preferences[key] = argb
        }
    }

    override suspend fun setColorBlindSafe(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[COLOR_BLIND_SAFE] = enabled }
    }

    override suspend fun setNotifyOnSsl(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[NOTIFY_ON_SSL] = enabled }
    }

    override suspend fun setTelegramEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[TELEGRAM_ENABLED] = enabled }
    }

    override suspend fun setTelegramChatId(chatId: String) {
        dataStore.edit { preferences -> preferences[TELEGRAM_CHAT_ID] = chatId }
    }

    override suspend fun setWebhookEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[WEBHOOK_ENABLED] = enabled }
    }

    override suspend fun setWebhookUrl(url: String) {
        dataStore.edit { preferences -> preferences[WEBHOOK_URL] = url }
    }

    override suspend fun setWebhookHeaderName(name: String) {
        dataStore.edit { preferences -> preferences[WEBHOOK_HEADER_NAME] = name }
    }

    override suspend fun setBypassDnd(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[BYPASS_DND] = enabled }
    }

    override suspend fun setBackgroundId(id: String) {
        dataStore.edit { preferences -> preferences[BACKGROUND_ID] = id }
    }

    override suspend fun setCustomBackground(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[BACKGROUND_ID] = "custom"
            preferences[BACKGROUND_PHOTO_AT] = timestamp
        }
    }

    override suspend fun setLauncherIconId(id: String) {
        dataStore.edit { preferences -> preferences[LAUNCHER_ICON_ID] = id }
    }

    override suspend fun setReduceEffects(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[REDUCE_EFFECTS] = enabled }
    }

    override suspend fun setNavOpacity(percent: Int) {
        dataStore.edit { preferences ->
            preferences[NAV_OPACITY] = percent.coerceIn(
                SettingsOptions.NAV_OPACITY_MIN,
                SettingsOptions.NAV_OPACITY_MAX,
            )
        }
    }

    override suspend fun setDnsResolversJson(json: String) {
        dataStore.edit { preferences -> preferences[DNS_RESOLVERS_JSON] = json }
    }

    override suspend fun setLastUpdateCheckAt(timestamp: Long) {
        dataStore.edit { preferences -> preferences[LAST_UPDATE_CHECK_AT] = timestamp }
    }

    override suspend fun setSecurityConfig(config: SecurityConfig) {
        dataStore.edit { preferences -> preferences[SECURITY_CONFIG] = SecurityConfigJson.encode(config) }
    }
}

/** Dipanggil modul Hilt; `applicationContext` biar nggak nyimpen referensi Activity. */
fun createSettingsStore(context: Context): SettingsStore =
    PreferencesSettingsStore(context.applicationContext.settingsDataStore)
