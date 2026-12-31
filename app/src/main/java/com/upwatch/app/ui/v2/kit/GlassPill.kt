package com.upwatch.app.ui.v2.kit

import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.upwatch.app.ui.theme.upWatchColors
import kotlin.math.roundToInt

/**
 * Port minimal mesin kaca MaterialGlass (https://github.com/Rahkeen/MaterialGlass,
 * MIT License (c) 2026 Rikin Marfatia; lihat THIRD_PARTY_NOTICES.md).
 * Shader AGSL diadaptasi untuk satu bentuk pill: SDF rounded-rect, bevel
 * refraksi, aberasi kromatik, dan rim lighting. Dipakai hanya pada API 34+.
 */
private const val PillGlassShaderSource = """
uniform shader background;

uniform float2 center;
uniform float2 halfSize;
uniform float cornerRadius;
uniform float4 tint;
uniform float extrusion;
uniform float bevelWidth;
uniform float strength;
uniform float aberration;
uniform float lightAngle;
uniform float fresnelPower;
uniform float rimSharpness;
uniform float rimStrength;
uniform float rimFloor;

const float eps = 2.0;

float sdRoundedRect(float2 p, float2 halfExtent, float r) {
    r = clamp(r, 0.0, min(halfExtent.x, halfExtent.y));
    float2 q = abs(p) - halfExtent + r;
    return -(length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r);
}

float sceneHeight(float2 point) {
    float d = sdRoundedRect(point - center, halfSize, cornerRadius);
    float t = clamp(d / bevelWidth, 0.0, 1.0);
    return extrusion * sqrt(1.0 - (1.0 - t) * (1.0 - t));
}

float3 sceneNormal(float2 point) {
    float hL = sceneHeight(point - float2(eps, 0.0));
    float hR = sceneHeight(point + float2(eps, 0.0));
    float hD = sceneHeight(point - float2(0.0, eps));
    float hU = sceneHeight(point + float2(0.0, eps));
    return normalize(float3(hL - hR, hD - hU, 2.0 * eps));
}

half4 main(float2 point) {
    float d = sdRoundedRect(point - center, halfSize, cornerRadius);
    float mask = smoothstep(-1.0, 1.0, d);
    if (mask <= 0.0) {
        return half4(0.0);
    }

    if (d > bevelWidth + eps) {
        half3 seen = background.eval(point).rgb;
        return half4(mix(seen, half3(tint.rgb), tint.a), 1.0);
    }

    float3 n = sceneNormal(point);
    float3 viewDir = float3(0.0, 0.0, 1.0);
    float eta = 1.0 / 1.5;
    float3 refracted = refract(viewDir, n, eta);

    float2 offset = refracted.xy * strength;
    float2 abOffset = refracted.xy * aberration;
    half r = background.eval(point + offset + abOffset).r;
    half g = background.eval(point + offset).g;
    half b = background.eval(point + offset - abOffset).b;
    half3 refractedColor = half3(r, g, b);

    half3 tintedColor = mix(refractedColor, half3(tint.rgb), tint.a);

    float fresnel = pow(1.0 - dot(n, viewDir), fresnelPower);
    float2 lightDir = float2(cos(lightAngle), sin(lightAngle));
    float2 rimDir = normalize(n.xy + float2(1e-5, 0.0));
    float axis = dot(rimDir, lightDir);
    float directional = pow(abs(axis), rimSharpness);
    float rim = fresnel * (rimFloor + (1.0 - rimFloor) * directional) * rimStrength;
    half3 lit = clamp(tintedColor + half3(rim), 0.0, 1.0);

    return mix(half4(0.0), half4(lit, 1.0), mask);
}
"""

@Stable
class GlassBackdropState internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
}

/** Layer rekaman konten di belakang kaca; API < 34 tidak merekam apa pun. */
@Composable
fun rememberGlassBackdropState(): GlassBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdropState(layer) }
}

fun Modifier.glassBackdropSource(state: GlassBackdropState): Modifier {
    if (Build.VERSION.SDK_INT < 34) return this
    return this
        .onGloballyPositioned { state.origin = it.positionInRoot() }
        .drawWithContent {
            val w = size.width.roundToInt()
            val h = size.height.roundToInt()
            if (w > 0 && h > 0) {
                state.layer.record(this, layoutDirection, IntSize(w, h)) {
                    this@drawWithContent.drawContent()
                }
                drawLayer(state.layer)
            } else {
                drawContent()
            }
        }
}

/**
 * Pill kaca melayang. API 34+ merender konten di belakangnya lewat shader
 * refraksi; API 26-33 memakai pill solid bertema dengan bayangan halus.
 */
