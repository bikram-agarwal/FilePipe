package dev.bikram.filepipe.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.ChipColors
import androidx.compose.material3.ChipElevation
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButtonElevation
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuGroupShapes
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.MenuItemShapes
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.SelectableMenuItemColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonElevation
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import dev.bikram.filepipe.ui.common.FilePipeMaterialRoundedSymbol
import dev.bikram.filepipe.ui.common.LocalAllowCompactControls
import dev.bikram.filepipe.ui.common.isSmallLandscape
import dev.bikram.filepipe.ui.feedback.LocalHapticEnabled
import dev.bikram.filepipe.ui.feedback.performLongPressHaptic
import dev.bikram.filepipe.ui.theme.LiquidGlassBackdropHost
import dev.bikram.filepipe.ui.theme.LocalIsDark
import dev.bikram.filepipe.ui.theme.LocalLiquidGlass
import dev.bikram.filepipe.ui.theme.LocalLiquidGlassWindowBackdrop
import dev.bikram.filepipe.ui.theme.defaultLiquidGlassTint
import dev.bikram.filepipe.ui.theme.filePipeCrossWindowLiquidGlass
import dev.bikram.filepipe.ui.theme.liquidGlassWindowContainerColor
import dev.bikram.filepipe.ui.theme.reducedMotionAwareSpec
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun rememberResponsiveActionButtonSize(
    defaultSize: Dp = 40.dp,
    compactSize: Dp = 34.dp,
    ultraCompactSize: Dp = 30.dp,
): Dp {
    val screenWidth =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.width
                .toDp()
        }
    val targetSize =
        when {
            screenWidth < 360.dp -> ultraCompactSize
            screenWidth < 430.dp -> compactSize
            else -> defaultSize
        }
    return targetSize
}

@Composable
fun rememberResponsiveActionIconSize(
    defaultSize: Dp = 20.dp,
    compactSize: Dp = 17.dp,
    ultraCompactSize: Dp = 15.dp,
): Dp {
    val screenWidth =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.width
                .toDp()
        }
    val targetSize =
        when {
            screenWidth < 360.dp -> ultraCompactSize
            screenWidth < 430.dp -> compactSize
            else -> defaultSize
        }
    return targetSize
}

@Composable
fun FilePipeActionLabel(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = androidx.compose.material3.LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun FilePipeIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    tooltipLabel: String? = null,
    content: @Composable () -> Unit,
) {
    if (tooltipLabel != null) {
        val tooltipState = rememberTooltipState()
        val hapticEnabled = LocalHapticEnabled.current
        val view = LocalView.current
        val tooltipInteractionSource = interactionSource ?: remember { MutableInteractionSource() }

        TooltipBox(
            positionProvider =
                TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
            tooltip = {
                PlainTooltip {
                    Box(
                        modifier = Modifier.heightIn(min = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tooltipLabel)
                    }
                }
            },
            state = tooltipState,
        ) {
            IconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                colors = colors,
                interactionSource = tooltipInteractionSource,
                content = content,
            )
        }
        LaunchedEffect(tooltipState.isVisible) {
            if (tooltipState.isVisible && hapticEnabled) {
                view.performLongPressHaptic()
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = colors,
            interactionSource = interactionSource,
            content = content,
        )
    }
}

@Composable
fun FilePipeFilledIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = IconButtonDefaults.filledShape,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    tooltipLabel: String? = null,
    content: @Composable () -> Unit,
) {
    if (tooltipLabel != null) {
        val tooltipState = rememberTooltipState()
        val hapticEnabled = LocalHapticEnabled.current
        val view = LocalView.current
        val tooltipInteractionSource = interactionSource ?: remember { MutableInteractionSource() }

        TooltipBox(
            positionProvider =
                TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
            tooltip = {
                PlainTooltip {
                    Box(
                        modifier = Modifier.heightIn(min = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tooltipLabel)
                    }
                }
            },
            state = tooltipState,
        ) {
            FilledIconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = shape,
                colors = colors,
                interactionSource = tooltipInteractionSource,
                content = content,
            )
        }
        LaunchedEffect(tooltipState.isVisible) {
            if (tooltipState.isVisible && hapticEnabled) {
                view.performLongPressHaptic()
            }
        }
    } else {
        FilledIconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            interactionSource = interactionSource,
            content = content,
        )
    }
}

