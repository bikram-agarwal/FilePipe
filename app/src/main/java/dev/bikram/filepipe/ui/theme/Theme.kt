package dev.bikram.filepipe.ui.theme

import android.app.Activity
import android.app.UiModeManager
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.content.ContextWrapper
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.ViewTreeObserver
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.ktx.blend
import com.materialkolor.ktx.toColor
import com.materialkolor.ktx.toHct
import com.materialkolor.material3.ktx.animateColorScheme
import com.materialkolor.material3.rememberDynamicColorScheme
import dev.bikram.filepipe.data.preferences.AppColorSource
import dev.bikram.filepipe.data.preferences.AppThemeMode
import dev.bikram.filepipe.data.preferences.CuratedColorTriplet
import dev.bikram.filepipe.data.preferences.DEFAULT_SHADING_INTENSITY
import dev.bikram.filepipe.data.preferences.DEFAULT_UI_SCALE
import dev.bikram.filepipe.data.preferences.ThemePaletteStyle
import dev.bikram.filepipe.data.preferences.blackThemeEligible
import dev.bikram.filepipe.data.preferences.effectiveDarkTheme
import dev.bikram.filepipe.ui.common.responsiveTextScaleForWidth
import dev.bikram.filepipe.ui.feedback.LocalHapticEnabled

private const val MAX_APP_DISPLAY_SCALE = 1.15f

// ro.sf.lcd_density is optional, and DENSITY_DEVICE_STABLE falls back to 160 dpi when a ROM leaves
// it unset. Android's display-size setting stays within 1.5x of the real default, so a larger gap
// means the stable value is not the default and capping against it would shrink the whole app.
// Kept in parity with Remember.
private const val MAX_SYSTEM_DISPLAY_SIZE_SCALE = 1.5f

internal fun appDisplayDensity(
    systemDensity: Float,
    stableDensity: Float,
): Float =
    if (systemDensity > stableDensity * MAX_SYSTEM_DISPLAY_SIZE_SCALE) {
        systemDensity
    } else {
        systemDensity.coerceAtMost(stableDensity * MAX_APP_DISPLAY_SCALE)
    }

private val FilePipeColorSpecVersion = ColorSpec.SpecVersion.SPEC_2025

// Since material-kolor 5.0.1 the 2025 spec is fully applied to the curated/custom triplet
// overrides, and those triplets are full-strength seeds (e.g. Ember #F97316): containers - rule-card
// chips, tonal buttons, the FAB - came out near the seed itself, far more saturated than the app
// looked through 5.0.0. Scaling the triplet's chroma (hue and tone unchanged) before it seeds the
// scheme calms every role together while keeping the 2025 spec. Wallpaper (Material You) schemes are
// untouched. The Settings swatches use the same [forAppliedScheme] so they match what gets applied.
// Tuning: the effect is not linear (2025 containers sit at the palette's most chromatic tone), so
// 0.7 lands back on the pre-5.0.1 look (pale light-theme chips); 0.8 is visibly milder; 1.0 = off.
// Remember shares this theme scaffolding (RememberColorSpecVersion) - keep the two apps in parity.
private const val SEED_TRIPLET_CHROMA_SCALE = 0.7

private fun Color.withScaledChroma(scale: Double): Color {
    val hct = toHct()
    return hct.withChroma(hct.chroma * scale).toColor()
}

/** The triplet as it actually seeds the theme; the Settings swatches draw this too. */
internal fun CuratedColorTriplet.forAppliedScheme(): CuratedColorTriplet =
    CuratedColorTriplet(
        primary = primary.withScaledChroma(SEED_TRIPLET_CHROMA_SCALE),
        secondary = secondary.withScaledChroma(SEED_TRIPLET_CHROMA_SCALE),
        tertiary = tertiary.withScaledChroma(SEED_TRIPLET_CHROMA_SCALE),
    )

// Modest cap so text on extreme OS font settings stays large enough to honor the user's
// choice, but not so large that sheets/lists balloon far past the (necessarily shrunk)
// date/time pickers. Kept in parity with Remember.
private const val MAX_APP_FONT_SCALE = 1.10f

