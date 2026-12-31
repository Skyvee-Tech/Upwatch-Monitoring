package com.upwatch.app.ui.monitor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.R
import com.upwatch.app.core.util.formatMs
import com.upwatch.app.domain.logic.MonitorFormValidation
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.ui.components.ShimmerPlaceholder
import com.upwatch.app.ui.components.StatusBadge
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography

/**
 * Entry point Tambah/Ubah monitor. Preview Android Studio pakai form kosong karena nggak ada graph Hilt.
 */
@Composable
fun AddEditMonitorScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        AddEditMonitorScreenContent(
            uiState = AddEditMonitorUiState(),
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
            modifier = modifier,
        )
        return
    }

    val viewModel: AddEditMonitorViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onSaved()
    }

    AddEditMonitorScreenContent(
        uiState = uiState,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onTypeChange = viewModel::onTypeChange,
        onTargetChange = viewModel::onTargetChange,
        onIntervalChange = viewModel::onIntervalChange,
        onToggleAdvanced = viewModel::onToggleAdvanced,
        onMethodChange = viewModel::onMethodChange,
        onTimeoutChange = viewModel::onTimeoutChange,
        onStatusMinChange = viewModel::onStatusMinChange,
        onStatusMaxChange = viewModel::onStatusMaxChange,
        onKeywordChange = viewModel::onKeywordChange,
        onSlowThresholdChange = viewModel::onSlowThresholdChange,
        onFailureThresholdChange = viewModel::onFailureThresholdChange,
        onIgnoreSslChange = viewModel::onIgnoreSslChange,
        onTestNow = viewModel::testNow,
        onSave = viewModel::save,
        onRetryLoad = viewModel::retryLoad,
        modifier = modifier,
    )
}

/** Isi layar tanpa ViewModel supaya tiap state bisa di-preview dan dites terpisah. */
@Composable
internal fun AddEditMonitorScreenContent(
    uiState: AddEditMonitorUiState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onTypeChange: (MonitorType) -> Unit,
    onTargetChange: (String) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onToggleAdvanced: () -> Unit,
    onMethodChange: (HttpMethod) -> Unit,
    onTimeoutChange: (String) -> Unit,
    onStatusMinChange: (String) -> Unit,
    onStatusMaxChange: (String) -> Unit,
    onKeywordChange: (String) -> Unit,
    onSlowThresholdChange: (String) -> Unit,
    onFailureThresholdChange: (Int) -> Unit,
    onIgnoreSslChange: (Boolean) -> Unit,
    onTestNow: () -> Unit,
    onSave: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        // Scaffold luar sudah pasang inset; di sini cukup top bar + action bar sendiri.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { FormTopBar(isEditing = uiState.isEditing, onBack = onBack) },
        bottomBar = {
            if (!uiState.isLoading && !uiState.loadFailed) {
                FormActionBar(
                    isEditing = uiState.isEditing,
                    validation = uiState.validation,
                    isTesting = uiState.isTesting,
                    isSaving = uiState.isSaving,
                    saveError = uiState.saveError,
                    onTestNow = onTestNow,
                    onSave = onSave,
                )
            }
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> FormLoadingSkeleton(Modifier.padding(innerPadding))
            uiState.loadFailed -> FormLoadFailed(
                onRetry = onRetryLoad,
                modifier = Modifier.padding(innerPadding),
            )

            else -> FormBody(
                uiState = uiState,
                onNameChange = onNameChange,
                onTypeChange = onTypeChange,
                onTargetChange = onTargetChange,
                onIntervalChange = onIntervalChange,
                onToggleAdvanced = onToggleAdvanced,
                onMethodChange = onMethodChange,
                onTimeoutChange = onTimeoutChange,
                onStatusMinChange = onStatusMinChange,
                onStatusMaxChange = onStatusMaxChange,
                onKeywordChange = onKeywordChange,
                onSlowThresholdChange = onSlowThresholdChange,
                onFailureThresholdChange = onFailureThresholdChange,
                onIgnoreSslChange = onIgnoreSslChange,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun FormTopBar(isEditing: Boolean, onBack: () -> Unit) {
    val colors = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 4.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.addedit_back_cd),
                tint = colors.onSurface,
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(
                if (isEditing) R.string.addedit_title_edit else R.string.addedit_title_new,
            ),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
        )
    }
}

