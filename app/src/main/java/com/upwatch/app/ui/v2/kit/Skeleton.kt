package com.upwatch.app.ui.v2.kit

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.upwatch.app.ui.theme.upWatchColors

/** Preferensi "Kurangi efek visual": mematikan shimmer & animasi transisi. */
val LocalReduceEffects = compositionLocalOf { false }

/**
 * Satu blok skeleton dengan shimmer halus; saat efek dikurangi, memakai warna
 * statis supaya tidak ada animasi yang berulang.
 */
@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    color: Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    val reduce = LocalReduceEffects.current
    val base = color ?: c.surfaceContainerHigh
    val brush = if (reduce) {
        Brush.linearGradient(listOf(base, base))
    } else {
        val transition = rememberInfiniteTransition(label = "skeleton")
        val shift by transition.animateFloat(
            initialValue = -300f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1300, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "skeletonShift",
        )
        val highlight = c.outline.copy(alpha = 0.55f)
        Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(shift, 0f),
            end = Offset(shift + 300f, 120f),
        )
    }
    Box(modifier.clip(shape).background(brush))
}

/**
 * Transisi loading -> konten; instan saat efek visual dikurangi.
 * Konten dibungkus Column (bukan Box/Crossfade) karena lambda konten berisi
 * beberapa kartu bersaudara yang harus tetap bertumpuk vertikal di dalam scroll.
 */
@Composable
fun LoadingCrossfade(
    loading: Boolean,
    modifier: Modifier = Modifier,
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val reduce = LocalReduceEffects.current
    val alpha by animateFloatAsState(
        targetValue = if (loading) 0f else 1f,
        animationSpec = tween(durationMillis = if (reduce) 0 else 220),
        label = "loadingCrossfade",
    )
    if (loading) {
        Box(modifier) { skeleton() }
    } else {
        Column(
            modifier = modifier.graphicsLayer { this.alpha = alpha },
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { content() }
    }
}

@Composable
private fun SkeletonLine(width: Dp, height: Dp = 12.dp, shape: Shape = RoundedCornerShape(6.dp)) {
    SkeletonBlock(Modifier.width(width).height(height), shape = shape)
}

@Composable
fun MonitorCardSkeleton(modifier: Modifier = Modifier) {
    V2Card(modifier = modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(Modifier.size(40.dp), shape = RoundedCornerShape(12.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonLine(150.dp, 14.dp)
                SkeletonLine(96.dp, 11.dp)
            }
            SkeletonLine(56.dp, 22.dp, RoundedCornerShape(999.dp))
        }
    }
}

@Composable
fun HomeSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonLine(120.dp, 12.dp)
                SkeletonLine(88.dp, 30.dp)
                SkeletonLine(180.dp, 11.dp)
            }
        }
        MonitorCardSkeleton()
        MonitorCardSkeleton()
        MonitorCardSkeleton()
    }
}

@Composable
fun ListSkeleton(modifier: Modifier = Modifier, count: Int = 4) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) { MonitorCardSkeleton() }
    }
}

@Composable
fun GroupsSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(2) {
            V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(Modifier.size(44.dp), shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonLine(140.dp, 14.dp)
                        SkeletonLine(100.dp, 11.dp)
                    }
                }
            }
        }
        val rows = listOf(0, 1, 2, 3)
        rows.chunked(2).forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                it.forEach {
                    V2Card(modifier = Modifier.weight(1f), padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SkeletonBlock(Modifier.size(36.dp), shape = RoundedCornerShape(10.dp))
                            SkeletonLine(88.dp, 13.dp)
                            SkeletonLine(60.dp, 11.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(2) {
                V2Card(modifier = Modifier.weight(1f), padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SkeletonLine(72.dp, 11.dp)
                        SkeletonLine(64.dp, 26.dp)
                    }
                }
            }
        }
        V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SkeletonLine(120.dp, 14.dp)
                SkeletonBlock(Modifier.fillMaxWidth().height(160.dp), shape = RoundedCornerShape(12.dp))
            }
        }
        MonitorCardSkeleton()
        MonitorCardSkeleton()
    }
}

@Composable
fun DetailSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(Modifier.size(44.dp), shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonLine(150.dp, 16.dp)
                        SkeletonLine(96.dp, 11.dp)
                    }
                }
                SkeletonBlock(Modifier.fillMaxWidth().height(140.dp), shape = RoundedCornerShape(12.dp))
            }
        }
        V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonLine(110.dp, 13.dp)
                repeat(3) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        SkeletonBlock(Modifier.size(8.dp), shape = RoundedCornerShape(999.dp))
                        SkeletonLine(180.dp, 11.dp)
                    }
                }
            }
        }
        MonitorCardSkeleton()
    }
}

@Composable
fun NotificationsSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(4) {
            V2Card(padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(Modifier.size(36.dp), shape = RoundedCornerShape(10.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonLine(148.dp, 13.dp)
                        SkeletonLine(198.dp, 11.dp)
                    }
                }
            }
        }
    }
}