/** Keep BLACK mode OLED-dark while preserving enough surface separation for cards and sheets. */
private fun ColorScheme.toOled(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color(0xFF050505),
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF111111),
        surfaceContainer = Color(0xFF1A1A1A),
        surfaceContainerHigh = Color(0xFF242424),
        surfaceContainerHighest = Color(0xFF303030),
    )

/** Blend every surface role toward the active accent so panels visibly pick up the theme hue. */
private fun ColorScheme.tintSurfacesTowardPrimary(
    darkTheme: Boolean,
    intensityFactor: Float,
): ColorScheme {
    if (intensityFactor <= 0.0f) return this
    val accentArgb =
        ColorUtils.blendARGB(
            primary.toArgb(),
            primaryContainer.toArgb(),
            if (darkTheme) 0.4f else 0.3f,
        )
    val blendAmount = (if (darkTheme) 0.24f else 0.15f) * intensityFactor

    fun tinted(role: Color) = Color(ColorUtils.blendARGB(role.toArgb(), accentArgb, blendAmount))
    return copy(
        surface = tinted(surface),
        surfaceVariant = tinted(surfaceVariant),
        surfaceDim = tinted(surfaceDim),
        surfaceBright = tinted(surfaceBright),
        surfaceContainerLowest = tinted(surfaceContainerLowest),
        surfaceContainerLow = tinted(surfaceContainerLow),
        surfaceContainer = tinted(surfaceContainer),
        surfaceContainerHigh = tinted(surfaceContainerHigh),
        surfaceContainerHighest = tinted(surfaceContainerHighest),
    )
}

/** Pull outline roles toward on-surface so outlined chrome stays legible. */
private fun ColorScheme.boostOutlineForVisibility(darkTheme: Boolean): ColorScheme {
    val targetArgb = onSurface.toArgb()
    val outlineBlend = if (darkTheme) 0.32f else 0.28f
    val outlineVariantBlend = if (darkTheme) 0.20f else 0.16f
    return copy(
        outline = Color(ColorUtils.blendARGB(outline.toArgb(), targetArgb, outlineBlend)),
        outlineVariant =
            Color(
                ColorUtils.blendARGB(outlineVariant.toArgb(), targetArgb, outlineVariantBlend),
            ),
    )
}

/** Pull accent containers toward their accent hues so selected pills and tonal buttons pop. */
private fun ColorScheme.boostContainersForSeedThemes(darkTheme: Boolean): ColorScheme {
    val primaryBlend = if (darkTheme) 0.30f else 0.24f
    val secondaryBlend = if (darkTheme) 0.26f else 0.20f
    val tertiaryBlend = if (darkTheme) 0.28f else 0.22f
    return copy(
        primaryContainer = Color(ColorUtils.blendARGB(primaryContainer.toArgb(), primary.toArgb(), primaryBlend)),
        secondaryContainer = Color(ColorUtils.blendARGB(secondaryContainer.toArgb(), secondary.toArgb(), secondaryBlend)),
        tertiaryContainer = Color(ColorUtils.blendARGB(tertiaryContainer.toArgb(), tertiary.toArgb(), tertiaryBlend)),
    )
}

private fun colorsTooSimilar(
    first: Color,
    second: Color,
    maxLuminanceDelta: Float = 0.07f,
): Boolean {
    val luminanceDelta = kotlin.math.abs(first.luminance() - second.luminance())
    return luminanceDelta < maxLuminanceDelta
}

/**
 * Material You often maps [secondaryContainer] near [surfaceContainerHighest], so filled-tonal
 * controls (e.g. Run now on rule cards) blend into elevated card surfaces.
 */
private fun ColorScheme.separateMaterialYouSecondaryContainerWhenNeeded(darkTheme: Boolean): ColorScheme {
    if (!colorsTooSimilar(secondaryContainer, surfaceContainerHighest)) {
        return this
    }
    val accentTarget =
        lerp(
            primaryContainer,
            primary,
            if (darkTheme) 0.38f else 0.28f,
        )
    val blendAmount = if (darkTheme) 0.50f else 0.40f
    return copy(
        secondaryContainer =
            lerp(secondaryContainer, accentTarget, blendAmount),
        onSecondaryContainer =
            lerp(
                onSecondaryContainer,
                onPrimaryContainer,
                if (darkTheme) 0.35f else 0.30f,
            ),
    )
}

