package dev.bikram.filepipe.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.bikram.filepipe.ui.common.FilePipeMaterialRoundedSymbol
import dev.bikram.filepipe.ui.theme.LocalIsDark
import dev.bikram.filepipe.ui.theme.LocalLiquidGlass
import dev.bikram.filepipe.ui.theme.filePipeLiquidGlass
import dev.bikram.filepipe.ui.theme.reducedMotionAwareSpec

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    // The checked thumb is painted with onPrimary, so the check has to be drawn in primary to read
    // against it. Material's own default pairs an onPrimary thumb with an onPrimaryContainer icon,
    // which only contrasts under the 2021 color spec; the app generates its scheme with the 2025
    // spec, where onPrimaryContainer is itself dark in dark mode - leaving a near-black check on a
    // near-black thumb. Keep in parity with Remember's RememberSwitch.
    colors: SwitchColors = SwitchDefaults.colors(checkedIconColor = MaterialTheme.colorScheme.primary),
    interactionSource: MutableInteractionSource? = null,
) {
    val thumbContent: (@Composable () -> Unit)? =
        if (checked) {
            {
                FilePipeMaterialRoundedSymbol(
                    name = "check",
                    contentDescription = null,
                    size = SwitchDefaults.IconSize,
                )
            }
        } else {
            null
        }
    // Keep Switch in a single stable composition slot across Liquid Glass toggles. Splitting
    // into separate if/else branches destroys and recreates M3's Switch mid-toggle whenever
    // LocalLiquidGlass updates a frame ahead of a ViewModel StateFlow, causing M3's internal
    // AnchoredDraggableState to initialize with the stale checked value and fire onCheckedChange
    // back to the previous state. Kept in parity with Remember's RememberSwitch.
    val liquidGlass = LocalLiquidGlass.current
    val resolvedColors =
        if (liquidGlass) {
            val colorScheme = MaterialTheme.colorScheme
            SwitchDefaults.colors(
                checkedThumbColor = colorScheme.onPrimary,
                checkedIconColor = colorScheme.primary,
                checkedTrackColor = Color.Transparent,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = colorScheme.onSurfaceVariant,
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = Color.Transparent,
                disabledCheckedThumbColor = colorScheme.onPrimary.copy(alpha = 0.45f),
                disabledCheckedIconColor = colorScheme.primary.copy(alpha = 0.45f),
                disabledCheckedTrackColor = Color.Transparent,
                disabledCheckedBorderColor = Color.Transparent,
                disabledUncheckedThumbColor = colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                disabledUncheckedTrackColor = Color.Transparent,
                disabledUncheckedBorderColor = Color.Transparent,
            )
        } else {
            colors
        }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (liquidGlass) {
            val isDark = LocalIsDark.current
            val colorScheme = MaterialTheme.colorScheme
            val targetTrackTint =
                when {
                    !enabled && checked -> colorScheme.primary.copy(alpha = 0.24f)
                    !enabled -> colorScheme.surfaceContainerHighest.copy(alpha = 0.16f)
                    checked -> colorScheme.primary.copy(alpha = if (isDark) 0.48f else 0.54f)
                    else -> colorScheme.surfaceContainerHighest.copy(alpha = if (isDark) 0.26f else 0.32f)
                }
            val animatedTrackTint by animateColorAsState(
                targetValue = targetTrackTint,
                animationSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultEffectsSpec()),
                label = "liquid_glass_switch_track_tint",
            )
            Box(
                modifier =
                    Modifier
                        .size(width = 52.dp, height = 32.dp)
                        .filePipeLiquidGlass(
                            shape = CircleShape,
                            tintColor = animatedTrackTint,
                            backdrop = null,
                        ),
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent = thumbContent,
            enabled = enabled,
            colors = resolvedColors,
            interactionSource = interactionSource,
        )
    }
}