@Composable
fun FilePipeFilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = IconButtonDefaults.filledShape,
    colors: IconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    tooltipLabel: String? = null,
    liquidGlassSurface: Boolean = true,
    content: @Composable () -> Unit,
) {
    val useLiquidGlass = liquidGlassSurface && LocalLiquidGlass.current
    val buttonContent: @Composable (MutableInteractionSource?) -> Unit = { resolvedInteractionSource ->
        if (useLiquidGlass) {
            val baseContainerColor =
                if (enabled) colors.containerColor else colors.disabledContainerColor
            val glassTint =
                if (enabled) {
                    defaultLiquidGlassTint(baseContainerColor)
                } else {
                    baseContainerColor.copy(alpha = if (LocalIsDark.current) 0.16f else 0.22f)
                }
            val glassButtonColors =
                IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = colors.contentColor,
                    disabledContainerColor = Color.Transparent,
                    disabledContentColor = colors.disabledContentColor,
                )
            // Keep the 48.dp touch target outside while sizing the glass circle strictly to
            // FilledTonalIconButton's 40.dp visual container (matching Remember's 40.dp circles
            // and preserving the 8.dp visual gap between adjacent TopAppBar action buttons).
            Box(
                modifier = modifier.minimumInteractiveComponentSize(),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    LiquidGlassBackdropHost(
                        shape = shape,
                        tintColor = glassTint,
                        blurRadius = 4.dp,
                        refractionHeight = 8.dp,
                        refractionAmount = 8.dp,
                        propagateMinConstraints = true,
                    ) {
                        FilledTonalIconButton(
                            onClick = onClick,
                            enabled = enabled,
                            shape = shape,
                            colors = glassButtonColors,
                            interactionSource = resolvedInteractionSource,
                            content = content,
                        )
                    }
                }
            }
        } else {
            FilledTonalIconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = shape,
                colors = colors,
                interactionSource = resolvedInteractionSource,
                content = content,
            )
        }
    }
    if (tooltipLabel != null) {
        val tooltipState = rememberTooltipState()
        val hapticEnabled = LocalHapticEnabled.current
        val view = LocalView.current
        val tooltipInteractionSource = interactionSource ?: remember { MutableInteractionSource() }

        TooltipBox(
            positionProvider =
                TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
            tooltip = {
                PlainTooltip {
                    Box(
                        modifier = Modifier.heightIn(min = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tooltipLabel)
                    }
                }
            },
            state = tooltipState,
        ) {
            buttonContent(tooltipInteractionSource)
        }
        LaunchedEffect(tooltipState.isVisible) {
            if (tooltipState.isVisible && hapticEnabled) {
                view.performLongPressHaptic()
            }
        }
    } else {
        buttonContent(interactionSource)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    androidx.compose.material3.Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(shape = shape),
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.textShape,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(shape = shape),
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(shape = shape),
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.filledTonalShape,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(shape = shape),
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun FilePipeToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ToggleButtonShapes = ToggleButtonDefaults.shapesFor(ButtonDefaults.MinHeight),
    // Compose M3 1.5.0-alpha27 renamed toggleButtonColors() to colors(), made ContentPadding
    // private in favor of contentPaddingFor(), and gave ToggleButton its own elevation type.
    colors: ToggleButtonColors = ToggleButtonDefaults.colors(),
    elevation: ToggleButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ToggleButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    ToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        shapes = shapes,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

/**
 * Shared connected horizontal segmented toggle group built on Material 3 Expressive [ButtonGroup]
 * + [FilePipeToggleButton]. Single source of truth for connected shapes, colors, overflow menu,
 * radio semantics, and Liquid Glass translucency across Settings and History.
 * Kept in parity with Remember's `RememberSegmentedToggleGroup`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <OptionValue> FilePipeSegmentedToggleGroup(
    options: List<Pair<OptionValue, String>>,
    selectedValue: OptionValue,
    onSelect: (OptionValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ToggleButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
    textStyle: TextStyle = MaterialTheme.typography.labelMedium,
) {
    val liquidGlass = LocalLiquidGlass.current
    val isDark = LocalIsDark.current
    val colorScheme = MaterialTheme.colorScheme
    val colors =
        ToggleButtonDefaults.colors(
            containerColor =
                if (liquidGlass) {
                    colorScheme.surfaceContainerHighest.copy(alpha = if (isDark) 0.48f else 0.56f)
                } else {
                    colorScheme.surfaceContainerHighest
                },
            contentColor = colorScheme.onSurface,
            checkedContainerColor =
                if (liquidGlass) {
                    colorScheme.primaryContainer.copy(alpha = if (isDark) 0.76f else 0.82f)
                } else {
                    colorScheme.primaryContainer
                },
            checkedContentColor = colorScheme.onPrimaryContainer,
        )
    val shapes =
        options.mapIndexed { index, _ ->
            when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
        }
    ButtonGroup(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
    ) {
        options.forEachIndexed { index, (optionValue, label) ->
            customItem(
                buttonGroupContent = {
                    FilePipeToggleButton(
                        checked = selectedValue == optionValue,
                        onCheckedChange = { checked -> if (checked) onSelect(optionValue) },
                        modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                        enabled = enabled,
                        shapes = shapes[index],
                        colors = colors,
                        contentPadding = contentPadding,
                    ) {
                        Text(
                            text = label,
                            style = textStyle,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                menuContent = { menuState ->
                    FilePipeDropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onSelect(optionValue)
                            menuState.dismiss()
                        },
                        enabled = enabled,
                    )
                },
            )
        }
    }
}

@Composable
fun rememberMaxLabelMinWidth(
    labels: List<String>,
    style: androidx.compose.ui.text.TextStyle = androidx.compose.material3.MaterialTheme.typography.labelLarge,
    extraPadding: androidx.compose.ui.unit.Dp = 28.dp,
): androidx.compose.ui.unit.Dp {
    val textMeasurer =
        androidx.compose.ui.text
            .rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    return androidx.compose.runtime.remember(labels, style, density) {
        val maxPx =
            labels.maxOfOrNull { label ->
                textMeasurer
                    .measure(
                        text = label,
                        style = style,
                        maxLines = 1,
                        softWrap = false,
                    ).size.width
            } ?: 0
        with(density) { maxPx.toDp() } + extraPadding
    }
}

@Composable
fun FilePipeFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = FloatingActionButtonDefaults.shape,
    containerColor: Color = FloatingActionButtonDefaults.containerColor,
    contentColor: Color = androidx.compose.material3.contentColorFor(containerColor),
    elevation: FloatingActionButtonElevation = FloatingActionButtonDefaults.elevation(),
    interactionSource: MutableInteractionSource? = null,
    tooltipLabel: String? = null,
    content: @Composable () -> Unit,
) {
    val sizeModifier =
        if (isSmallLandscape() && LocalAllowCompactControls.current) {
            Modifier.size(rememberResponsiveActionButtonSize())
        } else {
            Modifier
        }
    val guardedOnClick = {
        if (enabled) onClick()
    }
    if (tooltipLabel != null) {
        val tooltipState = rememberTooltipState()
        val hapticEnabled = LocalHapticEnabled.current
        val view = LocalView.current
        val tooltipInteractionSource = interactionSource ?: remember { MutableInteractionSource() }

        TooltipBox(
            positionProvider =
                TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
            tooltip = {
                PlainTooltip {
                    Box(
                        modifier = Modifier.heightIn(min = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tooltipLabel)
                    }
                }
            },
            state = tooltipState,
        ) {
            FloatingActionButton(
                onClick = guardedOnClick,
                modifier = modifier.then(sizeModifier),
                shape = shape,
                containerColor = containerColor,
                contentColor = contentColor,
                elevation = elevation,
                interactionSource = tooltipInteractionSource,
                content = content,
            )
        }
        LaunchedEffect(tooltipState.isVisible) {
            if (tooltipState.isVisible && hapticEnabled) {
                view.performLongPressHaptic()
            }
        }
    } else {
        FloatingActionButton(
            onClick = guardedOnClick,
            modifier = modifier.then(sizeModifier),
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            elevation = elevation,
            interactionSource = interactionSource,
            content = content,
        )
    }
}

@Composable
fun FilePipeExtendedFloatingActionButton(
    text: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    shape: Shape = FloatingActionButtonDefaults.extendedFabShape,
    containerColor: Color = FloatingActionButtonDefaults.containerColor,
    contentColor: Color = androidx.compose.material3.contentColorFor(containerColor),
    elevation: FloatingActionButtonElevation = FloatingActionButtonDefaults.elevation(),
    interactionSource: MutableInteractionSource? = null,
) {
    ExtendedFloatingActionButton(
        text = text,
        icon = icon,
        onClick = onClick,
        modifier = modifier,
        expanded = expanded,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = elevation,
        interactionSource = interactionSource,
    )
}

@Composable
fun FilePipeSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
    contentColor: Color = androidx.compose.material3.contentColorFor(color),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        color = color,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = border,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun FilePipeElevatedCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.elevatedShape,
    colors: CardColors = CardDefaults.elevatedCardColors(),
    elevation: CardElevation = CardDefaults.elevatedCardElevation(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun FilePipeOutlinedCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.outlinedShape,
    colors: CardColors = CardDefaults.outlinedCardColors(),
    elevation: CardElevation = CardDefaults.outlinedCardElevation(),
    border: BorderStroke = CardDefaults.outlinedCardBorder(enabled),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
        content = content,
    )
}

/**
 * Shared selectable-chip colors for [FilePipeFilterChip] and [FilePipeInputChip]: borderless
 * translucent pills when Liquid Glass is active and standard Material 3 colors when off.
 * Kept in parity with Remember's `rememberRememberFilterChipColors`.
 */
@Composable
fun rememberFilePipeFilterChipColors(
    selectedContainerColor: Color = Color.Unspecified,
    selectedLabelColor: Color = Color.Unspecified,
    disabledContainerColor: Color = Color.Unspecified,
    disabledLabelColor: Color = Color.Unspecified,
): SelectableChipColors {
    val liquidGlass = LocalLiquidGlass.current
    val isDark = LocalIsDark.current
    val colorScheme = MaterialTheme.colorScheme
    if (!liquidGlass) {
        return FilterChipDefaults.filterChipColors(
            selectedContainerColor = selectedContainerColor,
            selectedLabelColor = selectedLabelColor,
            disabledContainerColor = disabledContainerColor,
            disabledLabelColor = disabledLabelColor,
        )
    }
    return FilterChipDefaults.filterChipColors(
        containerColor = colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.42f else 0.52f),
        labelColor = colorScheme.onSurface,
        iconColor = colorScheme.onSurfaceVariant,
        selectedContainerColor =
            if (selectedContainerColor != Color.Unspecified) {
                selectedContainerColor
            } else {
                colorScheme.primaryContainer.copy(alpha = if (isDark) 0.54f else 0.62f)
            },
        selectedLabelColor =
            if (selectedLabelColor != Color.Unspecified) {
                selectedLabelColor
            } else {
                colorScheme.onPrimaryContainer
            },
        selectedLeadingIconColor =
            if (selectedLabelColor != Color.Unspecified) {
                selectedLabelColor
            } else {
                colorScheme.onPrimaryContainer
            },
        selectedTrailingIconColor =
            if (selectedLabelColor != Color.Unspecified) {
                selectedLabelColor
            } else {
                colorScheme.onPrimaryContainer
            },
        disabledContainerColor =
            if (disabledContainerColor != Color.Unspecified) {
                disabledContainerColor
            } else {
                colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.18f else 0.24f)
            },
        disabledLabelColor =
            if (disabledLabelColor != Color.Unspecified) {
                disabledLabelColor
            } else {
                colorScheme.onSurface.copy(alpha = 0.38f)
            },
        disabledLeadingIconColor = colorScheme.onSurface.copy(alpha = 0.38f),
        disabledTrailingIconColor = colorScheme.onSurface.copy(alpha = 0.38f),
    )
}

