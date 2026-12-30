package dev.bikram.filepipe.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint

private const val MAX_SDF_GRID_DIMENSION = 160
private const val SDF_OUTSIDE_MARGIN_PX = 4f
private const val EDT_INFINITY = 1_000_000f

/**
 * Shared 1x1 white mask bound to `shapeMask` whenever the rounded-box SDF path is active
 * (`useShapeMask == 0`), since AGSL requires every declared `uniform shader` to be bound.
 */
private val dummyShapeMaskShader: BitmapShader by lazy {
    val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    bitmap.setPixel(0, 0, AndroidColor.WHITE)
    BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
}

/**
 * Central screen-level [LayerBackdrop] for scrollable screens with floating Liquid Glass chrome
 * (Rules, History, Settings, FAQ, Dev Options). Paints the app's exact background gradient or solid
 * page color underneath the scrolled list so floating glass buttons match the screen seamlessly
 * even before any card scrolls under them. Kept in parity with Remember's
 * `rememberScreenLiquidGlassBackdrop`.
 */
@Composable
fun rememberScreenLiquidGlassBackdrop(): LayerBackdrop {
    val useGradient = LocalUseGradientBackground.current
    val gradientColors = LocalGradientBackgroundColors.current
    val backdropBrush =
        remember(useGradient, gradientColors.gradientBase, gradientColors.gradientTop) {
            if (useGradient) {
                Brush.verticalGradient(
                    colorStops =
                        arrayOf(
                            0f to gradientColors.gradientTop.copy(alpha = 0.48f),
                            0.55f to gradientColors.gradientBase.copy(alpha = 0f),
                        ),
                )
            } else {
                null
            }
        }
    return rememberLayerBackdrop {
        if (useGradient && backdropBrush != null) {
            drawRect(gradientColors.gradientBase)
            drawRect(backdropBrush)
        } else {
            drawRect(gradientColors.pageBackground)
        }
        drawContent()
    }
}

/**
 * AGSL Liquid Glass lens shader (API 33+).
 *
 * Computes a smooth signed distance field over the glass surface (analytical rounded-box SDF or
 * cached exact EDT texture for arbitrary polygons like `Cookie9Sided` / `Sunny`), applies
 * sub-pixel anti-aliased edge coverage (eliminating jagged `clipPath` stair-stepping), refracts
 * pixels near the curved rim with subtle RGB chromatic dispersion, boosts vibrancy, blends
 * [tintColor], and adds crisp Fresnel rim catchlights without any hard bottom border line.
 * Kept in parity with Remember's `LiquidGlass.kt`.
 */
private val liquidGlassLensAgsl =
    """
    uniform shader content;
    uniform shader shapeMask;
    uniform float2 resolution;
    uniform float4 cornerRadii;
    uniform float4 tintColor;
    uniform float refractionHeight;
    uniform float refractionAmount;
    uniform float chromaticAberration;
    uniform float isDark;
    uniform float useShapeMask;

    float sdRoundedBox(float2 point, float2 halfSize, float4 radii) {
        // radii = (topLeft, topRight, bottomRight, bottomLeft)
        float2 sideRadii = (point.x > 0.0) ? float2(radii.y, radii.z) : float2(radii.x, radii.w);
        float radius = (point.y > 0.0) ? sideRadii.y : sideRadii.x;
        float2 q = abs(point) - halfSize + float2(radius);
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    }

    float2 sdfNormal(float2 point, float2 halfSize, float4 radii) {
        const float eps = 1.0;
        float dx = sdRoundedBox(point + float2(eps, 0.0), halfSize, radii) -
                   sdRoundedBox(point - float2(eps, 0.0), halfSize, radii);
        float dy = sdRoundedBox(point + float2(0.0, eps), halfSize, radii) -
                   sdRoundedBox(point - float2(0.0, eps), halfSize, radii);
        float2 grad = float2(dx, dy);
        float len = length(grad);
        return len > 0.0001 ? grad / len : float2(0.0);
    }

    half4 main(float2 fragCoord) {
        if (fragCoord.x < 0.0 || fragCoord.y < 0.0 || fragCoord.x > resolution.x || fragCoord.y > resolution.y) {
            return half4(0.0);
        }
        float2 halfSize = max(resolution * 0.5, float2(1.0));
        float2 centered = fragCoord - halfSize;
        float maxRadius = max(min(halfSize.x, halfSize.y), 1.0);
        float4 clampedRadii = clamp(cornerRadii, float4(0.0), float4(maxRadius));
        float rimBand = max(refractionHeight, 1.0);

        float dist;
        float2 normal;
        if (useShapeMask > 0.5) {
            // Exact opaque SDF texture for arbitrary polygon shapes (e.g. Cookie9Sided / Sunny FAB):
            // R = signed distance mapped from [-rimBand, +4px] -> [0, 1], G/B = outward normal.
            half4 maskSample = shapeMask.eval(fragCoord);
            dist = float(maskSample.r) * (rimBand + 4.0) - rimBand;
            float2 decodedNormal = float2(maskSample.g, maskSample.b) * 2.0 - 1.0;
            float normalLen = length(decodedNormal);
            normal = normalLen > 0.001 ? decodedNormal / normalLen : float2(0.0);
        } else {
            dist = sdRoundedBox(centered, halfSize, clampedRadii);
            normal = sdfNormal(centered, halfSize, clampedRadii);
        }

        // Sub-pixel SDF anti-aliasing along the exact boundary (no hard-aliased clipPath).
        float coverage = 1.0 - smoothstep(-0.85, 0.85, dist);
        if (coverage <= 0.001) {
            return half4(0.0);
        }

        float edgeDepth = max(-dist, 0.0);
        float rimFactor = 1.0 - clamp(edgeDepth / rimBand, 0.0, 1.0);

        // Smooth convex lens curvature: strongest bend near the bevel, flat in the center.
        float bend = rimFactor * rimFactor * (3.0 - 2.0 * rimFactor);
        float2 maxCoord = max(resolution - float2(0.5), float2(0.5));

        // Base optical displacement pulls peripheral pixels inward like a convex glass lens.
        float2 baseOffset = -normal * (bend * refractionAmount);
        float2 sampleCoord = clamp(fragCoord + baseOffset, float2(0.5), maxCoord);

        half4 color;
        if (chromaticAberration > 0.5 && bend > 0.01) {
            float dispersion = bend * refractionAmount * 0.16;
            float2 redCoord = clamp(fragCoord + baseOffset - normal * dispersion, float2(0.5), maxCoord);
            float2 blueCoord = clamp(fragCoord + baseOffset + normal * dispersion, float2(0.5), maxCoord);
            half4 redSample = content.eval(redCoord);
            half4 greenSample = content.eval(sampleCoord);
            half4 blueSample = content.eval(blueCoord);
            color = half4(redSample.r, greenSample.g, blueSample.b, greenSample.a);
        } else {
            color = content.eval(sampleCoord);
        }

        // Vibrancy boost so underlying cards/colors stay luminous through the glass.
        float luma = dot(color.rgb, half3(0.2126, 0.7152, 0.0722));
        float saturationBoost = isDark > 0.5 ? 1.24 : 1.18;
        color.rgb = clamp(mix(half3(luma), color.rgb, half(saturationBoost)), half3(0.0), half3(1.0));

        // Crisp Fresnel glass rim specular: bright top-left catchlight + opposing bottom-right
        // catchlight attenuated on flat horizontal edges (abs(normal.x)) so curved corners/circles
        // gleam like 3D crystal glass without drawing a straight line along a pill's bottom edge.
        float rimGlow = exp(-edgeDepth * 0.38);
        float topLeftLight = max(dot(normal, normalize(float2(-0.55, -0.84))), 0.0);
        float bottomRightCurve =
            max(dot(normal, normalize(float2(0.70, 0.71))), 0.0) * smoothstep(0.15, 0.65, abs(normal.x));
        float specStrength = isDark > 0.5 ? 0.36 : 0.56;
        float highlight = rimGlow * (topLeftLight * specStrength + bottomRightCurve * specStrength * 0.48);

        // Apply light surface tint over the refracted glass so underlying card/page boundaries
        // stay unmistakably visible through the glass.
        if (tintColor.a > 0.001) {
            color.rgb = mix(color.rgb, half3(tintColor.rgb), half(tintColor.a));
        }

        // In light mode, add subtle physical total-internal-reflection rim shading on the
        // non-lit curve so clear glass over a white page still reads as dimensional 3D glass.
        float lightEdgeShade = isDark > 0.5 ? 0.0 : rimGlow * (1.0 - topLeftLight) * 0.11;
        color.rgb = clamp(color.rgb - half3(lightEdgeShade) + half3(highlight), half3(0.0), half3(1.0));

        return half4(color.rgb * half(coverage), half(coverage));
    }
    """.trimIndent()

