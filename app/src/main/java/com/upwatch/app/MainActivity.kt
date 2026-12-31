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
import com.upwatch.app.core.live.LiveModeController
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.notifications.MonitorNotifier
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.v2.V2NavApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Satu-satunya Activity; tap notifikasi membukanya langsung ke detail monitor terkait. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsStore: SettingsStore

    @Inject
    lateinit var liveModeController: LiveModeController

    private var openMonitorId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        liveModeController.start()
        openMonitorId = intent.monitorIdOrNull()
        setContent {
            // Default AppSettings PRD = DARK; setelah DataStore terbaca, tema ikut setting tersimpan.
            val settings by settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            UpWatchTheme(settings = settings, systemDark = isSystemInDarkTheme()) {
                V2NavApp(
                    openMonitorId = openMonitorId,
                    onMonitorOpened = { openMonitorId = null },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        liveModeController.setForeground(true)
    }

    override fun onStop() {
        liveModeController.setForeground(false)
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
