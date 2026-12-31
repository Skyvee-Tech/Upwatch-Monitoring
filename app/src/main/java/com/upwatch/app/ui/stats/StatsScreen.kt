package com.upwatch.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.R
import com.upwatch.app.core.util.formatMs
import com.upwatch.app.core.util.formatPercent
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.StatsData
import com.upwatch.app.domain.logic.incidentDuration
import com.upwatch.app.ui.components.EmptyState
import com.upwatch.app.ui.components.ErrorState
import com.upwatch.app.ui.components.RangeSelector
import com.upwatch.app.ui.components.SectionHeader
import com.upwatch.app.ui.components.ShimmerPlaceholder
import com.upwatch.app.ui.components.SummaryMetricCard
import com.upwatch.app.ui.components.SummaryStatCard
import com.upwatch.app.ui.components.charts.DonutChart
import com.upwatch.app.ui.components.charts.HeatmapChart
import com.upwatch.app.ui.components.charts.HorizontalBarChart
import com.upwatch.app.ui.components.charts.MultiLineResponseChart
import com.upwatch.app.ui.components.durationText
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography
import kotlin.math.roundToInt

private val StatsRanges = listOf(
    MonitorRange.HOURS_24,
    MonitorRange.DAYS_7,
    MonitorRange.DAYS_30,
)

/**
 * Layar Statistik (PRD §10.4-D & §11): ringkasan, donut status, bar uptime, grafik respons
 * multi-seri, heatmap kegagalan 30 hari, dan peringkat. Stateful entry point; preview pakai data palsu.
 */
@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    onAddMonitor: () -> Unit = {},
) {
    if (LocalInspectionMode.current) {
        StatsScreenContent(
            uiState = PreviewData.statsContentState,
            onRangeSelect = {},
            onRetry = {},
            onAddMonitor = onAddMonitor,
            modifier = modifier,
        )
        return
    }

    val viewModel: StatsViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Data check & insiden bisa berubah di layar lain; muat ulang diam-diam saat kembali.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    StatsScreenContent(
        uiState = uiState,
        onRangeSelect = viewModel::setRange,
        onRetry = viewModel::refresh,
        onAddMonitor = onAddMonitor,
        modifier = modifier,
    )
}

/** Isi layar tanpa ViewModel supaya semua state (content/empty/loading/error) bisa di-preview. */
@Composable
internal fun StatsScreenContent(
    uiState: StatsUiState,
    onRangeSelect: (MonitorRange) -> Unit,
    onRetry: () -> Unit,
    onAddMonitor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        // Scaffold luar (UpWatchNavApp) sudah pasang inset; jangan dobel padding.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState) {
                StatsUiState.Loading -> StatsLoadingSkeleton()
                StatsUiState.Empty -> EmptyState(
                    title = stringResource(R.string.empty_title),
                    description = stringResource(R.string.empty_body),
                    actionLabel = stringResource(R.string.empty_cta),
                    onAction = onAddMonitor,
                )

                is StatsUiState.Error -> ErrorState(
                    message = uiState.message,
                    onRetry = onRetry,
                )

                is StatsUiState.Content -> StatsContent(
                    state = uiState,
                    onRangeSelect = onRangeSelect,
                )
            }
        }
    }
}