/**
 * Lightweight zero-backdrop AGSL shader (API 33+) that reproduces the exact same crisp top-lit
 * glossy glass catchlight as [liquidGlassLensAgsl], with smooth sub-pixel SDF anti-aliasing so
 * small circles/pills (orbs, switches, inline buttons) never show jagged clipPath stair-stepping
 * or bottom border lines.
 */
private val liquidGlassStaticSurfaceAgsl =
    """
    uniform float2 resolution;
    uniform float4 cornerRadii;
    uniform float4 tintColor;
    uniform float isDark;

    float sdRoundedBox(float2 point, float2 halfSize, float4 radii) {
        float2 sideRadii = (point.x > 0.0) ? float2(radii.y, radii.z) : float2(radii.x, radii.w);
        float radius = (point.y > 0.0) ? sideRadii.y : sideRadii.x;
        float2 q = abs(point) - halfSize + float2(radius);
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    }

    float2 sdfNormal(float2 point, float2 halfSize, float4 radii) {
        const float eps = 1.0;
        float dx = sdRoundedBox(point + float2(eps, 0.0), halfSize, radii) -
                   sdRoundedBox(point - float2(eps, 0.0), halfSize, radii);
        float dy = sdRoundedBox(point + float2(0.0, eps), halfSize, radii) -
                   sdRoundedBox(point - float2(0.0, eps), halfSize, radii);
        float2 grad = float2(dx, dy);
        float len = length(grad);
        return len > 0.0001 ? grad / len : float2(0.0);
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = max(resolution * 0.5, float2(1.0));
        float2 centered = fragCoord - halfSize;
        float maxRadius = max(min(halfSize.x, halfSize.y), 1.0);
        float4 clampedRadii = clamp(cornerRadii, float4(0.0), float4(maxRadius));
        float dist = sdRoundedBox(centered, halfSize, clampedRadii);

        // Sub-pixel AA coverage along the rounded boundary (no hard clipPath stair-stepping).
        float coverage = 1.0 - smoothstep(-0.85, 0.85, dist);
        if (coverage <= 0.001) {
            return half4(0.0);
        }

        float edgeDepth = max(-dist, 0.0);
        float2 normal = sdfNormal(centered, halfSize, clampedRadii);

        // Crisp Fresnel glass catchlight matching liquidGlassLensAgsl (dual opposing curve glint
        // without a straight bottom border line, plus subtle light-mode rim shading so bright
        // frosted pills/orbs stay cleanly separated over light/white page backgrounds).
        float rimGlow = exp(-edgeDepth * 0.38);
        float topLeftLight = max(dot(normal, normalize(float2(-0.55, -0.84))), 0.0);
        float bottomRightCurve =
            max(dot(normal, normalize(float2(0.70, 0.71))), 0.0) * smoothstep(0.15, 0.65, abs(normal.x));
        float specStrength = isDark > 0.5 ? 0.36 : 0.56;
        float surfacePresence = smoothstep(0.0, 0.15, tintColor.a);
        float highlight = rimGlow * (topLeftLight * specStrength + bottomRightCurve * specStrength * 0.48) * surfacePresence;
        float lightEdgeShade = isDark > 0.5 ? 0.0 : rimGlow * (1.0 - topLeftLight) * 0.14 * surfacePresence;

        float3 rgb = clamp(tintColor.rgb - float3(lightEdgeShade) + float3(highlight), float3(0.0), float3(1.0));
        float alpha = clamp(tintColor.a + highlight * 0.60 + lightEdgeShade * 0.85, 0.0, 1.0) * coverage;
        return half4(rgb * alpha, alpha);
    }
    """.trimIndent()

