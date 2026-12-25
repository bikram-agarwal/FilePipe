package dev.bikram.filepipe.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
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
import kotlin.math.roundToInt

/**
 * AGSL Liquid Glass lens shader (API 33+).
 *
 * Computes a smooth rounded-rect/pill SDF over the glass surface, refracts pixels near the curved
 * rim with subtle RGB chromatic dispersion, boosts vibrancy, and adds soft directional specular
 * rim highlights mimicking physical curved glass. Kept in parity with Remember's `LiquidGlass.kt`.
 */
private val liquidGlassLensAgsl =
    """
    uniform shader content;
    uniform float2 resolution;
    uniform float4 cornerRadii;
    uniform float refractionHeight;
    uniform float refractionAmount;
    uniform float chromaticAberration;
    uniform float isDark;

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
        float2 halfSize = max(resolution * 0.5, float2(1.0));
        float2 centered = fragCoord - halfSize;
        float maxRadius = max(min(halfSize.x, halfSize.y), 1.0);
        float4 clampedRadii = clamp(cornerRadii, float4(0.0), float4(maxRadius));
        float dist = sdRoundedBox(centered, halfSize, clampedRadii);

        // Inside distance from edge: 0 at outer border, positive inward.
        float edgeDepth = max(-dist, 0.0);
        float rimBand = max(refractionHeight, 1.0);
        float rimFactor = 1.0 - clamp(edgeDepth / rimBand, 0.0, 1.0);
        // Smooth convex lens curvature: strongest bend near the bevel, flat in the center.
        float bend = rimFactor * rimFactor * (3.0 - 2.0 * rimFactor);

        float2 normal = sdfNormal(centered, halfSize, clampedRadii);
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

        // Crisp directional rim specular highlight (bright top-left catchlight + subtle bottom-right bounce).
        float rimGlow = exp(-edgeDepth * 0.35);
        float topLeftLight = max(dot(-normal, normalize(float2(-0.55, -0.84))), 0.0);
        float bottomRightBounce = max(dot(-normal, normalize(float2(0.55, 0.84))), 0.0);
        float specStrength = isDark > 0.5 ? 0.34 : 0.52;
        float highlight = rimGlow * (topLeftLight * specStrength + bottomRightBounce * specStrength * 0.45);
        color.rgb = clamp(color.rgb + half3(highlight), half3(0.0), half3(1.0));

        return color;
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
    private var cachedBlurPx: Float = -1f
    private var cachedRefractionHeightPx: Float = -1f
    private var cachedRefractionAmountPx: Float = -1f
    private var cachedChromaticAberration: Boolean = false
    private var cachedIsDark: Boolean = false
    private var cachedRenderEffect: androidx.compose.ui.graphics.RenderEffect? = null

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
        blurPx: Float,
        refractionHeightPx: Float,
        refractionAmountPx: Float,
        chromaticAberration: Boolean,
        isDark: Boolean,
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
            cachedChromaticAberration == chromaticAberration &&
                cachedIsDark == isDark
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
                lensShader.setFloatUniform("resolution", width, height)
                lensShader.setFloatUniform(
                    "cornerRadii",
                    cornerRadii.topLeft,
                    cornerRadii.topRight,
                    cornerRadii.bottomRight,
                    cornerRadii.bottomLeft,
                )
                lensShader.setFloatUniform("refractionHeight", refractionHeightPx)
                lensShader.setFloatUniform("refractionAmount", refractionAmountPx)
                lensShader.setFloatUniform("chromaticAberration", if (chromaticAberration) 1f else 0f)
                lensShader.setFloatUniform("isDark", if (isDark) 1f else 0f)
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
        cachedBlurPx = blurPx
        cachedRefractionHeightPx = refractionHeightPx
        cachedRefractionAmountPx = refractionAmountPx
        cachedChromaticAberration = chromaticAberration
        cachedIsDark = isDark
        cachedRenderEffect = builtEffect
        return builtEffect
    }
}

/**
 * Shared Liquid Glass surface helpers powered by `io.github.kyant0:backdrop`'s [LayerBackdrop]
 * capture and a draw-phase GPU `RenderEffect` + AGSL lens pipeline.
 *
 * Uses pure draw-phase modifiers (`onPlaced` + `onGloballyPositioned` + `drawBehind`) rather than
 * `DrawBackdropNode` (which is a `LayoutModifierNode`) so toggling or launching with Liquid Glass
 * never triggers Compose `LookaheadDelegate` crashes inside `SharedTransitionLayout`.
 * Kept in parity with Remember's `LiquidGlass.kt`.
 */
@Composable
fun Modifier.filePipeLiquidGlass(
    shape: Shape,
    tintColor: Color = defaultLiquidGlassTint(),
    blurRadius: Dp = 8.dp,
    refractionHeight: Dp = 14.dp,
    refractionAmount: Dp = 28.dp,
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
        val rimBorder = liquidGlassRimBorder(width = 1.dp)
        val shadowColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.14f)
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
                val composeRenderEffect =
                    drawCache.resolveRenderEffect(
                        width = size.width,
                        height = size.height,
                        cornerRadii = cornerRadii,
                        blurPx = blurRadius.toPx().coerceAtLeast(0.5f),
                        refractionHeightPx = refractionHeight.toPx(),
                        refractionAmountPx = refractionAmount.toPx(),
                        chromaticAberration = chromaticAberration,
                        isDark = isDark,
                        lensShader = lensShader,
                    )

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

                clipPath(clipPath) {
                    drawLayer(glassLayer)
                    if (tintColor.alpha > 0f) {
                        drawRect(tintColor)
                    }
                }

                drawOutline(
                    outline = outline,
                    color = shadowColor,
                    style = Stroke(width = 1.dp.toPx()),
                )

                drawOutline(
                    outline = outline,
                    brush = rimBorder.brush,
                    style = Stroke(width = rimBorder.width.toPx()),
                )
            }
    }
    return this
        .clip(shape)
        .background(tintColor.copy(alpha = (tintColor.alpha + 0.42f).coerceAtMost(0.86f)))
        .border(liquidGlassRimBorder(), shape)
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
 * overlay is open, and subscribes to [WindowLiquidGlassBackdrop.redrawVersion] so menus refresh
 * live whenever the list underneath re-sorts or animates.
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
            .border(liquidGlassRimBorder(), shape)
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
    val rimBorder = liquidGlassRimBorder(width = 1.dp)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.38f else 0.16f)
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
            // Subscribe draw phase to Activity redraws and sheet/popup motion so background updates
            // and vertical drags immediately re-sample live backdrop pixels without ghost frames.
            windowBackdrop.redrawVersion.intValue
            repositionTrigger?.invoke()
            val popupCoords = targetCoordinates
            val hostCoords = windowBackdrop.coordinates.value
            val widthPx = size.width.roundToInt()
            val heightPx = size.height.roundToInt()
            if (widthPx < 2 || heightPx < 2) return@drawBehind

            val (outline, clipPath, cornerRadii) =
                drawCache.resolveGeometry(shape, size, layoutDirection, this)
            val canSample =
                popupCoords != null &&
                    popupCoords.isAttached &&
                    hostCoords != null &&
                    hostCoords.isAttached

            if (canSample) {
                val sampled =
                    try {
                        val relativeOffset = popupCoords.positionOnScreen() - hostCoords.positionOnScreen()
                        val composeRenderEffect =
                            drawCache.resolveRenderEffect(
                                width = size.width,
                                height = size.height,
                                cornerRadii = cornerRadii,
                                blurPx = blurRadius.toPx().coerceAtLeast(0.5f),
                                refractionHeightPx = refractionHeight.toPx(),
                                refractionAmountPx = refractionAmount.toPx(),
                                chromaticAberration = chromaticAberration,
                                isDark = isDark,
                                lensShader = lensShader,
                            )
                        glassLayer.renderEffect = composeRenderEffect
                        glassLayer.record(size = IntSize(widthPx, heightPx)) {
                            translate(left = -relativeOffset.x, top = -relativeOffset.y) {
                                drawLayer(windowBackdrop.layerBackdrop.graphicsLayer)
                            }
                        }
                        clipPath(clipPath) {
                            drawLayer(glassLayer)
                            if (tintColor.alpha > 0f) {
                                drawRect(tintColor)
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

            // Crisp contour inside popup bounds so elevated glass menus never clip at PopupWindow edges.
            drawOutline(
                outline = outline,
                color = shadowColor,
                style = Stroke(width = 1.dp.toPx()),
            )

            drawOutline(
                outline = outline,
                brush = rimBorder.brush,
                style = Stroke(width = rimBorder.width.toPx()),
            )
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
    blurRadius: Dp = 8.dp,
    refractionHeight: Dp = 14.dp,
    refractionAmount: Dp = 28.dp,
    chromaticAberration: Boolean = true,
    backdrop: LayerBackdrop? = LocalLiquidGlassBackdrop.current,
    enabled: Boolean = LocalLiquidGlass.current,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier,
        contentAlignment = contentAlignment,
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
 * Default glass surface tint for floating pills, menus, and bars. Keeps enough translucency
 * for live lens refraction while guaranteeing readable contrast in both light and dark modes.
 */
@Composable
fun defaultLiquidGlassTint(
    baseColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
): Color {
    val isDark = LocalIsDark.current
    val alpha = if (isDark) 0.28f else 0.36f
    return baseColor.copy(alpha = alpha)
}

/**
 * Slightly denser frosted Liquid Glass tint for full-width sheets and dialogs that hold forms,
 * pickers, and long text so live refraction and backdrop color bleed through while keeping text legible.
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
 * Translucent container color for separate-window surfaces (bottom sheets and dropdown menus)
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
 * Subtle top-lit specular border stroke for glass sheets, menus, and glass surfaces.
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
