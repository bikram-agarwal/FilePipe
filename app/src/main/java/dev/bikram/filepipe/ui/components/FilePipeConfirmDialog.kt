package dev.bikram.filepipe.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.bikram.filepipe.R
import dev.bikram.filepipe.ui.theme.LocalLiquidGlass
import dev.bikram.filepipe.ui.theme.LocalLiquidGlassWindowBackdrop
import dev.bikram.filepipe.ui.theme.filePipeCrossWindowLiquidGlass
import dev.bikram.filepipe.ui.theme.liquidGlassSheetTint
import dev.bikram.filepipe.ui.theme.liquidGlassWindowContainerColor

/**
 * Resolved Liquid Glass container surface for card-style dialog windows ([FilePipeAlertDialog] and
 * any custom card dialogs). Centralizes cross-window AGSL glass backdrop sampling, container
 * color, and tonal elevation so every card dialog stays visually identical.
 * Kept in parity with Remember's `rememberDialogLiquidGlassChrome`.
 */
internal data class DialogLiquidGlassChrome(
    val modifier: Modifier,
    val containerColor: Color,
    val tonalElevation: Dp,
)

@Composable
internal fun rememberDialogLiquidGlassChrome(
    shape: Shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    modifier: Modifier = Modifier,
): DialogLiquidGlassChrome {
    val liquidGlass = LocalLiquidGlass.current
    val windowBackdrop = LocalLiquidGlassWindowBackdrop.current
    val useRealLiquidGlass = liquidGlass && windowBackdrop != null
    val resolvedModifier =
        if (useRealLiquidGlass) {
            modifier.filePipeCrossWindowLiquidGlass(
                shape = shape,
                tintColor = liquidGlassSheetTint(containerColor),
                blurRadius = 16.dp,
                refractionHeight = 16.dp,
                refractionAmount = 26.dp,
                windowBackdrop = windowBackdrop,
            )
        } else {
            modifier
        }
    val resolvedContainerColor =
        when {
            useRealLiquidGlass -> Color.Transparent
            liquidGlass -> liquidGlassWindowContainerColor(containerColor)
            else -> containerColor
        }
    return DialogLiquidGlassChrome(
        modifier = resolvedModifier,
        containerColor = resolvedContainerColor,
        tonalElevation = if (liquidGlass) 0.dp else tonalElevation,
    )
}

/**
 * Shared app-wide [AlertDialog] wrapper that applies real cross-window AGSL Liquid Glass
 * refraction when Liquid Glass is enabled, while preserving standard Material 3 Expressive
 * dialog styling when off. Kept in parity with Remember's `RememberAlertDialog`.
 */
@Composable
fun FilePipeAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = rememberDialogProperties(),
) {
    val glassChrome =
        rememberDialogLiquidGlassChrome(
            shape = shape,
            containerColor = containerColor,
            tonalElevation = tonalElevation,
            modifier = modifier,
        )
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = glassChrome.modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = glassChrome.containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = glassChrome.tonalElevation,
        properties = properties,
    )
}

/**
 * Shared confirmation dialog for the app's two-action confirms.
 *
 * Uses `usePlatformDefaultWidth = false` with standard 24 dp horizontal screen margins (capped at
 * 420 dp) so short dialogs don't collapse to Android's cramped legacy dialog width. The dismiss
 * action is always a neutral text button; safe confirms use a primary filled [FilePipeButton] and
 * destructive confirms use a muted `errorContainer` / `onErrorContainer` pill.
 */
@Composable
fun FilePipeConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    dismissLabel: String = stringResource(R.string.cancel),
) {
    FilePipeAlertDialog(
        onDismissRequest = onDismiss,
        modifier =
            modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
        properties = rememberDialogProperties(usePlatformDefaultWidth = false),
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            if (destructive) {
                FilePipeButton(
                    onClick = onConfirm,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                ) {
                    Text(confirmLabel)
                }
            } else {
                FilePipeButton(onClick = onConfirm) {
                    Text(confirmLabel)
                }
            }
        },
        dismissButton = {
            FilePipeTextButton(onClick = onDismiss) {
                // Neutral, not theme-accented: the dismiss action shouldn't compete with the
                // confirm pill for the eye.
                Text(dismissLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