/** Subtle theme hue on the flat page backdrop when the gradient is off. */
private fun pageBackgroundWithThemeHint(
    background: Color,
    primary: Color,
    primaryContainer: Color,
    darkTheme: Boolean,
): Color {
    val accentArgb =
        ColorUtils.blendARGB(
            primary.toArgb(),
            primaryContainer.toArgb(),
            if (darkTheme) 0.4f else 0.3f,
        )
    val blendAmount = if (darkTheme) 0.08f else 0.06f
    return Color(ColorUtils.blendARGB(background.toArgb(), accentArgb, blendAmount))
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    useBlackTheme: Boolean = false,
    colorSource: AppColorSource = AppColorSource.DEFAULT,
    savedCustomSeedHexes: List<String> = emptyList(),
    themePaletteStyle: ThemePaletteStyle = ThemePaletteStyle.TONAL_SPOT,
    hapticFeedbackEnabled: Boolean = true,
    shadingIntensity: Float = 0.0f,
    uiScale: Float = DEFAULT_UI_SCALE,
    activeCustomSeedHex: String = "",
    useGradientBackground: Boolean = true,
    progressiveBlurEnabled: Boolean = true,
    liquidGlassEnabled: Boolean = false,
    customFontPath: String = "",
    paintBackground: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseDensity = LocalDensity.current
    val stableDensity = DisplayMetrics.DENSITY_DEVICE_STABLE.toFloat() / DisplayMetrics.DENSITY_DEFAULT
    val responsiveTextScale =
        with(baseDensity) {
            responsiveTextScaleForWidth(
                LocalWindowInfo.current.containerSize.width
                    .toDp(),
            )
        }
    val appDensity =
        remember(baseDensity.density, baseDensity.fontScale, responsiveTextScale, stableDensity, uiScale) {
            Density(
                density = appDisplayDensity(baseDensity.density, stableDensity) * uiScale,
                fontScale = (baseDensity.fontScale * responsiveTextScale).coerceAtMost(MAX_APP_FONT_SCALE),
            )
        }
    val systemDark = isSystemInDarkTheme()
    val reducedMotion = rememberSystemReducedMotionEnabled(context)

    val customFontFamily =
        remember(customFontPath) {
            CustomFontStorage.loadFontFamily(customFontPath)
        }
    val typography =
        remember(customFontFamily) {
            customFontFamily?.let { fontFamily -> Typography(fontFamily = fontFamily) } ?: AppTypography
        }

    val darkTheme = themeMode.effectiveDarkTheme(systemDark)

    val blackThemeActive = useBlackTheme && themeMode.blackThemeEligible(darkTheme)
    val effectiveShadingIntensity = if (blackThemeActive) DEFAULT_SHADING_INTENSITY else shadingIntensity
    val effectiveUseGradientBackground = if (blackThemeActive) false else useGradientBackground
    val black = blackThemeActive

    val useDynamic = colorSource == AppColorSource.MATERIAL_YOU
    val needsWallpaperSeed =
        effectiveUseGradientBackground ||
            (useDynamic && themePaletteStyle != ThemePaletteStyle.TONAL_SPOT)
    val wallpaperTint = rememberWallpaperTintColor(context, enabled = needsWallpaperSeed)
    val systemContrastLevel = rememberSystemContrastLevel(context)
    val useNativeMaterialYou =
        useDynamic && (themePaletteStyle == ThemePaletteStyle.TONAL_SPOT || wallpaperTint == null)

    /** Non-wallpaper themes use either curated triplets or a custom seed ramp. */
    val staticTriplet =
        remember(useDynamic, colorSource, activeCustomSeedHex) {
            val sourceTriplet =
                when {
                    useDynamic -> null
                    colorSource == AppColorSource.CUSTOM -> parseCustomTriplet(activeCustomSeedHex)
                    else -> colorSource.curatedTriplet()
                }
            sourceTriplet?.forAppliedScheme()
        }
    val staticSeedColor =
        if (useDynamic || staticTriplet != null) {
            null
        } else {
            colorSource.seedPrimary() ?: Blue40
        }

    val baseColorScheme =
        when {
            useNativeMaterialYou && darkTheme -> {
                dynamicDarkColorScheme(context)
            }

            useNativeMaterialYou && !darkTheme -> {
                dynamicLightColorScheme(context)
            }

            useDynamic && wallpaperTint != null -> {
                rememberDynamicColorScheme(
                    seedColor = wallpaperTint,
                    isDark = darkTheme,
                    style = themePaletteStyle.toLib(),
                    isAmoled = black,
                    contrastLevel = systemContrastLevel,
                    specVersion = FilePipeColorSpecVersion,
                )
            }

            staticTriplet != null -> {
                val tripletOverrides =
                    staticTriplet.takeIf { themePaletteStyle == ThemePaletteStyle.TONAL_SPOT }
                rememberDynamicColorScheme(
                    seedColor = staticTriplet.primary,
                    isDark = darkTheme,
                    primary = tripletOverrides?.primary,
                    secondary = tripletOverrides?.secondary,
                    tertiary = tripletOverrides?.tertiary,
                    style = themePaletteStyle.toLib(),
                    isAmoled = black,
                    contrastLevel = systemContrastLevel,
                    specVersion = FilePipeColorSpecVersion,
                )
            }

            else -> {
                rememberDynamicColorScheme(
                    seedColor = staticSeedColor ?: Blue40,
                    isDark = darkTheme,
                    style = themePaletteStyle.toLib(),
                    isAmoled = black,
                    contrastLevel = systemContrastLevel,
                    specVersion = FilePipeColorSpecVersion,
                )
            }
        }
    val oledAdjusted = if (black) baseColorScheme.toOled() else baseColorScheme
    val colorScheme =
        (
            if (!black) {
                oledAdjusted.tintSurfacesTowardPrimary(
                    darkTheme = darkTheme,
                    intensityFactor = effectiveShadingIntensity,
                )
            } else {
                oledAdjusted
            }
        ).let { scheme ->
            if (useNativeMaterialYou) {
                scheme.separateMaterialYouSecondaryContainerWhenNeeded(darkTheme = darkTheme)
            } else {
                scheme
                    .boostOutlineForVisibility(darkTheme = darkTheme)
                    .boostContainersForSeedThemes(darkTheme = darkTheme)
            }
        }.let { scheme ->
            if (effectiveUseGradientBackground || black) {
                scheme
            } else {
                scheme.copy(
                    background =
                        pageBackgroundWithThemeHint(
                            background = scheme.background,
                            primary = scheme.primary,
                            primaryContainer = scheme.primaryContainer,
                            darkTheme = darkTheme,
                        ),
                )
            }
        }

    val motionScheme = MotionScheme.expressive()
    val themeColorAnimationSpec =
        remember(reducedMotion, motionScheme) {
            if (reducedMotion) {
                snap()
            } else {
                motionScheme.defaultEffectsSpec<Color>()
            }
        }
    val animatedColorScheme =
        animateColorScheme(
            colorScheme = colorScheme,
            animationSpec = { themeColorAnimationSpec },
        )

    val view = LocalView.current
    SideEffect {
        var context: Context? = view.context
        var hostingActivity: Activity? = null
        while (context != null) {
            if (context is Activity) {
                hostingActivity = context
                break
            }
            context = (context as? ContextWrapper)?.baseContext
        }
        val window = hostingActivity?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
    val targetGradientTop =
        wallpaperTint?.let { tint ->
            oledAdjusted.primaryContainer.blend(tint, amount = 0.28f)
        } ?: oledAdjusted.primaryContainer
    val animatedPageBackground by animateColorAsState(
        targetValue = colorScheme.background,
        animationSpec = themeColorAnimationSpec,
        label = "theme_page_background",
    )
    val animatedGradientBase by animateColorAsState(
        targetValue = oledAdjusted.surface,
        animationSpec = themeColorAnimationSpec,
        label = "theme_gradient_base",
    )
    val animatedGradientTop by animateColorAsState(
        targetValue = targetGradientTop,
        animationSpec = themeColorAnimationSpec,
        label = "theme_gradient_top",
    )
    val gradientBackgroundColors =
        GradientBackgroundColors(
            pageBackground = animatedPageBackground,
            gradientBase = animatedGradientBase,
            gradientTop = animatedGradientTop,
        )
    val themeState =
        FilePipeThemeState(
            themeMode = themeMode,
            useBlackTheme = useBlackTheme,
            colorSource = colorSource,
            savedCustomSeedHexes = savedCustomSeedHexes,
            activeCustomSeedHex = activeCustomSeedHex,
            themePaletteStyle = themePaletteStyle,
            useGradientBackground = effectiveUseGradientBackground,
            shadingIntensity = effectiveShadingIntensity,
            uiScale = uiScale,
            progressiveBlurEnabled = progressiveBlurEnabled,
            liquidGlassEnabled = liquidGlassEnabled,
        )

    val windowBackdropBaseColor =
        if (effectiveUseGradientBackground) gradientBackgroundColors.gradientBase else gradientBackgroundColors.pageBackground
    val windowLayerBackdrop =
        rememberLayerBackdrop {
            drawRect(windowBackdropBaseColor)
            drawContent()
        }
    val windowBackdropCoordinates =
        remember {
            mutableStateOf<LayoutCoordinates?>(null, policy = neverEqualPolicy())
        }
    val windowBackdropActivePopupCount = remember { mutableIntStateOf(0) }
    val windowBackdropRedrawVersion = remember { mutableIntStateOf(0) }
    val windowLiquidGlassBackdrop =
        remember(windowLayerBackdrop) {
            WindowLiquidGlassBackdrop(
                layerBackdrop = windowLayerBackdrop,
                coordinates = windowBackdropCoordinates,
                activePopupCount = windowBackdropActivePopupCount,
                redrawVersion = windowBackdropRedrawVersion,
            )
        }
    val captureWindowBackdrop =
        liquidGlassEnabled && paintBackground && windowBackdropActivePopupCount.intValue > 0

    // While a cross-window glass overlay (menu, sheet, dialog) is open, notify it whenever the
    // Activity redraws underneath so no surface retains a stale ghost frame. The Activity itself
    // never reads windowBackdropRedrawVersion, preventing any redraw loop.
    DisposableEffect(view, captureWindowBackdrop) {
        if (!captureWindowBackdrop) {
            return@DisposableEffect onDispose { }
        }
        val observer = view.viewTreeObserver
        val drawListener =
            ViewTreeObserver.OnDrawListener {
                windowBackdropRedrawVersion.intValue += 1
            }
        if (observer.isAlive) {
            observer.addOnDrawListener(drawListener)
        }
        view.postInvalidateOnAnimation()
        onDispose {
            if (view.viewTreeObserver.isAlive) {
                view.viewTreeObserver.removeOnDrawListener(drawListener)
            }
        }
    }

    CompositionLocalProvider(
        LocalIsDark provides darkTheme,
        LocalUseGradientBackground provides effectiveUseGradientBackground,
        LocalUseEnhancedShading provides (effectiveShadingIntensity > 0.0f),
        LocalShadingIntensity provides effectiveShadingIntensity,
        LocalHeroOnCards provides false,
        LocalBlurBars provides progressiveBlurEnabled,
        LocalLiquidGlass provides liquidGlassEnabled,
        LocalLiquidGlassWindowBackdrop provides windowLiquidGlassBackdrop,
        LocalFilePipeThemeState provides themeState,
        LocalGradientBackgroundColors provides gradientBackgroundColors,
        LocalProgressiveBlurEnabled provides progressiveBlurEnabled,
        LocalReducedMotion provides reducedMotion,
        LocalHapticEnabled provides hapticFeedbackEnabled,
        LocalDensity provides appDensity,
    ) {
        MaterialExpressiveTheme(
            colorScheme = animatedColorScheme,
            motionScheme = motionScheme,
            shapes = AppShapes,
            typography = typography,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides animatedColorScheme.onBackground,
                LocalRippleThemeConfiguration provides RippleDefaults.InsetFocusRingThemeConfiguration,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .then(
                                if (captureWindowBackdrop) {
                                    Modifier
                                        .onGloballyPositioned { coordinates ->
                                            if (coordinates.isAttached) {
                                                windowBackdropCoordinates.value = coordinates
                                            }
                                        }.layerBackdrop(windowLayerBackdrop)
                                } else {
                                    Modifier
                                },
                            ),
                ) {
                    if (paintBackground) {
                        GradientBackground(
                            colors = gradientBackgroundColors,
                            useGradient = effectiveUseGradientBackground,
                        )
                    }
                    content()
                }
            }
        }
    }
}

