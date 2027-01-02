package com.upwatch.app.ui.v2.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.upwatch.app.ui.theme.upWatchColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeSourceSelection
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

/** Arah tepi scroll-edge: [Top] di belakang status bar/judul, [Bottom] di belakang dock. */
enum class ScrollEdge { Top, Bottom }

internal const val HazeBackgroundSourceKey = "background"
internal const val HazeContentSourceKey = "content"

// API 31/32 merekam ulang sumber Haze tiap snapshot berubah dan terukur berat di SM-A025F
// (Android 12, p50 125ms vs 73ms); di sana tepi memakai fade gradasi.
private const val ScrollEdgeBlurMinApi = 33

/** True bila tepi memakai Haze progressive blur; false berarti fallback fade gradasi. */
internal fun scrollEdgeBlurAvailable(
    effectsEnabled: Boolean,
    apiLevel: Int,
    hazeAvailable: Boolean,
): Boolean = resolveGlassRendering(
    level = GlassLevel.Glass,
    nested = false,
    effectsEnabled = effectsEnabled,
    blurSupported = apiLevel >= ScrollEdgeBlurMinApi,
    hazeAvailable = hazeAvailable,
) == GlassRendering.Blur

/**
 * Gaya blur progresif satu tepi: [ScrollEdge.Top] kuat di atas lalu pudar ke bawah,
 * [ScrollEdge.Bottom] transparan di atas lalu kuat di bawah.
 */
@Composable
internal fun rememberScrollEdgeBlurStyle(edge: ScrollEdge): HazeBlurStyle = remember(edge) {
    HazeBlurStyle {
        blurEnabled(true)
        blurRadius(18.dp)
        noiseFactor(0f)
        backgroundColor(Color.Transparent)
        progressive(
            HazeProgressive.verticalGradient(
                startIntensity = if (edge == ScrollEdge.Top) 1f else 0f,
                endIntensity = if (edge == ScrollEdge.Top) 0f else 1f,
            ),
        )
    }
}

/**
 * Satu efek tepi: Haze progressive blur saat efek kaca aktif dan API 31+, selain itu gradasi
 * warna latar (fallback fade). Scrim tipis warna latar selalu ikut agar teks tetap terbaca.
 */
@Composable
internal fun Modifier.scrollEdgeEffect(
    edge: ScrollEdge,
    selection: HazeSourceSelection? = null,
): Modifier {
    val c = MaterialTheme.upWatchColors
    val hazeState = LocalHazeState.current
    val blur = scrollEdgeBlurAvailable(
        effectsEnabled = LocalGlassEffectsEnabled.current,
        apiLevel = android.os.Build.VERSION.SDK_INT,
        hazeAvailable = hazeState != null,
    )
    val style = rememberScrollEdgeBlurStyle(edge)
    val resolvedSelection = selection ?: remember(edge) {
        if (edge == ScrollEdge.Top) {
            HazeSourceSelection.All.where { it.key == HazeBackgroundSourceKey }
        } else {
            HazeSourceSelection.Behind
        }
    }
    val scrim = remember(edge, blur, c.background) { scrollEdgeScrim(edge, blur, c.background) }
    val blurModifier = if (blur) {
        Modifier.hazeBlur(
            input = HazeInput.Sources(
                state = checkNotNull(hazeState),
                selection = resolvedSelection,
            ),
            style = style,
            performanceMode = HazePerformanceMode.Balanced,
        )
    } else {
        Modifier
    }
    return blurModifier.drawBehind { drawRect(brush = scrim) }
}

/** Strip efek tepi bawah untuk layar bertab; tinggi mencakup area dock + inset + lead-in. */
@Composable
internal fun ScrollEdgeBottomStrip(modifier: Modifier = Modifier) {
    Box(modifier = modifier.scrollEdgeEffect(ScrollEdge.Bottom))
}

private fun scrollEdgeScrim(edge: ScrollEdge, blur: Boolean, background: Color): Brush = when {
    edge == ScrollEdge.Top && blur -> Brush.verticalGradient(
        0f to background.copy(alpha = 0.60f),
        0.55f to background.copy(alpha = 0.30f),
        1f to Color.Transparent,
    )
    edge == ScrollEdge.Top -> Brush.verticalGradient(
        0f to background.copy(alpha = 0.94f),
        0.55f to background.copy(alpha = 0.68f),
        1f to Color.Transparent,
    )
    blur -> Brush.verticalGradient(
        0f to Color.Transparent,
        0.35f to background.copy(alpha = 0.16f),
        1f to background.copy(alpha = 0.58f),
    )
    else -> Brush.verticalGradient(
        0f to Color.Transparent,
        0.35f to background.copy(alpha = 0.42f),
        1f to background.copy(alpha = 0.94f),
    )
}