/**
 * Shared border for [FilePipeFilterChip]: borderless in Liquid Glass mode, standard M3 border when off.
 */
@Composable
fun rememberFilePipeFilterChipBorder(
    enabled: Boolean,
    selected: Boolean,
): BorderStroke? =
    if (LocalLiquidGlass.current) {
        null
    } else {
        FilterChipDefaults.filterChipBorder(enabled = enabled, selected = selected)
    }

@Composable
fun FilePipeFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = if (LocalLiquidGlass.current) CircleShape else FilterChipDefaults.shape,
    colors: SelectableChipColors = rememberFilePipeFilterChipColors(),
    elevation: SelectableChipElevation? = FilterChipDefaults.filterChipElevation(),
    border: BorderStroke? = rememberFilePipeFilterChipBorder(enabled = enabled, selected = selected),
    interactionSource: MutableInteractionSource? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
    )
}

@Composable
fun FilePipeInputChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    avatar: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = if (LocalLiquidGlass.current) CircleShape else InputChipDefaults.shape,
    colors: SelectableChipColors =
        if (LocalLiquidGlass.current) {
            val isDark = LocalIsDark.current
            val colorScheme = MaterialTheme.colorScheme
            InputChipDefaults.inputChipColors(
                containerColor = colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.42f else 0.52f),
                labelColor = colorScheme.onSurface,
                leadingIconColor = colorScheme.onSurfaceVariant,
                trailingIconColor = colorScheme.onSurfaceVariant,
                selectedContainerColor = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.54f else 0.62f),
                selectedLabelColor = colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = colorScheme.onPrimaryContainer,
                selectedTrailingIconColor = colorScheme.onPrimaryContainer,
                disabledContainerColor = colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.18f else 0.24f),
                disabledLabelColor = colorScheme.onSurface.copy(alpha = 0.38f),
                disabledLeadingIconColor = colorScheme.onSurface.copy(alpha = 0.38f),
                disabledTrailingIconColor = colorScheme.onSurface.copy(alpha = 0.38f),
            )
        } else {
            InputChipDefaults.inputChipColors()
        },
    elevation: SelectableChipElevation? = InputChipDefaults.inputChipElevation(),
    border: BorderStroke? =
        if (LocalLiquidGlass.current) {
            null
        } else {
            InputChipDefaults.inputChipBorder(enabled = enabled, selected = selected)
        },
    interactionSource: MutableInteractionSource? = null,
) {
    InputChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        avatar = avatar,
        trailingIcon = trailingIcon,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
    )
}