private data class GlassCornerRadii(
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float,
)

/**
 * Per-surface draw cache for Liquid Glass so scrolling/dragging frames reuse native `RenderEffect`,
 * `Outline`, and clip `Path` objects instead of re-allocating them every frame.
 */
private class LiquidGlassDrawCache {
    private var cachedSize: Size = Size.Unspecified
    private var cachedLayoutDirection: LayoutDirection? = null
    private var cachedShape: Shape? = null
    private var cachedOutline: Outline? = null
    private var cachedClipPath: Path? = null
    private var cachedCornerRadii: GlassCornerRadii = GlassCornerRadii(1f, 1f, 1f, 1f)

    private var cachedEffectWidth: Float = -1f
    private var cachedEffectHeight: Float = -1f
    private var cachedEffectCornerRadii: GlassCornerRadii? = null
    private var cachedEffectTintColor: Color = Color.Unspecified
    private var cachedBlurPx: Float = -1f
    private var cachedRefractionHeightPx: Float = -1f
    private var cachedRefractionAmountPx: Float = -1f
    private var cachedChromaticAberration: Boolean = false
    private var cachedIsDark: Boolean = false
    private var cachedUseShapeMask: Boolean = false
    private var cachedEffectMaskShader: BitmapShader? = null
    private var cachedRenderEffect: androidx.compose.ui.graphics.RenderEffect? = null

    private var cachedMaskShape: Shape? = null
    private var cachedMaskWidthPx: Int = -1
    private var cachedMaskHeightPx: Int = -1
    private var cachedMaskRimBandPx: Float = -1f
    private var cachedMaskShader: BitmapShader? = null

    fun resolveShapeMaskShader(
        shape: Shape,
        clipPath: Path,
        widthPx: Int,
        heightPx: Int,
        rimBandPx: Float,
    ): BitmapShader {
        val clampedRimBand = rimBandPx.coerceAtLeast(1f)
        val existing = cachedMaskShader
        if (
            existing != null &&
            cachedMaskShape == shape &&
            cachedMaskWidthPx == widthPx &&
            cachedMaskHeightPx == heightPx &&
            cachedMaskRimBandPx == clampedRimBand
        ) {
            return existing
        }
        val maxSide = maxOf(widthPx, heightPx)
        val gridScale =
            if (maxSide > MAX_SDF_GRID_DIMENSION) {
                MAX_SDF_GRID_DIMENSION.toFloat() / maxSide.toFloat()
            } else {
                1f
            }
        val gridWidth = (widthPx * gridScale).roundToInt().coerceAtLeast(2)
        val gridHeight = (heightPx * gridScale).roundToInt().coerceAtLeast(2)
        val rasterBitmap = Bitmap.createBitmap(gridWidth, gridHeight, Bitmap.Config.ARGB_8888)
        val androidCanvas = AndroidCanvas(rasterBitmap)
        if (gridWidth != widthPx || gridHeight != heightPx) {
            androidCanvas.scale(
                gridWidth.toFloat() / widthPx.toFloat(),
                gridHeight.toFloat() / heightPx.toFloat(),
            )
        }
        val fillPaint =
            AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.WHITE
                style = AndroidPaint.Style.FILL
            }
        androidCanvas.drawPath(clipPath.asAndroidPath(), fillPaint)

        val totalPixels = gridWidth * gridHeight
        val rawPixels = IntArray(totalPixels)
        rasterBitmap.getPixels(rawPixels, 0, gridWidth, 0, 0, gridWidth, gridHeight)

        val alphaNorm = FloatArray(totalPixels)
        val insideMask = BooleanArray(totalPixels)
        var anyInside = false
        var anyOutside = false
        for (pixelIndex in 0 until totalPixels) {
            val alphaByte = (rawPixels[pixelIndex] ushr 24) and 0xFF
            alphaNorm[pixelIndex] = alphaByte / 255f
            val isInside = alphaByte >= 128
            insideMask[pixelIndex] = isInside
            if (isInside) anyInside = true else anyOutside = true
        }

        val signedDist = FloatArray(totalPixels)
        if (anyInside && anyOutside) {
            val distInsideSq = computeSquaredEdt2D(insideMask, gridWidth, gridHeight, featureIsTrue = false)
            val distOutsideSq = computeSquaredEdt2D(insideMask, gridWidth, gridHeight, featureIsTrue = true)
            val invScale = widthPx.toFloat() / gridWidth.toFloat()
            for (pixelIndex in 0 until totalPixels) {
                val coverage = alphaNorm[pixelIndex]
                val gridSignedDistance =
                    when {
                        coverage >= 1f -> -(sqrt(distInsideSq[pixelIndex]) - 0.5f)
                        coverage <= 0f -> sqrt(distOutsideSq[pixelIndex]) - 0.5f
                        else -> 0.5f - coverage
                    }
                signedDist[pixelIndex] = gridSignedDistance * invScale
            }
        }