@Composable
fun GlassPill(
    backdrop: GlassBackdropState,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    contentPadding: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val modern = Build.VERSION.SDK_INT >= 34
    val density = LocalDensity.current
    val surface = rememberGraphicsLayer()
    val shader = if (Build.VERSION.SDK_INT >= 34) rememberPillShader() else null
    var pillOrigin by remember { mutableStateOf(Offset.Zero) }

    val baseModifier = if (modern) {
        modifier
    } else {
        modifier
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = c.onSurface.copy(alpha = 0.28f),
                spotColor = c.onSurface.copy(alpha = 0.28f),
            )
            .background(c.surfaceContainerHigh, shape)
            .border(1.dp, c.outline, shape)
    }

    val glassModifier = if (Build.VERSION.SDK_INT >= 34 && shader != null) {
        Modifier
            .onGloballyPositioned { pillOrigin = it.positionInRoot() }
            .drawWithContent {
                val w = size.width.roundToInt()
                val h = size.height.roundToInt()
                if (w > 0 && h > 0) {
                    drawGlassPill(
                        shader = shader,
                        surface = surface,
                        backdrop = backdrop,
                        pillOrigin = pillOrigin,
                        widthPx = w,
                        heightPx = h,
                        densityScale = density.density,
                        dark = c.dark,
                        amoled = c.amoled,
                        tint = c.surfaceContainerHigh,
                        edge = c.onSurface.copy(alpha = if (c.dark) 0.16f else 0.12f),
                    )
                }
                drawContent()
            }
    } else {
        Modifier
    }

    Box(
        modifier = baseModifier.then(glassModifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.matchParentSize().padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@RequiresApi(34)
@Composable
private fun rememberPillShader(): RuntimeShader =
    remember { RuntimeShader(PillGlassShaderSource) }

@RequiresApi(34)
private fun ContentDrawScope.drawGlassPill(
    shader: RuntimeShader,
    surface: GraphicsLayer,
    backdrop: GlassBackdropState,
    pillOrigin: Offset,
    widthPx: Int,
    heightPx: Int,
    densityScale: Float,
    dark: Boolean,
    amoled: Boolean,
    tint: Color,
    edge: Color,
) {
    val small = heightPx / densityScale <= 64f
    val bevel = (if (small) 12f else 16f) * densityScale
    val extrusion = (if (small) 4f else 6f) * densityScale
    val blur = 2f * densityScale
    val radius = heightPx / 2f
    val scale = densityScale.coerceAtMost(1.6f)

    shader.setFloatUniform("center", widthPx / 2f, heightPx / 2f)
    shader.setFloatUniform("halfSize", widthPx / 2f, heightPx / 2f)
    shader.setFloatUniform("cornerRadius", radius)
    val tintAlpha = when {
        amoled -> 0.42f
        dark -> 0.50f
        else -> 0.62f
    }
    shader.setFloatUniform("tint", tint.red, tint.green, tint.blue, tintAlpha)
    shader.setFloatUniform("extrusion", extrusion)
    shader.setFloatUniform("bevelWidth", bevel)
    shader.setFloatUniform("strength", 60f * scale)
    shader.setFloatUniform("aberration", 16f * scale)
    shader.setFloatUniform("lightAngle", Math.toRadians(45.0).toFloat())
    shader.setFloatUniform("fresnelPower", 1f)
    shader.setFloatUniform("rimSharpness", 4f)
    shader.setFloatUniform("rimStrength", if (dark) 0.55f else 0.35f)
    shader.setFloatUniform("rimFloor", 0.15f)

    val refraction = android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "background")
    val effect = android.graphics.RenderEffect.createChainEffect(
        refraction,
        android.graphics.RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP),
    )

    surface.record(this, layoutDirection, IntSize(widthPx, heightPx)) {
        translate(
            left = -(pillOrigin.x - backdrop.origin.x),
            top = -(pillOrigin.y - backdrop.origin.y),
        ) {
            drawLayer(backdrop.layer)
        }
    }
    surface.renderEffect = effect.asComposeRenderEffect()

    val path = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(0f, 0f, widthPx.toFloat(), heightPx.toFloat()),
                cornerRadius = CornerRadius(radius, radius),
            ),
        )
    }
    clipPath(path) {
        drawLayer(surface)
    }
    drawRoundRect(
        color = edge,
        topLeft = Offset.Zero,
        size = Size(widthPx.toFloat(), heightPx.toFloat()),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = 1.dp.toPx()),
    )
}