@Composable
fun FilePipeAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = if (LocalLiquidGlass.current) CircleShape else AssistChipDefaults.shape,
    colors: ChipColors =
        if (LocalLiquidGlass.current) {
            val isDark = LocalIsDark.current
            val colorScheme = MaterialTheme.colorScheme
            AssistChipDefaults.assistChipColors(
                containerColor = colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.42f else 0.52f),
                labelColor = colorScheme.onSurface,
                leadingIconContentColor = colorScheme.primary,
                trailingIconContentColor = colorScheme.onSurfaceVariant,
                disabledContainerColor = colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.18f else 0.24f),
                disabledLabelColor = colorScheme.onSurface.copy(alpha = 0.38f),
            )
        } else {
            AssistChipDefaults.assistChipColors()
        },
    elevation: ChipElevation? = AssistChipDefaults.assistChipElevation(),
    border: BorderStroke? =
        if (LocalLiquidGlass.current) {
            null
        } else {
            AssistChipDefaults.assistChipBorder(enabled = enabled)
        },
    interactionSource: MutableInteractionSource? = null,
) {
    AssistChip(
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val LocalDropdownMenuGroupShapes = compositionLocalOf<MenuGroupShapes?> { null }

/**
 * Computes concentric [MenuItemShapes] for a [SelectableDropdownMenuItem] inside
 * [FilePipeDropdownMenuGroup] so the selected highlight's outer corners match the group's corner
 * radius (`outerRadius - groupInset`) instead of Material 3's full-pill `CircleShape`, which
 * creates jagged gaps against `8.dp` inner group edges and `16.dp` outer group corners.
 * Kept in parity with Remember's `rememberDropdownMenuItemShapes`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun filePipeDropdownMenuItemShapes(
    index: Int,
    count: Int,
    groupShapes: MenuGroupShapes? = LocalDropdownMenuGroupShapes.current,
): MenuItemShapes {
    val base = MenuDefaults.itemShape(index = index, count = count)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val groupPadding = MenuDefaults.DropdownMenuGroupContentPadding
    val insetDp =
        maxOf(
            groupPadding.calculateStartPadding(layoutDirection),
            groupPadding.calculateTopPadding(),
        )
    val outerCornerShape = groupShapes?.shape as? CornerBasedShape
    val referenceSize = Size(1000f, 1000f)
    val groupTopRadiusDp =
        with(density) {
            outerCornerShape?.topStart?.toPx(referenceSize, this)?.toDp() ?: 16.dp
        }
    val groupBottomRadiusDp =
        with(density) {
            outerCornerShape?.bottomStart?.toPx(referenceSize, this)?.toDp() ?: 16.dp
        }
    val topEdgeRadius = (groupTopRadiusDp - insetDp).coerceAtLeast(4.dp)
    val bottomEdgeRadius = (groupBottomRadiusDp - insetDp).coerceAtLeast(4.dp)
    val innerCornerRadius = 10.dp
    val topCorner = if (index == 0) topEdgeRadius else innerCornerRadius
    val bottomCorner = if (index == count - 1) bottomEdgeRadius else innerCornerRadius
    return base.copy(
        selectedShape =
            RoundedCornerShape(
                topStart = topCorner,
                topEnd = topCorner,
                bottomEnd = bottomCorner,
                bottomStart = bottomCorner,
            ),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeDropdownMenuGroup(
    shapes: MenuGroupShapes,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    tonalElevation: Dp = MenuDefaults.TonalElevation,
    shadowElevation: Dp = 8.dp,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuGroupContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val hasWindowBackdrop = LocalLiquidGlassWindowBackdrop.current != null
    val isDark = LocalIsDark.current
    val menuModifier =
        if (liquidGlass && hasWindowBackdrop) {
            modifier
                .fillMaxWidth()
                .filePipeCrossWindowLiquidGlass(
                    shape = shapes.shape,
                    tintColor = containerColor.copy(alpha = if (isDark) 0.30f else 0.38f),
                    blurRadius = 10.dp,
                    refractionHeight = 12.dp,
                    refractionAmount = 14.dp,
                )
        } else {
            modifier.fillMaxWidth()
        }
    val resolvedContainerColor =
        when {
            liquidGlass && hasWindowBackdrop -> Color.Transparent
            liquidGlass -> liquidGlassWindowContainerColor(containerColor)
            else -> containerColor
        }
    val resolvedRippleConfiguration =
        if (liquidGlass) {
            RippleConfiguration(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            )
        } else {
            LocalRippleConfiguration.current
        }
    DropdownMenuGroup(
        shapes = shapes,
        modifier = menuModifier,
        containerColor = resolvedContainerColor,
        tonalElevation = if (liquidGlass) 0.dp else tonalElevation,
        shadowElevation = if (liquidGlass && hasWindowBackdrop) 0.dp else shadowElevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
    ) {
        CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides
                androidx.compose.material3.contentColorFor(containerColor),
            LocalDropdownMenuGroupShapes provides shapes,
            LocalRippleConfiguration provides resolvedRippleConfiguration,
        ) {
            content()
        }
    }
}

/**
 * Shared item colors for checkable/multi-select dropdown menus inside [FilePipeDropdownMenuGroup].
 * Kept in parity with Remember's `rememberDropdownSelectableItemColors`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberDropdownSelectableItemColors(): SelectableMenuItemColors {
    val liquidGlass = LocalLiquidGlass.current
    if (!liquidGlass) {
        return MenuDefaults.selectableItemColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        )
    }
    val isDark = LocalIsDark.current
    val baseTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.80f else 0.76f)
    return MenuDefaults.selectableItemColors(
        containerColor = Color.Transparent,
        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.18f),
        disabledContainerColor = Color.Transparent,
        textColor = baseTextColor,
        leadingIconColor = baseTextColor,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
    )
}

/**
 * Single-select dropdown menu group whose active highlight pill glides smoothly to the newly
 * tapped option using M3 Expressive spatial spring motion when Liquid Glass is active (falling
 * back to standard static M3E item highlights when Liquid Glass is off).
 * Kept in parity with Remember's `RememberSlidingSelectableDropdownMenuGroup`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <OptionValue> FilePipeSlidingSelectableDropdownMenuGroup(
    shapes: MenuGroupShapes = MenuDefaults.groupShape(index = 0, count = 1),
    options: List<Pair<OptionValue, String>>,
    selectedValue: OptionValue,
    onSelect: (OptionValue) -> Unit,
    leadingIcon: (@Composable (OptionValue) -> Unit)? = null,
    trailingCheck: Boolean = false,
) {
    val liquidGlass = LocalLiquidGlass.current
    val baseColors =
        MenuDefaults.selectableItemColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        )
    if (!liquidGlass) {
        FilePipeDropdownMenuGroup(shapes = shapes) {
            options.forEachIndexed { index, (optionValue, label) ->
                val isSelected = selectedValue == optionValue
                val resolvedLeadingIcon: @Composable () -> Unit =
                    if (leadingIcon != null) {
                        { leadingIcon(optionValue) }
                    } else {
                        { Spacer(Modifier.size(20.dp)) }
                    }
                val resolvedSelectedLeadingIcon: @Composable () -> Unit =
                    if (leadingIcon != null) {
                        { leadingIcon(optionValue) }
                    } else {
                        {
                            FilePipeMaterialRoundedSymbol(
                                name = "check",
                                size = 20.dp,
                                weight = FontWeight.Medium,
                            )
                        }
                    }
                val resolvedTrailingContent: (@Composable () -> Unit)? =
                    if (trailingCheck) {
                        {
                            if (isSelected) {
                                FilePipeMaterialRoundedSymbol(
                                    name = "check",
                                    size = 18.dp,
                                    weight = FontWeight.Medium,
                                )
                            } else {
                                Spacer(Modifier.size(18.dp))
                            }
                        }
                    } else {
                        null
                    }
                SelectableDropdownMenuItem(
                    selected = isSelected,
                    onClick = { onSelect(optionValue) },
                    text = {
                        Text(
                            text = label,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    shapes = filePipeDropdownMenuItemShapes(index = index, count = options.size),
                    colors = baseColors,
                    leadingIcon = resolvedLeadingIcon,
                    selectedLeadingIcon = resolvedSelectedLeadingIcon,
                    trailingContent = resolvedTrailingContent,
                )
            }
        }
        return
    }

    val selectedIndex = options.indexOfFirst { (optionValue, _) -> optionValue == selectedValue }.coerceAtLeast(0)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val isDark = LocalIsDark.current
    val spatialSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultSpatialSpec<Float>())
    val cornerSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultSpatialSpec<Dp>())
    val rowBounds = remember(options.size) { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var groupContentSize by remember { mutableStateOf(Size.Zero) }
    val indicatorTop = remember { Animatable(0f) }
    val indicatorHeight = remember { Animatable(0f) }
    var hasInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex, rowBounds[selectedIndex]) {
        val targetBounds = rowBounds[selectedIndex] ?: return@LaunchedEffect
        if (!hasInitialized) {
            indicatorTop.snapTo(targetBounds.first)
            indicatorHeight.snapTo(targetBounds.second)
            hasInitialized = true
        } else {
            launch { indicatorTop.animateTo(targetBounds.first, spatialSpec) }
            launch { indicatorHeight.animateTo(targetBounds.second, spatialSpec) }
        }
    }

    val pillHorizontalInset = 4.dp
    val pillVerticalInset = 3.dp
    val groupPadding = MenuDefaults.DropdownMenuGroupContentPadding
    val totalInsetDp =
        maxOf(
            groupPadding.calculateStartPadding(layoutDirection) + pillHorizontalInset,
            groupPadding.calculateTopPadding() + pillVerticalInset,
        )
    val outerCornerShape = shapes.shape as? CornerBasedShape
    val groupTopRadiusDp =
        with(density) {
            outerCornerShape?.topStart?.toPx(groupContentSize, this)?.toDp() ?: 16.dp
        }
    val groupBottomRadiusDp =
        with(density) {
            outerCornerShape?.bottomStart?.toPx(groupContentSize, this)?.toDp() ?: 16.dp
        }
    val topEdgeRadius = (groupTopRadiusDp - totalInsetDp).coerceAtLeast(4.dp)
    val bottomEdgeRadius = (groupBottomRadiusDp - totalInsetDp).coerceAtLeast(4.dp)
    val innerCornerRadius = 10.dp
    val pillTopCorner by animateDpAsState(
        targetValue = if (selectedIndex == 0) topEdgeRadius else innerCornerRadius,
        animationSpec = cornerSpec,
        label = "sliding_menu_pill_top_corner",
    )
    val pillBottomCorner by animateDpAsState(
        targetValue = if (selectedIndex == options.lastIndex) bottomEdgeRadius else innerCornerRadius,
        animationSpec = cornerSpec,
        label = "sliding_menu_pill_bottom_corner",
    )
    val selectedPillShape =
        RoundedCornerShape(
            topStart = pillTopCorner,
            topEnd = pillTopCorner,
            bottomEnd = pillBottomCorner,
            bottomStart = pillBottomCorner,
        )

    val accentColor = MaterialTheme.colorScheme.primary
    val selectedPillBrush =
        remember(accentColor, isDark) {
            val topAlpha = if (isDark) 0.28f else 0.22f
            val bottomAlpha = if (isDark) 0.16f else 0.13f
            Brush.verticalGradient(
                listOf(
                    accentColor.copy(alpha = topAlpha),
                    accentColor.copy(alpha = bottomAlpha),
                ),
            )
        }
    val unselectedContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.80f else 0.76f)
    val selectedTextColor = MaterialTheme.colorScheme.onSurface
    val selectedIconColor = MaterialTheme.colorScheme.primary

    FilePipeDropdownMenuGroup(shapes = shapes) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { measuredSize ->
                        groupContentSize = measuredSize.toSize()
                    },
        ) {
            if (hasInitialized && indicatorHeight.value > 0f) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(x = 0, y = indicatorTop.value.roundToInt()) }
                            .height(with(density) { indicatorHeight.value.toDp() })
                            .padding(horizontal = pillHorizontalInset, vertical = pillVerticalInset)
                            .clip(selectedPillShape)
                            .background(selectedPillBrush),
                )
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, (optionValue, label) ->
                    val bounds = rowBounds[index]
                    val selectionProgress =
                        if (hasInitialized && bounds != null && bounds.second > 0f) {
                            val pillCenter = indicatorTop.value + indicatorHeight.value * 0.5f
                            val rowCenter = bounds.first + bounds.second * 0.5f
                            (1f - abs(pillCenter - rowCenter) / bounds.second).coerceIn(0f, 1f)
                        } else if (selectedValue == optionValue) {
                            1f
                        } else {
                            0f
                        }
                    val rowTextColor = lerp(unselectedContentColor, selectedTextColor, selectionProgress)
                    val rowIconColor = lerp(unselectedContentColor, selectedIconColor, selectionProgress)
                    val rowColors =
                        MenuDefaults.selectableItemColors(
                            containerColor = Color.Transparent,
                            selectedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            textColor = rowTextColor,
                            selectedTextColor = rowTextColor,
                            leadingIconColor = rowIconColor,
                            selectedLeadingIconColor = rowIconColor,
                        )
                    val checkmarkSlot: @Composable () -> Unit = {
                        FilePipeMaterialRoundedSymbol(
                            name = "check",
                            size = if (trailingCheck) 18.dp else 20.dp,
                            tint = rowIconColor,
                            weight = FontWeight.Medium,
                            modifier =
                                Modifier.graphicsLayer {
                                    alpha = selectionProgress
                                    val iconScale = 0.65f + 0.35f * selectionProgress
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                    }
                    val resolvedLeadingIcon: @Composable () -> Unit =
                        if (leadingIcon != null) {
                            { leadingIcon(optionValue) }
                        } else {
                            checkmarkSlot
                        }
                    SelectableDropdownMenuItem(
                        selected = selectedValue == optionValue,
                        onClick = { onSelect(optionValue) },
                        modifier =
                            Modifier.onPlaced { coordinates ->
                                rowBounds[index] =
                                    coordinates.positionInParent().y to coordinates.size.height.toFloat()
                            },
                        text = {
                            Text(
                                text = label,
                                color = rowTextColor,
                                fontWeight = if (selectionProgress > 0.5f) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shapes = filePipeDropdownMenuItemShapes(index = index, count = options.size),
                        colors = rowColors,
                        leadingIcon = resolvedLeadingIcon,
                        selectedLeadingIcon = resolvedLeadingIcon,
                        trailingContent = if (trailingCheck) checkmarkSlot else null,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeDropdownMenuPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val popupModifier =
        if (scrollable) {
            modifier.verticalScroll(rememberScrollState())
        } else {
            modifier
        }
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = popupModifier,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeCheckableDropdownMenuItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    text: @Composable () -> Unit,
    shapes: MenuItemShapes,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    checkedLeadingIcon: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: SelectableMenuItemColors = rememberDropdownSelectableItemColors(),
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding,
    interactionSource: MutableInteractionSource? = null,
) {
    CheckableDropdownMenuItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        text = text,
        shapes = shapes,
        modifier = modifier,
        leadingIcon = leadingIcon,
        checkedLeadingIcon = checkedLeadingIcon,
        trailingContent = trailingContent,
        enabled = enabled,
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilePipeDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: MenuItemColors =
        androidx.compose.material3.MenuDefaults
            .itemColors(),
    contentPadding: PaddingValues = androidx.compose.material3.MenuDefaults.DropdownMenuItemContentPadding,
    interactionSource: MutableInteractionSource? = null,
) {
    if (shape != null) {
        DropdownMenuItem(
            onClick = onClick,
            text = text,
            shape = shape,
            modifier = modifier,
            leadingIcon = leadingIcon,
            trailingContent = trailingIcon,
            enabled = enabled,
            colors = colors,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
        )
    } else {
        DropdownMenuItem(
            text = text,
            onClick = onClick,
            modifier = modifier,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            enabled = enabled,
            colors = colors,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
        )
    }
}

@Composable
fun FilePipeTab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    selectedContentColor: Color = androidx.compose.material3.LocalContentColor.current,
    unselectedContentColor: Color = selectedContentColor,
    interactionSource: MutableInteractionSource? = null,
) {
    Tab(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        text = text,
        icon = icon,
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor,
        interactionSource = interactionSource,
    )
}