@Composable
internal fun GradientBackground(
    colors: GradientBackgroundColors,
    useGradient: Boolean,
) {
    if (useGradient) {
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.gradientBase)
                .background(
                    Brush.verticalGradient(
                        colorStops =
                            arrayOf(
                                0f to colors.gradientTop.copy(alpha = 0.48f),
                                0.55f to colors.gradientBase.copy(alpha = 0f),
                            ),
                    ),
                ),
        )
    } else {
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.pageBackground),
        )
    }
}

@Composable
private fun rememberSystemContrastLevel(context: Context): Double {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        return Contrast.Default.value
    }
    val appContext = context.applicationContext
    val uiModeManager = remember(appContext) { appContext.getSystemService(UiModeManager::class.java) }
    if (uiModeManager == null) {
        return Contrast.Default.value
    }
    var contrast by remember(uiModeManager) { mutableStateOf(uiModeManager.contrast.toDouble()) }
    DisposableEffect(uiModeManager, appContext) {
        val listener =
            UiModeManager.ContrastChangeListener { updatedContrast ->
                contrast = updatedContrast.toDouble()
            }
        uiModeManager.addContrastChangeListener(appContext.mainExecutor, listener)
        onDispose {
            uiModeManager.removeContrastChangeListener(listener)
        }
    }
    return contrast
}