@Composable
private fun FormBody(
    uiState: AddEditMonitorUiState,
    onNameChange: (String) -> Unit,
    onTypeChange: (MonitorType) -> Unit,
    onTargetChange: (String) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onToggleAdvanced: () -> Unit,
    onMethodChange: (HttpMethod) -> Unit,
    onTimeoutChange: (String) -> Unit,
    onStatusMinChange: (String) -> Unit,
    onStatusMaxChange: (String) -> Unit,
    onKeywordChange: (String) -> Unit,
    onSlowThresholdChange: (String) -> Unit,
    onFailureThresholdChange: (Int) -> Unit,
    onIgnoreSslChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val validation = uiState.validation
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FormLabel(stringResource(R.string.addedit_section_type))
        TypeSegmentedControl(selected = uiState.type, onTypeChange = onTypeChange)

        FormTextField(
            value = uiState.name,
            onValueChange = onNameChange,
            label = stringResource(R.string.addedit_name_label),
            placeholder = stringResource(R.string.addedit_name_placeholder),
            error = validation.nameError,
            imeAction = ImeAction.Next,
        )
        FormTextField(
            value = uiState.target,
            onValueChange = onTargetChange,
            label = stringResource(R.string.addedit_target_label),
            placeholder = stringResource(
                if (uiState.type == MonitorType.HTTP) R.string.addedit_target_placeholder_http
                else R.string.addedit_target_placeholder_tcp,
            ),
            error = validation.targetError,
            helper = stringResource(
                if (uiState.type == MonitorType.HTTP) R.string.addedit_target_helper_http
                else R.string.addedit_target_helper_tcp,
            ),
            monospace = true,
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Done,
        )
        if (validation.duplicateWarning) {
            WarningNote(stringResource(R.string.addedit_warning_duplicate))
        }

        FormLabel(stringResource(R.string.addedit_interval_label))
        IntervalChipsRow(selected = uiState.intervalMinutes, onSelect = onIntervalChange)

        AdvancedCard(
            expanded = uiState.advancedExpanded,
            onToggle = onToggleAdvanced,
            type = uiState.type,
            httpMethod = uiState.httpMethod,
            onMethodChange = onMethodChange,
            timeoutText = uiState.timeoutText,
            onTimeoutChange = onTimeoutChange,
            timeoutError = validation.timeoutError,
            statusMinText = uiState.expectedStatusMinText,
            onStatusMinChange = onStatusMinChange,
            statusMaxText = uiState.expectedStatusMaxText,
            onStatusMaxChange = onStatusMaxChange,
            statusError = validation.statusError,
            keyword = uiState.keyword,
            onKeywordChange = onKeywordChange,
            slowThresholdText = uiState.slowThresholdText,
            onSlowThresholdChange = onSlowThresholdChange,
            slowThresholdError = validation.slowThresholdError,
            failureThreshold = uiState.failureThreshold,
            onFailureThresholdChange = onFailureThresholdChange,
            ignoreSslErrors = uiState.ignoreSslErrors,
            onIgnoreSslChange = onIgnoreSslChange,
        )

        if (validation.limitReached) {
            WarningNote(stringResource(R.string.addedit_warning_limit))
        }

        val animationsEnabled = rememberAnimationsEnabled()
        AnimatedVisibility(
            visible = uiState.isTesting || uiState.testResult != null || uiState.testError != null,
            enter = if (animationsEnabled) {
                fadeIn(tween(180)) + expandVertically(tween(220))
            } else {
                EnterTransition.None
            },
            exit = if (animationsEnabled) {
                fadeOut(tween(120)) + shrinkVertically(tween(180))
            } else {
                ExitTransition.None
            },
        ) {
            when {
                uiState.isTesting -> TestLoadingCard()
                uiState.testResult != null -> TestResultCard(
                    result = uiState.testResult,
                    timeoutMs = uiState.timeoutText.trim().toIntOrNull() ?: 10_000,
                    slowThresholdMs = uiState.slowThresholdText.trim().toIntOrNull() ?: 2_000,
                )

                else -> Text(
                    text = stringResource(R.string.addedit_test_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.upWatchColors.down,
                )
            }
        }
    }
}