        val sdfRangeSpan = clampedRimBand + SDF_OUTSIDE_MARGIN_PX
        val encodedPixels = IntArray(totalPixels)
        for (rowIndex in 0 until gridHeight) {
            val prevRow = (rowIndex - 1).coerceAtLeast(0)
            val nextRow = (rowIndex + 1).coerceAtMost(gridHeight - 1)
            for (colIndex in 0 until gridWidth) {
                val prevCol = (colIndex - 1).coerceAtLeast(0)
                val nextCol = (colIndex + 1).coerceAtMost(gridWidth - 1)
                val pixelIndex = rowIndex * gridWidth + colIndex

                val topLeft = signedDist[prevRow * gridWidth + prevCol]
                val topCenter = signedDist[prevRow * gridWidth + colIndex]
                val topRight = signedDist[prevRow * gridWidth + nextCol]
                val midLeft = signedDist[rowIndex * gridWidth + prevCol]
                val midRight = signedDist[rowIndex * gridWidth + nextCol]
                val botLeft = signedDist[nextRow * gridWidth + prevCol]
                val botCenter = signedDist[nextRow * gridWidth + colIndex]
                val botRight = signedDist[nextRow * gridWidth + nextCol]

                val gradX = (topRight + 2f * midRight + botRight) - (topLeft + 2f * midLeft + botLeft)
                val gradY = (botLeft + 2f * botCenter + botRight) - (topLeft + 2f * topCenter + topRight)
                val gradLen = hypot(gradX, gradY)
                val normalX = if (gradLen > 1e-4f) gradX / gradLen else 0f
                val normalY = if (gradLen > 1e-4f) gradY / gradLen else 0f

                val redChannel =
                    (((signedDist[pixelIndex] + clampedRimBand) / sdfRangeSpan).coerceIn(0f, 1f) * 255f)
                        .roundToInt()
                        .coerceIn(0, 255)
                val greenChannel =
                    ((normalX * 0.5f + 0.5f).coerceIn(0f, 1f) * 255f)
                        .roundToInt()
                        .coerceIn(0, 255)
                val blueChannel =
                    ((normalY * 0.5f + 0.5f).coerceIn(0f, 1f) * 255f)
                        .roundToInt()
                        .coerceIn(0, 255)
                encodedPixels[pixelIndex] =
                    (0xFF shl 24) or (redChannel shl 16) or (greenChannel shl 8) or blueChannel
            }
        }
        rasterBitmap.setPixels(encodedPixels, 0, gridWidth, 0, 0, gridWidth, gridHeight)

        val shader = BitmapShader(rasterBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        if (gridWidth != widthPx || gridHeight != heightPx) {
            shader.setLocalMatrix(
                AndroidMatrix().apply {
                    setScale(
                        widthPx.toFloat() / gridWidth.toFloat(),
                        heightPx.toFloat() / gridHeight.toFloat(),
                    )
                },
            )
        }
        cachedMaskShape = shape
        cachedMaskWidthPx = widthPx
        cachedMaskHeightPx = heightPx
        cachedMaskRimBandPx = clampedRimBand
        cachedMaskShader = shader
        return shader
    }

    fun resolveGeometry(
        shape: Shape,
        size: Size,
        layoutDirection: LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): Triple<Outline, Path, GlassCornerRadii> {
        val existingOutline = cachedOutline
        val existingPath = cachedClipPath
        if (
            existingOutline != null &&
            existingPath != null &&
            cachedSize == size &&
            cachedLayoutDirection == layoutDirection &&
            cachedShape == shape
        ) {
            return Triple(existingOutline, existingPath, cachedCornerRadii)
        }
        val outline = shape.createOutline(size, layoutDirection, density)
        val clipPath = outline.toClipPath()
        val cornerRadii = outline.resolvedCornerRadiiPx(size)
        cachedSize = size
        cachedLayoutDirection = layoutDirection
        cachedShape = shape
        cachedOutline = outline
        cachedClipPath = clipPath
        cachedCornerRadii = cornerRadii
        return Triple(outline, clipPath, cornerRadii)
    }

