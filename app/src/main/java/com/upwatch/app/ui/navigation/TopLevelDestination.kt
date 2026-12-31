package com.upwatch.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.upwatch.app.R

/**
 * Tiga tab utama di bottom bar (PRD §10.4).
 * Route sengaja string biasa biar simpel dan gampang di-deep-link nanti.
 */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    DASHBOARD(
        route = "dashboard",
        labelRes = R.string.nav_dashboard,
        icon = Icons.Outlined.Dashboard,
    ),
    STATS(
        route = "stats",
        labelRes = R.string.nav_stats,
        icon = Icons.Outlined.BarChart,
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        icon = Icons.Outlined.Settings,
    ),
}
