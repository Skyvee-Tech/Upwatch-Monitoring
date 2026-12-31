package com.upwatch.app.ui.monitor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme

// Preview Detail dalam dark & light: sehat, ada insiden, down, tanpa data, loading, dan not-found.
// nowMillis dipatok ke PreviewData.NOW supaya label relatif dan durasi insiden deterministik.

@ThemePreviews
@Composable
private fun MonitorDetailHealthyPreview() {
    UpWatchTheme {
        MonitorDetailScreenContent(
            uiState = PreviewData.healthyDetailState,
            onBack = {},
            onEdit = {},
            onCheckNow = {},
            onRangeSelect = {},
            onToggleActive = {},
            onDelete = {},
            nowMillis = PreviewData.NOW,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun MonitorDetailIncidentPreview() {
    UpWatchTheme {
        MonitorDetailScreenContent(
            uiState = PreviewData.incidentDetailState,
            onBack = {},
            onEdit = {},
            onCheckNow = {},
            onRangeSelect = {},
            onToggleActive = {},
            onDelete = {},
            nowMillis = PreviewData.NOW,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun MonitorDetailDownPreview() {
    UpWatchTheme {
        MonitorDetailScreenContent(
            uiState = PreviewData.downDetailState,
            onBack = {},
            onEdit = {},
            onCheckNow = {},
            onRangeSelect = {},
            onToggleActive = {},
            onDelete = {},
            nowMillis = PreviewData.NOW,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun MonitorDetailEmptyPreview() {
    UpWatchTheme {
        MonitorDetailScreenContent(
            uiState = PreviewData.emptyDetailState,
            onBack = {},
            onEdit = {},
            onCheckNow = {},
            onRangeSelect = {},
            onToggleActive = {},
            onDelete = {},
            nowMillis = PreviewData.NOW,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun MonitorDetailLoadingPreview() {
    UpWatchTheme {
        MonitorDetailScreenContent(
            uiState = PreviewData.loadingDetailState,
            onBack = {},
            onEdit = {},
            onCheckNow = {},
            onRangeSelect = {},
            onToggleActive = {},
            onDelete = {},
            nowMillis = PreviewData.NOW,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun MonitorDetailNotFoundPreview() {
    UpWatchTheme {
        MonitorDetailScreenContent(
            uiState = PreviewData.notFoundDetailState,
            onBack = {},
            onEdit = {},
            onCheckNow = {},
            onRangeSelect = {},
            onToggleActive = {},
            onDelete = {},
            nowMillis = PreviewData.NOW,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun MonitorDetailScreenPreview() {
    // LocalInspectionMode bikin MonitorDetailScreen pakai data palsu, bukan hiltViewModel().
    UpWatchTheme { MonitorDetailScreen(onBack = {}, onEdit = {}, onDeleted = {}) }
}
