package com.upwatch.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.R
import com.upwatch.app.core.util.formatCount
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography
import kotlin.math.roundToInt

/**
 * Kartu angka ringkasan dengan count-up 600 ms saat muncul (PRD 10.5).
 * Nilai null tampil "-"; semantics pakai angka final supaya TalkBack nggak baca angka berubah.
 */
@Composable
fun SummaryStatCard(
    label: String,
    value: Int?,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.upWatchColors.onSurface,
    valueSuffix: String? = null,
) {
    StatCardShell(
        label = label,
        target = value?.toDouble(),
        formatValue = { animated -> formatCount(animated.roundToInt()) },
        modifier = modifier,
        valueColor = valueColor,
        valueSuffix = valueSuffix,
    )
}

/** Varian metrik desimal (persen, ms, durasi) dengan formatter sendiri; count-up sama. */
@Composable
fun SummaryMetricCard(
    label: String,
    value: Double?,
    formatValue: (Double) -> String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.upWatchColors.onSurface,
) {
    StatCardShell(
        label = label,
        target = value,
        formatValue = formatValue,
        modifier = modifier,
        valueColor = valueColor,
        valueSuffix = null,
    )
}

@Composable
private fun StatCardShell(
    label: String,
    target: Double?,
    formatValue: (Double) -> String,
    modifier: Modifier,
    valueColor: Color,
    valueSuffix: String?,
) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val animatedValue = remember { Animatable(if (animationsEnabled) 0f else (target ?: 0.0).toFloat()) }
    LaunchedEffect(target, animationsEnabled) {
        val value = target ?: return@LaunchedEffect
        if (animationsEnabled) {
            animatedValue.animateTo(
                targetValue = value.toFloat(),
                animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
            )
        } else {
            animatedValue.snapTo(value.toFloat())
        }
    }

    val emptyText = stringResource(R.string.value_empty)
    val noDataCd = stringResource(R.string.value_no_data_cd)
    val displayedValue = if (target == null) emptyText else formatValue(animatedValue.value.toDouble())
    val numberDescription = if (target == null) noDataCd else formatValue(target)
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = displayedValue,
                style = MaterialTheme.upWatchTypography.numeric.copy(
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = if (target == null) colors.onSurfaceMuted else valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics { contentDescription = numberDescription },
            )
            if (valueSuffix != null && target != null) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = valueSuffix,
                    style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun SummaryStatCardPreview() {
    UpWatchTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStatCard(
                    label = stringResource(R.string.summary_total),
                    value = 7,
                    modifier = Modifier.weight(1f),
                )
                SummaryStatCard(
                    label = stringResource(R.string.summary_up),
                    value = 4,
                    modifier = Modifier.weight(1f),
                    valueColor = MaterialTheme.upWatchColors.up,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStatCard(
                    label = stringResource(R.string.summary_down),
                    value = 1,
                    modifier = Modifier.weight(1f),
                    valueColor = MaterialTheme.upWatchColors.down,
                )
                SummaryStatCard(
                    label = stringResource(R.string.summary_avg_response),
                    value = 579,
                    modifier = Modifier.weight(1f),
                    valueSuffix = stringResource(R.string.unit_ms),
                )
            }
        }
    }
}
