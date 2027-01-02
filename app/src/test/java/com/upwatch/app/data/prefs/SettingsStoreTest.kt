package com.upwatch.app.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.GeoRule
import com.upwatch.app.domain.model.IpRule
import com.upwatch.app.domain.model.IpRuleAction
import com.upwatch.app.domain.model.SecurityConfig
import com.upwatch.app.domain.model.SecurityProvider
import com.upwatch.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tes PreferencesSettingsStore: default PRD, semua setting tersimpan, dan nilai rusak jatuh ke default. */
class SettingsStoreTest {

    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    @Test
    fun `defaults match PRD`() = runTest {
        val store = PreferencesSettingsStore(InMemoryPreferencesDataStore())

        assertEquals(
            AppSettings(
                themeMode = ThemeMode.DARK,
                defaultIntervalMinutes = 15,
                liveModeEnabled = false,
                liveModeIntervalSec = 30,
                notifyOnDown = true,
                notifyOnRecovery = true,
                notifyOnSlow = false,
                retentionDays = 30,
                lastCleanupAt = 0L,
            ),
            store.settings.first(),
        )
    }

    @Test
    fun `all settings persist and round trip`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val store = PreferencesSettingsStore(dataStore)

        store.setThemeMode(ThemeMode.LIGHT)
        store.setDefaultIntervalMinutes(60)
        store.setLiveModeEnabled(true)
        store.setLiveModeIntervalSec(60)
        store.setNotifyOnDown(false)
        store.setNotifyOnRecovery(false)
        store.setNotifyOnSlow(true)
        store.setRetentionDays(90)
        store.setOnboardingDone(true)
        store.markCleanupDone(1_800_000_000_000L)

        // Baca lewat instance baru supaya yakin nilainya benar-benar tersimpan di DataStore.
        val reread = PreferencesSettingsStore(dataStore).settings.first()
        assertEquals(
            AppSettings(
                themeMode = ThemeMode.LIGHT,
                defaultIntervalMinutes = 60,
                liveModeEnabled = true,
                liveModeIntervalSec = 60,
                notifyOnDown = false,
                notifyOnRecovery = false,
                notifyOnSlow = true,
                retentionDays = 90,
                onboardingDone = true,
                lastCleanupAt = 1_800_000_000_000L,
            ),
            reread,
        )
    }

    @Test
    fun `invalid values are ignored on write`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val store = PreferencesSettingsStore(dataStore)

        store.setDefaultIntervalMinutes(0)
        store.setLiveModeIntervalSec(45)
        store.setRetentionDays(15)

        assertEquals(AppSettings(), store.settings.first())
    }

    @Test
    fun `custom default interval range persists`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val store = PreferencesSettingsStore(dataStore)

        store.setDefaultIntervalMinutes(5)
        assertEquals(5, PreferencesSettingsStore(dataStore).settings.first().defaultIntervalMinutes)

        store.setDefaultIntervalMinutes(1440)
        assertEquals(1440, PreferencesSettingsStore(dataStore).settings.first().defaultIntervalMinutes)

        store.setDefaultIntervalMinutes(1441)
        assertEquals(1440, PreferencesSettingsStore(dataStore).settings.first().defaultIntervalMinutes)
    }

    @Test
    fun `nav opacity persists and clamps to range`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val store = PreferencesSettingsStore(dataStore)

        store.setNavOpacity(40)
        assertEquals(40, PreferencesSettingsStore(dataStore).settings.first().navOpacityPercent)

        store.setNavOpacity(5)
        assertEquals(30, PreferencesSettingsStore(dataStore).settings.first().navOpacityPercent)

        store.setNavOpacity(150)
        assertEquals(100, PreferencesSettingsStore(dataStore).settings.first().navOpacityPercent)
    }

    @Test
    fun `security config persists and round trips`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val store = PreferencesSettingsStore(dataStore)
        val config = SecurityConfig(
            provider = SecurityProvider.AWS_WAF,
            zones = mapOf(SecurityProvider.AWS_WAF to "arn:aws:wafv2:prod"),
            underAttackMode = true,
            blockAiScrapers = true,
            ipRules = listOf(IpRule("185.220.101.0/24", IpRuleAction.BLOCK, "Tor")),
            geoRules = mapOf("RU" to GeoRule.BLOCK, "CN" to GeoRule.CHALLENGE),
        )

        store.setSecurityConfig(config)

        val reread = PreferencesSettingsStore(dataStore).settings.first()
        assertEquals(config, reread.securityConfig)
    }

    @Test
    fun `corrupt security config falls back to default`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        dataStore.updateData {
            mutablePreferencesOf(stringPreferencesKey("security_config") to "{rusak")
        }
        val store = PreferencesSettingsStore(dataStore)

        assertEquals(SecurityConfig(), store.settings.first().securityConfig)
    }

    @Test
    fun `corrupt persisted values fall back to defaults on read`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        dataStore.updateData {
            mutablePreferencesOf(
                stringPreferencesKey("theme_mode") to "NEON",
                intPreferencesKey("default_interval_minutes") to 0,
                intPreferencesKey("live_mode_interval_sec") to 45,
                intPreferencesKey("retention_days") to 15,
            )
        }
        val store = PreferencesSettingsStore(dataStore)

        assertEquals(AppSettings(), store.settings.first())
    }
}
