package dev.bikram.filepipe.ui.theme

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import com.kyant.backdrop.backdrops.LayerBackdrop
import dev.bikram.filepipe.data.preferences.AppColorSource
import dev.bikram.filepipe.data.preferences.AppThemeMode
import dev.bikram.filepipe.data.preferences.DEFAULT_UI_SCALE
import dev.bikram.filepipe.data.preferences.ThemePaletteStyle
import dev.bikram.filepipe.data.preferences.blackThemeEligible

val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState provided") }

val LocalReducedMotion = compositionLocalOf { false }

val LocalIsDark = compositionLocalOf { false }

/** When true, main tab [androidx.compose.material3.Scaffold]s use a transparent container so the root gradient shows through. */
val LocalUseGradientBackground = compositionLocalOf { false }

val LocalUseEnhancedShading = compositionLocalOf { false }

val LocalShadingIntensity = compositionLocalOf { 0.0f }

val LocalHeroOnCards = compositionLocalOf { false }

data class GradientBackgroundColors(
    val pageBackground: Color,
    val gradientBase: Color,
    val gradientTop: Color,
)

val LocalGradientBackgroundColors =
    compositionLocalOf {
        GradientBackgroundColors(
            pageBackground = Color.Unspecified,
            gradientBase = Color.Unspecified,
            gradientTop = Color.Unspecified,
        )
    }

/** When true, root chrome may apply progressive edge blur; inner screens can match with transparent app bars. */
val LocalProgressiveBlurEnabled = compositionLocalOf { true }

val LocalBlurBars = compositionLocalOf { true }

val LocalLiquidGlass = compositionLocalOf { false }

/**
 * Shared [LayerBackdrop] capturing the scrolling/background content behind floating chrome
 * (bottom nav pill, FABs, alert bars, selection bars). Null when Liquid Glass is disabled or
 * outside a backdrop host.
 */
val LocalLiquidGlassBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/**
 * Root Activity-window backdrop captured at the top of [FilePipeTheme] for separate-window
 * overlays (`DropdownMenuPopup`, bottom sheets, dialogs) that render outside the Activity's draw
 * pass. Never attach to in-window Activity children (that would recurse); in-window chrome uses
 * [LocalLiquidGlassBackdrop].
 */
data class WindowLiquidGlassBackdrop(
    val layerBackdrop: LayerBackdrop,
    val coordinates: State<LayoutCoordinates?>,
    /** Ref-count of mounted cross-window glass overlays so the root layer only records when needed. */
    val activePopupCount: MutableIntState,
    /** Incremented when the Activity window redraws while an overlay is open so glass stays live. */
    val redrawVersion: MutableIntState,
)

val LocalLiquidGlassWindowBackdrop = compositionLocalOf<WindowLiquidGlassBackdrop?> { null }

/**
 * Edge blur parameters for the current route, or null when progressive blur is off.
 * Apply via [dev.bikram.filepipe.ui.modifiers.progressiveBlurScrollableList] or [dev.bikram.filepipe.ui.modifiers.progressiveBlurFullBleedLayer] so app bars stay sharp.
 */
data class ProgressiveBlurStyle(
    /** Top fade/blur band in px (local to the blurred composable; match app bar + status insets). */
    val topHeightPx: Float,
    val bottomHeightPx: Float,
    val blurRadius: Float,
    /** Gradient overlay strength at the top edge. */
    val overlayAlpha: Float,
    /** Gradient overlay strength at the bottom edge (may exceed [overlayAlpha] for stronger bottom scrim). */
    val overlayAlphaBottom: Float,
    val topBlurProgressPower: Float = 1.1f,
)

val LocalProgressiveBlurStyle = compositionLocalOf<ProgressiveBlurStyle?> { null }

data class FilePipeThemeState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val useBlackTheme: Boolean = false,
    val colorSource: AppColorSource = AppColorSource.DEFAULT,
    val savedCustomSeedHexes: List<String> = emptyList(),
    val activeCustomSeedHex: String = "",
    val themePaletteStyle: ThemePaletteStyle = ThemePaletteStyle.TONAL_SPOT,
    val useGradientBackground: Boolean = true,
    val shadingIntensity: Float = 0.0f,
    val uiScale: Float = DEFAULT_UI_SCALE,
    val progressiveBlurEnabled: Boolean = true,
    val liquidGlassEnabled: Boolean = false,
) {
    val useEnhancedShading: Boolean
        get() = shadingIntensity > 0.0f

    fun blackThemeActive(isDarkTheme: Boolean): Boolean = useBlackTheme && themeMode.blackThemeEligible(isDarkTheme)
}

val LocalFilePipeThemeState = compositionLocalOf { FilePipeThemeState() }