    fun resolveRenderEffect(
        width: Float,
        height: Float,
        cornerRadii: GlassCornerRadii,
        tintColor: Color,
        blurPx: Float,
        refractionHeightPx: Float,
        refractionAmountPx: Float,
        chromaticAberration: Boolean,
        isDark: Boolean,
        useShapeMask: Boolean,
        shapeMaskShader: BitmapShader?,
        lensShader: RuntimeShader?,
    ): androidx.compose.ui.graphics.RenderEffect {
        val existing = cachedRenderEffect
        val sameBounds =
            cachedEffectWidth == width &&
                cachedEffectHeight == height &&
                cachedEffectCornerRadii == cornerRadii
        val sameBlurAndRefraction =
            cachedBlurPx == blurPx &&
                cachedRefractionHeightPx == refractionHeightPx &&
                cachedRefractionAmountPx == refractionAmountPx
        val sameToneOptions =
            cachedEffectTintColor == tintColor &&
                cachedChromaticAberration == chromaticAberration &&
                cachedIsDark == isDark &&
                cachedUseShapeMask == useShapeMask &&
                cachedEffectMaskShader === shapeMaskShader
        if (existing != null && sameBounds && sameBlurAndRefraction && sameToneOptions) {
            return existing
        }
        val blurEffect =
            RenderEffect.createBlurEffect(
                blurPx,
                blurPx,
                Shader.TileMode.CLAMP,
            )
        val builtEffect =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensShader != null) {
                lensShader.setInputShader("shapeMask", shapeMaskShader ?: dummyShapeMaskShader)
                lensShader.setFloatUniform("resolution", width, height)
                lensShader.setFloatUniform(
                    "cornerRadii",
                    cornerRadii.topLeft,
                    cornerRadii.topRight,
                    cornerRadii.bottomRight,
                    cornerRadii.bottomLeft,
                )
                lensShader.setFloatUniform(
                    "tintColor",
                    tintColor.red,
                    tintColor.green,
                    tintColor.blue,
                    tintColor.alpha,
                )
                lensShader.setFloatUniform("refractionHeight", refractionHeightPx)
                lensShader.setFloatUniform("refractionAmount", refractionAmountPx)
                lensShader.setFloatUniform("chromaticAberration", if (chromaticAberration) 1f else 0f)
                lensShader.setFloatUniform("isDark", if (isDark) 1f else 0f)
                lensShader.setFloatUniform("useShapeMask", if (useShapeMask) 1f else 0f)
                val lensEffect = RenderEffect.createRuntimeShaderEffect(lensShader, "content")
                RenderEffect
                    .createChainEffect(lensEffect, blurEffect)
                    .asComposeRenderEffect()
            } else {
                blurEffect.asComposeRenderEffect()
            }
        cachedEffectWidth = width
        cachedEffectHeight = height
        cachedEffectCornerRadii = cornerRadii
        cachedEffectTintColor = tintColor
        cachedBlurPx = blurPx
        cachedRefractionHeightPx = refractionHeightPx
        cachedRefractionAmountPx = refractionAmountPx
        cachedChromaticAberration = chromaticAberration
        cachedIsDark = isDark
        cachedUseShapeMask = useShapeMask
        cachedEffectMaskShader = shapeMaskShader
        cachedRenderEffect = builtEffect
        return builtEffect
    }
}

private fun computeSquaredEdt2D(
    mask: BooleanArray,
    width: Int,
    height: Int,
    featureIsTrue: Boolean,
): FloatArray {
    val maxDim = maxOf(width, height)
    val columnPass = FloatArray(width * height)
    val result = FloatArray(width * height)
    val lineInput = FloatArray(maxDim)
    val lineOutput = FloatArray(maxDim)
    val parabolaLocations = IntArray(maxDim)
    val parabolaRanges = FloatArray(maxDim + 1)

    for (colIndex in 0 until width) {
        for (rowIndex in 0 until height) {
            val isFeature = mask[rowIndex * width + colIndex] == featureIsTrue
            lineInput[rowIndex] = if (isFeature) 0f else EDT_INFINITY
        }
        distanceTransform1D(lineInput, height, lineOutput, parabolaLocations, parabolaRanges)
        for (rowIndex in 0 until height) {
            columnPass[rowIndex * width + colIndex] = lineOutput[rowIndex]
        }
    }

    for (rowIndex in 0 until height) {
        val rowOffset = rowIndex * width
        for (colIndex in 0 until width) {
            lineInput[colIndex] = columnPass[rowOffset + colIndex]
        }
        distanceTransform1D(lineInput, width, lineOutput, parabolaLocations, parabolaRanges)
        for (colIndex in 0 until width) {
            result[rowOffset + colIndex] = lineOutput[colIndex]
        }
    }
    return result
}

private fun distanceTransform1D(
    input: FloatArray,
    length: Int,
    output: FloatArray,
    parabolaLocations: IntArray,
    parabolaRanges: FloatArray,
) {
    var envelopeIndex = 0
    parabolaLocations[0] = 0
    parabolaRanges[0] = Float.NEGATIVE_INFINITY
    parabolaRanges[1] = Float.POSITIVE_INFINITY

    for (queryIndex in 1 until length) {
        var intersection: Float
        while (true) {
            val prevLocation = parabolaLocations[envelopeIndex]
            val numerator =
                (input[queryIndex] + queryIndex * queryIndex) -
                    (input[prevLocation] + prevLocation * prevLocation)
            val denominator = 2f * (queryIndex - prevLocation)
            intersection = numerator / denominator
            if (intersection <= parabolaRanges[envelopeIndex] && envelopeIndex > 0) {
                envelopeIndex--
            } else {
                break
            }
        }
        envelopeIndex++
        parabolaLocations[envelopeIndex] = queryIndex
        parabolaRanges[envelopeIndex] = intersection
        parabolaRanges[envelopeIndex + 1] = Float.POSITIVE_INFINITY
    }

    var scanIndex = 0
    for (queryIndex in 0 until length) {
        while (parabolaRanges[scanIndex + 1] < queryIndex) {
            scanIndex++
        }
        val bestLocation = parabolaLocations[scanIndex]
        val delta = queryIndex - bestLocation
        output[queryIndex] = delta * delta + input[bestLocation]
    }
}

/**
 * Shared Liquid Glass surface helpers powered by `io.github.kyant0:backdrop`'s [LayerBackdrop]
 * capture and a draw-phase GPU `RenderEffect` + AGSL lens pipeline.
 *
 * Kept in parity with Remember's `LiquidGlass.kt` (see `localdocs/CROSS_APP_PARITY.md`).
 *
 * Uses pure draw-phase modifiers (`onPlaced` + `onGloballyPositioned` + `drawBehind`) rather than
 * `DrawBackdropNode` (which is a `LayoutModifierNode`) so toggling or launching with Liquid Glass
 * never triggers Compose `LookaheadDelegate` crashes inside `SharedTransitionLayout`.
 */
