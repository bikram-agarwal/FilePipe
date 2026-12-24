package dev.bikram.filepipe.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.bikram.filepipe.ui.theme.LocalBlurBars

private val DialogBlurBehindRadius = 16.dp

/**
 * Builds [DialogProperties] that apply Android 12+'s native window blur-behind when the user has
 * blur enabled ([LocalBlurBars]), falling back to a plain dim scrim when blur is disabled.
 */
@Composable
fun rememberDialogProperties(
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    usePlatformDefaultWidth: Boolean = true,
    decorFitsSystemWindows: Boolean = true,
): DialogProperties {
    val blurEnabled = LocalBlurBars.current
    return DialogProperties(
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
        usePlatformDefaultWidth = usePlatformDefaultWidth,
        decorFitsSystemWindows = decorFitsSystemWindows,
        blurBehindRadius = if (blurEnabled) DialogBlurBehindRadius else Dp.Unspecified,
    )
}