@Composable
private fun rememberWallpaperTintColor(
    context: Context,
    enabled: Boolean,
): Color? {
    if (!enabled) {
        return null
    }
    val appContext = context.applicationContext
    val wallpaperManager = remember(appContext) { WallpaperManager.getInstance(appContext) }

    fun extractTint(colors: WallpaperColors?): Color? = colors?.primaryColor?.toArgb()?.let(::Color)

    fun readWallpaperTint(): Color? =
        runCatching {
            extractTint(wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))
        }.getOrNull()

    var tint by remember(appContext, enabled) { mutableStateOf(readWallpaperTint()) }
    DisposableEffect(appContext, enabled) {
        if (!enabled) {
            tint = null
            onDispose { }
        } else {
            val listener =
                WallpaperManager.OnColorsChangedListener { colors, which ->
                    if (which and WallpaperManager.FLAG_SYSTEM != 0) {
                        tint = extractTint(colors)
                    }
                }
            wallpaperManager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
            onDispose {
                wallpaperManager.removeOnColorsChangedListener(listener)
            }
        }
    }
    return tint
}

private fun ThemePaletteStyle.toLib(): PaletteStyle =
    when (this) {
        ThemePaletteStyle.TONAL_SPOT -> PaletteStyle.TonalSpot
        ThemePaletteStyle.NEUTRAL -> PaletteStyle.Neutral
        ThemePaletteStyle.VIBRANT -> PaletteStyle.Vibrant
        ThemePaletteStyle.EXPRESSIVE -> PaletteStyle.Expressive
        ThemePaletteStyle.RAINBOW -> PaletteStyle.Rainbow
        ThemePaletteStyle.FRUIT_SALAD -> PaletteStyle.FruitSalad
        ThemePaletteStyle.MONOCHROME -> PaletteStyle.Monochrome
        ThemePaletteStyle.FIDELITY -> PaletteStyle.Fidelity
        ThemePaletteStyle.CONTENT -> PaletteStyle.Content
    }

@Composable
private fun rememberSystemReducedMotionEnabled(context: Context): Boolean {
    val contentResolver = context.contentResolver

    fun readReducedMotion(): Boolean =
        Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f

    var reducedMotion by remember(context) { mutableStateOf(readReducedMotion()) }
    DisposableEffect(contentResolver) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    reducedMotion = readReducedMotion()
                }
            }
        contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer,
        )
        onDispose {
            contentResolver.unregisterContentObserver(observer)
        }
    }
    return reducedMotion
}

/**
 * [TopAppBarDefaults.topAppBarColors] with a transparent bar body and explicit on-surface chrome colors.
 * Needed over the root gradient: some expressive theme defaults leave titles/icons dark while the scrim is dark.
 */
@Composable
fun gradientOverlayTopAppBarColors() =
    TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent,
        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor = MaterialTheme.colorScheme.onSurface,
    )