@Composable
fun Modifier.filePipeLiquidGlass(
    shape: Shape,
    tintColor: Color = defaultLiquidGlassTint(),
    blurRadius: Dp = 4.5.dp,
    refractionHeight: Dp = 10.dp,
    refractionAmount: Dp = 10.dp,
    chromaticAberration: Boolean = true,
    backdrop: LayerBackdrop? = LocalLiquidGlassBackdrop.current,
    enabled: Boolean = LocalLiquidGlass.current,
    repositionTrigger: (() -> Unit)? = null,
): Modifier {
    if (!enabled) return this
    if (backdrop != null) {
        val isDark = LocalIsDark.current
        val glassLayer = rememberGraphicsLayer()
        val drawCache = remember { LiquidGlassDrawCache() }
        // neverEqualPolicy ensures re-placement of the same NodeCoordinator instance invalidates draw.
        var targetCoordinates by remember {
            mutableStateOf<LayoutCoordinates?>(null, policy = neverEqualPolicy())
        }
        val lensShader =
            remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    RuntimeShader(liquidGlassLensAgsl)
                } else {
                    null
                }
            }
        return this
            .onPlaced { coordinates ->
                if (coordinates.isAttached) {
                    targetCoordinates = coordinates
                }
            }.onGloballyPositioned { coordinates ->
                if (coordinates.isAttached) {
                    targetCoordinates = coordinates
                }
            }.drawBehind {
                repositionTrigger?.invoke()
                val coords = targetCoordinates
                val widthPx = size.width.roundToInt()
                val heightPx = size.height.roundToInt()
                if (coords == null || !coords.isAttached || widthPx < 2 || heightPx < 2) {
                    return@drawBehind
                }

                val (outline, clipPath, cornerRadii) =
                    drawCache.resolveGeometry(shape, size, layoutDirection, this)
                val isGenericShape = outline is Outline.Generic
                val refractionHeightPx = refractionHeight.toPx()
                val shapeMaskShader =
                    if (isGenericShape && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        drawCache.resolveShapeMaskShader(
                            shape = shape,
                            clipPath = clipPath,
                            widthPx = widthPx,
                            heightPx = heightPx,
                            rimBandPx = refractionHeightPx,
                        )
                    } else {
                        null
                    }
                val hasAgslLens = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensShader != null
                val composeRenderEffect =
                    drawCache.resolveRenderEffect(
                        width = size.width,
                        height = size.height,
                        cornerRadii = cornerRadii,
                        tintColor = tintColor,
                        blurPx = blurRadius.toPx().coerceAtLeast(0.5f),
                        refractionHeightPx = refractionHeightPx,
                        refractionAmountPx = refractionAmount.toPx(),
                        chromaticAberration = chromaticAberration,
                        isDark = isDark,
                        useShapeMask = isGenericShape && shapeMaskShader != null,
                        shapeMaskShader = shapeMaskShader,
                        lensShader = lensShader,
                    )

                glassLayer.clip = true
                glassLayer.renderEffect = composeRenderEffect
                glassLayer.record(size = IntSize(widthPx, heightPx)) {
                    with(backdrop) {
                        drawBackdrop(
                            density = this@drawBehind,
                            coordinates = coords,
                            layerBlock = null,
                        )
                    }
                }

                if (hasAgslLens) {
                    drawLayer(glassLayer)
                } else {
                    clipPath(clipPath) {
                        drawLayer(glassLayer)
                        if (tintColor.alpha > 0f) {
                            drawRect(tintColor)
                        }
                    }
                }
            }
    }
    val isDark = LocalIsDark.current
    val drawCache = remember { LiquidGlassDrawCache() }
    val staticShader =
        remember {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                RuntimeShader(liquidGlassStaticSurfaceAgsl)
            } else {
                null
            }
        }
    val staticFill = tintColor.copy(alpha = (tintColor.alpha * 1.15f).coerceAtMost(0.82f))
    return this.drawBehind {
        if (size.width < 2f || size.height < 2f) return@drawBehind
        val (outline, clipPath, cornerRadii) =
            drawCache.resolveGeometry(shape, size, layoutDirection, this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && staticShader != null) {
            staticShader.setFloatUniform("resolution", size.width, size.height)
            staticShader.setFloatUniform(
                "cornerRadii",
                cornerRadii.topLeft,
                cornerRadii.topRight,
                cornerRadii.bottomRight,
                cornerRadii.bottomLeft,
            )
            staticShader.setFloatUniform(
                "tintColor",
                staticFill.red,
                staticFill.green,
                staticFill.blue,
                staticFill.alpha,
            )
            staticShader.setFloatUniform("isDark", if (isDark) 1f else 0f)
            val brush = ShaderBrush(staticShader)
            if (outline is Outline.Generic) {
                clipPath(clipPath) {
                    drawRect(brush = brush)
                }
            } else {
                drawRect(brush = brush)
            }
        } else {
            clipPath(clipPath) {
                drawRect(staticFill)
                drawRect(
                    brush =
                        Brush.linearGradient(
                            colorStops =
                                arrayOf(
                                    0f to Color.White.copy(alpha = if (isDark) 0.18f else 0.36f),
                                    0.45f to Color.Transparent,
                                    0.82f to Color.Transparent,
                                    1f to Color.White.copy(alpha = if (isDark) 0.07f else 0.16f),
                                ),
                        ),
                )
            }
        }
    }
}

