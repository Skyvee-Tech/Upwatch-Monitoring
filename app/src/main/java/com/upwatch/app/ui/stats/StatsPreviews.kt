package com.upwatch.app.ui.stats

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme

// Preview Statistik dark & light: penuh, kosong, loading, dan error.

@ThemePreviews
@Composable
private fun StatsContentPreview() {
    UpWatchTheme {
        StatsScreenContent(
            uiState = PreviewData.statsContentState,
            onRangeSelect = {},
            onRetry = {},
            onAddMonitor = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun StatsEmptyPreview() {
    UpWatchTheme {
        StatsScreenContent(
            uiState = PreviewData.statsEmptyState,
            onRangeSelect = {},
            onRetry = {},
            onAddMonitor = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun StatsLoadingPreview() {
    UpWatchTheme {
        StatsScreenContent(
            uiState = PreviewData.statsLoadingState,
            onRangeSelect = {},
            onRetry = {},
            onAddMonitor = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun StatsErrorPreview() {
    UpWatchTheme {
        StatsScreenContent(
            uiState = PreviewData.statsErrorState,
            onRangeSelect = {},
            onRetry = {},
            onAddMonitor = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
