package dev.bikram.filepipe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.materialkolor.material3.ktx.harmonizeWithPrimary
import dev.bikram.filepipe.data.preferences.SwipeAction

/**
 * Fixed M3-style semantic hues for swipe affordances, subtly harmonized toward the active
 * primary via MaterialKolor so they remain immediately recognizable while matching the theme.
 * Light values align with Material baseline error / standard container tones; dark values are
 * tuned for contrast on dark UI backgrounds.
 */
@Composable
fun SwipeAction.semanticSwipeBackground(): Color {
    val scheme = MaterialTheme.colorScheme
    val darkUi = ColorUtils.calculateLuminance(scheme.background.toArgb()) < 0.35
    return scheme.harmonizeWithPrimary(semanticSwipeBackgroundForUi(this, darkUi))
}

@Composable
fun SwipeAction.semanticSwipeIconTint(): Color {
    val scheme = MaterialTheme.colorScheme
    val darkUi = ColorUtils.calculateLuminance(scheme.background.toArgb()) < 0.35
    return scheme.harmonizeWithPrimary(semanticSwipeIconTintForUi(this, darkUi))
}

fun SwipeAction.swipeActionAccent(): Color =
    when (this) {
        SwipeAction.DELETE -> Color(0xFFE53935)
        SwipeAction.VIEW_HISTORY -> Color(0xFF5F6F82)
        SwipeAction.EDIT -> Color(0xFF3F7AF6)
        SwipeAction.DUPLICATE -> Color(0xFF7E57C2)
        SwipeAction.PREVIEW -> Color(0xFF2E7D32)
    }

internal fun semanticSwipeBackgroundForUi(
    action: SwipeAction,
    darkUi: Boolean,
): Color =
    when (action) {
        SwipeAction.DELETE -> if (darkUi) Color(0xFF5C1414) else Color(0xFFF9DEDC)
        SwipeAction.EDIT -> if (darkUi) Color(0xFF0A3050) else Color(0xFFD0E4FF)
        SwipeAction.PREVIEW -> if (darkUi) Color(0xFF0F3D1A) else Color(0xFFC4EED0)
        SwipeAction.DUPLICATE -> if (darkUi) Color(0xFF33215F) else Color(0xFFEADDFF)
        SwipeAction.VIEW_HISTORY -> if (darkUi) Color(0xFF3F3F3F) else Color(0xFFE7E0EC)
    }

internal fun semanticSwipeIconTintForUi(
    action: SwipeAction,
    darkUi: Boolean,
): Color =
    when (action) {
        SwipeAction.DELETE -> if (darkUi) Color(0xFFF2B8B5) else Color(0xFFB3261E)
        SwipeAction.EDIT -> if (darkUi) Color(0xFF9ECAFF) else Color(0xFF0B57D0)
        SwipeAction.PREVIEW -> if (darkUi) Color(0xFFA3D9B0) else Color(0xFF146C2E)
        SwipeAction.DUPLICATE -> if (darkUi) Color(0xFFD0BCFF) else Color(0xFF6750A4)
        SwipeAction.VIEW_HISTORY -> if (darkUi) Color(0xFFCAC4D0) else Color(0xFF49454F)
    }