private fun Outline.toClipPath(): Path =
    when (this) {
        is Outline.Rectangle -> Path().apply { addRect(rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
        is Outline.Generic -> path
    }

private fun Outline.resolvedCornerRadiiPx(size: Size): GlassCornerRadii {
    val maxRadius = (minOf(size.width, size.height) * 0.5f).coerceAtLeast(1f)
    return when (this) {
        is Outline.Rounded -> {
            GlassCornerRadii(
                topLeft = roundRect.topLeftCornerRadius.x.coerceIn(0f, maxRadius),
                topRight = roundRect.topRightCornerRadius.x.coerceIn(0f, maxRadius),
                bottomRight = roundRect.bottomRightCornerRadius.x.coerceIn(0f, maxRadius),
                bottomLeft = roundRect.bottomLeftCornerRadius.x.coerceIn(0f, maxRadius),
            )
        }

        is Outline.Rectangle -> {
            GlassCornerRadii(0f, 0f, 0f, 0f)
        }

        is Outline.Generic -> {
            GlassCornerRadii(maxRadius, maxRadius, maxRadius, maxRadius)
        }
    }
}

/**
 * Cross-window Liquid Glass surface for separate-window overlays (such as `DropdownMenuPopup` /
 * `FilePipeDropdownMenuGroup`, bottom sheets, and dialogs). Ref-counts
 * [WindowLiquidGlassBackdrop.activePopupCount] so the root Activity layer only records while an
 * overlay is open, and subscribes to [WindowLiquidGlassBackdrop.redrawVersion] so menus and sheets
 * stay live whenever the content underneath updates or scrolls.
 */
@Composable
fun Modifier.filePipeCrossWindowLiquidGlass(
    shape: Shape,
    tintColor: Color = defaultLiquidGlassTint(),
    blurRadius: Dp = 10.dp,
    refractionHeight: Dp = 14.dp,
    refractionAmount: Dp = 26.dp,
    chromaticAberration: Boolean = true,
    windowBackdrop: WindowLiquidGlassBackdrop? = LocalLiquidGlassWindowBackdrop.current,
    enabled: Boolean = LocalLiquidGlass.current,
    repositionTrigger: (() -> Unit)? = null,
): Modifier {
    if (!enabled) return this
    if (windowBackdrop == null) {
        return this
            .clip(shape)
            .background(liquidGlassWindowContainerColor(tintColor.copy(alpha = 1f)))
    }
    DisposableEffect(windowBackdrop) {
        windowBackdrop.activePopupCount.intValue += 1
        onDispose {
            windowBackdrop.activePopupCount.intValue =
                (windowBackdrop.activePopupCount.intValue - 1).coerceAtLeast(0)
        }
    }
    val isDark = LocalIsDark.current
    val glassLayer = rememberGraphicsLayer()
    val drawCache = remember { LiquidGlassDrawCache() }
    var targetCoordinates by remember {
        mutableStateOf<LayoutCoordinates?>(null, policy = neverEqualPolicy())
    }
    val lensShader =
        remember {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                RuntimeShader(liquidGlassLensAgsl)
            } else {
                null
            }
        }
    val fallbackFill = liquidGlassWindowContainerColor(tintColor.copy(alpha = 1f))
    return this
        .onPlaced { coordinates ->
            if (coordinates.isAttached) {
                targetCoordinates = coordinates
            }
        }.onGloballyPositioned { coordinates ->
            if (coordinates.isAttached) {
                targetCoordinates = coordinates
            }
        }.drawBehind {
            windowBackdrop.redrawVersion.intValue
            repositionTrigger?.invoke()
            val popupCoords = targetCoordinates
            val hostCoords = windowBackdrop.coordinates.value
            val widthPx = size.width.roundToInt()
            val heightPx = size.height.roundToInt()
            if (widthPx < 2 || heightPx < 2) return@drawBehind

            val (outline, clipPath, cornerRadii) =
                drawCache.resolveGeometry(shape, size, layoutDirection, this)
            val isGenericShape = outline is Outline.Generic
            val canSample =
                popupCoords != null &&
                    popupCoords.isAttached &&
                    hostCoords != null &&
                    hostCoords.isAttached

            if (canSample) {
                val sampled =
                    try {
                        val relativeOffset = popupCoords.positionOnScreen() - hostCoords.positionOnScreen()
                        val refractionHeightPx = refractionHeight.toPx()
                        val shapeMaskShader =
                            if (isGenericShape && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                drawCache.resolveShapeMaskShader(
                                    shape = shape,
                                    clipPath = clipPath,
                                    widthPx = widthPx,
                                    heightPx = heightPx,
                                    rimBandPx = refractionHeightPx,
                                )
                            } else {
                                null
                            }
                        val hasAgslLens =
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensShader != null
                        val composeRenderEffect =
                            drawCache.resolveRenderEffect(
                                width = size.width,
                                height = size.height,
                                cornerRadii = cornerRadii,
                                tintColor = tintColor,
                                blurPx = blurRadius.toPx().coerceAtLeast(0.5f),
                                refractionHeightPx = refractionHeightPx,
                                refractionAmountPx = refractionAmount.toPx(),
                                chromaticAberration = chromaticAberration,
                                isDark = isDark,
                                useShapeMask = isGenericShape && shapeMaskShader != null,
                                shapeMaskShader = shapeMaskShader,
                                lensShader = lensShader,
                            )
                        glassLayer.clip = true
                        glassLayer.renderEffect = composeRenderEffect
                        glassLayer.record(size = IntSize(widthPx, heightPx)) {
                            translate(left = -relativeOffset.x, top = -relativeOffset.y) {
                                drawLayer(windowBackdrop.layerBackdrop.graphicsLayer)
                            }
                        }
                        if (hasAgslLens) {
                            drawLayer(glassLayer)
                        } else {
                            clipPath(clipPath) {
                                drawLayer(glassLayer)
                                if (tintColor.alpha > 0f) {
                                    drawRect(tintColor)
                                }
                            }
                        }
                        true
                    } catch (_: RuntimeException) {
                        false
                    }
                if (!sampled) {
                    clipPath(clipPath) {
                        drawRect(fallbackFill)
                    }
                }
            } else {
                clipPath(clipPath) {
                    drawRect(fallbackFill)
                }
            }
        }
}

/**
 * Renders a [filePipeLiquidGlass] backdrop surface behind [content] on an independent childless
 * [Modifier.matchParentSize] layer so [content]'s own modifier chain remains untouched.
 */
@Composable
fun LiquidGlassBackdropHost(
    shape: Shape,
    modifier: Modifier = Modifier,
    tintColor: Color = defaultLiquidGlassTint(),
    blurRadius: Dp = 4.5.dp,
    refractionHeight: Dp = 10.dp,
    refractionAmount: Dp = 10.dp,
    chromaticAberration: Boolean = true,
    backdrop: LayerBackdrop? = LocalLiquidGlassBackdrop.current,
    enabled: Boolean = LocalLiquidGlass.current,
    contentAlignment: Alignment = Alignment.Center,
    propagateMinConstraints: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier,
        contentAlignment = contentAlignment,
        propagateMinConstraints = propagateMinConstraints,
    ) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .filePipeLiquidGlass(
                        shape = shape,
                        tintColor = tintColor,
                        blurRadius = blurRadius,
                        refractionHeight = refractionHeight,
                        refractionAmount = refractionAmount,
                        chromaticAberration = chromaticAberration,
                        backdrop = backdrop,
                        enabled = enabled,
                    ),
        )
        content()
    }
}