@Composable
private fun StatsContent(
    state: StatsUiState.Content,
    onRangeSelect: (MonitorRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val resources = LocalResources.current
    val data = state.data
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.stats_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.stats_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                )
            }
        }
        item(key = "range") {
            RangeSelector(
                selected = state.range,
                onSelect = onRangeSelect,
                ranges = StatsRanges,
            )
        }
        item(key = "summary") {
            SummaryGrid(data = data)
        }
        item(key = "donut") {
            StatsCard(
                title = stringResource(R.string.stats_donut_title),
                subtitle = stringResource(R.string.stats_donut_subtitle),
            ) {
                DonutChart(
                    statusCounts = data.statusCounts,
                    totalMonitors = data.totalMonitors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "uptime-bar") {
            StatsCard(title = stringResource(R.string.stats_uptime_bar_title)) {
                HorizontalBarChart(
                    bars = data.uptimeBars,
                    range = data.range,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "multi-line") {
            StatsCard(
                title = stringResource(R.string.stats_multi_line_title),
                subtitle = stringResource(R.string.stats_multi_line_subtitle),
            ) {
                MultiLineResponseChart(
                    data = data.multiLine,
                    range = data.range,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "heatmap") {
            StatsCard(
                title = stringResource(R.string.stats_heatmap_title),
                subtitle = stringResource(R.string.stats_heatmap_subtitle),
            ) {
                HeatmapChart(
                    data = data.heatmap,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "ranking-header") {
            SectionHeader(
                title = stringResource(R.string.stats_ranking_title),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        item(key = "ranking-slowest") {
            RankingCard(
                title = stringResource(R.string.stats_ranking_slowest),
                rows = data.slowestRanking.map { row ->
                    RankingRowData(
                        name = row.monitorName,
                        value = formatMs(row.averageMs.roundToInt()),
                    )
                },
            )
        }
        item(key = "ranking-most-down") {
            RankingCard(
                title = stringResource(R.string.stats_ranking_most_down),
                rows = data.mostDownRanking.map { row ->
                    RankingRowData(
                        name = row.monitorName,
                        value = resources.getString(R.string.detail_incidents_count, row.incidentCount),
                    )
                },
            )
        }
    }
}

@Composable
private fun SummaryGrid(data: StatsData, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.upWatchColors
    val resources = LocalResources.current
    val summary = data.summary
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryMetricCard(
                label = stringResource(R.string.stats_summary_uptime),
                value = summary.overallUptimePercent,
                formatValue = { formatPercent(it) },
                modifier = Modifier.weight(1f),
            )
            SummaryStatCard(
                label = stringResource(R.string.stats_summary_incidents),
                value = summary.totalIncidents,
                modifier = Modifier.weight(1f),
                valueColor = if (summary.totalIncidents > 0) colors.down else colors.onSurface,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryMetricCard(
                label = stringResource(R.string.stats_summary_avg_response),
                value = summary.averageResponseMs,
                formatValue = { formatMs(it.roundToInt()) },
                modifier = Modifier.weight(1f),
            )
            SummaryMetricCard(
                label = stringResource(R.string.stats_summary_downtime),
                value = summary.longestDowntimeMs?.toDouble(),
                formatValue = { ms ->
                    durationText(
                        parts = incidentDuration(startedAt = 0L, endedAt = ms.toLong(), nowMillis = 0L),
                        resources = resources,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatsCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted,
                )
            }
        }
        content()
    }
}

private data class RankingRowData(val name: String, val value: String)

@Composable
private fun RankingCard(
    title: String,
    rows: List<RankingRowData>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    StatsCard(title = title, modifier = modifier) {
        if (rows.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_ranking_empty),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceMuted,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEachIndexed { index, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 13.sp, lineHeight = 18.sp),
                            color = colors.onSurfaceMuted,
                            maxLines = 1,
                        )
                        Text(
                            text = row.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = row.value,
                            style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 12.sp, lineHeight = 16.sp),
                            color = colors.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsLoadingSkeleton(modifier: Modifier = Modifier) {
    val loadingDescription = stringResource(R.string.stats_loading_cd)
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = loadingDescription },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ShimmerPlaceholder(
            modifier = Modifier
                .width(148.dp)
                .height(28.dp),
            shape = RoundedCornerShape(8.dp),
        )
        ShimmerPlaceholder(
            modifier = Modifier
                .width(216.dp)
                .height(16.dp),
            shape = RoundedCornerShape(6.dp),
        )
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(12.dp),
        )
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerPlaceholder(
                    modifier = Modifier
                        .weight(1f)
                        .height(76.dp),
                    shape = RoundedCornerShape(16.dp),
                )
                ShimmerPlaceholder(
                    modifier = Modifier
                        .weight(1f)
                        .height(76.dp),
                    shape = RoundedCornerShape(16.dp),
                )
            }
        }
        listOf(196.dp, 232.dp, 300.dp, 272.dp).forEach { height ->
            ShimmerPlaceholder(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height),
                shape = RoundedCornerShape(16.dp),
            )
        }
    }
}