@Composable
private fun FormActionBar(
    isEditing: Boolean,
    validation: MonitorFormValidation,
    isTesting: Boolean,
    isSaving: Boolean,
    saveError: String?,
    onTestNow: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .imePadding(),
    ) {
        HorizontalDivider(color = colors.outline)
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            if (saveError != null) {
                Text(
                    text = stringResource(R.string.addedit_save_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.down,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onTestNow,
                    enabled = validation.canTest && !isTesting && !isSaving,
                    shape = shape,
                    border = BorderStroke(
                        1.dp,
                        if (validation.canTest && !isSaving) colors.accent.copy(alpha = 0.55f)
                        else colors.outline,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.accent,
                        disabledContentColor = colors.onSurfaceMuted,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = colors.accent,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(
                            if (isTesting) R.string.addedit_testing else R.string.addedit_test_now,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Button(
                    onClick = onSave,
                    enabled = validation.isValid && !isSaving && !isTesting,
                    shape = shape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = colors.surfaceElevated,
                        disabledContentColor = colors.onSurfaceMuted,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(
                            when {
                                isSaving -> R.string.addedit_saving
                                isEditing -> R.string.addedit_save_edit
                                else -> R.string.addedit_save_new
                            },
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

/** Kartu hasil tes inline (FR-02): status, kode, waktu, dan penyebab yang ramah. */
@Composable
private fun TestResultCard(
    result: CheckResult,
    timeoutMs: Int,
    slowThresholdMs: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val displayStatus = when {
        !result.isSuccess -> MonitorDisplayStatus.DOWN
        (result.responseTimeMs ?: 0) > slowThresholdMs -> MonitorDisplayStatus.DEGRADED
        else -> MonitorDisplayStatus.UP
    }
    val statusColor = when (displayStatus) {
        MonitorDisplayStatus.UP -> colors.up
        MonitorDisplayStatus.DEGRADED -> colors.degraded
        else -> colors.down
    }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, statusColor.copy(alpha = 0.32f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.addedit_test_result_title),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceMuted,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(
                    if (result.isSuccess) R.string.addedit_test_success
                    else R.string.addedit_test_failed,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatusBadge(status = displayStatus)
            result.statusCode?.let { code ->
                Text(
                    text = stringResource(R.string.addedit_test_status_code, code),
                    style = MaterialTheme.upWatchTypography.numeric,
                    color = colors.onSurfaceMuted,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = formatMs(result.responseTimeMs),
                style = MaterialTheme.upWatchTypography.numeric,
                color = colors.onSurface,
            )
        }
        if (!result.isSuccess) {
            Text(
                text = failureReason(result.errorType, timeoutMs),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
            )
        }
    }
}

@Composable
private fun TestLoadingCard(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            color = colors.accent,
            strokeWidth = 2.dp,
        )
        Text(
            text = stringResource(R.string.addedit_testing),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun failureReason(errorType: CheckErrorType?, timeoutMs: Int): String = when (errorType) {
    CheckErrorType.TIMEOUT -> stringResource(R.string.addedit_error_timeout, timeoutMs)
    CheckErrorType.DNS -> stringResource(R.string.addedit_error_dns)
    CheckErrorType.CONNECTION -> stringResource(R.string.addedit_error_connection)
    CheckErrorType.SSL -> stringResource(R.string.addedit_error_ssl)
    CheckErrorType.HTTP_STATUS -> stringResource(R.string.addedit_error_http_status)
    CheckErrorType.KEYWORD -> stringResource(R.string.addedit_error_keyword)
    CheckErrorType.UNKNOWN, null -> stringResource(R.string.addedit_error_unknown)
}

@Composable
private fun FormLoadingSkeleton(modifier: Modifier = Modifier) {
    val loadingDescription = stringResource(R.string.addedit_loading_cd)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = loadingDescription },
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ShimmerPlaceholder(Modifier.size(width = 84.dp, height = 14.dp))
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        )
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
        )
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
        )
        ShimmerPlaceholder(Modifier.size(width = 84.dp, height = 14.dp))
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
        )
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        )
    }
}

@Composable
private fun FormLoadFailed(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.upWatchColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.down.copy(alpha = 0.10f))
                    .border(1.dp, colors.down.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = colors.down,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.addedit_load_failed_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.addedit_load_failed_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
            ) {
                Text(stringResource(R.string.error_retry))
            }
        }
    }
}
