package com.upwatch.app.ui.monitor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.upwatch.app.domain.logic.MonitorFormValidation
import com.upwatch.app.domain.logic.MonitorValidator
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme

/** State contoh buat preview; validasi dihitung validator asli biar pesan error realistis. */
private fun previewState(
    name: String = "",
    target: String = "",
    type: MonitorType = MonitorType.HTTP,
    advancedExpanded: Boolean = false,
    result: CheckResult? = null,
    isEditing: Boolean = false,
): AddEditMonitorUiState {
    val base = AddEditMonitorUiState(
        isEditing = isEditing,
        name = name,
        type = type,
        target = target,
        advancedExpanded = advancedExpanded,
        testResult = result,
    )
    return base.copy(
        validation = MonitorValidator.validate(
            name = base.name,
            type = base.type,
            target = base.target,
            timeoutText = base.timeoutText,
            statusMinText = base.expectedStatusMinText,
            statusMaxText = base.expectedStatusMaxText,
            slowThresholdText = base.slowThresholdText,
            isNew = !isEditing,
        ),
    )
}

@Composable
private fun PreviewContent(state: AddEditMonitorUiState, modifier: Modifier = Modifier) {
    UpWatchTheme {
        AddEditMonitorScreenContent(
            uiState = state,
            onBack = {},
            onNameChange = {},
            onTypeChange = {},
            onTargetChange = {},
            onIntervalChange = {},
            onToggleAdvanced = {},
            onMethodChange = {},
            onTimeoutChange = {},
            onStatusMinChange = {},
            onStatusMaxChange = {},
            onKeywordChange = {},
            onSlowThresholdChange = {},
            onFailureThresholdChange = {},
            onIgnoreSslChange = {},
            onTestNow = {},
            onSave = {},
            onRetryLoad = {},
            modifier = modifier.fillMaxSize(),
        )
    }
}

@ThemePreviews
@Composable
private fun AddEditEmptyPreview() {
    // Form masih bersih: error baru muncul setelah user mulai ngisi.
    PreviewContent(previewState().copy(validation = MonitorFormValidation()))
}

@ThemePreviews
@Composable
private fun AddEditValidationErrorPreview() {
    PreviewContent(previewState(name = " ", target = "ftp://contoh.id"))
}

@ThemePreviews
@Composable
private fun AddEditTestSuccessPreview() {
    PreviewContent(
        previewState(
            name = "Website utama",
            target = "contoh.id",
            result = CheckResult(
                timestamp = 0L,
                isSuccess = true,
                statusCode = 204,
                responseTimeMs = 87,
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun AddEditTestFailurePreview() {
    PreviewContent(
        previewState(
            name = "API pembayaran",
            target = "https://api.contoh.id/health",
            result = CheckResult(
                timestamp = 0L,
                isSuccess = false,
                errorType = CheckErrorType.TIMEOUT,
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun AddEditLoadingPreview() {
    PreviewContent(AddEditMonitorUiState(isEditing = true, isLoading = true))
}

@ThemePreviews
@Composable
private fun AddEditLoadFailedPreview() {
    PreviewContent(AddEditMonitorUiState(isEditing = true, loadFailed = true))
}

@ThemePreviews
@Composable
private fun AddEditAdvancedPreview() {
    PreviewContent(
        previewState(
            name = "Server internal",
            target = "https://10.0.0.5:8443/health",
            advancedExpanded = true,
            isEditing = true,
        ),
    )
}
