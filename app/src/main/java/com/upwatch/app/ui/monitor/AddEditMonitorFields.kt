package com.upwatch.app.ui.monitor

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.R
import com.upwatch.app.domain.logic.MonitorFormError
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography

/** Teks Indonesia buat tiap jenis error validasi; semua lewat strings.xml. */
@StringRes
internal fun MonitorFormError.messageRes(): Int = when (this) {
    MonitorFormError.NAME_REQUIRED -> R.string.addedit_error_name_required
    MonitorFormError.TARGET_REQUIRED -> R.string.addedit_error_target_required
    MonitorFormError.UNSUPPORTED_SCHEME -> R.string.addedit_error_unsupported_scheme
    MonitorFormError.INVALID_HTTP_TARGET -> R.string.addedit_error_invalid_http
    MonitorFormError.INVALID_TCP_TARGET -> R.string.addedit_error_invalid_tcp
    MonitorFormError.INVALID_TCP_PORT -> R.string.addedit_error_invalid_tcp_port
    MonitorFormError.INVALID_TIMEOUT -> R.string.addedit_error_invalid_timeout
    MonitorFormError.INVALID_STATUS_RANGE -> R.string.addedit_error_invalid_status
    MonitorFormError.INVALID_SLOW_THRESHOLD -> R.string.addedit_error_invalid_slow
}

/** Label kecil di atas kontrol form. */
@Composable
internal fun FormLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.upWatchColors.onSurfaceMuted,
        modifier = modifier,
    )
}

/**
 * Input teks dengan border hairline dan pesan error live di bawahnya.
 * Helper cuma tampil saat belum error supaya pesan nggak dobel.
 */
@Composable
internal fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    error: MonitorFormError?,
    modifier: Modifier = Modifier,
    helper: String? = null,
    monospace: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(12.dp)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        isError = error != null,
        shape = shape,
        textStyle = if (monospace) {
            MaterialTheme.upWatchTypography.numeric.copy(fontSize = 15.sp, lineHeight = 22.sp)
        } else {
            MaterialTheme.typography.bodyLarge
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        supportingText = {
            val message = error?.let { stringResource(it.messageRes()) } ?: helper
            if (message != null) {
                Text(text = message, style = MaterialTheme.typography.bodySmall)
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.onSurface,
            unfocusedTextColor = colors.onSurface,
            errorTextColor = colors.onSurface,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            errorContainerColor = colors.surface,
            cursorColor = colors.accent,
            errorCursorColor = colors.down,
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.outline,
            errorBorderColor = colors.down,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.onSurfaceMuted,
            errorLabelColor = colors.down,
            focusedPlaceholderColor = colors.onSurfaceMuted.copy(alpha = 0.7f),
            unfocusedPlaceholderColor = colors.onSurfaceMuted.copy(alpha = 0.7f),
            focusedSupportingTextColor = colors.onSurfaceMuted,
            unfocusedSupportingTextColor = colors.onSurfaceMuted,
            errorSupportingTextColor = colors.down,
        ),
    )
}

/** Satu pilihan berbentuk chip; dipakai interval, method, dan ambang gagal. */
@Composable
internal fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val shape = RoundedCornerShape(12.dp)
    val colorSpec: AnimationSpec<Color> = if (animationsEnabled) tween(180) else snap()
    val background by animateColorAsState(
        targetValue = if (selected) colors.accent.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = colorSpec,
        label = "chipBackground",
    )
    val border by animateColorAsState(
        targetValue = if (selected) colors.accent.copy(alpha = 0.55f) else colors.outline,
        animationSpec = colorSpec,
        label = "chipBorder",
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.onSurfaceMuted,
        animationSpec = colorSpec,
        label = "chipContent",
    )
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            textAlign = TextAlign.Center,
        )
    }
}

/** Pemilih jenis monitor HTTP/TCP dalam satu kontrol dua segmen. */
@Composable
internal fun TypeSegmentedControl(
    selected: MonitorType,
    onTypeChange: (MonitorType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.outline, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ChoiceChip(
            label = stringResource(R.string.addedit_type_http),
            selected = selected == MonitorType.HTTP,
            onClick = { onTypeChange(MonitorType.HTTP) },
            modifier = Modifier.weight(1f),
        )
        ChoiceChip(
            label = stringResource(R.string.addedit_type_tcp),
            selected = selected == MonitorType.TCP,
            onClick = { onTypeChange(MonitorType.TCP) },
            modifier = Modifier.weight(1f),
        )
    }
}

/** Empat pilihan interval PRD §6 dalam satu baris supaya nggak jadi dropdown. */
@Composable
internal fun IntervalChipsRow(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IntervalOptions.forEach { minutes ->
            ChoiceChip(
                label = stringResource(R.string.addedit_interval_value, minutes),
                selected = selected == minutes,
                onClick = { onSelect(minutes) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Pilihan ambang gagal 1-3 (PRD §6). */
@Composable
internal fun FailureThresholdChips(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (1..3).forEach { value ->
            ChoiceChip(
                label = stringResource(R.string.addedit_failure_value, value),
                selected = selected == value,
                onClick = { onSelect(value) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Catatan peringatan (bukan error) dengan ikon, mis. target duplikat atau batas 50. */
@Composable
internal fun WarningNote(text: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.upWatchColors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Outlined.Warning,
            contentDescription = null,
            tint = colors.degraded,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(15.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.degraded,
        )
    }
}
