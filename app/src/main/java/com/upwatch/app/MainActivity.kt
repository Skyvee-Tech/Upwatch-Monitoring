package com.upwatch.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.upwatch.app.core.LauncherIconManager
import com.upwatch.app.core.live.LiveModeController
import com.upwatch.app.core.live.MonitorForegroundTicker
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.notifications.MonitorNotifier
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.v2.V2NavApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Satu-satunya Activity; tap notifikasi membukanya langsung ke detail monitor terkait. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsStore: SettingsStore

    @Inject
    lateinit var liveModeController: LiveModeController

    @Inject
    lateinit var foregroundTicker: MonitorForegroundTicker

    private var openMonitorId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        liveModeController.start()
        foregroundTicker.start()
        openMonitorId = intent.monitorIdOrNull()
        // Rekonsiliasi ikon launcher tanpa mematikan proses.
        lifecycleScope.launch {
            runCatching {
                val id = settingsStore.settings.first().launcherIconId
                LauncherIconManager.apply(this@MainActivity, id)
            }
        }
        setContent {
            // Default AppSettings PRD = DARK; setelah DataStore terbaca, tema ikut setting tersimpan.
            val settings by settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            UpWatchTheme(settings = settings, systemDark = isSystemInDarkTheme()) {
                V2NavApp(
                    openMonitorId = openMonitorId,
                    onMonitorOpened = { openMonitorId = null },
                    backgroundId = settings.backgroundId,
                    backgroundUpdatedAt = settings.backgroundUpdatedAt,
                    reduceEffects = settings.reduceEffects,
                    navOpacityPercent = settings.navOpacityPercent,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        liveModeController.setForeground(true)
        foregroundTicker.setForeground(true)
    }

    override fun onStop() {
        liveModeController.setForeground(false)
        foregroundTicker.setForeground(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openMonitorId = intent.monitorIdOrNull()
    }

    private fun Intent.monitorIdOrNull(): Long? =
        getLongExtra(MonitorNotifier.EXTRA_MONITOR_ID, -1L).takeIf { it > 0L }
}
