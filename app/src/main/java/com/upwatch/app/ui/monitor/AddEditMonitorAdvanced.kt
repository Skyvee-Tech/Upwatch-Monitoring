package com.upwatch.app.ui.monitor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.upwatch.app.R
import com.upwatch.app.domain.logic.MonitorFormError
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.theme.upWatchColors

/**
 * Kartu "Lanjutan" yang bisa dibuka-tutup. Pengaturan HTTP-only disembunyikan untuk TCP
 * supaya user nggak ngisi field yang nggak berpengaruh.
 */
@Composable
internal fun AdvancedCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    type: MonitorType,
    httpMethod: HttpMethod,
    onMethodChange: (HttpMethod) -> Unit,
    timeoutText: String,
    onTimeoutChange: (String) -> Unit,
    timeoutError: MonitorFormError?,
    statusMinText: String,
    onStatusMinChange: (String) -> Unit,
    statusMaxText: String,
    onStatusMaxChange: (String) -> Unit,
    statusError: MonitorFormError?,
    keyword: String,
    onKeywordChange: (String) -> Unit,
    slowThresholdText: String,
    onSlowThresholdChange: (String) -> Unit,
    slowThresholdError: MonitorFormError?,
    failureThreshold: Int,
    onFailureThresholdChange: (Int) -> Unit,
    ignoreSslErrors: Boolean,
    onIgnoreSslChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val shape = RoundedCornerShape(16.dp)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (animationsEnabled) tween(200) else snap(),
        label = "advancedChevron",
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.addedit_advanced_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = stringResource(
                    if (expanded) R.string.addedit_advanced_collapse_cd
                    else R.string.addedit_advanced_expand_cd,
                ),
                tint = colors.onSurfaceMuted,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(rotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = if (animationsEnabled) {
                expandVertically(animationSpec = tween(220)) + fadeIn(tween(160))
            } else {
                EnterTransition.None
            },
            exit = if (animationsEnabled) {
                shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(100))
            } else {
                ExitTransition.None
            },
        ) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                HorizontalDivider(color = colors.outline)
                if (type == MonitorType.HTTP) {
                    FormLabel(stringResource(R.string.addedit_method_label))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HttpMethod.entries.forEach { method ->
                            ChoiceChip(
                                label = stringResource(
                                    if (method == HttpMethod.GET) R.string.addedit_method_get
                                    else R.string.addedit_method_head,
                                ),
                                selected = httpMethod == method,
                                onClick = { onMethodChange(method) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                FormTextField(
                    value = timeoutText,
                    onValueChange = onTimeoutChange,
                    label = stringResource(R.string.addedit_timeout_label),
                    placeholder = stringResource(R.string.addedit_timeout_placeholder),
                    error = timeoutError,
                    helper = stringResource(R.string.addedit_timeout_helper),
                    monospace = true,
                    keyboardType = KeyboardType.Number,
                )
                if (type == MonitorType.HTTP) {
                    FormLabel(stringResource(R.string.addedit_status_label))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormTextField(
                            value = statusMinText,
                            onValueChange = onStatusMinChange,
                            label = stringResource(R.string.addedit_status_min_label),
                            placeholder = stringResource(R.string.addedit_status_min_placeholder),
                            error = null,
                            monospace = true,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FormTextField(
                            value = statusMaxText,
                            onValueChange = onStatusMaxChange,
                            label = stringResource(R.string.addedit_status_max_label),
                            placeholder = stringResource(R.string.addedit_status_max_placeholder),
                            error = null,
                            monospace = true,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = if (statusError != null) {
                            stringResource(statusError.messageRes())
                        } else {
                            stringResource(R.string.addedit_status_helper)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (statusError != null) colors.down else colors.onSurfaceMuted,
                    )
                    FormTextField(
                        value = keyword,
                        onValueChange = onKeywordChange,
                        label = stringResource(R.string.addedit_keyword_label),
                        placeholder = stringResource(R.string.addedit_keyword_placeholder),
                        error = null,
                        helper = stringResource(R.string.addedit_keyword_helper),
                        imeAction = ImeAction.Done,
                    )
                }
                FormTextField(
                    value = slowThresholdText,
                    onValueChange = onSlowThresholdChange,
                    label = stringResource(R.string.addedit_slow_label),
                    placeholder = stringResource(R.string.addedit_slow_placeholder),
                    error = slowThresholdError,
                    helper = stringResource(R.string.addedit_slow_helper),
                    monospace = true,
                    keyboardType = KeyboardType.Number,
                )
                FormLabel(stringResource(R.string.addedit_failure_label))
                FailureThresholdChips(
                    selected = failureThreshold,
                    onSelect = onFailureThresholdChange,
                )
                Text(
                    text = stringResource(R.string.addedit_failure_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted,
                )
                if (type == MonitorType.HTTP) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.addedit_ignore_ssl_title),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurface,
                            )
                            if (ignoreSslErrors) {
                                Text(
                                    text = stringResource(R.string.addedit_ignore_ssl_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.down,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                        Switch(
                            checked = ignoreSslErrors,
                            onCheckedChange = onIgnoreSslChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = colors.accent,
                                checkedBorderColor = colors.accent,
                                uncheckedThumbColor = colors.onSurfaceMuted,
                                uncheckedTrackColor = colors.surfaceElevated,
                                uncheckedBorderColor = colors.outline,
                            ),
                        )
                    }
                }
            }
        }
    }
}
