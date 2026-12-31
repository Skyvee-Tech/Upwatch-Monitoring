package com.upwatch.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.upwatch.app.R
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors

/** Label pendek segmen rentang: 1J / 24J / 7H / 30H. */
@StringRes
internal fun MonitorRange.labelRes(): Int = when (this) {
    MonitorRange.HOURS_1 -> R.string.range_hours_1
    MonitorRange.HOURS_24 -> R.string.range_hours_24
    MonitorRange.DAYS_7 -> R.string.range_days_7
    MonitorRange.DAYS_30 -> R.string.range_days_30
}

/** Nama panjang rentang buat contentDescription chart & label ringkasan. */
@StringRes
internal fun MonitorRange.descriptionRes(): Int = when (this) {
    MonitorRange.HOURS_1 -> R.string.range_description_hours_1
    MonitorRange.HOURS_24 -> R.string.range_description_hours_24
    MonitorRange.DAYS_7 -> R.string.range_description_days_7
    MonitorRange.DAYS_30 -> R.string.range_description_days_30
}

/**
 * Pemilih rentang waktu segmented (PRD §10.3 & §10.4-C): 1J / 24J / 7H / 30H.
 * Tiap segmen target sentuh 48dp dan pakai role RadioButton supaya state terpilih kebaca TalkBack.
 */
@Composable
fun RangeSelector(
    selected: MonitorRange,
    onSelect: (MonitorRange) -> Unit,
    modifier: Modifier = Modifier,
    ranges: List<MonitorRange> = MonitorRange.entries,
) {
    val colors = MaterialTheme.upWatchColors
    val outerShape = RoundedCornerShape(12.dp)
    val segmentShape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(colors.surface)
            .border(1.dp, colors.outline, outerShape)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ranges.forEach { range ->
            val isSelected = range == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(segmentShape)
                    .background(if (isSelected) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) colors.accent.copy(alpha = 0.50f) else Color.Transparent,
                        shape = segmentShape,
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(range) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(range.labelRes()),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) colors.onSurface else colors.onSurfaceMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun RangeSelectorPreview() {
    UpWatchTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.upWatchColors.background)
                .padding(16.dp),
        ) {
            RangeSelector(selected = MonitorRange.HOURS_24, onSelect = {})
        }
    }
}