/**
 * Default glass surface tint for floating pills, menus, and bars. Kept light and crystalline so
 * underlying cards, text, and page boundaries pass visibly through the lens with optical clarity.
 */
@Composable
fun defaultLiquidGlassTint(
    baseColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
): Color {
    val isDark = LocalIsDark.current
    val alpha = if (isDark) 0.14f else 0.12f
    return baseColor.copy(alpha = alpha)
}

/**
 * Slightly denser frosted Liquid Glass tint for full-width sheets and dialogs that hold forms,
 * pickers, and long text so live refraction and backdrop color bleed through while keeping text
 * legible.
 */
@Composable
fun liquidGlassSheetTint(
    baseColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
): Color {
    val isDark = LocalIsDark.current
    val alpha = if (isDark) 0.44f else 0.54f
    return baseColor.copy(alpha = alpha)
}

/**
 * Translucent container color for separate-window surfaces (bottom sheets, dropdown menus, dialogs)
 * when no [WindowLiquidGlassBackdrop] host is available to sample live.
 */
@Composable
fun liquidGlassWindowContainerColor(
    baseColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
): Color {
    val isDark = LocalIsDark.current
    val alpha = if (isDark) 0.78f else 0.84f
    return baseColor.copy(alpha = alpha)
}

/**
 * Subtle top-lit specular border stroke for glass surfaces that explicitly opt in.
 */
@Composable
fun liquidGlassRimBorder(width: Dp = 1.dp): BorderStroke {
    val isDark = LocalIsDark.current
    val topHighlight =
        if (isDark) {
            Color.White.copy(alpha = 0.32f)
        } else {
            Color.White.copy(alpha = 0.78f)
        }
    val bottomEdge =
        if (isDark) {
            Color.White.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        }
    return BorderStroke(
        width = width,
        brush = Brush.verticalGradient(listOf(topHighlight, bottomEdge)),
    )
}

/**
 * Corner specular glint and radial rim highlight for hero glass cards (Settings About card) when
 * Liquid Glass is enabled. Kept in parity with Remember's `LiquidGlass.kt`.
 */
fun Modifier.liquidGlassCardReflection(
    shape: Shape,
    outlineColor: Color,
    isDark: Boolean,
): Modifier =
    drawWithCache {
        // Keep the glint near the top-left corner as the card grows vertically.
        val referenceSize = size.minDimension.coerceIn(1f, 144.dp.toPx())
        val center = Offset(size.width * 0.04f, -referenceSize * 0.13f)
        val reflectionRadius = referenceSize * 1.35f
        val reflection =
            Brush.radialGradient(
                0f to Color.White.copy(alpha = if (isDark) 0.16f else 0.55f),
                0.55f to Color.White.copy(alpha = if (isDark) 0.035f else 0.12f),
                1f to Color.White.copy(alpha = 0f),
                center = center,
                radius = reflectionRadius,
            )
        val rim =
            Brush.radialGradient(
                colors =
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.50f else 0.87f),
                        outlineColor.copy(alpha = 0.42f),
                    ),
                center = center,
                radius = referenceSize * 1.20f,
            )
        val outline = shape.createOutline(size, layoutDirection, this)
        // The Surface clip keeps the inner half of the stroke visible.
        val rimStroke = Stroke(width = 2.dp.toPx())
        onDrawWithContent {
            drawCircle(brush = reflection, radius = reflectionRadius, center = center)
            drawContent()
            drawOutline(outline = outline, brush = rim, style = rimStroke)
        }
    }

/**
 * Applies Android 12+ cross-window backdrop blur to a [androidx.compose.material3.ModalBottomSheet]
 * or Dialog window while Liquid Glass is enabled. Safely no-ops if the host view is not inside a
 * dialog window or if cross-window blur is unavailable on the device.
 */
@Composable
fun ApplyDialogWindowLiquidGlassBlur(
    enabled: Boolean = LocalLiquidGlass.current,
    blurRadius: Dp = 24.dp,
    blurBehindRadius: Dp = 18.dp,
) {
    if (!enabled) return
    val view = LocalView.current
    val density = LocalDensity.current
    val backgroundBlurPx = with(density) { blurRadius.roundToPx() }
    val blurBehindPx = with(density) { blurBehindRadius.roundToPx() }
    DisposableEffect(view, backgroundBlurPx, blurBehindPx) {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes =
                    window.attributes.apply {
                        this.blurBehindRadius = blurBehindPx
                    }
                window.setBackgroundBlurRadius(backgroundBlurPx)
            } catch (_: RuntimeException) {
                // Device or ROM does not allow cross-window blur on this dialog window.
            }
        }
        onDispose { }
    }
}
